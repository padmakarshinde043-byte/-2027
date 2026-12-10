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
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>
    ) : CloudSyncPullResult
}

/**
 * Quota-safe Firebase Firestore synchronization layer for Maratha Seva Sangh Bachat Gat.
 *
 * Free-quota protection mechanisms:
 * 1. Persistent local disk cache (20 MB) + Room primary local source of truth -> 0 cloud reads during UI browsing.
 * 2. Single-document version check on `users/{uid}/groups/{groupId}` (`syncVersion`) -> 1 read checks if anything changed.
 * 3. Write-only-on-change: edits write ONLY the single modified document + increment `syncVersion`.
 * 4. Bounded query limits (500 transactions) and chunked batch uploads.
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
            ?: error("User must be signed in with Google before accessing Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)
    private fun groupsCol(uid: String) = userRoot(uid).collection("groups")
    private fun membersCol(uid: String) = userRoot(uid).collection("members")
    private fun transactionsCol(uid: String) = userRoot(uid).collection("transactions")
    private fun loanAccountsCol(uid: String) = userRoot(uid).collection("loanAccounts")
    private fun loanRequestsCol(uid: String) = userRoot(uid).collection("loanRequests")
    private fun noticesCol(uid: String) = userRoot(uid).collection("notices")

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
     * Quota-safe 1-read sync check.
     * Reads ONLY `users/{uid}/groups/{groupId}` first. If `syncVersion` matches local cache,
     * returns UpToDate immediately without reading any subcollections!
     */
    suspend fun pullIfCloudNewer(
        groupId: String,
        localLastSyncedVersion: Long,
        forceFullPull: Boolean
    ): Result<CloudSyncPullResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val groupPath = "users/$uid/groups/$groupId"
        return try {
            val groupSnap = groupsCol(uid).document(groupId).get().await()
            if (!groupSnap.exists()) {
                return Result.success(CloudSyncPullResult.NeedsInitialUpload)
            }

            val cloudVersion = groupSnap.getLong("syncVersion") ?: 1L
            if (!forceFullPull && localLastSyncedVersion >= cloudVersion && cloudVersion > 0L) {
                return Result.success(CloudSyncPullResult.UpToDate(cloudVersion))
            }

            val parsedGroup = groupSnap.toSavingGroupEntity()
                ?: return Result.success(CloudSyncPullResult.NeedsInitialUpload)

            // Fetch all subcollections once in parallel (bounded limit on transactions)
            val result = coroutineScope {
                val membersDeferred = async {
                    membersCol(uid).limit(MAX_MEMBERS_FETCH).get().await()
                        .documents.mapNotNull { it.toMemberEntity() }
                }
                val txDeferred = async {
                    transactionsCol(uid)
                        .orderBy("dateMillis", Query.Direction.DESCENDING)
                        .limit(MAX_TRANSACTIONS_FETCH)
                        .get().await()
                        .documents.mapNotNull { it.toTransactionEntity() }
                }
                val loansDeferred = async {
                    loanAccountsCol(uid).limit(MAX_LOANS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanAccountEntity() }
                }
                val reqsDeferred = async {
                    loanRequestsCol(uid).limit(MAX_REQUESTS_FETCH).get().await()
                        .documents.mapNotNull { it.toLoanRequestEntity() }
                }
                val noticesDeferred = async {
                    noticesCol(uid).limit(MAX_NOTICES_FETCH).get().await()
                        .documents.mapNotNull { it.toGroupNoticeEntity() }
                }
                CloudSyncPullResult.UpdatedData(
                    version = cloudVersion,
                    group = parsedGroup,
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

    /**
     * One-time batched upload when initializing cloud backup or after JSON restore.
     * Chunks batches safely at 400 operations per commit.
     */
    suspend fun uploadFullSnapshot(
        group: SavingGroupEntity,
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        notices: List<GroupNoticeEntity>,
        nextVersion: Long
    ): Result<Long> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val basePath = "users/$uid/groups/${group.id}"
        return try {
            val safeVersion = nextVersion.coerceAtLeast(1L)
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            ops += groupsCol(uid).document(group.id) to groupCreateMap(uid, group, safeVersion)
            members.forEach { m ->
                ops += membersCol(uid).document(m.id) to memberCreateMap(uid, m)
            }
            transactions.take(MAX_TRANSACTIONS_FETCH.toInt()).forEach { tx ->
                ops += transactionsCol(uid).document(tx.id) to transactionCreateMap(uid, tx)
            }
            loanAccounts.forEach { loan ->
                ops += loanAccountsCol(uid).document(loan.id) to loanAccountCreateMap(uid, loan)
            }
            loanRequests.forEach { req ->
                ops += loanRequestsCol(uid).document(req.id) to loanRequestCreateMap(uid, req)
            }
            notices.forEach { notice ->
                ops += noticesCol(uid).document(notice.id) to noticeCreateMap(uid, notice)
            }

            // First check if group doc already exists so we preserve immutable createdAt on update
            val existingGroupSnap = groupsCol(uid).document(group.id).get().await()
            if (existingGroupSnap.exists()) {
                groupsCol(uid).document(group.id).update(groupUpdateMap(group, incrementVersion = true)).await()
                ops.removeAt(0)
            }

            ops.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) ->
                    batch.set(ref, payload)
                }
                batch.commit().await()
            }

            val finalVersion = if (existingGroupSnap.exists()) {
                (existingGroupSnap.getLong("syncVersion") ?: safeVersion) + 1L
            } else {
                safeVersion
            }
            Result.success(finalVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    // --- Single-Document Quota-Safe Delta Writes ---

    suspend fun saveGroup(group: SavingGroupEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/groups/${group.id}"
        return upsertWithCreatedAtPreserved(
            docRef = groupsCol(uid).document(group.id),
            path = path,
            updateMap = groupUpdateMap(group, incrementVersion = true),
            createMap = groupCreateMap(uid, group, syncVersion = 1L)
        )
    }

    suspend fun bumpSyncVersion(group: SavingGroupEntity): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/groups/${group.id}"
        return upsertWithCreatedAtPreserved(
            docRef = groupsCol(uid).document(group.id),
            path = path,
            updateMap = mapOf(
                "syncVersion" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            createMap = groupCreateMap(uid, group, syncVersion = 1L)
        )
    }

    suspend fun saveMember(member: MemberEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/members/${member.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = membersCol(uid).document(member.id),
            path = path,
            updateMap = memberUpdateMap(member),
            createMap = memberCreateMap(uid, member)
        )
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun deleteMember(memberId: String, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/members/$memberId"
        val res = deleteDoc(membersCol(uid).document(memberId), path)
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun saveTransaction(tx: TransactionEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/transactions/${tx.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = transactionsCol(uid).document(tx.id),
            path = path,
            updateMap = transactionUpdateMap(tx),
            createMap = transactionCreateMap(uid, tx)
        )
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun deleteTransaction(txId: String, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/transactions/$txId"
        val res = deleteDoc(transactionsCol(uid).document(txId), path)
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun saveLoanAccount(loan: LoanAccountEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/loanAccounts/${loan.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanAccountsCol(uid).document(loan.id),
            path = path,
            updateMap = loanAccountUpdateMap(loan),
            createMap = loanAccountCreateMap(uid, loan)
        )
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun deleteLoanAccount(loanId: String, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/loanAccounts/$loanId"
        val res = deleteDoc(loanAccountsCol(uid).document(loanId), path)
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    /**
     * Quota-safe batch synchronization for consolidated opening / migration records.
     * Commits brand-new creates and deletes in chunked WriteBatches (up to 400 ops/commit),
     * updates modified existing docs preserving immutable `createdAt`, and increments
     * `syncVersion` exactly once at the end.
     */
    suspend fun syncConsolidatedOpeningBatch(
        group: SavingGroupEntity,
        createdTransactions: List<TransactionEntity>,
        updatedTransactions: List<TransactionEntity>,
        deletedTransactionIds: List<String>,
        createdLoans: List<LoanAccountEntity>,
        updatedLoans: List<LoanAccountEntity>,
        deletedLoanIds: List<String>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val basePath = "users/$uid/groups/${group.id}"
        return try {
            val batchOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>?>>()
            createdLoans.forEach { loan ->
                batchOps += loanAccountsCol(uid).document(loan.id) to loanAccountCreateMap(uid, loan)
            }
            createdTransactions.forEach { tx ->
                batchOps += transactionsCol(uid).document(tx.id) to transactionCreateMap(uid, tx)
            }
            deletedLoanIds.forEach { id ->
                batchOps += loanAccountsCol(uid).document(id) to null
            }
            deletedTransactionIds.forEach { id ->
                batchOps += transactionsCol(uid).document(id) to null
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
                    docRef = loanAccountsCol(uid).document(loan.id),
                    path = "users/$uid/loanAccounts/${loan.id}",
                    updateMap = loanAccountUpdateMap(loan),
                    createMap = loanAccountCreateMap(uid, loan)
                ).getOrThrow()
            }
            for (tx in updatedTransactions) {
                upsertWithCreatedAtPreserved(
                    docRef = transactionsCol(uid).document(tx.id),
                    path = "users/$uid/transactions/${tx.id}",
                    updateMap = transactionUpdateMap(tx),
                    createMap = transactionCreateMap(uid, tx)
                ).getOrThrow()
            }

            bumpSyncVersion(group)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun saveLoanRequest(req: LoanRequestEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/loanRequests/${req.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = loanRequestsCol(uid).document(req.id),
            path = path,
            updateMap = loanRequestUpdateMap(req),
            createMap = loanRequestCreateMap(uid, req)
        )
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun deleteLoanRequest(reqId: String, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/loanRequests/$reqId"
        val res = deleteDoc(loanRequestsCol(uid).document(reqId), path)
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun saveNotice(notice: GroupNoticeEntity, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/notices/${notice.id}"
        val res = upsertWithCreatedAtPreserved(
            docRef = noticesCol(uid).document(notice.id),
            path = path,
            updateMap = noticeUpdateMap(notice),
            createMap = noticeCreateMap(uid, notice)
        )
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    suspend fun deleteNotice(noticeId: String, group: SavingGroupEntity?): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/notices/$noticeId"
        val res = deleteDoc(noticesCol(uid).document(noticeId), path)
        if (res.isSuccess && group != null) bumpSyncVersion(group)
        return res
    }

    // --- Helpers preserving immutable createdAt/userId with 0 extra reads ---

    private suspend fun upsertWithCreatedAtPreserved(
        docRef: com.google.firebase.firestore.DocumentReference,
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
        docRef: com.google.firebase.firestore.DocumentReference,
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

    private fun groupCreateMap(uid: String, g: SavingGroupEntity, syncVersion: Long): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to g.name.trim().ifBlank { "मराठा सेवा संघ बचत गट, माजलगाव" }.take(120),
        "monthlySavingAmount" to g.monthlySavingAmount.coerceIn(0.0, 1_000_000.0),
        "interestRatePercent" to g.interestRatePercent.coerceIn(0.0, 25.0),
        "secondaryInterestRatePercent" to g.secondaryInterestRatePercent.coerceIn(0.0, 25.0),
        "lateFeeAmount" to g.lateFeeAmount.coerceIn(0.0, 100_000.0),
        "dueDayOfMonth" to g.dueDayOfMonth.coerceIn(1, 28),
        "dailyFineAmount" to g.dailyFineAmount.coerceIn(0.0, 10_000.0),
        "bankName" to g.bankName.trim().take(120),
        "syncVersion" to syncVersion.coerceAtLeast(1L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun groupUpdateMap(g: SavingGroupEntity, incrementVersion: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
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
        if (incrementVersion) {
            map["syncVersion"] = FieldValue.increment(1L)
        }
        return map
    }

    private fun memberCreateMap(uid: String, m: MemberEntity): Map<String, Any> = mapOf(
        "userId" to uid,
        "groupId" to m.groupId.take(128),
        "name" to m.name.trim().ifBlank { "सभासद" }.take(100),
        "phone" to m.phone.trim().take(25),
        "email" to m.email.trim().take(160),
        "role" to m.role,
        "joinedAtMillis" to m.joinedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun memberUpdateMap(m: MemberEntity): Map<String, Any> = mapOf(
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
            "userId" to uid,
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

    private fun transactionUpdateMap(tx: TransactionEntity): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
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
        "userId" to uid,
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

    private fun loanAccountUpdateMap(l: LoanAccountEntity): Map<String, Any> = mapOf(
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
        "userId" to uid,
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

    private fun loanRequestUpdateMap(r: LoanRequestEntity): Map<String, Any> = mapOf(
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
        "userId" to uid,
        "groupId" to n.groupId.take(128),
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun noticeUpdateMap(n: GroupNoticeEntity): Map<String, Any> = mapOf(
        "groupId" to n.groupId.take(128),
        "title" to n.title.trim().ifBlank { "सूचना" }.take(120),
        "content" to n.content.trim().ifBlank { "-" }.take(600),
        "createdAtMillis" to n.createdAtMillis.coerceAtLeast(0L),
        "createdByRole" to n.createdByRole.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // --- Type-Safe Deserializers (Using SDK Typed Accessors, NO raw `as Int`/`as Double`) ---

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
