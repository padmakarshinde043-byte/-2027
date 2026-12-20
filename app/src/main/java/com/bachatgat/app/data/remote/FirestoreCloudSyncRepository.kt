package com.bachatgat.app.data.remote

import android.content.Context
import android.util.Log
import com.bachatgat.app.R
import com.bachatgat.app.data.local.ExternalBorrowingEntity
import com.bachatgat.app.data.local.ExternalInvestmentEntity
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.MemberRole
import com.bachatgat.app.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

data class CloudOfficerPasswords(
    val presidentPasswordHash: String? = null,
    val secretaryPasswordHash: String? = null,
    val elevatedPasswordHash: String? = null
) {
    fun hasAny(): Boolean =
        !presidentPasswordHash.isNullOrBlank() ||
            !secretaryPasswordHash.isNullOrBlank() ||
            !elevatedPasswordHash.isNullOrBlank()
}

data class GroupSearchPreview(
    val group: SavingGroupEntity,
    val officerPasswords: CloudOfficerPasswords,
    val members: List<MemberEntity>,
    val establishmentDateMillis: Long?
)

sealed interface CloudSyncPullResult {
    data object NeedsInitialUpload : CloudSyncPullResult
    data class UpToDate(
        val version: Long,
        val officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords()
    ) : CloudSyncPullResult
    data class UpdatedData(
        val version: Long,
        val group: SavingGroupEntity,
        val establishmentDateMillis: Long?,
        val officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>,
        val externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        val externalInvestments: List<ExternalInvestmentEntity> = emptyList()
    ) : CloudSyncPullResult

    data class MigratedFromLegacy(
        val group: SavingGroupEntity,
        val officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>,
        val externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        val externalInvestments: List<ExternalInvestmentEntity> = emptyList()
    ) : CloudSyncPullResult
}

/**
 * Multi-group Firebase Firestore synchronization layer for SmartBachat Plus.
 *
 * Architecture:
 * 1. Each Bachat Gat is isolated in its own Firestore workspace: `bachatGats/{groupCode}`.
 * 2. Local Room DB + Firestore 20 MB disk cache act as primary UI store -> zero repeated fetching while browsing.
 * 3. App-open sync performs a 1-read `syncVersion` check on `bachatGats/{groupCode}` and fetches subcollections ONLY when newer.
 * 4. Every local edit writes directly to Firebase (and marks pending sync if offline so periodic sync pushes local changes).
 */
class FirestoreCloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = createConfiguredFirestore(context.applicationContext)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: error("User must be signed in before accessing Firebase Firestore.")

    // User profile root (session metadata only — NO Bachat Gat data stored here)
    private fun userRoot(uid: String) = db.collection("users").document(uid)

    // Legacy read-only root (for automatic one-time migration from older per-user installs)
    private fun legacyGroupsCol(uid: String) = userRoot(uid).collection("groups")
    private fun legacyMembersCol(uid: String) = userRoot(uid).collection("members")
    private fun legacyTransactionsCol(uid: String) = userRoot(uid).collection("transactions")
    private fun legacyLoanAccountsCol(uid: String) = userRoot(uid).collection("loanAccounts")
    private fun legacyLoanRequestsCol(uid: String) = userRoot(uid).collection("loanRequests")
    private fun legacyNoticesCol(uid: String) = userRoot(uid).collection("notices")

    // Shared cooperative Bachat Gat root (all APK devices read/sync this single source of truth)
    private fun sharedGroupDoc(groupId: String) = db.collection("bachatGats").document(groupId)
    private fun membersCol(groupId: String) = sharedGroupDoc(groupId).collection("members")
    private fun transactionsCol(groupId: String) = sharedGroupDoc(groupId).collection("transactions")
    private fun loanAccountsCol(groupId: String) = sharedGroupDoc(groupId).collection("loanAccounts")
    private fun loanRequestsCol(groupId: String) = sharedGroupDoc(groupId).collection("loanRequests")
    private fun noticesCol(groupId: String) = sharedGroupDoc(groupId).collection("notices")
    private fun externalBorrowingsCol(groupId: String) = sharedGroupDoc(groupId).collection("externalBorrowings")
    private fun externalInvestmentsCol(groupId: String) = sharedGroupDoc(groupId).collection("externalInvestments")

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = userRoot(uid)
            val updateMap = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.displayName?.take(120)?.let { updateMap["displayName"] = it }
            user.email?.take(200)?.let { updateMap["email"] = it }

            try {
                docRef.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val createMap = mapOf(
                        "userId" to uid,
                        "displayName" to user.displayName?.take(120),
                        "email" to user.email?.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(createMap).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSuperAdminPinHash(user: FirebaseUser, pinHash: String): Result<Unit> {
        val safeHash = sanitizePasswordHashOrNull(pinHash)
            ?: return Result.failure(IllegalArgumentException("Invalid PIN hash"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = userRoot(uid)
            val updateMap = mutableMapOf<String, Any>(
                "superAdminPinHash" to safeHash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.displayName?.take(120)?.let { updateMap["displayName"] = it }
            user.email?.take(200)?.let { updateMap["email"] = it }
            upsertWithCreatedAtPreserved(
                docRef = docRef,
                path = path,
                updateMap = updateMap,
                createMap = mapOf(
                    "userId" to uid,
                    "displayName" to user.displayName?.take(120),
                    "email" to user.email?.take(200),
                    "superAdminPinHash" to safeHash,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchSuperAdminPinHash(uid: String): String? {
        return try {
            val snap = userRoot(uid).get().await()
            sanitizePasswordHashOrNull(snap.getString("superAdminPinHash"))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchGroupPreviewByCode(groupCode: String): Result<GroupSearchPreview?> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val code = normalizeGroupCodeOrNull(groupCode)
            ?: return Result.success(null)
        val groupPath = "bachatGats/$code"
        return try {
            val groupSnap = sharedGroupDoc(code).get().await()
            if (!groupSnap.exists()) {
                return Result.success(null)
            }
            val parsedGroup = groupSnap.toSavingGroupEntity() ?: return Result.success(null)
            val members = membersCol(code).limit(MAX_MEMBERS_FETCH).get().await()
                .documents.mapNotNull { it.toMemberEntity() }
            Result.success(
                GroupSearchPreview(
                    group = parsedGroup,
                    officerPasswords = groupSnap.toCloudOfficerPasswords(),
                    members = members,
                    establishmentDateMillis = groupSnap.getLong("establishmentDateMillis")?.takeIf { it > 0L }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, groupPath)
            Result.failure(e)
        }
    }

    suspend fun listAllGroupsForSuperAdmin(): Result<List<SavingGroupEntity>> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats"
        return try {
            val snaps = db.collection("bachatGats").limit(100L).get().await()
            val groups = snaps.documents.mapNotNull { it.toSavingGroupEntity() }
                .sortedByDescending { it.createdAt }
            Result.success(groups)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun registerGroupForSuperAdmin(
        group: SavingGroupEntity,
        officerPasswords: CloudOfficerPasswords,
        initialMembers: List<MemberEntity>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val code = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("अवैध बचतगट कोड"))
        val normalizedGroup = group.copy(id = code)
        val path = "bachatGats/$code"
        return try {
            val existing = sharedGroupDoc(code).get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("हा बचतगट कोड आधीपासून नोंदणीकृत आहे."))
            }
            sharedGroupDoc(code).set(
                groupCreateMap(
                    uid = uid,
                    g = normalizedGroup,
                    establishmentDateMillis = null,
                    officerPasswords = officerPasswords,
                    syncVersion = 1L
                )
            ).await()

            val safeMembers = initialMembers.mapNotNull { m ->
                val safeId = sanitizeDocIdOrNull(m.id) ?: return@mapNotNull null
                m.copy(id = safeId, groupId = code)
            }
            if (safeMembers.isNotEmpty()) {
                val batch = db.batch()
                safeMembers.forEach { m ->
                    batch.set(membersCol(code).document(m.id), memberCreateMap(uid, m))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroupForSuperAdmin(groupCode: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val code = normalizeGroupCodeOrNull(groupCode)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val path = "bachatGats/$code"
        return try {
            // Delete subcollections first in bounded chunks, then group doc
            coroutineScope {
                val m = async { membersCol(code).limit(MAX_MEMBERS_FETCH).get().await().documents.map { it.reference } }
                val t = async { transactionsCol(code).limit(MAX_TRANSACTIONS_FETCH).get().await().documents.map { it.reference } }
                val l = async { loanAccountsCol(code).limit(MAX_LOANS_FETCH).get().await().documents.map { it.reference } }
                val r = async { loanRequestsCol(code).limit(MAX_REQUESTS_FETCH).get().await().documents.map { it.reference } }
                val n = async { noticesCol(code).limit(MAX_NOTICES_FETCH).get().await().documents.map { it.reference } }
                val eb = async { externalBorrowingsCol(code).limit(MAX_EXTERNAL_FETCH).get().await().documents.map { it.reference } }
                val ei = async { externalInvestmentsCol(code).limit(MAX_EXTERNAL_FETCH).get().await().documents.map { it.reference } }
                val refs = m.await() + t.await() + l.await() + r.await() + n.await() + eb.await() + ei.await()
                refs.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit().await()
                }
            }
            sharedGroupDoc(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * App-open 1-read sync check against `bachatGats/{groupCode}`.
     * Reads ONLY the single group header doc first (`syncVersion`). Subcollections are fetched ONLY when
     * `cloudVersion > localLastSyncedVersion` or when local DB needs an initial pull.
     */
    suspend fun pullIfCloudNewer(
        groupId: String,
        localLastSyncedVersion: Long,
        forceFullPull: Boolean
    ): Result<CloudSyncPullResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val groupPath = "bachatGats/$safeGroupId"
        return try {
            val groupSnap = sharedGroupDoc(safeGroupId).get().await()
            if (!groupSnap.exists()) {
                // One-time check: migrate legacy `users/{uid}/groups/{groupId}` data if it exists
                val legacyMigrated = tryReadLegacyUserGroup(uid, safeGroupId)
                if (legacyMigrated != null) {
                    return Result.success(legacyMigrated)
                }
                return Result.success(CloudSyncPullResult.NeedsInitialUpload)
            }

            val cloudVersion = groupSnap.getLong("syncVersion") ?: 1L
            val cloudPasswords = groupSnap.toCloudOfficerPasswords()
            if (!forceFullPull && localLastSyncedVersion >= cloudVersion && cloudVersion > 0L) {
                return Result.success(
                    CloudSyncPullResult.UpToDate(
                        version = cloudVersion,
                        officerPasswords = cloudPasswords
                    )
                )
            }

            val parsedGroup = groupSnap.toSavingGroupEntity()
                ?: return Result.success(CloudSyncPullResult.NeedsInitialUpload)
            val estMillis = groupSnap.getLong("establishmentDateMillis")?.takeIf { it > 0L }

            val result = coroutineScope {
                val membersDeferred = async {
                    membersCol(safeGroupId).limit(MAX_MEMBERS_FETCH).get().await()
                        .documents.mapNotNull { it.toMemberEntity() }
                }
                val txDeferred = async {
                    transactionsCol(safeGroupId)
                        .orderBy("dateMillis", Query.Direction.DESCENDING)
                        .limit(MAX_TRANSACTIONS_FETCH)
                        .get().await()
                        .documents.mapNotNull { it.toTransactionEntity() }
                }
                val loansDeferred = async {
                    loanAccountsCol(safeGroupId).limit(MAX_LOANS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanAccountEntity() }
                }
                val reqsDeferred = async {
                    loanRequestsCol(safeGroupId).limit(MAX_REQUESTS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanRequestEntity() }
                }
                val noticesDeferred = async {
                    noticesCol(safeGroupId).limit(MAX_NOTICES_FETCH).get().await()
                        .documents.mapNotNull { it.toGroupNoticeEntity() }
                }
                val externalBorrowingsDeferred = async {
                    externalBorrowingsCol(safeGroupId).limit(MAX_EXTERNAL_FETCH).get().await()
                        .documents.mapNotNull { it.toExternalBorrowingEntity() }
                }
                val externalInvestmentsDeferred = async {
                    externalInvestmentsCol(safeGroupId).limit(MAX_EXTERNAL_FETCH).get().await()
                        .documents.mapNotNull { it.toExternalInvestmentEntity() }
                }
                CloudSyncPullResult.UpdatedData(
                    version = cloudVersion,
                    group = parsedGroup,
                    establishmentDateMillis = estMillis,
                    officerPasswords = cloudPasswords,
                    members = membersDeferred.await(),
                    transactions = txDeferred.await(),
                    loanAccounts = loansDeferred.await(),
                    loanRequests = reqsDeferred.await(),
                    notices = noticesDeferred.await(),
                    externalBorrowings = externalBorrowingsDeferred.await(),
                    externalInvestments = externalInvestmentsDeferred.await()
                )
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, groupPath)
            Result.failure(e)
        }
    }

    private suspend fun tryReadLegacyUserGroup(
        uid: String,
        groupId: String
    ): CloudSyncPullResult.MigratedFromLegacy? {
        return try {
            val legacyGroupSnap = legacyGroupsCol(uid).document(groupId).get().await()
            if (!legacyGroupSnap.exists()) return null
            val parsedGroup = legacyGroupSnap.toSavingGroupEntity() ?: return null
            coroutineScope {
                val membersDeferred = async {
                    legacyMembersCol(uid).limit(MAX_MEMBERS_FETCH).get().await()
                        .documents.mapNotNull { it.toMemberEntity() }
                }
                val txDeferred = async {
                    legacyTransactionsCol(uid)
                        .orderBy("dateMillis", Query.Direction.DESCENDING)
                        .limit(MAX_TRANSACTIONS_FETCH)
                        .get().await()
                        .documents.mapNotNull { it.toTransactionEntity() }
                }
                val loansDeferred = async {
                    legacyLoanAccountsCol(uid).limit(MAX_LOANS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanAccountEntity() }
                }
                val reqsDeferred = async {
                    legacyLoanRequestsCol(uid).limit(MAX_REQUESTS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanRequestEntity() }
                }
                val noticesDeferred = async {
                    legacyNoticesCol(uid).limit(MAX_NOTICES_FETCH).get().await()
                        .documents.mapNotNull { it.toGroupNoticeEntity() }
                }
                val members = membersDeferred.await()
                val txs = txDeferred.await()
                val loans = loansDeferred.await()
                val reqs = reqsDeferred.await()
                val notices = noticesDeferred.await()
                if (members.isEmpty() && txs.isEmpty() && loans.isEmpty() && notices.isEmpty()) {
                    null
                } else {
                    CloudSyncPullResult.MigratedFromLegacy(
                        group = parsedGroup,
                        officerPasswords = legacyGroupSnap.toCloudOfficerPasswords(),
                        members = members,
                        transactions = txs,
                        loanAccounts = loans,
                        loanRequests = reqs,
                        notices = notices
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.i(TAG, "Legacy per-user migration check skipped: ${e.message}")
            null
        }
    }

    suspend fun isRemoteWorkspaceEmpty(groupId: String): Boolean {
        return try {
            val targetId = normalizeGroupCodeOrNull(groupId) ?: return false
            coroutineScope {
                val mEmpty = async { membersCol(targetId).limit(1).get().await().isEmpty }
                val tEmpty = async { transactionsCol(targetId).limit(1).get().await().isEmpty }
                val lEmpty = async { loanAccountsCol(targetId).limit(1).get().await().isEmpty }
                mEmpty.await() && tEmpty.await() && lEmpty.await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Full local-to-Firebase upload (used on initial setup, periodic pending-local flush, and backup restore).
     * Safely distinguishes creates (`batch.set`) vs updates (`batch.update` preserving immutable `createdAt`),
     * and deletes stale remote docs when `pruneMissing = true`.
     */
    suspend fun uploadFullSnapshot(
        group: SavingGroupEntity,
        establishmentDateMillis: Long?,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        notices: List<GroupNoticeEntity>,
        externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        externalInvestments: List<ExternalInvestmentEntity> = emptyList(),
        nextVersion: Long,
        pruneMissing: Boolean = false
    ): Result<Long> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val normalizedGroup = group.copy(id = groupId)
        val basePath = "bachatGats/$groupId"
        return try {
            val safeVersion = nextVersion.coerceAtLeast(1L)
            val existingGroupSnap = sharedGroupDoc(groupId).get().await()
            val groupExists = existingGroupSnap.exists()
            val groupHasCreatedAt = existingGroupSnap.getTimestamp("createdAt") != null

            // Always fetch existing child doc IDs so updates preserve `createdAt` even after partial writes
            val existingMemberIds: Set<String>
            val existingTxIds: Set<String>
            val existingLoanIds: Set<String>
            val existingRequestIds: Set<String>
            val existingNoticeIds: Set<String>
            val existingExtBorrowIds: Set<String>
            val existingExtInvestIds: Set<String>

            coroutineScope {
                val mIds = async { membersCol(groupId).limit(MAX_MEMBERS_FETCH).get().await().documents.map { it.id }.toSet() }
                val tIds = async { transactionsCol(groupId).limit(MAX_TRANSACTIONS_FETCH).get().await().documents.map { it.id }.toSet() }
                val lIds = async { loanAccountsCol(groupId).limit(MAX_LOANS_FETCH).get().await().documents.map { it.id }.toSet() }
                val rIds = async { loanRequestsCol(groupId).limit(MAX_REQUESTS_FETCH).get().await().documents.map { it.id }.toSet() }
                val nIds = async { noticesCol(groupId).limit(MAX_NOTICES_FETCH).get().await().documents.map { it.id }.toSet() }
                val ebIds = async { externalBorrowingsCol(groupId).limit(MAX_EXTERNAL_FETCH).get().await().documents.map { it.id }.toSet() }
                val eiIds = async { externalInvestmentsCol(groupId).limit(MAX_EXTERNAL_FETCH).get().await().documents.map { it.id }.toSet() }
                existingMemberIds = mIds.await()
                existingTxIds = tIds.await()
                existingLoanIds = lIds.await()
                existingRequestIds = rIds.await()
                existingNoticeIds = nIds.await()
                existingExtBorrowIds = ebIds.await()
                existingExtInvestIds = eiIds.await()
            }

            val ops = mutableListOf<BatchOp>()

            val safeMembers = members.mapNotNull { m ->
                val safeId = sanitizeDocIdOrNull(m.id) ?: return@mapNotNull null
                m.copy(id = safeId, groupId = groupId)
            }
            safeMembers.forEach { m ->
                val ref = membersCol(groupId).document(m.id)
                if (m.id in existingMemberIds) {
                    ops += BatchOp.UpdateDoc(ref, memberUpdateMap(uid, m))
                } else {
                    ops += BatchOp.SetDoc(ref, memberCreateMap(uid, m))
                }
            }

            val boundedTx = transactions.mapNotNull { tx ->
                val safeId = sanitizeDocIdOrNull(tx.id) ?: return@mapNotNull null
                tx.copy(id = safeId, groupId = groupId)
            }.take(MAX_TRANSACTIONS_FETCH.toInt())
            boundedTx.forEach { tx ->
                val ref = transactionsCol(groupId).document(tx.id)
                if (tx.id in existingTxIds) {
                    ops += BatchOp.UpdateDoc(ref, transactionUpdateMap(uid, tx))
                } else {
                    ops += BatchOp.SetDoc(ref, transactionCreateMap(uid, tx))
                }
            }

            val safeLoans = loanAccounts.mapNotNull { loan ->
                val safeId = sanitizeDocIdOrNull(loan.id) ?: return@mapNotNull null
                loan.copy(id = safeId, groupId = groupId)
            }
            safeLoans.forEach { loan ->
                val ref = loanAccountsCol(groupId).document(loan.id)
                if (loan.id in existingLoanIds) {
                    ops += BatchOp.UpdateDoc(ref, loanAccountUpdateMap(uid, loan))
                } else {
                    ops += BatchOp.SetDoc(ref, loanAccountCreateMap(uid, loan))
                }
            }

            val safeRequests = loanRequests.mapNotNull { req ->
                val safeId = sanitizeDocIdOrNull(req.id) ?: return@mapNotNull null
                req.copy(id = safeId, groupId = groupId)
            }
            safeRequests.forEach { req ->
                val ref = loanRequestsCol(groupId).document(req.id)
                if (req.id in existingRequestIds) {
                    ops += BatchOp.UpdateDoc(ref, loanRequestUpdateMap(uid, req))
                } else {
                    ops += BatchOp.SetDoc(ref, loanRequestCreateMap(uid, req))
                }
            }

            val safeNotices = notices.mapNotNull { notice ->
                val safeId = sanitizeDocIdOrNull(notice.id) ?: return@mapNotNull null
                notice.copy(id = safeId, groupId = groupId)
            }
            safeNotices.forEach { notice ->
                val ref = noticesCol(groupId).document(notice.id)
                if (notice.id in existingNoticeIds) {
                    ops += BatchOp.UpdateDoc(ref, noticeUpdateMap(uid, notice))
                } else {
                    ops += BatchOp.SetDoc(ref, noticeCreateMap(uid, notice))
                }
            }

            val safeExtBorrowings = externalBorrowings.mapNotNull { b ->
                val safeId = sanitizeDocIdOrNull(b.id) ?: return@mapNotNull null
                b.copy(id = safeId, groupId = groupId)
            }
            safeExtBorrowings.forEach { b ->
                val ref = externalBorrowingsCol(groupId).document(b.id)
                if (b.id in existingExtBorrowIds) {
                    ops += BatchOp.UpdateDoc(ref, externalBorrowingUpdateMap(uid, b))
                } else {
                    ops += BatchOp.SetDoc(ref, externalBorrowingCreateMap(uid, b))
                }
            }

            val safeExtInvestments = externalInvestments.mapNotNull { inv ->
                val safeId = sanitizeDocIdOrNull(inv.id) ?: return@mapNotNull null
                inv.copy(id = safeId, groupId = groupId)
            }
            safeExtInvestments.forEach { inv ->
                val ref = externalInvestmentsCol(groupId).document(inv.id)
                if (inv.id in existingExtInvestIds) {
                    ops += BatchOp.UpdateDoc(ref, externalInvestmentUpdateMap(uid, inv))
                } else {
                    ops += BatchOp.SetDoc(ref, externalInvestmentCreateMap(uid, inv))
                }
            }

            if (pruneMissing && groupExists) {
                val keepMembers = safeMembers.mapTo(HashSet()) { it.id }
                val keepTx = boundedTx.mapTo(HashSet()) { it.id }
                val keepLoans = safeLoans.mapTo(HashSet()) { it.id }
                val keepReqs = safeRequests.mapTo(HashSet()) { it.id }
                val keepNotices = safeNotices.mapTo(HashSet()) { it.id }
                val keepExtBorrow = safeExtBorrowings.mapTo(HashSet()) { it.id }
                val keepExtInvest = safeExtInvestments.mapTo(HashSet()) { it.id }

                existingMemberIds.filterNot { it in keepMembers }.forEach { id ->
                    ops += BatchOp.DeleteDoc(membersCol(groupId).document(id))
                }
                existingTxIds.filterNot { it in keepTx }.forEach { id ->
                    ops += BatchOp.DeleteDoc(transactionsCol(groupId).document(id))
                }
                existingLoanIds.filterNot { it in keepLoans }.forEach { id ->
                    ops += BatchOp.DeleteDoc(loanAccountsCol(groupId).document(id))
                }
                existingRequestIds.filterNot { it in keepReqs }.forEach { id ->
                    ops += BatchOp.DeleteDoc(loanRequestsCol(groupId).document(id))
                }
                existingNoticeIds.filterNot { it in keepNotices }.forEach { id ->
                    ops += BatchOp.DeleteDoc(noticesCol(groupId).document(id))
                }
                existingExtBorrowIds.filterNot { it in keepExtBorrow }.forEach { id ->
                    ops += BatchOp.DeleteDoc(externalBorrowingsCol(groupId).document(id))
                }
                existingExtInvestIds.filterNot { it in keepExtInvest }.forEach { id ->
                    ops += BatchOp.DeleteDoc(externalInvestmentsCol(groupId).document(id))
                }
            }

            ops.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op ->
                    when (op) {
                        is BatchOp.SetDoc -> batch.set(op.ref, op.data)
                        is BatchOp.UpdateDoc -> batch.update(op.ref, op.data)
                        is BatchOp.DeleteDoc -> batch.delete(op.ref)
                    }
                }
                batch.commit().await()
            }

            val finalVersion: Long
            if (groupExists) {
                sharedGroupDoc(groupId)
                    .update(
                        groupUpdateMap(
                            uid = uid,
                            g = normalizedGroup,
                            establishmentDateMillis = establishmentDateMillis,
                            officerPasswords = officerPasswords,
                            incrementVersion = true,
                            includeCreatedAtIfMissing = !groupHasCreatedAt
                        )
                    )
                    .await()
                finalVersion = (existingGroupSnap.getLong("syncVersion") ?: safeVersion) + 1L
            } else {
                sharedGroupDoc(groupId)
                    .set(
                        groupCreateMap(
                            uid = uid,
                            g = normalizedGroup,
                            establishmentDateMillis = establishmentDateMillis,
                            officerPasswords = officerPasswords,
                            syncVersion = safeVersion
                        )
                    )
                    .await()
                finalVersion = safeVersion
            }

            Result.success(finalVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    // --- Single-Document Delta Writes to Active Group ---

    suspend fun saveOfficerPasswords(
        group: SavingGroupEntity,
        establishmentDateMillis: Long? = null,
        passwords: CloudOfficerPasswords
    ): Result<Unit> {
        val pres = sanitizePasswordHashOrNull(passwords.presidentPasswordHash)
        val sec = sanitizePasswordHashOrNull(passwords.secretaryPasswordHash)
        val elev = sanitizePasswordHashOrNull(passwords.elevatedPasswordHash)
        if (pres == null && sec == null && elev == null) {
            return Result.success(Unit)
        }
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val normalized = group.copy(id = groupId)
        val path = "bachatGats/$groupId"
        val updateMap = mutableMapOf<String, Any>(
            "updatedByUid" to uid,
            "syncVersion" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (pres != null) updateMap["presidentPasswordHash"] = pres
        if (sec != null) updateMap["secretaryPasswordHash"] = sec
        if (elev != null) updateMap["elevatedPasswordHash"] = elev
        return upsertWithCreatedAtPreserved(
            docRef = sharedGroupDoc(groupId),
            path = path,
            updateMap = updateMap,
            createMap = groupCreateMap(
                uid = uid,
                g = normalized,
                establishmentDateMillis = establishmentDateMillis,
                officerPasswords = CloudOfficerPasswords(
                    presidentPasswordHash = pres,
                    secretaryPasswordHash = sec,
                    elevatedPasswordHash = elev
                ),
                syncVersion = 1L
            )
        )
    }

    suspend fun saveGroup(
        group: SavingGroupEntity,
        establishmentDateMillis: Long? = null,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords()
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val normalized = group.copy(id = groupId)
        val path = "bachatGats/$groupId"
        return upsertWithCreatedAtPreserved(
            docRef = sharedGroupDoc(groupId),
            path = path,
            updateMap = groupUpdateMap(uid, normalized, establishmentDateMillis, officerPasswords, incrementVersion = true),
            createMap = groupCreateMap(uid, normalized, establishmentDateMillis, officerPasswords, syncVersion = 1L)
        )
    }

    suspend fun bumpSyncVersion(
        group: SavingGroupEntity,
        establishmentDateMillis: Long? = null,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords()
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val normalized = group.copy(id = groupId)
        val path = "bachatGats/$groupId"
        return upsertWithCreatedAtPreserved(
            docRef = sharedGroupDoc(groupId),
            path = path,
            updateMap = mapOf(
                "updatedByUid" to uid,
                "syncVersion" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            createMap = groupCreateMap(uid, normalized, establishmentDateMillis, officerPasswords, syncVersion = 1L)
        )
    }

    suspend fun saveMember(member: MemberEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: member.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(member.id) ?: return Result.failure(IllegalArgumentException("Invalid member ID"))
        val normalized = member.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/members/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = membersCol(safeGroupId).document(safeId),
            path = path,
            updateMap = memberUpdateMap(uid, normalized),
            createMap = memberCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteMember(groupId: String, memberId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(memberId) ?: return Result.failure(IllegalArgumentException("Invalid member ID"))
        val path = "bachatGats/$safeGroupId/members/$safeId"
        val res = deleteDoc(membersCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun saveTransaction(tx: TransactionEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: tx.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(tx.id) ?: return Result.failure(IllegalArgumentException("Invalid transaction ID"))
        val normalized = tx.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/transactions/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = transactionsCol(safeGroupId).document(safeId),
            path = path,
            updateMap = transactionUpdateMap(uid, normalized),
            createMap = transactionCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteTransaction(groupId: String, txId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(txId) ?: return Result.failure(IllegalArgumentException("Invalid transaction ID"))
        val path = "bachatGats/$safeGroupId/transactions/$safeId"
        val res = deleteDoc(transactionsCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun saveLoanAccount(loan: LoanAccountEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: loan.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(loan.id) ?: return Result.failure(IllegalArgumentException("Invalid loan ID"))
        val normalized = loan.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/loanAccounts/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanAccountsCol(safeGroupId).document(safeId),
            path = path,
            updateMap = loanAccountUpdateMap(uid, normalized),
            createMap = loanAccountCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteLoanAccount(groupId: String, loanId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(loanId) ?: return Result.failure(IllegalArgumentException("Invalid loan ID"))
        val path = "bachatGats/$safeGroupId/loanAccounts/$safeId"
        val res = deleteDoc(loanAccountsCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun syncConsolidatedOpeningBatch(
        group: SavingGroupEntity,
        establishmentDateMillis: Long?,
        createdTransactions: List<TransactionEntity>,
        updatedTransactions: List<TransactionEntity>,
        deletedTransactionIds: List<String>,
        createdLoans: List<LoanAccountEntity>,
        updatedLoans: List<LoanAccountEntity>,
        deletedLoanIds: List<String>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = normalizeGroupCodeOrNull(group.id)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val normalizedGroup = group.copy(id = groupId)
        val basePath = "bachatGats/$groupId"
        return try {
            val batchOps = mutableListOf<Pair<DocumentReference, Map<String, Any>?>>()
            createdLoans.forEach { loan ->
                sanitizeDocIdOrNull(loan.id)?.let { safeId ->
                    val normalized = loan.copy(id = safeId, groupId = groupId)
                    batchOps += loanAccountsCol(groupId).document(safeId) to loanAccountCreateMap(uid, normalized)
                }
            }
            createdTransactions.forEach { tx ->
                sanitizeDocIdOrNull(tx.id)?.let { safeId ->
                    val normalized = tx.copy(id = safeId, groupId = groupId)
                    batchOps += transactionsCol(groupId).document(safeId) to transactionCreateMap(uid, normalized)
                }
            }
            deletedLoanIds.forEach { id ->
                sanitizeDocIdOrNull(id)?.let { safeId ->
                    batchOps += loanAccountsCol(groupId).document(safeId) to null
                }
            }
            deletedTransactionIds.forEach { id ->
                sanitizeDocIdOrNull(id)?.let { safeId ->
                    batchOps += transactionsCol(groupId).document(safeId) to null
                }
            }

            batchOps.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) ->
                    if (payload != null) {
                        batch.set(ref, payload)
                    } else {
                        batch.delete(ref)
                    }
                }
                batch.commit().await()
            }

            for (loan in updatedLoans) {
                val safeId = sanitizeDocIdOrNull(loan.id) ?: continue
                val normalized = loan.copy(id = safeId, groupId = groupId)
                upsertWithCreatedAtPreserved(
                    docRef = loanAccountsCol(groupId).document(safeId),
                    path = "bachatGats/$groupId/loanAccounts/$safeId",
                    updateMap = loanAccountUpdateMap(uid, normalized),
                    createMap = loanAccountCreateMap(uid, normalized)
                ).getOrThrow()
            }
            for (tx in updatedTransactions) {
                val safeId = sanitizeDocIdOrNull(tx.id) ?: continue
                val normalized = tx.copy(id = safeId, groupId = groupId)
                upsertWithCreatedAtPreserved(
                    docRef = transactionsCol(groupId).document(safeId),
                    path = "bachatGats/$groupId/transactions/$safeId",
                    updateMap = transactionUpdateMap(uid, normalized),
                    createMap = transactionCreateMap(uid, normalized)
                ).getOrThrow()
            }

            saveGroup(normalizedGroup, establishmentDateMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun saveLoanRequest(req: LoanRequestEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: req.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(req.id) ?: return Result.failure(IllegalArgumentException("Invalid request ID"))
        val normalized = req.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/loanRequests/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanRequestsCol(safeGroupId).document(safeId),
            path = path,
            updateMap = loanRequestUpdateMap(uid, normalized),
            createMap = loanRequestCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteLoanRequest(groupId: String, reqId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(reqId) ?: return Result.failure(IllegalArgumentException("Invalid request ID"))
        val path = "bachatGats/$safeGroupId/loanRequests/$safeId"
        val res = deleteDoc(loanRequestsCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun saveNotice(notice: GroupNoticeEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: notice.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(notice.id) ?: return Result.failure(IllegalArgumentException("Invalid notice ID"))
        val normalized = notice.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/notices/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = noticesCol(safeGroupId).document(safeId),
            path = path,
            updateMap = noticeUpdateMap(uid, normalized),
            createMap = noticeCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteNotice(groupId: String, noticeId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(noticeId) ?: return Result.failure(IllegalArgumentException("Invalid notice ID"))
        val path = "bachatGats/$safeGroupId/notices/$safeId"
        val res = deleteDoc(noticesCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun saveExternalBorrowing(
        item: ExternalBorrowingEntity,
        group: SavingGroupEntity?
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: item.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(item.id)
            ?: return Result.failure(IllegalArgumentException("Invalid borrowing ID"))
        val normalized = item.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/externalBorrowings/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = externalBorrowingsCol(safeGroupId).document(safeId),
            path = path,
            updateMap = externalBorrowingUpdateMap(uid, normalized),
            createMap = externalBorrowingCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteExternalBorrowing(
        groupId: String,
        borrowingId: String,
        group: SavingGroupEntity?
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(borrowingId)
            ?: return Result.failure(IllegalArgumentException("Invalid borrowing ID"))
        val path = "bachatGats/$safeGroupId/externalBorrowings/$safeId"
        val res = deleteDoc(externalBorrowingsCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun saveExternalInvestment(
        item: ExternalInvestmentEntity,
        group: SavingGroupEntity?
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: item.groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(item.id)
            ?: return Result.failure(IllegalArgumentException("Invalid investment ID"))
        val normalized = item.copy(id = safeId, groupId = safeGroupId)
        val path = "bachatGats/$safeGroupId/externalInvestments/$safeId"
        val res = upsertWithCreatedAtPreserved(
            docRef = externalInvestmentsCol(safeGroupId).document(safeId),
            path = path,
            updateMap = externalInvestmentUpdateMap(uid, normalized),
            createMap = externalInvestmentCreateMap(uid, normalized)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    suspend fun deleteExternalInvestment(
        groupId: String,
        investmentId: String,
        group: SavingGroupEntity?
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeGroupId = normalizeGroupCodeOrNull(group?.id ?: groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val safeId = sanitizeDocIdOrNull(investmentId)
            ?: return Result.failure(IllegalArgumentException("Invalid investment ID"))
        val path = "bachatGats/$safeGroupId/externalInvestments/$safeId"
        val res = deleteDoc(externalInvestmentsCol(safeGroupId).document(safeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group.copy(id = safeGroupId))
        }
        return res
    }

    // --- Helpers preserving immutable createdAt & groupId ---

    private suspend fun upsertWithCreatedAtPreserved(
        docRef: DocumentReference,
        path: String,
        updateMap: Map<String, Any>,
        createMap: Map<String, Any>
    ): Result<Unit> {
        return try {
            try {
                docRef.update(updateMap).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    docRef.set(createMap).await()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(
        docRef: DocumentReference,
        path: String
    ): Result<Unit> {
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Payload Serializers (Strict 1:1 parity with firestore.rules, NO "id" key, null-filtered) ---

    private fun Double.safeFiniteIn(min: Double, max: Double, fallback: Double): Double =
        if (isFinite()) coerceIn(min, max) else fallback

    private fun sanitizeDocIdOrNull(raw: String?): String? {
        val cleaned = raw?.trim()?.replace("/", "_")?.replace("\\", "_")?.take(128).orEmpty()
        return cleaned.takeIf { it.isNotEmpty() }
    }

    private fun sanitizeDocId(raw: String?, fallback: String): String =
        sanitizeDocIdOrNull(raw) ?: fallback

    private fun sanitizeMemberRole(raw: String): String =
        runCatching { MemberRole.valueOf(raw.trim().uppercase()).name }.getOrDefault(MemberRole.MEMBER.name)

    private fun sanitizeTransactionType(raw: String): String =
        runCatching { TransactionType.valueOf(raw.trim().uppercase()).name }.getOrDefault(TransactionType.MONTHLY_SAVING.name)

    private fun sanitizeLoanStatus(raw: String): String = when (raw.trim().uppercase()) {
        LoanAccountEntity.STATUS_CLOSED -> LoanAccountEntity.STATUS_CLOSED
        else -> LoanAccountEntity.STATUS_ACTIVE
    }

    private fun sanitizeRequestStatus(raw: String): String = when (raw.trim().uppercase()) {
        LoanRequestEntity.STATUS_APPROVED -> LoanRequestEntity.STATUS_APPROVED
        LoanRequestEntity.STATUS_REJECTED -> LoanRequestEntity.STATUS_REJECTED
        else -> LoanRequestEntity.STATUS_PENDING
    }

    private fun sanitizePasswordHashOrNull(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length !in 16..160) return null
        return trimmed.takeIf { PASSWORD_HASH_REGEX.matches(it) }
    }

    private fun groupCreateMap(
        uid: String,
        g: SavingGroupEntity,
        establishmentDateMillis: Long?,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        syncVersion: Long
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "name" to g.name.trim().ifBlank { "स्मार्ट बचत गट" }.take(120),
            "monthlySavingAmount" to g.monthlySavingAmount.safeFiniteIn(0.0, 1_000_000.0, 1000.0),
            "interestRatePercent" to g.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
            "secondaryInterestRatePercent" to g.secondaryInterestRatePercent.safeFiniteIn(0.0, 25.0, 2.0),
            "lateFeeAmount" to g.lateFeeAmount.safeFiniteIn(0.0, 100_000.0, 50.0),
            "dueDayOfMonth" to g.dueDayOfMonth.coerceIn(1, 28),
            "dailyFineAmount" to g.dailyFineAmount.safeFiniteIn(0.0, 10_000.0, 5.0),
            "bankName" to g.bankName.trim().take(120),
            "establishmentDateMillis" to establishmentDateMillis?.takeIf { it >= 0L },
            "presidentName" to g.presidentName.trim().take(100),
            "presidentPhone" to g.presidentPhone.trim().take(25),
            "secretaryName" to g.secretaryName.trim().take(100),
            "secretaryPhone" to g.secretaryPhone.trim().take(25),
            "startMonth" to g.startMonth.coerceIn(1, 12),
            "startYear" to g.startYear.coerceIn(2000, 2100),
            "presidentPasswordHash" to sanitizePasswordHashOrNull(officerPasswords.presidentPasswordHash),
            "secretaryPasswordHash" to sanitizePasswordHashOrNull(officerPasswords.secretaryPasswordHash),
            "elevatedPasswordHash" to sanitizePasswordHashOrNull(officerPasswords.elevatedPasswordHash),
            "syncVersion" to syncVersion.coerceAtLeast(1L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun groupUpdateMap(
        uid: String,
        g: SavingGroupEntity,
        establishmentDateMillis: Long?,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        incrementVersion: Boolean,
        includeCreatedAtIfMissing: Boolean = false
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "updatedByUid" to uid,
            "name" to g.name.trim().ifBlank { "स्मार्ट बचत गट" }.take(120),
            "monthlySavingAmount" to g.monthlySavingAmount.safeFiniteIn(0.0, 1_000_000.0, 1000.0),
            "interestRatePercent" to g.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
            "secondaryInterestRatePercent" to g.secondaryInterestRatePercent.safeFiniteIn(0.0, 25.0, 2.0),
            "lateFeeAmount" to g.lateFeeAmount.safeFiniteIn(0.0, 100_000.0, 50.0),
            "dueDayOfMonth" to g.dueDayOfMonth.coerceIn(1, 28),
            "dailyFineAmount" to g.dailyFineAmount.safeFiniteIn(0.0, 10_000.0, 5.0),
            "bankName" to g.bankName.trim().take(120),
            "presidentName" to g.presidentName.trim().take(100),
            "presidentPhone" to g.presidentPhone.trim().take(25),
            "secretaryName" to g.secretaryName.trim().take(100),
            "secretaryPhone" to g.secretaryPhone.trim().take(25),
            "startMonth" to g.startMonth.coerceIn(1, 12),
            "startYear" to g.startYear.coerceIn(2000, 2100),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAtIfMissing) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        if (establishmentDateMillis != null && establishmentDateMillis >= 0L) {
            map["establishmentDateMillis"] = establishmentDateMillis
        }
        sanitizePasswordHashOrNull(officerPasswords.presidentPasswordHash)?.let {
            map["presidentPasswordHash"] = it
        }
        sanitizePasswordHashOrNull(officerPasswords.secretaryPasswordHash)?.let {
            map["secretaryPasswordHash"] = it
        }
        sanitizePasswordHashOrNull(officerPasswords.elevatedPasswordHash)?.let {
            map["elevatedPasswordHash"] = it
        }
        if (incrementVersion) {
            map["syncVersion"] = FieldValue.increment(1L)
        }
        return map
    }

    private fun memberCreateMap(uid: String, m: MemberEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "groupId" to m.groupId,
            "name" to m.name.trim().ifBlank { "सभासद" }.take(100),
            "phone" to m.phone.trim().take(25),
            "email" to m.email.trim().take(160),
            "role" to sanitizeMemberRole(m.role),
            "joinedAtMillis" to m.joinedAt.coerceAtLeast(0L),
            "passwordHash" to sanitizePasswordHashOrNull(m.passwordHash),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun memberUpdateMap(uid: String, m: MemberEntity): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "updatedByUid" to uid,
            "groupId" to m.groupId,
            "name" to m.name.trim().ifBlank { "सभासद" }.take(100),
            "phone" to m.phone.trim().take(25),
            "email" to m.email.trim().take(160),
            "role" to sanitizeMemberRole(m.role),
            "joinedAtMillis" to m.joinedAt.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        sanitizePasswordHashOrNull(m.passwordHash)?.let {
            map["passwordHash"] = it
        }
        return map
    }

    private fun transactionCreateMap(uid: String, tx: TransactionEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "groupId" to tx.groupId,
            "memberId" to sanitizeDocIdOrNull(tx.memberId),
            "type" to sanitizeTransactionType(tx.type),
            "amount" to tx.amount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
            "dateMillis" to tx.dateMillis.coerceAtLeast(0L),
            "note" to tx.note.trim().take(200),
            "loanId" to sanitizeDocIdOrNull(tx.loanId),
            "interestRatePercent" to tx.interestRatePercent?.takeIf { it.isFinite() }?.coerceIn(0.0, 25.0),
            "billingYearMonth" to tx.billingYearMonth?.trim()?.takeIf { it.length in 4..12 },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun transactionUpdateMap(uid: String, tx: TransactionEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "groupId" to tx.groupId,
            "memberId" to (sanitizeDocIdOrNull(tx.memberId) ?: FieldValue.delete()),
            "type" to sanitizeTransactionType(tx.type),
            "amount" to tx.amount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
            "dateMillis" to tx.dateMillis.coerceAtLeast(0L),
            "note" to tx.note.trim().take(200),
            "loanId" to (sanitizeDocIdOrNull(tx.loanId) ?: FieldValue.delete()),
            "interestRatePercent" to (tx.interestRatePercent?.takeIf { it.isFinite() }?.coerceIn(0.0, 25.0) ?: FieldValue.delete()),
            "billingYearMonth" to (tx.billingYearMonth?.trim()?.takeIf { it.length in 4..12 } ?: FieldValue.delete()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun loanAccountCreateMap(uid: String, l: LoanAccountEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to l.groupId,
        "memberId" to sanitizeDocId(l.memberId, "unknown_member"),
        "principalAmount" to l.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to l.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to l.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
        "disbursedAtMillis" to l.disbursedAtMillis.coerceAtLeast(0L),
        "status" to sanitizeLoanStatus(l.status),
        "note" to l.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanAccountUpdateMap(uid: String, l: LoanAccountEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to l.groupId,
        "memberId" to sanitizeDocId(l.memberId, "unknown_member"),
        "principalAmount" to l.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to l.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to l.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
        "disbursedAtMillis" to l.disbursedAtMillis.coerceAtLeast(0L),
        "status" to sanitizeLoanStatus(l.status),
        "note" to l.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanRequestCreateMap(uid: String, r: LoanRequestEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to r.groupId,
        "memberId" to sanitizeDocId(r.memberId, "unknown_member"),
        "requestedAmount" to r.requestedAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "interestRatePercent" to r.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
        "requestedAtMillis" to r.requestedAtMillis.coerceAtLeast(0L),
        "status" to sanitizeRequestStatus(r.status),
        "note" to r.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanRequestUpdateMap(uid: String, r: LoanRequestEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to r.groupId,
        "memberId" to sanitizeDocId(r.memberId, "unknown_member"),
        "requestedAmount" to r.requestedAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "interestRatePercent" to r.interestRatePercent.safeFiniteIn(0.0, 25.0, 1.0),
        "requestedAtMillis" to r.requestedAtMillis.coerceAtLeast(0L),
        "status" to sanitizeRequestStatus(r.status),
        "note" to r.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun noticeCreateMap(uid: String, n: GroupNoticeEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to n.groupId,
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun noticeUpdateMap(uid: String, n: GroupNoticeEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to n.groupId,
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun sanitizeBorrowingSource(raw: String): String = when (raw.trim().uppercase()) {
        ExternalBorrowingEntity.SOURCE_OTHER_GROUP -> ExternalBorrowingEntity.SOURCE_OTHER_GROUP
        ExternalBorrowingEntity.SOURCE_OTHER -> ExternalBorrowingEntity.SOURCE_OTHER
        else -> ExternalBorrowingEntity.SOURCE_BANK
    }

    private fun sanitizeInvestmentType(raw: String): String = when (raw.trim().uppercase()) {
        ExternalInvestmentEntity.TYPE_OTHER_GROUP_LOAN -> ExternalInvestmentEntity.TYPE_OTHER_GROUP_LOAN
        else -> ExternalInvestmentEntity.TYPE_BANK_FD
    }

    private fun sanitizeRateBasis(raw: String): String = when (raw.trim().uppercase()) {
        "ANNUAL" -> "ANNUAL"
        else -> "MONTHLY"
    }

    private fun sanitizeInterval(raw: String): String = when (raw.trim().uppercase()) {
        "QUARTERLY" -> "QUARTERLY"
        "CUSTOM_DAYS" -> "CUSTOM_DAYS"
        else -> "MONTHLY"
    }

    private fun sanitizeExternalStatus(raw: String): String = when (raw.trim().uppercase()) {
        "CLOSED" -> "CLOSED"
        else -> "ACTIVE"
    }

    private fun externalBorrowingCreateMap(uid: String, b: ExternalBorrowingEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to b.groupId,
        "sourceType" to sanitizeBorrowingSource(b.sourceType),
        "lenderName" to b.lenderName.trim().ifBlank { "बँक / इतर गट" }.take(120),
        "principalAmount" to b.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to b.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to b.interestRatePercent.safeFiniteIn(0.0, 50.0, 1.0),
        "interestRateBasis" to sanitizeRateBasis(b.interestRateBasis),
        "interestInterval" to sanitizeInterval(b.interestInterval),
        "customIntervalDays" to b.customIntervalDays.coerceIn(1, 3650),
        "startDateMillis" to b.startDateMillis.coerceAtLeast(0L),
        "status" to sanitizeExternalStatus(b.status),
        "note" to b.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun externalBorrowingUpdateMap(uid: String, b: ExternalBorrowingEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to b.groupId,
        "sourceType" to sanitizeBorrowingSource(b.sourceType),
        "lenderName" to b.lenderName.trim().ifBlank { "बँक / इतर गट" }.take(120),
        "principalAmount" to b.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to b.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to b.interestRatePercent.safeFiniteIn(0.0, 50.0, 1.0),
        "interestRateBasis" to sanitizeRateBasis(b.interestRateBasis),
        "interestInterval" to sanitizeInterval(b.interestInterval),
        "customIntervalDays" to b.customIntervalDays.coerceIn(1, 3650),
        "startDateMillis" to b.startDateMillis.coerceAtLeast(0L),
        "status" to sanitizeExternalStatus(b.status),
        "note" to b.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun externalInvestmentCreateMap(uid: String, inv: ExternalInvestmentEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to inv.groupId,
        "investmentType" to sanitizeInvestmentType(inv.investmentType),
        "institutionName" to inv.institutionName.trim().ifBlank { "बँक FD / इतर गट" }.take(120),
        "principalAmount" to inv.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to inv.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to inv.interestRatePercent.safeFiniteIn(0.0, 50.0, 7.0),
        "interestRateBasis" to sanitizeRateBasis(inv.interestRateBasis),
        "startDateMillis" to inv.startDateMillis.coerceAtLeast(0L),
        "maturityDateMillis" to inv.maturityDateMillis.coerceAtLeast(0L),
        "status" to sanitizeExternalStatus(inv.status),
        "note" to inv.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun externalInvestmentUpdateMap(uid: String, inv: ExternalInvestmentEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to inv.groupId,
        "investmentType" to sanitizeInvestmentType(inv.investmentType),
        "institutionName" to inv.institutionName.trim().ifBlank { "बँक FD / इतर गट" }.take(120),
        "principalAmount" to inv.principalAmount.safeFiniteIn(0.01, 100_000_000.0, 1.0),
        "remainingPrincipal" to inv.remainingPrincipal.safeFiniteIn(0.0, 100_000_000.0, 0.0),
        "interestRatePercent" to inv.interestRatePercent.safeFiniteIn(0.0, 50.0, 7.0),
        "interestRateBasis" to sanitizeRateBasis(inv.interestRateBasis),
        "startDateMillis" to inv.startDateMillis.coerceAtLeast(0L),
        "maturityDateMillis" to inv.maturityDateMillis.coerceAtLeast(0L),
        "status" to sanitizeExternalStatus(inv.status),
        "note" to inv.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // --- Type-Safe Deserializers (Using SDK Typed Accessors) ---

    private fun DocumentSnapshot.toCloudOfficerPasswords(): CloudOfficerPasswords =
        CloudOfficerPasswords(
            presidentPasswordHash = sanitizePasswordHashOrNull(getString("presidentPasswordHash")),
            secretaryPasswordHash = sanitizePasswordHashOrNull(getString("secretaryPasswordHash")),
            elevatedPasswordHash = sanitizePasswordHashOrNull(getString("elevatedPasswordHash"))
        )

    private fun DocumentSnapshot.toSavingGroupEntity(): SavingGroupEntity? {
        val name = getString("name") ?: return null
        return SavingGroupEntity(
            id = id,
            name = name,
            monthlySavingAmount = getDouble("monthlySavingAmount") ?: 1000.0,
            interestRatePercent = getDouble("interestRatePercent") ?: 1.0,
            secondaryInterestRatePercent = getDouble("secondaryInterestRatePercent") ?: 2.0,
            lateFeeAmount = getDouble("lateFeeAmount") ?: 50.0,
            dueDayOfMonth = (getLong("dueDayOfMonth") ?: 3L).toInt().coerceIn(1, 28),
            dailyFineAmount = getDouble("dailyFineAmount") ?: 5.0,
            bankName = getString("bankName").orEmpty(),
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis(),
            presidentName = getString("presidentName").orEmpty(),
            presidentPhone = getString("presidentPhone").orEmpty(),
            secretaryName = getString("secretaryName").orEmpty(),
            secretaryPhone = getString("secretaryPhone").orEmpty(),
            startMonth = (getLong("startMonth") ?: 1L).toInt().coerceIn(1, 12),
            startYear = (getLong("startYear") ?: 2026L).toInt().coerceIn(2000, 2100)
        )
    }

    private fun DocumentSnapshot.toMemberEntity(): MemberEntity? {
        val groupId = getString("groupId") ?: return null
        val name = getString("name") ?: return null
        return MemberEntity(
            id = id,
            groupId = groupId,
            name = name,
            phone = getString("phone").orEmpty(),
            email = getString("email").orEmpty(),
            role = getString("role") ?: "MEMBER",
            joinedAt = getLong("joinedAtMillis") ?: System.currentTimeMillis(),
            passwordHash = sanitizePasswordHashOrNull(getString("passwordHash")).orEmpty()
        )
    }

    private fun DocumentSnapshot.toTransactionEntity(): TransactionEntity? {
        val groupId = getString("groupId") ?: return null
        val type = getString("type") ?: return null
        val amount = getDouble("amount") ?: return null
        return TransactionEntity(
            id = id,
            groupId = groupId,
            memberId = getString("memberId"),
            type = type,
            amount = amount,
            dateMillis = getLong("dateMillis") ?: System.currentTimeMillis(),
            note = getString("note").orEmpty(),
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis(),
            loanId = getString("loanId"),
            interestRatePercent = getDouble("interestRatePercent"),
            billingYearMonth = getString("billingYearMonth")
        )
    }

    private fun DocumentSnapshot.toLoanAccountEntity(): LoanAccountEntity? {
        val groupId = getString("groupId") ?: return null
        val memberId = getString("memberId") ?: return null
        val principal = getDouble("principalAmount") ?: return null
        return LoanAccountEntity(
            id = id,
            groupId = groupId,
            memberId = memberId,
            principalAmount = principal,
            remainingPrincipal = getDouble("remainingPrincipal") ?: principal,
            interestRatePercent = getDouble("interestRatePercent") ?: 1.0,
            disbursedAtMillis = getLong("disbursedAtMillis") ?: System.currentTimeMillis(),
            status = getString("status") ?: LoanAccountEntity.STATUS_ACTIVE,
            note = getString("note").orEmpty()
        )
    }

    private fun DocumentSnapshot.toLoanRequestEntity(): LoanRequestEntity? {
        val groupId = getString("groupId") ?: return null
        val memberId = getString("memberId") ?: return null
        val requestedAmount = getDouble("requestedAmount") ?: return null
        return LoanRequestEntity(
            id = id,
            groupId = groupId,
            memberId = memberId,
            requestedAmount = requestedAmount,
            interestRatePercent = getDouble("interestRatePercent") ?: 1.0,
            requestedAtMillis = getLong("requestedAtMillis") ?: System.currentTimeMillis(),
            status = getString("status") ?: LoanRequestEntity.STATUS_PENDING,
            note = getString("note").orEmpty()
        )
    }

    private fun DocumentSnapshot.toGroupNoticeEntity(): GroupNoticeEntity? {
        val groupId = getString("groupId") ?: return null
        val title = getString("title") ?: return null
        val content = getString("content") ?: return null
        return GroupNoticeEntity(
            id = id,
            groupId = groupId,
            title = title,
            content = content,
            createdAtMillis = getLong("createdAtMillis") ?: System.currentTimeMillis(),
            createdByRole = getString("createdByRole").orEmpty()
        )
    }

    private fun DocumentSnapshot.toExternalBorrowingEntity(): ExternalBorrowingEntity? {
        val groupId = getString("groupId") ?: return null
        val lenderName = getString("lenderName") ?: return null
        val principal = getDouble("principalAmount") ?: return null
        return ExternalBorrowingEntity(
            id = id,
            groupId = groupId,
            sourceType = getString("sourceType") ?: ExternalBorrowingEntity.SOURCE_BANK,
            lenderName = lenderName,
            principalAmount = principal,
            remainingPrincipal = getDouble("remainingPrincipal") ?: principal,
            interestRatePercent = getDouble("interestRatePercent") ?: 1.0,
            interestRateBasis = getString("interestRateBasis") ?: "MONTHLY",
            interestInterval = getString("interestInterval") ?: "MONTHLY",
            customIntervalDays = (getLong("customIntervalDays") ?: 30L).toInt().coerceIn(1, 3650),
            startDateMillis = getLong("startDateMillis") ?: System.currentTimeMillis(),
            status = getString("status") ?: ExternalBorrowingEntity.STATUS_ACTIVE,
            note = getString("note").orEmpty()
        )
    }

    private fun DocumentSnapshot.toExternalInvestmentEntity(): ExternalInvestmentEntity? {
        val groupId = getString("groupId") ?: return null
        val institutionName = getString("institutionName") ?: return null
        val principal = getDouble("principalAmount") ?: return null
        return ExternalInvestmentEntity(
            id = id,
            groupId = groupId,
            investmentType = getString("investmentType") ?: ExternalInvestmentEntity.TYPE_BANK_FD,
            institutionName = institutionName,
            principalAmount = principal,
            remainingPrincipal = getDouble("remainingPrincipal") ?: principal,
            interestRatePercent = getDouble("interestRatePercent") ?: 7.0,
            interestRateBasis = getString("interestRateBasis") ?: "ANNUAL",
            startDateMillis = getLong("startDateMillis") ?: System.currentTimeMillis(),
            maturityDateMillis = getLong("maturityDateMillis") ?: 0L,
            status = getString("status") ?: ExternalInvestmentEntity.STATUS_ACTIVE,
            note = getString("note").orEmpty()
        )
    }

    private sealed interface BatchOp {
        data class SetDoc(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
        data class UpdateDoc(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
        data class DeleteDoc(val ref: DocumentReference) : BatchOp
    }

    companion object {
        private const val TAG = "FirestoreCloudSync"
        private val GROUP_CODE_REGEX = Regex("^[A-Za-z0-9_-]{3,40}$")
        private val PASSWORD_HASH_REGEX = Regex("^[A-Za-z0-9+/=]+:[A-Za-z0-9+/=]+$")
        private const val CACHE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB bounded local cache
        private const val BATCH_CHUNK_SIZE = 400
        private const val MAX_MEMBERS_FETCH = 200L
        private const val MAX_TRANSACTIONS_FETCH = 500L
        private const val MAX_LOANS_FETCH = 250L
        private const val MAX_REQUESTS_FETCH = 100L
        private const val MAX_NOTICES_FETCH = 100L
        private const val MAX_EXTERNAL_FETCH = 150L

        fun normalizeGroupCodeOrNull(raw: String?): String? {
            val cleaned = raw?.trim()?.replace(" ", "") ?: return null
            if (!GROUP_CODE_REGEX.matches(cleaned)) return null
            return if (cleaned == "maratha_seva_sangh_majalgaon") cleaned else cleaned.uppercase()
        }

        fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(databaseId)
            runCatching {
                instance.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(CACHE_SIZE_BYTES)
                            .build()
                    )
                }
            }.onFailure { err ->
                Log.i(TAG, "Firestore settings already initialized: ${err.message}")
            }
            return instance
        }
    }
}
