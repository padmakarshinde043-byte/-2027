package com.bachatgat.app.ui.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bachatgat.app.R
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.GroupNoticeEntity
import com.bachatgat.app.data.local.LoanAccountEntity
import com.bachatgat.app.data.local.LoanRequestEntity
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.ActiveLoanItem
import com.bachatgat.app.data.model.AppLanguage
import com.bachatgat.app.data.model.LoanRiskLevel
import com.bachatgat.app.data.model.MemberFinancials
import com.bachatgat.app.data.model.MemberLoanHistoryRow
import com.bachatgat.app.data.model.MemberLoanRiskRow
import com.bachatgat.app.data.model.MemberRole
import com.bachatgat.app.data.model.MonthlyDashboardSnapshot
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.data.model.PaidEmiRow
import com.bachatgat.app.data.model.PaidSavingRow
import com.bachatgat.app.data.model.PendingEmiRow
import com.bachatgat.app.data.model.PendingLoanRequestItem
import com.bachatgat.app.data.model.PendingSavingRow
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.PeriodSummary
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.data.preferences.UserPreferencesRepository
import com.bachatgat.app.data.remote.CloudSyncPullResult
import com.bachatgat.app.data.remote.FirestoreCloudSyncRepository
import com.bachatgat.app.data.remote.FirestoreErrorHandler
import com.bachatgat.app.data.remote.OperationType
import com.bachatgat.app.data.repository.BachatGatRepository
import com.bachatgat.app.data.security.PasswordHasher
import com.bachatgat.app.ui.i18n.MarathiBankingStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class BachatGatUiState(
    val isLoading: Boolean = true,
    val activeGroup: SavingGroupEntity? = null,
    val members: List<MemberEntity> = emptyList(),
    val memberFinancials: List<MemberFinancials> = emptyList(),
    val allGroupTransactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val loanAccounts: List<LoanAccountEntity> = emptyList(),
    val loanRequests: List<LoanRequestEntity> = emptyList(),
    val groupNotices: List<GroupNoticeEntity> = emptyList(),
    val monthlyDashboard: MonthlyDashboardSnapshot = MonthlyDashboardSnapshot(),
    val selectedMemberForLoanViewId: String? = null,
    val periodSummary: PeriodSummary = PeriodSummary(),
    val overallSummary: PeriodSummary = PeriodSummary(),
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val selectedCategoryFilter: TransactionType? = null,
    val searchQuery: String = "",
    val language: AppLanguage = AppLanguage.MARATHI,
    val loggedInOfficer: OfficerRole? = null,
    val hasPresidentPassword: Boolean = false,
    val hasSecretaryPassword: Boolean = false,
    val googleUserEmail: String = "",
    val googleUserName: String = "",
    val isCloudSyncing: Boolean = false,
    val cloudSyncVersion: Long = 0L,
    val cloudLastSyncedMillis: Long = 0L,
    val cloudSyncError: String? = null
) {
    val canEdit: Boolean
        get() = loggedInOfficer == OfficerRole.PRESIDENT || loggedInOfficer == OfficerRole.SECRETARY

    fun hasPasswordFor(role: OfficerRole): Boolean = when (role) {
        OfficerRole.PRESIDENT -> hasPresidentPassword
        OfficerRole.SECRETARY -> hasSecretaryPassword
    }
}

sealed class OfficerAuthResult {
    data object Success : OfficerAuthResult()
    data class Error(val message: String) : OfficerAuthResult()
}

