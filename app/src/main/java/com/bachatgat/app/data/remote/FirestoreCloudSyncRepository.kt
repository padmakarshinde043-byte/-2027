package com.bachatgat.app.data.remote

import android.content.Context
import android.util.Log
import com.bachatgat.app.R
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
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

sealed interface CloudSyncPullResult {
    data object NeedsInitialUpload : CloudSyncPullResult
    data class UpToDate(val version: Long) : CloudSyncPullResult
    data class UpdatedData(
        val version: Long,
        val group: SavingGroupEntity,
        val establishmentDateMillis: Long?,
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>
    ) : CloudSyncPullResult

    data class MigratedFromLegacy(
        val group: SavingGroupEntity,
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>
    ) : CloudSyncPullResult
}

/**
 * Shared Firebase Firestore synchronization layer for Maratha Seva Sangh Bachat Gat.
 *
 * Architecture:
 * 1. All APK devices share ONE central Firestore workspace: `bachatGats/{groupId}` (NOT `users/{uid}`).
 *    Google Sign-In is used only for Firebase session authentication, never to isolate group data per Google account.
 * 2. Local Room DB + Firestore 20 MB disk cache act as primary UI store -> zero repeated fetching while browsing.
 * 3. App-open sync performs a 1-read `syncVersion` check on `bachatGats/{groupId}` and fetches subcollections ONLY when newer.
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

    /**
     * App-open 1-read sync check against shared `bachatGats/{groupId}`.
     * Reads ONLY the single group header doc first (`syncVersion`). Subcollections are fetched ONLY when
     * `cloudVersion > localLastSyncedVersion` or when local DB needs an initial pull.
     */
    suspend fun pullIfCloudNewer(
        groupId: String,
        localLastSyncedVersion: Long,
        forceFullPull: Boolean
    ): Result<CloudSyncPullResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupPath = "bachatGats/$groupId"
        return try {
            val groupSnap = sharedGroupDoc(groupId).get().await()
            if (!groupSnap.exists()) {
                // One-time check: migrate legacy `users/{uid}/groups/{groupId}` data if it exists
                val legacyMigrated = tryReadLegacyUserGroup(uid, groupId)
                if (legacyMigrated != null) {
                    return Result.success(legacyMigrated)
                }
                return Result.success(CloudSyncPullResult.NeedsInitialUpload)
            }

            val cloudVersion = groupSnap.getLong("syncVersion") ?: 1L
            if (!forceFullPull && localLastSyncedVersion >= cloudVersion && cloudVersion > 0L) {
                return Result.success(CloudSyncPullResult.UpToDate(cloudVersion))
            }

            val parsedGroup = groupSnap.toSavingGroupEntity()
                ?: return Result.success(CloudSyncPullResult.NeedsInitialUpload)
            val estMillis = groupSnap.getLong("establishmentDateMillis")?.takeIf { it > 0L }

            val result = coroutineScope {
                val membersDeferred = async {
                    membersCol(groupId).limit(MAX_MEMBERS_FETCH).get().await()
                        .documents.mapNotNull { it.toMemberEntity() }
                }
                val txDeferred = async {
                    transactionsCol(groupId)
                        .orderBy("dateMillis", Query.Direction.DESCENDING)
                        .limit(MAX_TRANSACTIONS_FETCH)
                        .get().await()
                        .documents.mapNotNull { it.toTransactionEntity() }
                }
                val loansDeferred = async {
                    loanAccountsCol(groupId).limit(MAX_LOANS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanAccountEntity() }
                }
                val reqsDeferred = async {
                    loanRequestsCol(groupId).limit(MAX_REQUESTS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanRequestEntity() }
                }
                val noticesDeferred = async {
                    noticesCol(groupId).limit(MAX_NOTICES_FETCH).get().await()
                        .documents.mapNotNull { it.toGroupNoticeEntity() }
                }
                CloudSyncPullResult.UpdatedData(
                    version = cloudVersion,
                    group = parsedGroup,
                    establishmentDateMillis = estMillis,
                    members = membersDeferred.await(),
                    transactions = txDeferred.await(),
                    loanAccounts = loansDeferred.await(),
                    loanRequests = reqsDeferred.await(),
                    notices = noticesDeferred.await()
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

    /**
     * Full local-to-Firebase upload (used on initial setup, periodic pending-local flush, and backup restore).
     * Safely distinguishes creates (`batch.set`) vs updates (`batch.update` preserving immutable `createdAt`),
     * and deletes stale remote docs when `pruneMissing = true`.
     */
    suspend fun uploadFullSnapshot(
        group: SavingGroupEntity,
        establishmentDateMillis: Long?,
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        notices: List<GroupNoticeEntity>,
        nextVersion: Long,
        pruneMissing: Boolean = false
    ): Result<Long> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupId = group.id
        val basePath = "bachatGats/$groupId"
        return try {
            val safeVersion = nextVersion.coerceAtLeast(1L)
            val existingGroupSnap = sharedGroupDoc(groupId).get().await()
            val groupExists = existingGroupSnap.exists()

            // Fetch existing doc IDs only if group already exists remotely so updates preserve `createdAt`
            val existingMemberIds: Set<String>
            val existingTxIds: Set<String>
            val existingLoanIds: Set<String>
            val existingRequestIds: Set<String>
            val existingNoticeIds: Set<String>

            if (groupExists) {
                coroutineScope {
                    val mIds = async { membersCol(groupId).limit(MAX_MEMBERS_FETCH).get().await().documents.map { it.id }.toSet() }
                    val tIds = async { transactionsCol(groupId).limit(MAX_TRANSACTIONS_FETCH).get().await().documents.map { it.id }.toSet() }
                    val lIds = async { loanAccountsCol(groupId).limit(MAX_LOANS_FETCH).get().await().documents.map { it.id }.toSet() }
                    val rIds = async { loanRequestsCol(groupId).limit(MAX_REQUESTS_FETCH).get().await().documents.map { it.id }.toSet() }
                    val nIds = async { noticesCol(groupId).limit(MAX_NOTICES_FETCH).get().await().documents.map { it.id }.toSet() }
                    existingMemberIds = mIds.await()
                    existingTxIds = tIds.await()
                    existingLoanIds = lIds.await()
                    existingRequestIds = rIds.await()
                    existingNoticeIds = nIds.await()
                }
            } else {
                existingMemberIds = emptySet()
                existingTxIds = emptySet()
                existingLoanIds = emptySet()
                existingRequestIds = emptySet()
                existingNoticeIds = emptySet()
            }

            val ops = mutableListOf<BatchOp>()

            members.forEach { m ->
                val ref = membersCol(groupId).document(m.id)
                if (m.id in existingMemberIds) {
                    ops += BatchOp.UpdateDoc(ref, memberUpdateMap(uid, m))
                } else {
                    ops += BatchOp.SetDoc(ref, memberCreateMap(uid, m))
                }
            }
            val boundedTx = transactions.take(MAX_TRANSACTIONS_FETCH.toInt())
            boundedTx.forEach { tx ->
                val ref = transactionsCol(groupId).document(tx.id)
                if (tx.id in existingTxIds) {
                    ops += BatchOp.UpdateDoc(ref, transactionUpdateMap(uid, tx))
                } else {
                    ops += BatchOp.SetDoc(ref, transactionCreateMap(uid, tx))
                }
            }
            loanAccounts.forEach { loan ->
                val ref = loanAccountsCol(groupId).document(loan.id)
                if (loan.id in existingLoanIds) {
                    ops += BatchOp.UpdateDoc(ref, loanAccountUpdateMap(uid, loan))
                } else {
                    ops += BatchOp.SetDoc(ref, loanAccountCreateMap(uid, loan))
                }
            }
            loanRequests.forEach { req ->
                val ref = loanRequestsCol(groupId).document(req.id)
                if (req.id in existingRequestIds) {
                    ops += BatchOp.UpdateDoc(ref, loanRequestUpdateMap(uid, req))
                } else {
                    ops += BatchOp.SetDoc(ref, loanRequestCreateMap(uid, req))
                }
            }
            notices.forEach { notice ->
                val ref = noticesCol(groupId).document(notice.id)
                if (notice.id in existingNoticeIds) {
                    ops += BatchOp.UpdateDoc(ref, noticeUpdateMap(uid, notice))
                } else {
                    ops += BatchOp.SetDoc(ref, noticeCreateMap(uid, notice))
                }
            }

            if (pruneMissing && groupExists) {
                val keepMembers = members.mapTo(HashSet()) { it.id }
                val keepTx = boundedTx.mapTo(HashSet()) { it.id }
                val keepLoans = loanAccounts.mapTo(HashSet()) { it.id }
                val keepReqs = loanRequests.mapTo(HashSet()) { it.id }
                val keepNotices = notices.mapTo(HashSet()) { it.id }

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
                    .update(groupUpdateMap(uid, group, establishmentDateMillis, incrementVersion = true))
                    .await()
                finalVersion = (existingGroupSnap.getLong("syncVersion") ?: safeVersion) + 1L
            } else {
                sharedGroupDoc(groupId)
                    .set(groupCreateMap(uid, group, establishmentDateMillis, syncVersion = safeVersion))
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

    // --- Single-Document Delta Writes to Shared Group ---

    suspend fun saveGroup(group: SavingGroupEntity, establishmentDateMillis: Long? = null): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${group.id}"
        return upsertWithCreatedAtPreserved(
            docRef = sharedGroupDoc(group.id),
            path = path,
            updateMap = groupUpdateMap(uid, group, establishmentDateMillis, incrementVersion = true),
            createMap = groupCreateMap(uid, group, establishmentDateMillis, syncVersion = 1L)
        )
    }

    suspend fun bumpSyncVersion(group: SavingGroupEntity, establishmentDateMillis: Long? = null): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${group.id}"
        return upsertWithCreatedAtPreserved(
            docRef = sharedGroupDoc(group.id),
            path = path,
            updateMap = mapOf(
                "updatedByUid" to uid,
                "syncVersion" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            createMap = groupCreateMap(uid, group, establishmentDateMillis, syncVersion = 1L)
        )
    }

    suspend fun saveMember(member: MemberEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${member.groupId}/members/${member.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = membersCol(member.groupId).document(member.id),
            path = path,
            updateMap = memberUpdateMap(uid, member),
            createMap = memberCreateMap(uid, member)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun deleteMember(groupId: String, memberId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/$groupId/members/$memberId"
        val res = deleteDoc(membersCol(groupId).document(memberId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun saveTransaction(tx: TransactionEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${tx.groupId}/transactions/${tx.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = transactionsCol(tx.groupId).document(tx.id),
            path = path,
            updateMap = transactionUpdateMap(uid, tx),
            createMap = transactionCreateMap(uid, tx)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun deleteTransaction(groupId: String, txId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/$groupId/transactions/$txId"
        val res = deleteDoc(transactionsCol(groupId).document(txId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun saveLoanAccount(loan: LoanAccountEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${loan.groupId}/loanAccounts/${loan.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanAccountsCol(loan.groupId).document(loan.id),
            path = path,
            updateMap = loanAccountUpdateMap(uid, loan),
            createMap = loanAccountCreateMap(uid, loan)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun deleteLoanAccount(groupId: String, loanId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/$groupId/loanAccounts/$loanId"
        val res = deleteDoc(loanAccountsCol(groupId).document(loanId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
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
        val groupId = group.id
        val basePath = "bachatGats/$groupId"
        return try {
            val batchOps = mutableListOf<Pair<DocumentReference, Map<String, Any>?>>()
            createdLoans.forEach { loan ->
                batchOps += loanAccountsCol(groupId).document(loan.id) to loanAccountCreateMap(uid, loan)
            }
            createdTransactions.forEach { tx ->
                batchOps += transactionsCol(groupId).document(tx.id) to transactionCreateMap(uid, tx)
            }
            deletedLoanIds.forEach { id ->
                batchOps += loanAccountsCol(groupId).document(id) to null
            }
            deletedTransactionIds.forEach { id ->
                batchOps += transactionsCol(groupId).document(id) to null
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
                upsertWithCreatedAtPreserved(
                    docRef = loanAccountsCol(groupId).document(loan.id),
                    path = "bachatGats/$groupId/loanAccounts/${loan.id}",
                    updateMap = loanAccountUpdateMap(uid, loan),
                    createMap = loanAccountCreateMap(uid, loan)
                ).getOrThrow()
            }
            for (tx in updatedTransactions) {
                upsertWithCreatedAtPreserved(
                    docRef = transactionsCol(groupId).document(tx.id),
                    path = "bachatGats/$groupId/transactions/${tx.id}",
                    updateMap = transactionUpdateMap(uid, tx),
                    createMap = transactionCreateMap(uid, tx)
                ).getOrThrow()
            }

            saveGroup(group, establishmentDateMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun saveLoanRequest(req: LoanRequestEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${req.groupId}/loanRequests/${req.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanRequestsCol(req.groupId).document(req.id),
            path = path,
            updateMap = loanRequestUpdateMap(uid, req),
            createMap = loanRequestCreateMap(uid, req)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun deleteLoanRequest(groupId: String, reqId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/$groupId/loanRequests/$reqId"
        val res = deleteDoc(loanRequestsCol(groupId).document(reqId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun saveNotice(notice: GroupNoticeEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/${notice.groupId}/notices/${notice.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = noticesCol(notice.groupId).document(notice.id),
            path = path,
            updateMap = noticeUpdateMap(uid, notice),
            createMap = noticeCreateMap(uid, notice)
        )
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
        }
        return res
    }

    suspend fun deleteNotice(groupId: String, noticeId: String, group: SavingGroupEntity?): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "bachatGats/$groupId/notices/$noticeId"
        val res = deleteDoc(noticesCol(groupId).document(noticeId), path)
        if (res.isSuccess && group != null) {
            return bumpSyncVersion(group)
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

    private fun groupCreateMap(
        uid: String,
        g: SavingGroupEntity,
        establishmentDateMillis: Long?,
        syncVersion: Long
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "name" to g.name.trim().ifBlank { "मराठा सेवा संघ बचत गट, माजलगाव" }.take(120),
            "monthlySavingAmount" to g.monthlySavingAmount.coerceIn(0.0, 1_000_000.0),
            "interestRatePercent" to g.interestRatePercent.coerceIn(0.0, 25.0),
            "secondaryInterestRatePercent" to g.secondaryInterestRatePercent.coerceIn(0.0, 25.0),
            "lateFeeAmount" to g.lateFeeAmount.coerceIn(0.0, 100_000.0),
            "dueDayOfMonth" to g.dueDayOfMonth.coerceIn(1, 28),
            "dailyFineAmount" to g.dailyFineAmount.coerceIn(0.0, 10_000.0),
            "bankName" to g.bankName.trim().take(120),
            "establishmentDateMillis" to establishmentDateMillis?.takeIf { it >= 0L },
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
        incrementVersion: Boolean
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "updatedByUid" to uid,
            "name" to g.name.trim().ifBlank { "मराठा सेवा संघ बचत गट, माजलगाव" }.take(120),
            "monthlySavingAmount" to g.monthlySavingAmount.coerceIn(0.0, 1_000_000.0),
            "interestRatePercent" to g.interestRatePercent.coerceIn(0.0, 25.0),
            "secondaryInterestRatePercent" to g.secondaryInterestRatePercent.coerceIn(0.0, 25.0),
            "lateFeeAmount" to g.lateFeeAmount.coerceIn(0.0, 100_000.0),
            "dueDayOfMonth" to g.dueDayOfMonth.coerceIn(1, 28),
            "dailyFineAmount" to g.dailyFineAmount.coerceIn(0.0, 10_000.0),
            "bankName" to g.bankName.trim().take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (establishmentDateMillis != null && establishmentDateMillis >= 0L) {
            map["establishmentDateMillis"] = establishmentDateMillis
        }
        if (incrementVersion) {
            map["syncVersion"] = FieldValue.increment(1L)
        }
        return map
    }

    private fun memberCreateMap(uid: String, m: MemberEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to m.groupId.take(128),
        "name" to m.name.trim().ifBlank { "सभासद" }.take(100),
        "phone" to m.phone.trim().take(25),
        "email" to m.email.trim().take(160),
        "role" to m.role,
        "joinedAtMillis" to m.joinedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun memberUpdateMap(uid: String, m: MemberEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to m.groupId.take(128),
        "name" to m.name.trim().ifBlank { "सभासद" }.take(100),
        "phone" to m.phone.trim().take(25),
        "email" to m.email.trim().take(160),
        "role" to m.role,
        "joinedAtMillis" to m.joinedAt.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun transactionCreateMap(uid: String, tx: TransactionEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "groupId" to tx.groupId.take(128),
            "memberId" to tx.memberId?.takeIf { it.isNotBlank() }?.take(128),
            "type" to tx.type,
            "amount" to tx.amount.coerceIn(0.01, 100_000_000.0),
            "dateMillis" to tx.dateMillis.coerceAtLeast(0L),
            "note" to tx.note.trim().take(200),
            "loanId" to tx.loanId?.takeIf { it.isNotBlank() }?.take(128),
            "interestRatePercent" to tx.interestRatePercent?.coerceIn(0.0, 25.0),
            "billingYearMonth" to tx.billingYearMonth?.takeIf { it.length in 4..12 },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun transactionUpdateMap(uid: String, tx: TransactionEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "updatedByUid" to uid,
            "groupId" to tx.groupId.take(128),
            "memberId" to (tx.memberId?.takeIf { it.isNotBlank() }?.take(128) ?: FieldValue.delete()),
            "type" to tx.type,
            "amount" to tx.amount.coerceIn(0.01, 100_000_000.0),
            "dateMillis" to tx.dateMillis.coerceAtLeast(0L),
            "note" to tx.note.trim().take(200),
            "loanId" to (tx.loanId?.takeIf { it.isNotBlank() }?.take(128) ?: FieldValue.delete()),
            "interestRatePercent" to (tx.interestRatePercent?.coerceIn(0.0, 25.0) ?: FieldValue.delete()),
            "billingYearMonth" to (tx.billingYearMonth?.takeIf { it.length in 4..12 } ?: FieldValue.delete()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun loanAccountCreateMap(uid: String, l: LoanAccountEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to l.groupId.take(128),
        "memberId" to l.memberId.take(128),
        "principalAmount" to l.principalAmount.coerceIn(0.01, 100_000_000.0),
        "remainingPrincipal" to l.remainingPrincipal.coerceIn(0.0, 100_000_000.0),
        "interestRatePercent" to l.interestRatePercent.coerceIn(0.0, 25.0),
        "disbursedAtMillis" to l.disbursedAtMillis.coerceAtLeast(0L),
        "status" to l.status,
        "note" to l.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanAccountUpdateMap(uid: String, l: LoanAccountEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to l.groupId.take(128),
        "memberId" to l.memberId.take(128),
        "principalAmount" to l.principalAmount.coerceIn(0.01, 100_000_000.0),
        "remainingPrincipal" to l.remainingPrincipal.coerceIn(0.0, 100_000_000.0),
        "interestRatePercent" to l.interestRatePercent.coerceIn(0.0, 25.0),
        "disbursedAtMillis" to l.disbursedAtMillis.coerceAtLeast(0L),
        "status" to l.status,
        "note" to l.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanRequestCreateMap(uid: String, r: LoanRequestEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to r.groupId.take(128),
        "memberId" to r.memberId.take(128),
        "requestedAmount" to r.requestedAmount.coerceIn(0.01, 100_000_000.0),
        "interestRatePercent" to r.interestRatePercent.coerceIn(0.0, 25.0),
        "requestedAtMillis" to r.requestedAtMillis.coerceAtLeast(0L),
        "status" to r.status,
        "note" to r.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun loanRequestUpdateMap(uid: String, r: LoanRequestEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to r.groupId.take(128),
        "memberId" to r.memberId.take(128),
        "requestedAmount" to r.requestedAmount.coerceIn(0.01, 100_000_000.0),
        "interestRatePercent" to r.interestRatePercent.coerceIn(0.0, 25.0),
        "requestedAtMillis" to r.requestedAtMillis.coerceAtLeast(0L),
        "status" to r.status,
        "note" to r.note.trim().take(200),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun noticeCreateMap(uid: String, n: GroupNoticeEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to n.groupId.take(128),
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun noticeUpdateMap(uid: String, n: GroupNoticeEntity): Map<String, Any> = mapOf(
        "updatedByUid" to uid,
        "groupId" to n.groupId.take(128),
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // --- Type-Safe Deserializers (Using SDK Typed Accessors) ---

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
                ?.toDate()?.time ?: System.currentTimeMillis()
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
            joinedAt = getLong("joinedAtMillis") ?: System.currentTimeMillis()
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

    private sealed interface BatchOp {
        data class SetDoc(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
        data class UpdateDoc(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
        data class DeleteDoc(val ref: DocumentReference) : BatchOp
    }

    companion object {
        private const val TAG = "FirestoreCloudSync"
        private const val CACHE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB bounded local cache
        private const val BATCH_CHUNK_SIZE = 400
        private const val MAX_MEMBERS_FETCH = 200L
        private const val MAX_TRANSACTIONS_FETCH = 500L
        private const val MAX_LOANS_FETCH = 250L
        private const val MAX_REQUESTS_FETCH = 100L
        private const val MAX_NOTICES_FETCH = 100L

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
