package com.bachatgat.app.data.remote

import com.bachatgat.app.data.local.ExternalBorrowingEntity
import com.bachatgat.app.data.local.ExternalInvestmentEntity
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import javax.net.ssl.SSLException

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
    val establishmentDateMillis: Long?,
    val hasPresidentPassword: Boolean = false,
    val hasSecretaryPassword: Boolean = false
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
        val hasPresidentPassword: Boolean? = null,
        val hasSecretaryPassword: Boolean? = null,
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>,
        val notices: List<GroupNoticeEntity>,
        val externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        val externalInvestments: List<ExternalInvestmentEntity> = emptyList()
    ) : CloudSyncPullResult
}

data class HostKarleSession(
    val token: String,
    val role: String,
    val groupId: String?,
    val memberId: String?,
    val officerRole: String?,
    val expiresAtMillis: Long,
    val elevated: Boolean = false
)

data class HostKarleHealth(
    val ok: Boolean,
    val service: String,
    val baseUrl: String,
    val groupsCount: Int
)

@Serializable
data class RemoteAppConfig(
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val latestVersionCode: Int = 24,
    val minSupportedVersionCode: Int = 1,
    val updateMessage: String = "",
    val defaultMonthlySaving: Double = 1000.0,
    val defaultRegularRate: Double = 1.0,
    val defaultExtraRate: Double = 2.0,
    val defaultLateFee: Double = 50.0,
    val defaultDueDay: Int = 3,
    val defaultDailyFine: Double = 5.0,
    val supportEmail: String = "padmakarshinde043@gmail.com",
    val updatedAtMillis: Long = 0L
)

class HostKarleApiException(
    val httpCode: Int,
    val errorCode: String,
    override val message: String
) : IllegalStateException(message)

@Serializable
private data class ApiErrorBody(
    val ok: Boolean = false,
    val error: String = "ERROR",
    val message: String = "Request failed"
)

/**
 * Zero-dependency HTTPS REST sync client for the self-hosted HostKarle API:
 *   https://bachatgat.savezpschools.in/api.php
 *
 * Completely independent from Google Sign-In and Firebase Firestore.
 * Uses standard HttpURLConnection + kotlinx.serialization.
 */