@OptIn(ExperimentalCoroutinesApi::class)
class BachatGatViewModel(
    private val repository: BachatGatRepository,
    private val preferences: UserPreferencesRepository,
    private val cloudSync: FirestoreCloudSyncRepository,
    private val currentUserId: String,
    private val currentUserEmail: String?,
    private val currentUserDisplayName: String?
) : ViewModel() {

    private val initialCal = Calendar.getInstance()
    private val _selectedYearMonth = MutableStateFlow(
        initialCal.get(Calendar.YEAR) to initialCal.get(Calendar.MONTH)
    )
    private val _selectedMemberForLoanView = MutableStateFlow<String?>(null)
    private val _selectedPeriod = MutableStateFlow(PeriodFilter.THIS_MONTH)
    private val _selectedCategory = MutableStateFlow<TransactionType?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _loggedInOfficer = MutableStateFlow<OfficerRole?>(null)
    private val _isCloudSyncing = MutableStateFlow(false)
    private val _cloudSyncError = MutableStateFlow<String?>(null)

    private var lastManualSyncAttemptMillis = 0L
    private var consecutiveFailedAttempts = 0
    private var lockoutUntilMillis = 0L

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val existingGroups = repository.allGroups.first()
            if (existingGroups.isEmpty()) {
                val defaultGroup = SavingGroupEntity(
                    id = SINGLE_GROUP_ID,
                    name = MarathiBankingStrings.defaultGroupName,
                    monthlySavingAmount = 1000.0,
                    interestRatePercent = 1.0,
                    secondaryInterestRatePercent = 2.0,
                    lateFeeAmount = 50.0,
                    dueDayOfMonth = 3,
                    dailyFineAmount = 5.0,
                    bankName = ""
                )
                repository.saveGroup(defaultGroup)
                preferences.setSelectedGroupId(defaultGroup.id)
            }
            // Quota-safe 1-read startup sync check
            performCloudSync(userInitiated = false)
        }
    }

    private val activeGroupFlow = repository.allGroups.map { groups ->
        groups.firstOrNull { it.id == SINGLE_GROUP_ID } ?: groups.firstOrNull()
    }

    private val membersFlow = activeGroupFlow.flatMapLatest { group ->
        if (group == null) flowOf(emptyList()) else repository.observeMembers(group.id)
    }

    private val transactionsFlow = activeGroupFlow.flatMapLatest { group ->
        if (group == null) flowOf(emptyList()) else repository.observeTransactions(group.id)
    }

    private val loanAccountsFlow = activeGroupFlow.flatMapLatest { group ->
        if (group == null) flowOf(emptyList()) else repository.observeLoanAccounts(group.id)
    }

    private val loanRequestsFlow = activeGroupFlow.flatMapLatest { group ->
        if (group == null) flowOf(emptyList()) else repository.observeLoanRequests(group.id)
    }

    private val noticesFlow = activeGroupFlow.flatMapLatest { group ->
        if (group == null) flowOf(emptyList()) else repository.observeGroupNotices(group.id)
    }

    private val groupLedgerDataFlow = combine(
        activeGroupFlow,
        membersFlow,
        transactionsFlow,
        loanAccountsFlow,
        loanRequestsFlow
    ) { group, members, txs, loans, requests ->
        GroupLedgerData(group, members, txs, loans, requests)
    }

    private val cloudStatusFlow = combine(
        _isCloudSyncing,
        preferences.cloudSyncVersion,
        preferences.cloudLastSyncedMillis,
        _cloudSyncError
    ) { syncing, version, lastMillis, error ->
        CloudStatusSnapshot(syncing, version, lastMillis, error)
    }

    private val authAndNoticesFlow = combine(
        _loggedInOfficer,
        preferences.hasPresidentPassword,
        preferences.hasSecretaryPassword,
        noticesFlow,
        cloudStatusFlow
    ) { officer, hasPres, hasSec, notices, cloudStatus ->
        AuthAndNoticesSnapshot(officer, hasPres, hasSec, notices, cloudStatus)
    }

    private val filtersFlow = combine(
        _selectedPeriod,
        _selectedCategory,
        _searchQuery,
        _selectedYearMonth,
        _selectedMemberForLoanView
    ) { period, category, query, ym, selectedMemberId ->
        FilterParams(period, category, query, ym.first, ym.second, selectedMemberId)
    }

    val uiState: StateFlow<BachatGatUiState> = combine(
        groupLedgerDataFlow,
        filtersFlow,
        authAndNoticesFlow
    ) { ledger, filters, authAndNotices ->
        val activeGroup = ledger.group
        val members = ledger.members
        val allTx = ledger.transactions
        val loanAccounts = ledger.loanAccounts
        val loanRequests = ledger.loanRequests

        val memberMap = members.associateBy { it.id }
        val periodStart = periodStartMillis(filters.period)
        val periodTx = if (periodStart == null) {
            allTx
        } else {
            allTx.filter { it.dateMillis >= periodStart }
        }

        val queryLower = filters.query.trim().lowercase()
        val filteredTx = periodTx.filter { tx ->
            val typeMatch = filters.category == null || tx.type == filters.category.name
            val queryMatch = if (queryLower.isEmpty()) {
                true
            } else {
                val memberName = tx.memberId?.let { memberMap[it]?.name }.orEmpty().lowercase()
                val note = tx.note.lowercase()
                memberName.contains(queryLower) || note.contains(queryLower)
            }
            typeMatch && queryMatch
        }

        val memberFinancials = members.map { member ->
            val mTx = allTx.filter { it.memberId == member.id }
            var savings = 0.0
            var loanTaken = 0.0
            var loanRepaid = 0.0
            var interest = 0.0
            var lateFees = 0.0
            mTx.forEach { tx ->
                when (parseTransactionType(tx.type)) {
                    TransactionType.MONTHLY_SAVING -> savings += tx.amount
                    TransactionType.LOAN_DISBURSED -> loanTaken += tx.amount
                    TransactionType.LOAN_REPAYMENT -> loanRepaid += tx.amount
                    TransactionType.LOAN_INTEREST -> interest += tx.amount
                    TransactionType.LATE_FEE -> lateFees += tx.amount
                    else -> Unit
                }
            }
            MemberFinancials(
                memberId = member.id,
                name = member.name,
                phone = member.phone,
                role = parseMemberRole(member.role),
                joinedAt = member.joinedAt,
                totalSavings = savings,
                totalLoanTaken = loanTaken,
                totalLoanRepaid = loanRepaid,
                totalInterestPaid = interest,
                totalLateFees = lateFees,
                transactionCount = mTx.size
            )
        }

        val overallSummary = computeSummary(allTx)
        val monthlySnapshot = if (activeGroup != null) {
            computeMonthlyDashboardSnapshot(
                group = activeGroup,
                members = members,
                memberFinancials = memberFinancials,
                allTx = allTx,
                loanAccounts = loanAccounts,
                loanRequests = loanRequests,
                overallSummary = overallSummary,
                year = filters.year,
                monthIndex = filters.monthIndex
            )
        } else {
            MonthlyDashboardSnapshot(
                year = filters.year,
                monthIndex = filters.monthIndex,
                yearMonthKey = formatYearMonthKey(filters.year, filters.monthIndex),
                marathiMonthYearLabel = formatMarathiMonthYear(filters.year, filters.monthIndex)
            )
        }

        val resolvedSelectedMemberId = filters.selectedMemberForLoanViewId
            ?.takeIf { id -> members.any { it.id == id } }
            ?: members.firstOrNull()?.id

        BachatGatUiState(
            isLoading = activeGroup == null,
            activeGroup = activeGroup,
            members = members,
            memberFinancials = memberFinancials,
            allGroupTransactions = allTx,
            periodTransactions = periodTx,
            filteredTransactions = filteredTx,
            loanAccounts = loanAccounts,
            loanRequests = loanRequests,
            groupNotices = authAndNotices.notices,
            monthlyDashboard = monthlySnapshot,
            selectedMemberForLoanViewId = resolvedSelectedMemberId,
            periodSummary = computeSummary(periodTx),
            overallSummary = overallSummary,
            selectedPeriod = filters.period,
            selectedCategoryFilter = filters.category,
            searchQuery = filters.query,
            language = AppLanguage.MARATHI,
            loggedInOfficer = authAndNotices.loggedInOfficer,
            hasPresidentPassword = authAndNotices.hasPresidentPassword,
            hasSecretaryPassword = authAndNotices.hasSecretaryPassword,
            googleUserEmail = currentUserEmail.orEmpty(),
            googleUserName = currentUserDisplayName.orEmpty(),
            isCloudSyncing = authAndNotices.cloudStatus.isSyncing,
            cloudSyncVersion = authAndNotices.cloudStatus.syncVersion,
            cloudLastSyncedMillis = authAndNotices.cloudStatus.lastSyncedMillis,
            cloudSyncError = authAndNotices.cloudStatus.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BachatGatUiState(
            googleUserEmail = currentUserEmail.orEmpty(),
            googleUserName = currentUserDisplayName.orEmpty()
        )
    )

    // --- Quota-Safe Firebase Cloud Sync ---

    fun triggerManualCloudSync() {
        val now = System.currentTimeMillis()
        if (_isCloudSyncing.value) return
        if (now - lastManualSyncAttemptMillis < MANUAL_SYNC_COOLDOWN_MS) {
            viewModelScope.launch {
                _messages.emit(MarathiBankingStrings.cloudSyncCooldownMsg)
            }
            return
        }
        lastManualSyncAttemptMillis = now
        viewModelScope.launch {
            performCloudSync(userInitiated = true)
        }
    }

    private suspend fun performCloudSync(userInitiated: Boolean) {
        if (_isCloudSyncing.value) return
        _isCloudSyncing.value = true
        _cloudSyncError.value = null
        try {
            val localVersion = preferences.getCloudSyncStateForUid(currentUserId)
            val localSnap = repository.getFullLocalSnapshot()
            val localGroup = localSnap.groups.firstOrNull { it.id == SINGLE_GROUP_ID }
                ?: localSnap.groups.firstOrNull()
            val forcePull = localVersion == 0L && localSnap.members.isEmpty() && localSnap.transactions.isEmpty()

            val pullResult = cloudSync.pullIfCloudNewer(
                groupId = SINGLE_GROUP_ID,
                localLastSyncedVersion = localVersion,
                forceFullPull = forcePull
            )

            pullResult.onSuccess { outcome ->
                when (outcome) {
                    is CloudSyncPullResult.NeedsInitialUpload -> {
                        val groupToUpload = localGroup ?: SavingGroupEntity(
                            id = SINGLE_GROUP_ID,
                            name = MarathiBankingStrings.defaultGroupName
                        )
                        val uploadRes = cloudSync.uploadFullSnapshot(
                            group = groupToUpload,
                            members = localSnap.members.filter { it.groupId == groupToUpload.id },
                            transactions = localSnap.transactions.filter { it.groupId == groupToUpload.id },
                            loanAccounts = localSnap.loanAccounts.filter { it.groupId == groupToUpload.id },
                            loanRequests = localSnap.loanRequests.filter { it.groupId == groupToUpload.id },
                            notices = localSnap.groupNotices.filter { it.groupId == groupToUpload.id },
                            nextVersion = 1L
                        )
                        uploadRes.onSuccess { newVersion ->
                            preferences.updateCloudSyncState(currentUserId, newVersion)
                            if (userInitiated) _messages.emit(MarathiBankingStrings.cloudSyncSuccessMsg)
                        }.onFailure { err ->
                            val msg = FirestoreErrorHandler.handleFirestoreError(
                                err as? Exception ?: Exception(err),
                                OperationType.WRITE,
                                "users/$currentUserId/groups/$SINGLE_GROUP_ID"
                            )
                            _cloudSyncError.value = msg
                            if (userInitiated) _messages.emit(msg)
                        }
                    }

                    is CloudSyncPullResult.UpToDate -> {
                        preferences.updateCloudSyncState(currentUserId, outcome.version)
                        if (userInitiated) _messages.emit(MarathiBankingStrings.cloudUpToDateMsg)
                    }

                    is CloudSyncPullResult.UpdatedData -> {
                        repository.replaceAllFromCloud(
                            group = outcome.group,
                            members = outcome.members,
                            transactions = outcome.transactions,
                            loanAccounts = outcome.loanAccounts,
                            loanRequests = outcome.loanRequests,
                            notices = outcome.notices
                        )
                        preferences.setSelectedGroupId(outcome.group.id)
                        preferences.updateCloudSyncState(currentUserId, outcome.version)
                        if (userInitiated) _messages.emit(MarathiBankingStrings.cloudSyncSuccessMsg)
                    }
                }
            }.onFailure { err ->
                val msg = FirestoreErrorHandler.handleFirestoreError(
                    err as? Exception ?: Exception(err),
                    OperationType.GET,
                    "users/$currentUserId/groups/$SINGLE_GROUP_ID"
                )
                _cloudSyncError.value = msg
                if (userInitiated) _messages.emit(msg)
            }
        } finally {
            _isCloudSyncing.value = false
        }
    }

    private suspend fun markLocalCloudWriteSuccess() {
        val current = preferences.getCloudSyncStateForUid(currentUserId)
        preferences.updateCloudSyncState(currentUserId, (current + 1L).coerceAtLeast(1L))
        _cloudSyncError.value = null
    }

    private fun handleBackgroundSyncFailure(err: Throwable) {
        val msg = FirestoreErrorHandler.handleFirestoreError(
            err as? Exception ?: Exception(err),
            OperationType.WRITE,
            "users/$currentUserId"
        )
        _cloudSyncError.value = msg
    }

    // --- Month Navigation & Inspection ---

    fun selectPreviousMonth() {
        val (y, m) = _selectedYearMonth.value
        _selectedYearMonth.value = if (m == 0) (y - 1) to 11 else y to (m - 1)
    }

    fun selectNextMonth() {
        val (y, m) = _selectedYearMonth.value
        _selectedYearMonth.value = if (m == 11) (y + 1) to 0 else y to (m + 1)
    }

    fun selectMemberForLoanInspection(memberId: String) {
        _selectedMemberForLoanView.value = memberId
    }

    fun buildMemberLoanHistory(memberId: String): List<MemberLoanHistoryRow> {
        val state = uiState.value
        val loanById = state.loanAccounts.associateBy { it.id }
        val relevant = state.allGroupTransactions.filter { tx ->
            tx.memberId == memberId && when (parseTransactionType(tx.type)) {
                TransactionType.LOAN_REPAYMENT,
                TransactionType.LOAN_INTEREST,
                TransactionType.LATE_FEE -> tx.loanId != null || parseTransactionType(tx.type) != TransactionType.LATE_FEE
                else -> false
            }
        }
        val grouped = relevant.groupBy { tx ->
            val ym = tx.billingYearMonth ?: yearMonthFromMillis(tx.dateMillis)
            val lid = tx.loanId ?: "general"
            "$ym|$lid"
        }

        return grouped.entries.map { (key, txs) ->
            val ym = key.substringBefore("|")
            val lid = key.substringAfter("|")
            val loan = loanById[lid]
            var principalPaid = 0.0
            var interestPaid = 0.0
            var finePaid = 0.0
            var latestDate = 0L
            var rate = loan?.interestRatePercent ?: state.activeGroup?.interestRatePercent ?: 1.0
            txs.forEach { tx ->
                if (tx.dateMillis > latestDate) latestDate = tx.dateMillis
                tx.interestRatePercent?.let { rate = it }
                when (parseTransactionType(tx.type)) {
                    TransactionType.LOAN_REPAYMENT -> principalPaid += tx.amount
                    TransactionType.LOAN_INTEREST -> interestPaid += tx.amount
                    TransactionType.LATE_FEE -> finePaid += tx.amount
                    else -> Unit
                }
            }
            val loanAmountRef = loan?.principalAmount
                ?: state.memberFinancials.firstOrNull { it.memberId == memberId }?.totalLoanTaken
                ?: 0.0
            MemberLoanHistoryRow(
                id = key,
                monthLabel = formatMarathiMonthYearFromKey(ym),
                loanAmountRef = loanAmountRef,
                principalPaid = principalPaid,
                interestRatePercent = rate,
                interestPaid = interestPaid,
                finePaid = finePaid,
                dateMillis = latestDate
            )
        }.sortedByDescending { it.dateMillis }.take(10)
    }

    // --- Officer Authentication (President / Secretary) ---

    suspend fun setupOfficerPassword(
        role: OfficerRole,
        newPassword: String,
        confirmPassword: String
    ): OfficerAuthResult {
        val strings = MarathiBankingStrings
        val trimmed = newPassword.trim()
        if (trimmed.length < MIN_PASSWORD_LENGTH) {
            return OfficerAuthResult.Error(strings.passwordTooShortError)
        }
        if (trimmed != confirmPassword.trim()) {
            return OfficerAuthResult.Error(strings.passwordMismatchError)
        }
        val existingHash = preferences.getOfficerPasswordHash(role)
        if (!existingHash.isNullOrBlank()) {
            return OfficerAuthResult.Error(strings.wrongPasswordError)
        }
        val hash = withContext(Dispatchers.Default) {
            val chars = trimmed.toCharArray()
            try {
                PasswordHasher.hashPassword(chars)
            } finally {
                chars.fill('\u0000')
            }
        }
        preferences.setOfficerPasswordHash(role, hash)
        consecutiveFailedAttempts = 0
        lockoutUntilMillis = 0L
        _loggedInOfficer.value = role
        _messages.emit(strings.passwordCreatedSuccess)
        return OfficerAuthResult.Success
    }

    suspend fun loginOfficer(
        role: OfficerRole,
        password: String
    ): OfficerAuthResult {
        val strings = MarathiBankingStrings
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMillis) {
            return OfficerAuthResult.Error(strings.loginLockedError)
        }
        val storedHash = preferences.getOfficerPasswordHash(role)
        if (storedHash.isNullOrBlank()) {
            return OfficerAuthResult.Error(strings.passwordNotSetStatus)
        }
        val valid = withContext(Dispatchers.Default) {
            val chars = password.trim().toCharArray()
            try {
                PasswordHasher.verifyPassword(chars, storedHash)
            } finally {
                chars.fill('\u0000')
            }
        }
        return if (valid) {
            consecutiveFailedAttempts = 0
            lockoutUntilMillis = 0L
            _loggedInOfficer.value = role
            _messages.emit(strings.loginSuccessMessage)
            OfficerAuthResult.Success
        } else {
            consecutiveFailedAttempts++
            if (consecutiveFailedAttempts >= MAX_FAILED_ATTEMPTS) {
                lockoutUntilMillis = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                consecutiveFailedAttempts = 0
                OfficerAuthResult.Error(strings.loginLockedError)
            } else {
                OfficerAuthResult.Error(strings.wrongPasswordError)
            }
        }
    }

    suspend fun changeOfficerPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): OfficerAuthResult {
        val strings = MarathiBankingStrings
        val role = _loggedInOfficer.value
            ?: return OfficerAuthResult.Error(strings.officerLoginRequiredMessage)
        val trimmedNew = newPassword.trim()
        if (trimmedNew.length < MIN_PASSWORD_LENGTH) {
            return OfficerAuthResult.Error(strings.passwordTooShortError)
        }
        if (trimmedNew != confirmPassword.trim()) {
            return OfficerAuthResult.Error(strings.passwordMismatchError)
        }
        val storedHash = preferences.getOfficerPasswordHash(role)
            ?: return OfficerAuthResult.Error(strings.wrongPasswordError)
        val currentMatches = withContext(Dispatchers.Default) {
            val chars = currentPassword.trim().toCharArray()
            try {
                PasswordHasher.verifyPassword(chars, storedHash)
            } finally {
                chars.fill('\u0000')
            }
        }
        if (!currentMatches) {
            return OfficerAuthResult.Error(strings.wrongPasswordError)
        }
        val newHash = withContext(Dispatchers.Default) {
            val chars = trimmedNew.toCharArray()
            try {
                PasswordHasher.hashPassword(chars)
            } finally {
                chars.fill('\u0000')
            }
        }
        preferences.setOfficerPasswordHash(role, newHash)
        _messages.emit(strings.passwordChangedSuccess)
        return OfficerAuthResult.Success
    }

    fun logoutOfficer() {
        _loggedInOfficer.value = null
        viewModelScope.launch {
            _messages.emit(MarathiBankingStrings.logoutSuccessMessage)
        }
    }

    private fun requireOfficerAuthorized(): Boolean {
        if (_loggedInOfficer.value != null) return true
        viewModelScope.launch {
            _messages.emit(MarathiBankingStrings.officerLoginRequiredMessage)
        }
        return false
    }

    // --- Filters ---

    fun selectPeriod(period: PeriodFilter) {
        _selectedPeriod.value = period
    }

    fun selectCategoryFilter(type: TransactionType?) {
        _selectedCategory.value = type
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Open Member Action: Submit Loan Request (Approved only by President/Secretary) ---

    fun submitLoanRequest(
        memberId: String,
        requestedAmount: Double,
        interestRatePercent: Double,
        note: String = ""
    ) {
        val state = uiState.value
        val groupId = state.activeGroup?.id ?: return
        if (state.members.none { it.id == memberId }) return
        if (requestedAmount <= 0.0 || requestedAmount > 10_000_000.0) return
        val safeRate = interestRatePercent.coerceIn(0.0, 25.0)
        val safeNote = note.trim().take(120)
        viewModelScope.launch {
            val req = LoanRequestEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                memberId = memberId,
                requestedAmount = requestedAmount,
                interestRatePercent = safeRate,
                requestedAtMillis = System.currentTimeMillis(),
                status = LoanRequestEntity.STATUS_PENDING,
                note = safeNote
            )
            repository.saveLoanRequest(req)
            cloudSync.saveLoanRequest(req, state.activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.loanRequestSubmittedMsg)
        }
    }

    // --- Protected Data Mutations (President & Secretary Only) ---

    fun approveLoanRequest(requestId: String) {
        if (!requireOfficerAuthorized()) return
        val state = uiState.value
        val activeGroup = state.activeGroup ?: return
        val groupId = activeGroup.id
        val req = state.loanRequests.firstOrNull {
            it.id == requestId && it.status == LoanRequestEntity.STATUS_PENDING
        } ?: return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val loanId = UUID.randomUUID().toString()
            val ymKey = state.monthlyDashboard.yearMonthKey.ifBlank { yearMonthFromMillis(now) }
            val loan = LoanAccountEntity(
                id = loanId,
                groupId = groupId,
                memberId = req.memberId,
                principalAmount = req.requestedAmount,
                remainingPrincipal = req.requestedAmount,
                interestRatePercent = req.interestRatePercent,
                disbursedAtMillis = now,
                status = LoanAccountEntity.STATUS_ACTIVE,
                note = req.note
            )
            val tx = TransactionEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                memberId = req.memberId,
                type = TransactionType.LOAN_DISBURSED.name,
                amount = req.requestedAmount,
                dateMillis = now,
                note = req.note.ifBlank { "${formatRate(req.interestRatePercent)} कर्जवाटप (मागणी मंजूर)" },
                loanId = loanId,
                interestRatePercent = req.interestRatePercent,
                billingYearMonth = ymKey
            )
            val approvedReq = req.copy(status = LoanRequestEntity.STATUS_APPROVED)
            repository.saveLoanAccount(loan)
            repository.saveTransaction(tx)
            repository.saveLoanRequest(approvedReq)
            // Single syncVersion bump for the combined 3-doc approval operation
            cloudSync.saveLoanAccount(loan, null)
            cloudSync.saveTransaction(tx, null)
            cloudSync.saveLoanRequest(approvedReq, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.loanRequestApprovedMsg)
        }
    }

    fun rejectLoanRequest(requestId: String) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup
        viewModelScope.launch {
            repository.deleteLoanRequest(requestId)
            cloudSync.deleteLoanRequest(requestId, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.loanRequestRejectedMsg)
        }
    }

    fun disburseNewLoan(
        memberId: String,
        amount: Double,
        interestRatePercent: Double,
        dateMillis: Long,
        note: String
    ) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        val groupId = activeGroup.id
        if (amount <= 0.0) return
        val safeRate = interestRatePercent.coerceIn(0.0, 25.0)
        viewModelScope.launch {
            val loanId = UUID.randomUUID().toString()
            val ymKey = yearMonthFromMillis(dateMillis)
            val loan = LoanAccountEntity(
                id = loanId,
                groupId = groupId,
                memberId = memberId,
                principalAmount = amount,
                remainingPrincipal = amount,
                interestRatePercent = safeRate,
                disbursedAtMillis = dateMillis,
                status = LoanAccountEntity.STATUS_ACTIVE,
                note = note.trim().take(120)
            )
            val tx = TransactionEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                memberId = memberId,
                type = TransactionType.LOAN_DISBURSED.name,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim().ifBlank { "${formatRate(safeRate)} कर्जवाटप" },
                loanId = loanId,
                interestRatePercent = safeRate,
                billingYearMonth = ymKey
            )
            repository.saveLoanAccount(loan)
            repository.saveTransaction(tx)
            cloudSync.saveLoanAccount(loan, null)
            cloudSync.saveTransaction(tx, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.loanDisbursedSuccessMsg)
        }
    }

    fun recordMonthlySaving(
        memberId: String,
        savingAmount: Double,
        fineAmount: Double,
        dateMillis: Long = System.currentTimeMillis(),
        billingYearMonth: String = uiState.value.monthlyDashboard.yearMonthKey,
        note: String = ""
    ) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        val groupId = activeGroup.id
        if (savingAmount <= 0.0) return
        viewModelScope.launch {
            val ym = billingYearMonth.ifBlank { yearMonthFromMillis(dateMillis) }
            val savingTx = TransactionEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                memberId = memberId,
                type = TransactionType.MONTHLY_SAVING.name,
                amount = savingAmount,
                dateMillis = dateMillis,
                note = note.trim().ifBlank { "${formatMarathiMonthYearFromKey(ym)} बचत जमा" },
                billingYearMonth = ym
            )
            repository.saveTransaction(savingTx)
            if (fineAmount > 0.0) {
                val fineTx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    groupId = groupId,
                    memberId = memberId,
                    type = TransactionType.LATE_FEE.name,
                    amount = fineAmount,
                    dateMillis = dateMillis,
                    note = "${formatMarathiMonthYearFromKey(ym)} बचत विलंब दंड",
                    billingYearMonth = ym
                )
                repository.saveTransaction(fineTx)
                cloudSync.saveTransaction(savingTx, null)
                cloudSync.saveTransaction(fineTx, activeGroup)
                    .onSuccess { markLocalCloudWriteSuccess() }
                    .onFailure(::handleBackgroundSyncFailure)
            } else {
                cloudSync.saveTransaction(savingTx, activeGroup)
                    .onSuccess { markLocalCloudWriteSuccess() }
                    .onFailure(::handleBackgroundSyncFailure)
            }
            _messages.emit(MarathiBankingStrings.savingRecordedSuccessMsg)
        }
    }

    fun recordLoanEmiPayment(
        loanId: String,
        principalPaid: Double,
        interestPaid: Double,
        finePaid: Double,
        dateMillis: Long = System.currentTimeMillis(),
        billingYearMonth: String = uiState.value.monthlyDashboard.yearMonthKey,
        note: String = ""
    ) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        val groupId = activeGroup.id
        val safePrincipal = principalPaid.coerceAtLeast(0.0)
        val safeInterest = interestPaid.coerceAtLeast(0.0)
        val safeFine = finePaid.coerceAtLeast(0.0)
        if (safePrincipal + safeInterest + safeFine <= 0.0) return

        viewModelScope.launch {
            val loan = repository.getLoanAccountById(loanId) ?: return@launch
            val ym = billingYearMonth.ifBlank { yearMonthFromMillis(dateMillis) }
            val newRemaining = (loan.remainingPrincipal - safePrincipal).coerceAtLeast(0.0)
            val newStatus = if (newRemaining <= 0.01) {
                LoanAccountEntity.STATUS_CLOSED
            } else {
                LoanAccountEntity.STATUS_ACTIVE
            }
            val updatedLoan = loan.copy(
                remainingPrincipal = if (newRemaining <= 0.01) 0.0 else newRemaining,
                status = newStatus
            )
            repository.saveLoanAccount(updatedLoan)
            cloudSync.saveLoanAccount(updatedLoan, null)

            val rateLabel = formatRate(loan.interestRatePercent)
            val monthLabel = formatMarathiMonthYearFromKey(ym)

            if (safePrincipal > 0.0) {
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    groupId = groupId,
                    memberId = loan.memberId,
                    type = TransactionType.LOAN_REPAYMENT.name,
                    amount = safePrincipal,
                    dateMillis = dateMillis,
                    note = note.trim().ifBlank { "$monthLabel कर्जहप्ता ($rateLabel)" },
                    loanId = loan.id,
                    interestRatePercent = loan.interestRatePercent,
                    billingYearMonth = ym
                )
                repository.saveTransaction(tx)
                cloudSync.saveTransaction(tx, null)
            }
            if (safeInterest > 0.0) {
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    groupId = groupId,
                    memberId = loan.memberId,
                    type = TransactionType.LOAN_INTEREST.name,
                    amount = safeInterest,
                    dateMillis = dateMillis,
                    note = note.trim().ifBlank { "$monthLabel कर्ज व्याज ($rateLabel)" },
                    loanId = loan.id,
                    interestRatePercent = loan.interestRatePercent,
                    billingYearMonth = ym
                )
                repository.saveTransaction(tx)
                cloudSync.saveTransaction(tx, null)
            }
            if (safeFine > 0.0) {
                val tx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    groupId = groupId,
                    memberId = loan.memberId,
                    type = TransactionType.LATE_FEE.name,
                    amount = safeFine,
                    dateMillis = dateMillis,
                    note = "$monthLabel कर्जहप्ता विलंब दंड",
                    loanId = loan.id,
                    interestRatePercent = loan.interestRatePercent,
                    billingYearMonth = ym
                )
                repository.saveTransaction(tx)
                cloudSync.saveTransaction(tx, null)
            }
            cloudSync.bumpSyncVersion(activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.emiRecordedSuccessMsg)
        }
    }

    fun saveGroupNotice(title: String, content: String) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        val groupId = activeGroup.id
        val trimmedTitle = title.trim().take(100)
        val trimmedContent = content.trim().take(600)
        if (trimmedTitle.isEmpty() || trimmedContent.isEmpty()) return
        val roleLabel = _loggedInOfficer.value?.let { MarathiBankingStrings.officerRoleLabel(it) }.orEmpty()
        viewModelScope.launch {
            val notice = GroupNoticeEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                title = trimmedTitle,
                content = trimmedContent,
                createdAtMillis = System.currentTimeMillis(),
                createdByRole = roleLabel
            )
            repository.saveGroupNotice(notice)
            cloudSync.saveNotice(notice, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
            _messages.emit(MarathiBankingStrings.noticeSavedMsg)
        }
    }

    fun deleteGroupNotice(noticeId: String) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup
        viewModelScope.launch {
            repository.deleteGroupNotice(noticeId)
            cloudSync.deleteNotice(noticeId, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    fun updateGroupSettings(
        name: String,
        monthlySaving: Double,
        interestRate: Double,
        secondaryInterestRate: Double,
        dueDayOfMonth: Int,
        dailyFineAmount: Double,
        lateFee: Double,
        bankName: String
    ) {
        if (!requireOfficerAuthorized()) return
        val current = uiState.value.activeGroup ?: return
        val trimmed = name.trim().ifBlank { current.name }
        viewModelScope.launch {
            val updated = current.copy(
                name = trimmed,
                monthlySavingAmount = monthlySaving.coerceAtLeast(0.0),
                interestRatePercent = interestRate.coerceIn(0.0, 25.0),
                secondaryInterestRatePercent = secondaryInterestRate.coerceIn(0.0, 25.0),
                dueDayOfMonth = dueDayOfMonth.coerceIn(1, 28),
                dailyFineAmount = dailyFineAmount.coerceAtLeast(0.0),
                lateFeeAmount = lateFee.coerceAtLeast(0.0),
                bankName = bankName.trim()
            )
            repository.saveGroup(updated)
            cloudSync.saveGroup(updated)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    fun saveMember(
        existingId: String?,
        name: String,
        phone: String,
        role: MemberRole
    ) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        val groupId = activeGroup.id
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.members.firstOrNull { it.id == existingId }
            val entity = MemberEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                groupId = groupId,
                name = trimmed,
                phone = phone.trim(),
                role = role.name,
                joinedAt = existing?.joinedAt ?: System.currentTimeMillis()
            )
            repository.saveMember(entity)
            cloudSync.saveMember(entity, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    fun deleteMember(memberId: String) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup
        viewModelScope.launch {
            repository.deleteMember(memberId)
            cloudSync.deleteMember(memberId, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    fun saveTransaction(
        existingId: String?,
        memberId: String?,
        type: TransactionType,
        amount: Double,
        dateMillis: Long,
        note: String
    ) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup ?: return
        if (amount <= 0.0) return
        viewModelScope.launch {
            val existing = uiState.value.allGroupTransactions.firstOrNull { it.id == existingId }
            val ymKey = existing?.billingYearMonth ?: yearMonthFromMillis(dateMillis)
            var linkedLoanId = existing?.loanId
            var linkedRate = existing?.interestRatePercent

            // Keep LoanAccountEntity synchronized when a new Loan Disbursement is entered via generic form
            if (existingId == null && type == TransactionType.LOAN_DISBURSED && memberId != null) {
                val newLoanId = UUID.randomUUID().toString()
                linkedLoanId = newLoanId
                linkedRate = activeGroup.interestRatePercent
                val newLoan = LoanAccountEntity(
                    id = newLoanId,
                    groupId = activeGroup.id,
                    memberId = memberId,
                    principalAmount = amount,
                    remainingPrincipal = amount,
                    interestRatePercent = activeGroup.interestRatePercent,
                    disbursedAtMillis = dateMillis,
                    status = LoanAccountEntity.STATUS_ACTIVE,
                    note = note.trim()
                )
                repository.saveLoanAccount(newLoan)
                cloudSync.saveLoanAccount(newLoan, null)
            }

            val entity = TransactionEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                groupId = activeGroup.id,
                memberId = memberId,
                type = type.name,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                loanId = linkedLoanId,
                interestRatePercent = linkedRate,
                billingYearMonth = ymKey
            )
            repository.saveTransaction(entity)
            cloudSync.saveTransaction(entity, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    fun deleteTransaction(transactionId: String) {
        if (!requireOfficerAuthorized()) return
        val activeGroup = uiState.value.activeGroup
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
            cloudSync.deleteTransaction(transactionId, activeGroup)
                .onSuccess { markLocalCloudWriteSuccess() }
                .onFailure(::handleBackgroundSyncFailure)
        }
    }

    // --- Reports & Backup ---

    fun exportPdfToUri(context: Context, uri: Uri) {
        val state = uiState.value
        val group = state.activeGroup ?: return
        val strings = MarathiBankingStrings
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val logoBitmap = BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.maratha_seva_sangh_logo
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ReportGenerator.writePdfReport(
                            outputStream = out,
                            group = group,
                            periodLabel = state.monthlyDashboard.marathiMonthYearLabel.ifBlank {
                                strings.periodLabel(state.selectedPeriod)
                            },
                            summary = state.periodSummary,
                            members = state.memberFinancials,
                            transactions = state.periodTransactions,
                            memberNames = state.members.associate { it.id to it.name },
                            strings = strings,
                            logoBitmap = logoBitmap
                        )
                    } ?: error("Cannot open output stream")
                }
            }
            _messages.emit(if (result.isSuccess) strings.pdfExportSuccess else strings.operationFailed)
        }
    }

    fun generateShareablePdf(context: Context, onReady: (File) -> Unit) {
        val state = uiState.value
        val group = state.activeGroup ?: return
        val strings = MarathiBankingStrings
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                    val file = File(dir, "maratha_seva_sangh_bachat_gat_report.pdf")
                    val logoBitmap = BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.maratha_seva_sangh_logo
                    )
                    FileOutputStream(file).use { out ->
                        ReportGenerator.writePdfReport(
                            outputStream = out,
                            group = group,
                            periodLabel = state.monthlyDashboard.marathiMonthYearLabel.ifBlank {
                                strings.periodLabel(state.selectedPeriod)
                            },
                            summary = state.periodSummary,
                            members = state.memberFinancials,
                            transactions = state.periodTransactions,
                            memberNames = state.members.associate { it.id to it.name },
                            strings = strings,
                            logoBitmap = logoBitmap
                        )
                    }
                    file
                }
            }
            result.onSuccess(onReady)
                .onFailure { _messages.emit(strings.operationFailed) }
        }
    }

    fun exportExcelToUri(context: Context, uri: Uri) {
        val state = uiState.value
        val group = state.activeGroup ?: return
        val strings = MarathiBankingStrings
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val xml = ReportGenerator.generateExcelWorkbookXml(
                        group = group,
                        periodLabel = state.monthlyDashboard.marathiMonthYearLabel.ifBlank {
                            strings.periodLabel(state.selectedPeriod)
                        },
                        summary = state.periodSummary,
                        members = state.memberFinancials,
                        transactions = state.periodTransactions,
                        memberNames = state.members.associate { it.id to it.name },
                        strings = strings
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(xml.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }
            _messages.emit(if (result.isSuccess) strings.excelExportSuccess else strings.operationFailed)
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        val strings = MarathiBankingStrings
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }
            _messages.emit(if (result.isSuccess) strings.backupSuccess else strings.operationFailed)
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        if (!requireOfficerAuthorized()) return
        val strings = MarathiBankingStrings
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() } ?: error("Cannot read backup file")
                    repository.restoreBackupJson(raw).getOrThrow()
                }
            }
            result.onSuccess { payload ->
                val targetGroup = payload.groups.firstOrNull() ?: SavingGroupEntity(
                    id = SINGLE_GROUP_ID,
                    name = MarathiBankingStrings.defaultGroupName
                ).also { repository.saveGroup(it) }
                val nextVer = preferences.getCloudSyncStateForUid(currentUserId) + 1L
                cloudSync.uploadFullSnapshot(
                    group = targetGroup,
                    members = payload.members.filter { it.groupId == targetGroup.id },
                    transactions = payload.transactions.filter { it.groupId == targetGroup.id },
                    loanAccounts = payload.loanAccounts.filter { it.groupId == targetGroup.id },
                    loanRequests = payload.loanRequests.filter { it.groupId == targetGroup.id },
                    notices = payload.groupNotices.filter { it.groupId == targetGroup.id },
                    nextVersion = nextVer
                ).onSuccess { ver ->
                    preferences.updateCloudSyncState(currentUserId, ver)
                }.onFailure(::handleBackgroundSyncFailure)
                _messages.emit(strings.restoreSuccess)
            }.onFailure {
                _messages.emit(strings.operationFailed)
            }
        }
    }

    // --- Monthly Snapshot, Daily Fine, Multi-Rate Loans & Risk Engine ---

    private fun computeMonthlyDashboardSnapshot(
        group: SavingGroupEntity,
        members: List<MemberEntity>,
        memberFinancials: List<MemberFinancials>,
        allTx: List<TransactionEntity>,
        loanAccounts: List<LoanAccountEntity>,
        loanRequests: List<LoanRequestEntity>,
        overallSummary: PeriodSummary,
        year: Int,
        monthIndex: Int
    ): MonthlyDashboardSnapshot {
        val ymKey = formatYearMonthKey(year, monthIndex)
        val monthLabel = formatMarathiMonthYear(year, monthIndex)
        val memberMap = members.associateBy { it.id }
        val finMap = memberFinancials.associateBy { it.memberId }

        val monthTx = allTx.filter { tx ->
            (tx.billingYearMonth ?: yearMonthFromMillis(tx.dateMillis)) == ymKey
        }

        val daysLate = computeDaysLateForMonth(year, monthIndex, group.dueDayOfMonth)
        val autoFine = (daysLate * group.dailyFineAmount).coerceAtLeast(0.0)
        val dueDateLabel = formatDueDateForMonth(year, monthIndex, group.dueDayOfMonth)

        // Monthly Saving: Pending vs Paid
        val pendingSavings = mutableListOf<PendingSavingRow>()
        val paidSavings = mutableListOf<PaidSavingRow>()
        members.forEach { member ->
            val mMonthTx = monthTx.filter { it.memberId == member.id }
            val savingTx = mMonthTx.filter { parseTransactionType(it.type) == TransactionType.MONTHLY_SAVING }
            val savingFineTx = mMonthTx.filter {
                parseTransactionType(it.type) == TransactionType.LATE_FEE && it.loanId == null
            }
            if (savingTx.isNotEmpty()) {
                paidSavings += PaidSavingRow(
                    memberId = member.id,
                    memberName = member.name,
                    amountPaid = savingTx.sumOf { it.amount },
                    finePaid = savingFineTx.sumOf { it.amount },
                    dateMillis = savingTx.maxOf { it.dateMillis }
                )
            } else {
                pendingSavings += PendingSavingRow(
                    memberId = member.id,
                    memberName = member.name,
                    expectedAmount = group.monthlySavingAmount,
                    calculatedFine = autoFine,
                    daysLate = daysLate
                )
            }
        }

        // Active Loan Accounts (supports multiple loans at 1%, 2%, etc. per member)
        val activeLoansEntities = loanAccounts.filter {
            it.status == LoanAccountEntity.STATUS_ACTIVE && it.remainingPrincipal > 0.01
        }
        val activeLoanItems = activeLoansEntities.mapNotNull { loan ->
            val mName = memberMap[loan.memberId]?.name ?: return@mapNotNull null
            val expectedInt = ((loan.remainingPrincipal * loan.interestRatePercent) / 100.0).roundToInt().toDouble()
            ActiveLoanItem(
                loanId = loan.id,
                memberId = loan.memberId,
                memberName = mName,
                originalPrincipal = loan.principalAmount,
                remainingPrincipal = loan.remainingPrincipal,
                interestRatePercent = loan.interestRatePercent,
                expectedMonthlyInterest = expectedInt,
                disbursedAtMillis = loan.disbursedAtMillis,
                dueDateLabel = dueDateLabel
            )
        }.sortedWith(compareBy({ it.memberName }, { it.interestRatePercent }))

        // Monthly Loan EMI: Pending vs Paid
        val monthEndMillis = endOfMonthMillis(year, monthIndex)
        val pendingEmis = mutableListOf<PendingEmiRow>()
        val paidEmis = mutableListOf<PaidEmiRow>()

        val emiEligibleLoans = loanAccounts.filter { loan ->
            loan.disbursedAtMillis <= monthEndMillis &&
                (loan.status == LoanAccountEntity.STATUS_ACTIVE && loan.remainingPrincipal > 0.01 ||
                    monthTx.any { it.loanId == loan.id && (parseTransactionType(it.type) == TransactionType.LOAN_REPAYMENT || parseTransactionType(it.type) == TransactionType.LOAN_INTEREST) })
        }.sortedWith(compareBy({ memberMap[it.memberId]?.name.orEmpty() }, { it.interestRatePercent }))

        emiEligibleLoans.forEach { loan ->
            val mName = memberMap[loan.memberId]?.name ?: return@forEach
            val lMonthTx = monthTx.filter { it.loanId == loan.id }
            val repaySum = lMonthTx.filter { parseTransactionType(it.type) == TransactionType.LOAN_REPAYMENT }.sumOf { it.amount }
            val intSum = lMonthTx.filter { parseTransactionType(it.type) == TransactionType.LOAN_INTEREST }.sumOf { it.amount }
            val fineSum = lMonthTx.filter { parseTransactionType(it.type) == TransactionType.LATE_FEE }.sumOf { it.amount }
            if (repaySum > 0.0 || intSum > 0.0) {
                paidEmis += PaidEmiRow(
                    loanId = loan.id,
                    memberId = loan.memberId,
                    memberName = mName,
                    principalPaid = repaySum,
                    interestPaid = intSum,
                    finePaid = fineSum,
                    interestRatePercent = loan.interestRatePercent,
                    dateMillis = lMonthTx.maxOf { it.dateMillis }
                )
            } else if (loan.remainingPrincipal > 0.01) {
                val expectedInt = ((loan.remainingPrincipal * loan.interestRatePercent) / 100.0).roundToInt().toDouble()
                pendingEmis += PendingEmiRow(
                    loanId = loan.id,
                    memberId = loan.memberId,
                    memberName = mName,
                    remainingLoan = loan.remainingPrincipal,
                    interestRatePercent = loan.interestRatePercent,
                    expectedInterest = expectedInt,
                    calculatedFine = autoFine,
                    daysLate = daysLate
                )
            }
        }

        // Monthly summary tiles
        val monthlyDisbursedTx = monthTx.filter { parseTransactionType(it.type) == TransactionType.LOAN_DISBURSED }
        val monthlyExpenseTx = monthTx.filter { parseTransactionType(it.type) == TransactionType.OTHER_EXPENSE }
        val monthlyIncomeTx = monthTx.filter { parseTransactionType(it.type) == TransactionType.OTHER_INCOME }

        // Group corpus & per-member share
        val totalActiveLoansAmt = if (activeLoanItems.isNotEmpty()) {
            activeLoanItems.sumOf { it.remainingPrincipal }
        } else {
            overallSummary.outstandingLoans
        }
        val availableBalance = overallSummary.totalLiquidFunds
        val totalCorpus = availableBalance + totalActiveLoansAmt
        val perMemberShare = if (members.isNotEmpty()) totalCorpus / members.size else 0.0

        // Pending Loan Requests
        val pendingRequests = loanRequests
            .filter { it.status == LoanRequestEntity.STATUS_PENDING }
            .mapNotNull { req ->
                val mName = memberMap[req.memberId]?.name ?: return@mapNotNull null
                PendingLoanRequestItem(
                    requestId = req.id,
                    memberId = req.memberId,
                    memberName = mName,
                    requestedAmount = req.requestedAmount,
                    interestRatePercent = req.interestRatePercent,
                    requestedAtMillis = req.requestedAtMillis,
                    note = req.note
                )
            }

        // Loan Risk Meter per Member (vs Per-Member Share)
        val riskRows = members.map { member ->
            val fromAccounts = activeLoanItems
                .filter { it.memberId == member.id }
                .sumOf { it.remainingPrincipal }
            val memberLoan = if (fromAccounts > 0.0) {
                fromAccounts
            } else {
                finMap[member.id]?.activeLoanBalance ?: 0.0
            }
            val percent = if (perMemberShare > 0.0) {
                (memberLoan / perMemberShare) * 100.0
            } else if (memberLoan > 0.0) {
                100.0
            } else {
                0.0
            }
            val level = when {
                percent > 100.0 -> LoanRiskLevel.HIGH
                percent > 80.0 -> LoanRiskLevel.MODERATE
                else -> LoanRiskLevel.NONE
            }
            MemberLoanRiskRow(
                memberId = member.id,
                memberName = member.name,
                totalActiveLoan = memberLoan,
                riskPercent = percent,
                riskLevel = level
            )
        }

        return MonthlyDashboardSnapshot(
            year = year,
            monthIndex = monthIndex,
            yearMonthKey = ymKey,
            marathiMonthYearLabel = monthLabel,
            totalGroupCorpus = totalCorpus,
            perMemberShare = perMemberShare,
            availableBalance = availableBalance,
            totalActiveLoansAmount = totalActiveLoansAmt,
            activeLoansCount = activeLoanItems.size,
            monthlyDisbursedAmount = monthlyDisbursedTx.sumOf { it.amount },
            monthlyDisbursedCount = monthlyDisbursedTx.size,
            monthlyExpenseAmount = monthlyExpenseTx.sumOf { it.amount },
            monthlyExpenseCount = monthlyExpenseTx.size,
            monthlyIncomeAmount = monthlyIncomeTx.sumOf { it.amount },
            monthlyIncomeCount = monthlyIncomeTx.size,
            pendingSavings = pendingSavings,
            paidSavings = paidSavings,
            pendingEmis = pendingEmis,
            paidEmis = paidEmis,
            allActiveLoans = activeLoanItems,
            pendingLoanRequests = pendingRequests,
            riskRows = riskRows
        )
    }

    private fun computeDaysLateForMonth(year: Int, monthIndex: Int, dueDay: Int): Int {
        val safeDueDay = dueDay.coerceIn(1, 28)
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val due = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex)
            set(Calendar.DAY_OF_MONTH, safeDueDay)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = today.timeInMillis - due.timeInMillis
        if (diffMillis <= 0L) return 0
        val days = (diffMillis / 86_400_000L).toInt()
        return days.coerceIn(0, 365)
    }

    private fun endOfMonthMillis(year: Int, monthIndex: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIndex)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    private fun computeSummary(transactions: List<TransactionEntity>): PeriodSummary {
        var savings = 0.0
        var loansDisbursed = 0.0
        var loanRepayments = 0.0
        var interestEarned = 0.0
        var lateFees = 0.0
        var bankDeposits = 0.0
        var bankWithdrawals = 0.0
        var otherExpenses = 0.0
        var otherIncome = 0.0

        transactions.forEach { tx ->
            when (parseTransactionType(tx.type)) {
                TransactionType.MONTHLY_SAVING -> savings += tx.amount
                TransactionType.LOAN_DISBURSED -> loansDisbursed += tx.amount
                TransactionType.LOAN_REPAYMENT -> loanRepayments += tx.amount
                TransactionType.LOAN_INTEREST -> interestEarned += tx.amount
                TransactionType.LATE_FEE -> lateFees += tx.amount
                TransactionType.BANK_DEPOSIT -> bankDeposits += tx.amount
                TransactionType.BANK_WITHDRAWAL -> bankWithdrawals += tx.amount
                TransactionType.OTHER_EXPENSE -> otherExpenses += tx.amount
                TransactionType.OTHER_INCOME -> otherIncome += tx.amount
            }
        }
        return PeriodSummary(
            totalSavings = savings,
            totalLoansDisbursed = loansDisbursed,
            totalLoanRepayments = loanRepayments,
            totalInterestEarned = interestEarned,
            totalLateFees = lateFees,
            totalBankDeposits = bankDeposits,
            totalBankWithdrawals = bankWithdrawals,
            totalOtherExpenses = otherExpenses,
            totalOtherIncome = otherIncome,
            transactionCount = transactions.size
        )
    }

    private fun periodStartMillis(period: PeriodFilter): Long? {
        if (period == PeriodFilter.ALL_TIME) return null
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (period) {
            PeriodFilter.THIS_MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
            PeriodFilter.LAST_3_MONTHS -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, -2)
            }
            PeriodFilter.THIS_YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
            PeriodFilter.ALL_TIME -> return null
        }
        return cal.timeInMillis
    }

    private data class GroupLedgerData(
        val group: SavingGroupEntity?,
        val members: List<MemberEntity>,
        val transactions: List<TransactionEntity>,
        val loanAccounts: List<LoanAccountEntity>,
        val loanRequests: List<LoanRequestEntity>
    )

    private data class FilterParams(
        val period: PeriodFilter,
        val category: TransactionType?,
        val query: String,
        val year: Int,
        val monthIndex: Int,
        val selectedMemberForLoanViewId: String?
    )

    private data class CloudStatusSnapshot(
        val isSyncing: Boolean,
        val syncVersion: Long,
        val lastSyncedMillis: Long,
        val error: String?
    )

    private data class AuthAndNoticesSnapshot(
        val loggedInOfficer: OfficerRole?,
        val hasPresidentPassword: Boolean,
        val hasSecretaryPassword: Boolean,
        val notices: List<GroupNoticeEntity>,
        val cloudStatus: CloudStatusSnapshot
    )

    companion object {
        const val SINGLE_GROUP_ID = "maratha_seva_sangh_majalgaon"
        private const val MIN_PASSWORD_LENGTH = 4
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
        private const val MANUAL_SYNC_COOLDOWN_MS = 30_000L

        private val MARATHI_MONTHS = listOf(
            "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
            "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
        )

        fun formatYearMonthKey(year: Int, monthIndex: Int): String =
            String.format(Locale.US, "%04d-%02d", year, (monthIndex + 1).coerceIn(1, 12))

        fun yearMonthFromMillis(millis: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return formatYearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        }

        fun formatMarathiMonthYear(year: Int, monthIndex: Int): String {
            val mName = MARATHI_MONTHS.getOrElse(monthIndex.coerceIn(0, 11)) { "जानेवारी" }
            return "$mName $year"
        }

        fun formatMarathiMonthYearFromKey(yearMonthKey: String): String {
            val parts = yearMonthKey.split("-")
            if (parts.size != 2) return yearMonthKey
            val y = parts[0].toIntOrNull() ?: return yearMonthKey
            val m = (parts[1].toIntOrNull() ?: 1) - 1
            return formatMarathiMonthYear(y, m)
        }

        fun formatDueDateForMonth(year: Int, monthIndex: Int, dueDay: Int): String {
            val safeDay = dueDay.coerceIn(1, 28)
            return String.format(Locale.US, "%02d-%02d-%04d", safeDay, monthIndex + 1, year)
        }

        fun formatRate(rate: Double): String {
            return if (rate % 1.0 == 0.0) "${rate.toInt()}%" else "$rate%"
        }

        fun parseTransactionType(raw: String): TransactionType =
            runCatching { TransactionType.valueOf(raw) }.getOrDefault(TransactionType.MONTHLY_SAVING)

        fun parseMemberRole(raw: String): MemberRole =
            runCatching { MemberRole.valueOf(raw) }.getOrDefault(MemberRole.MEMBER)

        fun factory(
            repository: BachatGatRepository,
            preferences: UserPreferencesRepository,
            cloudSync: FirestoreCloudSyncRepository,
            currentUserId: String,
            currentUserEmail: String?,
            currentUserDisplayName: String?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BachatGatViewModel(
                    repository = repository,
                    preferences = preferences,
                    cloudSync = cloudSync,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserDisplayName = currentUserDisplayName
                ) as T
            }
        }
    }
}