class HostKarleCloudSyncRepository(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val tokenProvider: () -> String? = { null },
    private val onSessionUpdated: suspend (HostKarleSession?) -> Unit = {}
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var inMemoryToken: String? = null

    fun setSessionToken(token: String?) {
        inMemoryToken = token?.takeIf { it.isNotBlank() }
    }

    fun hasActiveToken(): Boolean = !currentToken().isNullOrBlank()

    private fun currentToken(): String? = inMemoryToken ?: tokenProvider()

    suspend fun healthCheck(): Result<HostKarleHealth> = requestGet("health") { obj ->
        HostKarleHealth(
            ok = obj.bool("ok") ?: false,
            service = obj.str("service").orEmpty(),
            baseUrl = obj.str("baseUrl").orEmpty(),
            groupsCount = obj.int("groupsCount") ?: 0
        )
    }

    suspend fun fetchGroupVersionOnly(groupId: String): Result<Long> {
        val code = normalizeGroupCodeOrNull(groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        return requestGet("group_version", mapOf("group_code" to code), authRequired = true) { obj ->
            obj.long("version") ?: 0L
        }
    }

    suspend fun searchGroupPreviewByCode(groupCode: String): Result<GroupSearchPreview?> {
        val code = normalizeGroupCodeOrNull(groupCode) ?: return Result.success(null)
        return requestGet("search_group", mapOf("group_code" to code)) { obj ->
            if (obj.bool("found") != true) return@requestGet null
            val groupObj = obj["group"]?.jsonObject ?: return@requestGet null
            val group = parseGroup(groupObj)
            val members = obj["members"]?.jsonArray?.mapNotNull { el ->
                runCatching { parseMember(el.jsonObject) }.getOrNull()
            }.orEmpty()
            GroupSearchPreview(
                group = group,
                officerPasswords = CloudOfficerPasswords(),
                members = members,
                establishmentDateMillis = groupObj.long("establishmentDateMillis")?.takeIf { it > 0L },
                hasPresidentPassword = groupObj.bool("hasPresidentPassword") ?: false,
                hasSecretaryPassword = groupObj.bool("hasSecretaryPassword") ?: false
            )
        }
    }

    suspend fun loginMember(
        groupCode: String,
        memberId: String,
        password: String
    ): Result<HostKarleSession> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
            put("memberId", memberId.trim())
            put("password", password)
        }
        return requestPost("member_login", body, authRequired = false) { obj ->
            val session = parseSession(obj["session"]?.jsonObject ?: error("Missing session"))
            setSessionToken(session.token)
            onSessionUpdated(session)
            session
        }
    }

    suspend fun loginOfficer(
        groupCode: String,
        officerRole: String,
        password: String
    ): Result<HostKarleSession> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
            put("officerRole", officerRole.trim().uppercase())
            put("password", password)
        }
        return requestPost("officer_login", body, authRequired = false) { obj ->
            val session = parseSession(obj["session"]?.jsonObject ?: error("Missing session"))
            setSessionToken(session.token)
            onSessionUpdated(session)
            session
        }
    }

    suspend fun setupOfficerPassword(
        groupCode: String,
        officerRole: String,
        passwordHash: String
    ): Result<HostKarleSession> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
            put("officerRole", officerRole.trim().uppercase())
            put("passwordHash", passwordHash)
        }
        return requestPost("setup_officer_password", body, authRequired = true) { obj ->
            val session = parseSession(obj["session"]?.jsonObject ?: error("Missing session"))
            setSessionToken(session.token)
            onSessionUpdated(session)
            session
        }
    }

    suspend fun getAdminStatus(): Result<Boolean> = requestGet("admin_status") { obj ->
        obj.bool("configured") ?: false
    }

    suspend fun fetchAppConfig(): Result<RemoteAppConfig> = requestGet("app_config") { obj ->
        parseRemoteAppConfig(obj)
    }

    suspend fun updateAppConfigForSuperAdmin(config: RemoteAppConfig): Result<RemoteAppConfig> {
        val body = buildJsonObject {
            put("announcementEnabled", config.announcementEnabled)
            put("announcementTitle", config.announcementTitle.trim())
            put("announcementMessage", config.announcementMessage.trim())
            put("latestVersionCode", config.latestVersionCode.coerceIn(1, 99999))
            put("minSupportedVersionCode", config.minSupportedVersionCode.coerceIn(1, 99999))
            put("updateMessage", config.updateMessage.trim())
            put("defaultMonthlySaving", config.defaultMonthlySaving.coerceIn(0.0, 1_000_000.0))
            put("defaultRegularRate", config.defaultRegularRate.coerceIn(0.0, 25.0))
            put("defaultExtraRate", config.defaultExtraRate.coerceIn(0.0, 25.0))
            put("defaultLateFee", config.defaultLateFee.coerceIn(0.0, 100_000.0))
            put("defaultDueDay", config.defaultDueDay.coerceIn(1, 28))
            put("defaultDailyFine", config.defaultDailyFine.coerceIn(0.0, 10_000.0))
            put("supportEmail", config.supportEmail.trim().ifBlank { "padmakarshinde043@gmail.com" })
        }
        return requestPost("admin_update_app_config", body, authRequired = true) { obj ->
            parseRemoteAppConfig(obj)
        }
    }

    private fun parseRemoteAppConfig(o: JsonObject): RemoteAppConfig = RemoteAppConfig(
        announcementEnabled = o.bool("announcementEnabled") ?: false,
        announcementTitle = o.str("announcementTitle").orEmpty(),
        announcementMessage = o.str("announcementMessage").orEmpty(),
        latestVersionCode = o.int("latestVersionCode") ?: 24,
        minSupportedVersionCode = o.int("minSupportedVersionCode") ?: 1,
        updateMessage = o.str("updateMessage").orEmpty(),
        defaultMonthlySaving = o.double("defaultMonthlySaving") ?: 1000.0,
        defaultRegularRate = o.double("defaultRegularRate") ?: 1.0,
        defaultExtraRate = o.double("defaultExtraRate") ?: 2.0,
        defaultLateFee = o.double("defaultLateFee") ?: 50.0,
        defaultDueDay = o.int("defaultDueDay") ?: 3,
        defaultDailyFine = o.double("defaultDailyFine") ?: 5.0,
        supportEmail = o.str("supportEmail")?.takeIf { it.isNotBlank() } ?: "padmakarshinde043@gmail.com",
        updatedAtMillis = o.long("updatedAtMillis") ?: 0L
    )

    suspend fun adminLoginOrSetup(pin: String, setupKey: String? = null): Result<HostKarleSession> {
        val body = buildJsonObject {
            put("pin", pin)
            if (!setupKey.isNullOrBlank()) put("setupKey", setupKey.trim())
        }
        return requestPost("admin_login", body, authRequired = false) { obj ->
            val session = parseSession(obj["session"]?.jsonObject ?: error("Missing session"))
            setSessionToken(session.token)
            onSessionUpdated(session)
            session
        }
    }

    suspend fun listAllGroupsForSuperAdmin(): Result<List<SavingGroupEntity>> =
        requestGet("admin_list_groups", authRequired = true) { obj ->
            obj["groups"]?.jsonArray?.mapNotNull { el ->
                runCatching { parseGroup(el.jsonObject) }.getOrNull()
            }.orEmpty()
        }

    suspend fun registerGroupForSuperAdmin(
        group: SavingGroupEntity,
        officerPasswords: CloudOfficerPasswords,
        initialMembers: List<MemberEntity>,
        establishmentDateMillis: Long? = null
    ): Result<Unit> {
        val body = buildJsonObject {
            put(
                "group",
                encodeGroup(
                    group = group,
                    establishmentDateMillis = establishmentDateMillis,
                    presidentPasswordHash = officerPasswords.presidentPasswordHash,
                    secretaryPasswordHash = officerPasswords.secretaryPasswordHash,
                    elevatedPasswordHash = officerPasswords.elevatedPasswordHash
                )
            )
            put("members", buildJsonArray { initialMembers.forEach { add(encodeMember(it)) } })
        }
        return requestPost("admin_register_group", body, authRequired = true) { Unit }
    }

    suspend fun deleteGroupForSuperAdmin(groupCode: String): Result<Unit> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
        }
        return requestPost("admin_delete_group", body, authRequired = true) { Unit }
    }

    suspend fun resetConsolidatedOpeningForSuperAdmin(
        groupCode: String,
        clearOpeningEntries: Boolean = false
    ): Result<Long> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
            put("clearOpeningEntries", clearOpeningEntries)
        }
        return requestPost("admin_reset_opening", body, authRequired = true) { obj ->
            obj.long("version") ?: 1L
        }
    }

    suspend fun finalizeConsolidatedOpening(groupCode: String): Result<Long> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
        }
        return requestPost("finalize_opening", body, authRequired = true) { obj ->
            obj.long("version") ?: 1L
        }
    }

    suspend fun saveTransactionsBulk(
        groupCode: String,
        upserts: List<TransactionEntity>,
        deleteIds: List<String>,
        updatedLoans: List<LoanAccountEntity>
    ): Result<Long> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
            put("transactions", buildJsonArray { upserts.forEach { add(encodeTransaction(it)) } })
            put("deletedTransactionIds", buildJsonArray { deleteIds.forEach { add(JsonPrimitive(it)) } })
            put("loans", buildJsonArray { updatedLoans.forEach { add(encodeLoan(it)) } })
        }
        return requestPost("save_transactions_bulk", body, authRequired = true) { obj ->
            obj.long("version") ?: 1L
        }
    }

    suspend fun pullIfCloudNewer(
        groupId: String,
        localLastSyncedVersion: Long,
        forceFullPull: Boolean = false
    ): Result<CloudSyncPullResult> {
        val code = normalizeGroupCodeOrNull(groupId)
            ?: return Result.failure(IllegalArgumentException("Invalid group code"))
        val effectiveLocalVersion = if (forceFullPull) 0L else localLastSyncedVersion
        val body = buildJsonObject {
            put("groupCode", code)
            put("localVersion", effectiveLocalVersion)
        }
        return requestPost("pull_if_newer", body, authRequired = true) { obj ->
            when (obj.str("status")) {
                "NEEDS_INITIAL_UPLOAD" -> CloudSyncPullResult.NeedsInitialUpload
                "UP_TO_DATE" -> CloudSyncPullResult.UpToDate(
                    version = obj.long("version") ?: localLastSyncedVersion
                )
                "UPDATED_DATA" -> {
                    val gObj = obj["group"]?.jsonObject ?: error("Missing group payload")
                    val officerHashes = CloudOfficerPasswords(
                        presidentPasswordHash = gObj.str("presidentPasswordHash"),
                        secretaryPasswordHash = gObj.str("secretaryPasswordHash"),
                        elevatedPasswordHash = gObj.str("elevatedPasswordHash")
                    )
                    CloudSyncPullResult.UpdatedData(
                        version = obj.long("version") ?: (localLastSyncedVersion + 1),
                        group = parseGroup(gObj),
                        establishmentDateMillis = gObj.long("establishmentDateMillis")?.takeIf { it > 0L },
                        officerPasswords = officerHashes,
                        hasPresidentPassword = gObj.bool("hasPresidentPassword"),
                        hasSecretaryPassword = gObj.bool("hasSecretaryPassword"),
                        members = obj["members"]?.jsonArray?.map { parseMember(it.jsonObject) }.orEmpty(),
                        transactions = obj["transactions"]?.jsonArray?.map { parseTransaction(it.jsonObject) }.orEmpty(),
                        loanAccounts = obj["loanAccounts"]?.jsonArray?.map { parseLoan(it.jsonObject) }.orEmpty(),
                        loanRequests = obj["loanRequests"]?.jsonArray?.map { parseLoanRequest(it.jsonObject) }.orEmpty(),
                        notices = obj["notices"]?.jsonArray?.map { parseNotice(it.jsonObject) }.orEmpty(),
                        externalBorrowings = obj["externalBorrowings"]?.jsonArray?.map { parseExternalBorrowing(it.jsonObject) }.orEmpty(),
                        externalInvestments = obj["externalInvestments"]?.jsonArray?.map { parseExternalInvestment(it.jsonObject) }.orEmpty()
                    )
                }
                else -> error("Unexpected sync status: ${obj.str("status")}")
            }
        }
    }

    suspend fun uploadFullSnapshot(
        group: SavingGroupEntity,
        establishmentDateMillis: Long? = null,
        officerPasswords: CloudOfficerPasswords = CloudOfficerPasswords(),
        members: List<MemberEntity>,
        transactions: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        notices: List<GroupNoticeEntity>,
        externalBorrowings: List<ExternalBorrowingEntity> = emptyList(),
        externalInvestments: List<ExternalInvestmentEntity> = emptyList(),
        @Suppress("UNUSED_PARAMETER") nextVersion: Long = 1L,
        pruneMissing: Boolean = false
    ): Result<Long> {
        val body = buildJsonObject {
            put(
                "group",
                encodeGroup(
                    group = group,
                    establishmentDateMillis = establishmentDateMillis,
                    presidentPasswordHash = officerPasswords.presidentPasswordHash,
                    secretaryPasswordHash = officerPasswords.secretaryPasswordHash,
                    elevatedPasswordHash = officerPasswords.elevatedPasswordHash
                )
            )
            put("pruneMissing", pruneMissing)
            put("members", buildJsonArray { members.forEach { add(encodeMember(it)) } })
            put("transactions", buildJsonArray { transactions.forEach { add(encodeTransaction(it)) } })
            put("loanAccounts", buildJsonArray { loanAccounts.forEach { add(encodeLoan(it)) } })
            put("loanRequests", buildJsonArray { loanRequests.forEach { add(encodeLoanRequest(it)) } })
            put("notices", buildJsonArray { notices.forEach { add(encodeNotice(it)) } })
            put("externalBorrowings", buildJsonArray { externalBorrowings.forEach { add(encodeExternalBorrowing(it)) } })
            put("externalInvestments", buildJsonArray { externalInvestments.forEach { add(encodeExternalInvestment(it)) } })
        }
        return requestPost("upload_snapshot", body, authRequired = true) { obj ->
            obj.long("version") ?: 1L
        }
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
    ): Result<Long> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(group.id) ?: group.id.trim().uppercase())
            establishmentDateMillis?.takeIf { it > 0L }?.let { put("establishmentDateMillis", it) }
            put("loans", buildJsonArray {
                (createdLoans + updatedLoans).forEach { add(encodeLoan(it)) }
            })
            put("transactions", buildJsonArray {
                (createdTransactions + updatedTransactions).forEach { add(encodeTransaction(it)) }
            })
            put("deletedLoanIds", buildJsonArray {
                deletedLoanIds.forEach { add(JsonPrimitive(it)) }
            })
            put("deletedTransactionIds", buildJsonArray {
                deletedTransactionIds.forEach { add(JsonPrimitive(it)) }
            })
        }
        return requestPost("sync_consolidated_opening", body, authRequired = true) { obj ->
            obj.long("version") ?: 1L
        }
    }

    suspend fun saveGroup(group: SavingGroupEntity, establishmentDateMillis: Long? = null): Result<Long> =
        requestPost(
            "save_group",
            buildJsonObject { put("group", encodeGroup(group, establishmentDateMillis = establishmentDateMillis)) },
            authRequired = true
        ) { it.long("version") ?: 1L }

    suspend fun saveOfficerPasswords(
        group: SavingGroupEntity,
        @Suppress("UNUSED_PARAMETER") establishmentDateMillis: Long? = null,
        passwords: CloudOfficerPasswords
    ): Result<Long> {
        val body = buildJsonObject {
            put("groupCode", normalizeGroupCodeOrNull(group.id) ?: group.id.trim().uppercase())
            passwords.presidentPasswordHash?.takeIf { it.isNotBlank() }?.let { put("presidentPasswordHash", it) }
            passwords.secretaryPasswordHash?.takeIf { it.isNotBlank() }?.let { put("secretaryPasswordHash", it) }
            passwords.elevatedPasswordHash?.takeIf { it.isNotBlank() }?.let { put("elevatedPasswordHash", it) }
        }
        return requestPost("save_officer_passwords", body, authRequired = true) { it.long("version") ?: 1L }
    }

    suspend fun bumpSyncVersion(
        group: SavingGroupEntity,
        @Suppress("UNUSED_PARAMETER") establishmentDateMillis: Long? = null
    ): Result<Long> =
        requestPost(
            "bump_sync_version",
            buildJsonObject { put("groupCode", normalizeGroupCodeOrNull(group.id) ?: group.id.trim().uppercase()) },
            authRequired = true
        ) { it.long("version") ?: 1L }

    suspend fun saveMember(m: MemberEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_member", m.groupId, encodeMember(m))

    suspend fun deleteMember(
        groupId: String,
        id: String,
        @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null,
        memberName: String = "",
        reason: String = ""
    ): Result<Long> =
        requestPost(
            "delete_member",
            buildJsonObject {
                put("groupCode", normalizeGroupCodeOrNull(groupId) ?: groupId.trim().uppercase())
                put("id", id)
                if (memberName.isNotBlank()) put("memberName", memberName.trim())
                if (reason.isNotBlank()) put("reason", reason.trim())
            },
            authRequired = true
        ) { it.long("version") ?: 1L }

    suspend fun saveTransaction(tx: TransactionEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_transaction", tx.groupId, encodeTransaction(tx))

    suspend fun deleteTransaction(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_transaction", groupId, id)

    suspend fun saveLoanAccount(l: LoanAccountEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_loan_account", l.groupId, encodeLoan(l))

    suspend fun deleteLoanAccount(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_loan_account", groupId, id)

    suspend fun saveLoanRequest(r: LoanRequestEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_loan_request", r.groupId, encodeLoanRequest(r))

    suspend fun deleteLoanRequest(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_loan_request", groupId, id)

    suspend fun saveNotice(n: GroupNoticeEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_notice", n.groupId, encodeNotice(n))

    suspend fun deleteNotice(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_notice", groupId, id)

    suspend fun saveExternalBorrowing(b: ExternalBorrowingEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_external_borrowing", b.groupId, encodeExternalBorrowing(b))

    suspend fun deleteExternalBorrowing(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_external_borrowing", groupId, id)

    suspend fun saveExternalInvestment(inv: ExternalInvestmentEntity, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        upsertEntity("upsert_external_investment", inv.groupId, encodeExternalInvestment(inv))

    suspend fun deleteExternalInvestment(groupId: String, id: String, @Suppress("UNUSED_PARAMETER") groupFallback: SavingGroupEntity? = null) =
        deleteEntity("delete_external_investment", groupId, id)

    suspend fun logout(): Result<Unit> {
        val result = requestPost("logout", buildJsonObject {}, authRequired = false) { Unit }
        setSessionToken(null)
        onSessionUpdated(null)
        return result
    }

    private suspend fun upsertEntity(action: String, groupCode: String, item: JsonObject): Result<Long> =
        requestPost(
            action,
            buildJsonObject {
                put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
                put("item", item)
            },
            authRequired = true
        ) { it.long("version") ?: 1L }

    private suspend fun deleteEntity(action: String, groupCode: String, id: String): Result<Long> =
        requestPost(
            action,
            buildJsonObject {
                put("groupCode", normalizeGroupCodeOrNull(groupCode) ?: groupCode.trim().uppercase())
                put("id", id)
            },
            authRequired = true
        ) { it.long("version") ?: 1L }

    // ---------- HTTP Transport ----------

    private suspend fun <T> requestGet(
        action: String,
        query: Map<String, String> = emptyMap(),
        authRequired: Boolean = false,
        parser: suspend (JsonObject) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val qs = buildString {
                append("?action=").append(URLEncoder.encode(action, "UTF-8"))
                query.forEach { (k, v) ->
                    append('&')
                        .append(URLEncoder.encode(k, "UTF-8"))
                        .append('=')
                        .append(URLEncoder.encode(v, "UTF-8"))
                }
            }
            val conn = (URL(baseUrl + qs).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                if (authRequired) {
                    val token = currentToken()
                        ?: throw HostKarleApiException(401, "SESSION_REQUIRED", "Session token required")
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            try {
                Result.success(readAndParseResponse(conn, parser))
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun <T> requestPost(
        action: String,
        body: JsonObject,
        authRequired: Boolean,
        parser: suspend (JsonObject) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$baseUrl?action=${URLEncoder.encode(action, "UTF-8")}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                if (authRequired) {
                    val token = currentToken()
                        ?: throw HostKarleApiException(401, "SESSION_REQUIRED", "Session token required")
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
                Result.success(readAndParseResponse(conn, parser))
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun <T> readAndParseResponse(
        conn: HttpURLConnection,
        parser: suspend (JsonObject) -> T
    ): T {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        if (code !in 200..299) {
            val err = runCatching { json.decodeFromString<ApiErrorBody>(raw) }.getOrNull()
            throw HostKarleApiException(
                httpCode = code,
                errorCode = err?.error ?: "HTTP_$code",
                message = err?.message?.takeIf { it.isNotBlank() } ?: "HTTP $code"
            )
        }
        val obj = json.parseToJsonElement(raw).jsonObject
        if (obj.bool("ok") == false) {
            throw HostKarleApiException(
                httpCode = code,
                errorCode = obj.str("error") ?: "ERROR",
                message = obj.str("message") ?: "API request failed"
            )
        }
        return parser(obj)
    }

    // ---------- Encoders & Decoders ----------

    private fun encodeGroup(
        group: SavingGroupEntity,
        establishmentDateMillis: Long? = null,
        presidentPasswordHash: String? = null,
        secretaryPasswordHash: String? = null,
        elevatedPasswordHash: String? = null
    ) = buildJsonObject {
        put("id", normalizeGroupCodeOrNull(group.id) ?: group.id.trim().uppercase())
        put("name", group.name)
        put("monthlySavingAmount", group.monthlySavingAmount)
        put("interestRatePercent", group.interestRatePercent)
        put("secondaryInterestRatePercent", group.secondaryInterestRatePercent)
        put("lateFeeAmount", group.lateFeeAmount)
        put("dueDayOfMonth", group.dueDayOfMonth)
        put("dailyFineAmount", group.dailyFineAmount)
        put("bankName", group.bankName)
        if (establishmentDateMillis != null && establishmentDateMillis > 0L) {
            put("establishmentDateMillis", establishmentDateMillis)
        }
        put("presidentName", group.presidentName)
        put("presidentPhone", group.presidentPhone)
        put("secretaryName", group.secretaryName)
        put("secretaryPhone", group.secretaryPhone)
        put("startMonth", group.startMonth)
        put("startYear", group.startYear)
        put("maxLoanLimit", group.maxLoanLimit)
        put("openingFinalized", group.openingFinalized)
        put("openingFinalizedAtMillis", group.openingFinalizedAtMillis)
        put("createdAt", group.createdAt)
        presidentPasswordHash?.takeIf { it.isNotBlank() }?.let { put("presidentPasswordHash", it) }
        secretaryPasswordHash?.takeIf { it.isNotBlank() }?.let { put("secretaryPasswordHash", it) }
        elevatedPasswordHash?.takeIf { it.isNotBlank() }?.let { put("elevatedPasswordHash", it) }
    }

    private fun encodeMember(m: MemberEntity) = buildJsonObject {
        put("id", m.id)
        put("groupId", m.groupId)
        put("name", m.name)
        put("phone", m.phone)
        put("email", m.email)
        put("role", m.role)
        put("joinedAt", m.joinedAt)
        if (m.passwordHash.isNotBlank()) put("passwordHash", m.passwordHash)
    }

    private fun encodeTransaction(tx: TransactionEntity) = buildJsonObject {
        put("id", tx.id)
        put("groupId", tx.groupId)
        tx.memberId?.let { put("memberId", it) }
        put("type", tx.type)
        put("amount", tx.amount)
        put("dateMillis", tx.dateMillis)
        put("note", tx.note)
        tx.loanId?.let { put("loanId", it) }
        tx.interestRatePercent?.let { put("interestRatePercent", it) }
        tx.billingYearMonth?.let { put("billingYearMonth", it) }
        put("createdAt", tx.createdAt)
    }

    private fun encodeLoan(l: LoanAccountEntity) = buildJsonObject {
        put("id", l.id)
        put("groupId", l.groupId)
        put("memberId", l.memberId)
        put("principalAmount", l.principalAmount)
        put("remainingPrincipal", l.remainingPrincipal)
        put("interestRatePercent", l.interestRatePercent)
        put("disbursedAtMillis", l.disbursedAtMillis)
        put("status", l.status)
        put("note", l.note)
    }

    private fun encodeLoanRequest(r: LoanRequestEntity) = buildJsonObject {
        put("id", r.id)
        put("groupId", r.groupId)
        put("memberId", r.memberId)
        put("requestedAmount", r.requestedAmount)
        put("interestRatePercent", r.interestRatePercent)
        put("requestedAtMillis", r.requestedAtMillis)
        put("status", r.status)
        put("note", r.note)
    }

    private fun encodeNotice(n: GroupNoticeEntity) = buildJsonObject {
        put("id", n.id)
        put("groupId", n.groupId)
        put("title", n.title)
        put("content", n.content)
        put("createdAtMillis", n.createdAtMillis)
        put("createdByRole", n.createdByRole)
    }

    private fun encodeExternalBorrowing(b: ExternalBorrowingEntity) = buildJsonObject {
        put("id", b.id)
        put("groupId", b.groupId)
        put("sourceType", b.sourceType)
        put("lenderName", b.lenderName)
        put("principalAmount", b.principalAmount)
        put("remainingPrincipal", b.remainingPrincipal)
        put("interestRatePercent", b.interestRatePercent)
        put("interestRateBasis", b.interestRateBasis)
        put("interestInterval", b.interestInterval)
        put("customIntervalDays", b.customIntervalDays)
        put("startDateMillis", b.startDateMillis)
        put("status", b.status)
        put("note", b.note)
    }

    private fun encodeExternalInvestment(inv: ExternalInvestmentEntity) = buildJsonObject {
        put("id", inv.id)
        put("groupId", inv.groupId)
        put("investmentType", inv.investmentType)
        put("institutionName", inv.institutionName)
        put("principalAmount", inv.principalAmount)
        put("remainingPrincipal", inv.remainingPrincipal)
        put("interestRatePercent", inv.interestRatePercent)
        put("interestRateBasis", inv.interestRateBasis)
        put("startDateMillis", inv.startDateMillis)
        put("maturityDateMillis", inv.maturityDateMillis)
        put("status", inv.status)
        put("note", inv.note)
    }

    private fun parseSession(o: JsonObject) = HostKarleSession(
        token = o.str("token").orEmpty(),
        role = o.str("role").orEmpty(),
        groupId = o.str("groupId"),
        memberId = o.str("memberId"),
        officerRole = o.str("officerRole"),
        expiresAtMillis = o.long("expiresAtMillis") ?: 0L,
        elevated = o.bool("elevated") ?: false
    )

    private fun parseGroup(o: JsonObject) = SavingGroupEntity(
        id = o.str("id").orEmpty(),
        name = o.str("name").orEmpty(),
        monthlySavingAmount = o.double("monthlySavingAmount") ?: 1000.0,
        interestRatePercent = o.double("interestRatePercent") ?: 1.0,
        secondaryInterestRatePercent = o.double("secondaryInterestRatePercent") ?: 2.0,
        lateFeeAmount = o.double("lateFeeAmount") ?: 50.0,
        dueDayOfMonth = o.int("dueDayOfMonth") ?: 3,
        dailyFineAmount = o.double("dailyFineAmount") ?: 5.0,
        bankName = o.str("bankName").orEmpty(),
        createdAt = o.long("createdAt") ?: System.currentTimeMillis(),
        presidentName = o.str("presidentName").orEmpty(),
        presidentPhone = o.str("presidentPhone").orEmpty(),
        secretaryName = o.str("secretaryName").orEmpty(),
        secretaryPhone = o.str("secretaryPhone").orEmpty(),
        startMonth = o.int("startMonth") ?: 1,
        startYear = o.int("startYear") ?: 2026,
        maxLoanLimit = o.double("maxLoanLimit") ?: 0.0,
        openingFinalized = o.bool("openingFinalized") ?: false,
        openingFinalizedAtMillis = o.long("openingFinalizedAtMillis") ?: 0L
    )

    private fun parseMember(o: JsonObject) = MemberEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        name = o.str("name").orEmpty(),
        phone = o.str("phone").orEmpty(),
        email = o.str("email").orEmpty(),
        role = (o.str("role") ?: "MEMBER").let { if (it.equals("TREASURER", ignoreCase = true)) "MEMBER" else it },
        joinedAt = o.long("joinedAt") ?: System.currentTimeMillis(),
        passwordHash = o.str("passwordHash").orEmpty()
    )

    private fun parseTransaction(o: JsonObject) = TransactionEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        memberId = o.str("memberId"),
        type = o.str("type").orEmpty(),
        amount = o.double("amount") ?: 0.0,
        dateMillis = o.long("dateMillis") ?: System.currentTimeMillis(),
        note = o.str("note").orEmpty(),
        createdAt = o.long("createdAt") ?: System.currentTimeMillis(),
        loanId = o.str("loanId"),
        interestRatePercent = o.double("interestRatePercent"),
        billingYearMonth = o.str("billingYearMonth")
    )

    private fun parseLoan(o: JsonObject) = LoanAccountEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        memberId = o.str("memberId").orEmpty(),
        principalAmount = o.double("principalAmount") ?: 0.0,
        remainingPrincipal = o.double("remainingPrincipal") ?: 0.0,
        interestRatePercent = o.double("interestRatePercent") ?: 1.0,
        disbursedAtMillis = o.long("disbursedAtMillis") ?: System.currentTimeMillis(),
        status = o.str("status") ?: LoanAccountEntity.STATUS_ACTIVE,
        note = o.str("note").orEmpty()
    )

    private fun parseLoanRequest(o: JsonObject) = LoanRequestEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        memberId = o.str("memberId").orEmpty(),
        requestedAmount = o.double("requestedAmount") ?: 0.0,
        interestRatePercent = o.double("interestRatePercent") ?: 1.0,
        requestedAtMillis = o.long("requestedAtMillis") ?: System.currentTimeMillis(),
        status = o.str("status") ?: LoanRequestEntity.STATUS_PENDING,
        note = o.str("note").orEmpty()
    )

    private fun parseNotice(o: JsonObject) = GroupNoticeEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        title = o.str("title").orEmpty(),
        content = o.str("content").orEmpty(),
        createdAtMillis = o.long("createdAtMillis") ?: System.currentTimeMillis(),
        createdByRole = o.str("createdByRole").orEmpty()
    )

    private fun parseExternalBorrowing(o: JsonObject) = ExternalBorrowingEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        sourceType = o.str("sourceType") ?: ExternalBorrowingEntity.SOURCE_BANK,
        lenderName = o.str("lenderName").orEmpty(),
        principalAmount = o.double("principalAmount") ?: 0.0,
        remainingPrincipal = o.double("remainingPrincipal") ?: 0.0,
        interestRatePercent = o.double("interestRatePercent") ?: 1.0,
        interestRateBasis = o.str("interestRateBasis") ?: "MONTHLY",
        interestInterval = o.str("interestInterval") ?: "MONTHLY",
        customIntervalDays = o.int("customIntervalDays") ?: 30,
        startDateMillis = o.long("startDateMillis") ?: System.currentTimeMillis(),
        status = o.str("status") ?: ExternalBorrowingEntity.STATUS_ACTIVE,
        note = o.str("note").orEmpty()
    )

    private fun parseExternalInvestment(o: JsonObject) = ExternalInvestmentEntity(
        id = o.str("id").orEmpty(),
        groupId = o.str("groupId").orEmpty(),
        investmentType = o.str("investmentType") ?: ExternalInvestmentEntity.TYPE_BANK_FD,
        institutionName = o.str("institutionName").orEmpty(),
        principalAmount = o.double("principalAmount") ?: 0.0,
        remainingPrincipal = o.double("remainingPrincipal") ?: 0.0,
        interestRatePercent = o.double("interestRatePercent") ?: 7.0,
        interestRateBasis = o.str("interestRateBasis") ?: "ANNUAL",
        startDateMillis = o.long("startDateMillis") ?: System.currentTimeMillis(),
        maturityDateMillis = o.long("maturityDateMillis") ?: 0L,
        status = o.str("status") ?: ExternalInvestmentEntity.STATUS_ACTIVE,
        note = o.str("note").orEmpty()
    )

    private fun JsonObject.primitive(key: String): JsonPrimitive? {
        val el: JsonElement = this[key] ?: return null
        return el as? JsonPrimitive
    }

    private fun JsonObject.str(key: String): String? =
        primitive(key)?.takeIf { !it.content.equals("null", ignoreCase = true) }?.content

    private fun JsonObject.bool(key: String): Boolean? = primitive(key)?.booleanOrNull
    private fun JsonObject.int(key: String): Int? = primitive(key)?.intOrNull
    private fun JsonObject.long(key: String): Long? = primitive(key)?.longOrNull
    private fun JsonObject.double(key: String): Double? = primitive(key)?.doubleOrNull

    companion object {
        const val DEFAULT_BASE_URL = "https://bachatgat.savezpschools.in/api.php"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 20_000
        private val GROUP_CODE_REGEX = Regex("^[A-Za-z0-9_-]{3,40}$")

        fun normalizeGroupCodeOrNull(raw: String?): String? {
            val cleaned = raw?.trim()?.replace(" ", "") ?: return null
            if (!GROUP_CODE_REGEX.matches(cleaned)) return null
            return cleaned.uppercase()
        }

        fun formatSyncError(err: Throwable): String {
            return when (err) {
                is HostKarleApiException -> when (err.errorCode) {
                    "SESSION_REQUIRED", "UNAUTHORIZED", "SESSION_EXPIRED" ->
                        "सर्व्हर सत्र समाप्त झाले आहे. कृपया गट कोड व पासवर्डने पुन्हा लॉगिन करा."
                    "OFFICER_REQUIRED" ->
                        "नोंद अद्ययावत करण्यासाठी अध्यक्ष किंवा सचिव पासवर्डने लॉगिन आवश्यक आहे."
                    "RATE_LIMITED" ->
                        "खूप जास्त प्रयत्न झाले आहेत. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा."
                    "SETUP_KEY_REQUIRED" ->
                        "प्रथमच सुपर अ‍ॅडमिन पिन सेट करण्यासाठी वैध Setup Key प्रविष्ट करा."
                    "INVALID_CREDENTIALS" ->
                        "बचतगट कोड किंवा पासवर्ड चुकीचा आहे."
                    else -> err.message
                }
                is UnknownHostException ->
                    "इंटरनेट किंवा सर्व्हर संपर्क उपलब्ध नाही. कृपया इंटरनेट तपासा."
                is SocketTimeoutException ->
                    "सर्व्हर प्रतिसादास विलंब होत आहे. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा."
                is SSLException ->
                    "सुरक्षित HTTPS जोडणीत अडचण आली. कृपया थोड्या वेळाने तपासा."
                else -> err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "सर्व्हर सिंक अयशस्वी झाले. कृपया पुन्हा प्रयत्न करा."
            }
        }
    }
}
