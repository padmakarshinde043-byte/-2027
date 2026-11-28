package com.bachatgat.app.ui.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bachatgat.app.R
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.MemberEntity
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.AppLanguage
import com.bachatgat.app.data.model.MemberFinancials
import com.bachatgat.app.data.model.MemberRole
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.PeriodSummary
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.data.preferences.UserPreferencesRepository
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
import java.util.UUID

data class BachatGatUiState(
    val isLoading: Boolean = true,
    val activeGroup: SavingGroupEntity? = null,
    val members: List<MemberEntity> = emptyList(),
    val memberFinancials: List<MemberFinancials> = emptyList(),
    val allGroupTransactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val periodSummary: PeriodSummary = PeriodSummary(),
    val overallSummary: PeriodSummary = PeriodSummary(),
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val selectedCategoryFilter: TransactionType? = null,
    val searchQuery: String = "",
    val language: AppLanguage = AppLanguage.MARATHI,
    val loggedInOfficer: OfficerRole? = null,
    val hasPresidentPassword: Boolean = false,
    val hasSecretaryPassword: Boolean = false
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
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(PeriodFilter.THIS_MONTH)
    private val _selectedCategory = MutableStateFlow<TransactionType?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _loggedInOfficer = MutableStateFlow<OfficerRole?>(null)

    private var consecutiveFailedAttempts = 0
    private var lockoutUntilMillis = 0L

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val existingGroups = repository.allGroups.first()
            if (existingGroups.isEmpty()) {
                val defaultGroup = SavingGroupEntity(
                    id = SINGLE_GROUP_ID,
                    name = MarathiBankingStrings.defaultGroupName,
                    monthlySavingAmount = 500.0,
                    interestRatePercent = 2.0,
                    lateFeeAmount = 50.0,
                    bankName = ""
                )
                repository.saveGroup(defaultGroup)
                preferences.setSelectedGroupId(defaultGroup.id)
            }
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

    private val authStateFlow = combine(
        _loggedInOfficer,
        preferences.hasPresidentPassword,
        preferences.hasSecretaryPassword
    ) { officer, hasPres, hasSec ->
        OfficerAuthSnapshot(officer, hasPres, hasSec)
    }

    private val filtersFlow = combine(
        _selectedPeriod,
        _selectedCategory,
        _searchQuery
    ) { period, category, query ->
        FilterParams(period, category, query)
    }

    val uiState: StateFlow<BachatGatUiState> = combine(
        activeGroupFlow,
        membersFlow,
        transactionsFlow,
        filtersFlow,
        authStateFlow
    ) { activeGroup, members, allTx, filters, auth ->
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

        BachatGatUiState(
            isLoading = activeGroup == null,
            activeGroup = activeGroup,
            members = members,
            memberFinancials = memberFinancials,
            allGroupTransactions = allTx,
            periodTransactions = periodTx,
            filteredTransactions = filteredTx,
            periodSummary = computeSummary(periodTx),
            overallSummary = computeSummary(allTx),
            selectedPeriod = filters.period,
            selectedCategoryFilter = filters.category,
            searchQuery = filters.query,
            language = AppLanguage.MARATHI,
            loggedInOfficer = auth.loggedInOfficer,
            hasPresidentPassword = auth.hasPresidentPassword,
            hasSecretaryPassword = auth.hasSecretaryPassword
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BachatGatUiState()
    )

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
        if (uiState.value.canEdit) return true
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

    // --- Protected Data Mutations (President & Secretary Only) ---

    fun updateGroupSettings(
        name: String,
        monthlySaving: Double,
        interestRate: Double,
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
                interestRatePercent = interestRate.coerceAtLeast(0.0),
                lateFeeAmount = lateFee.coerceAtLeast(0.0),
                bankName = bankName.trim()
            )
            repository.saveGroup(updated)
        }
    }

    fun saveMember(
        existingId: String?,
        name: String,
        phone: String,
        role: MemberRole
    ) {
        if (!requireOfficerAuthorized()) return
        val groupId = uiState.value.activeGroup?.id ?: return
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
        }
    }

    fun deleteMember(memberId: String) {
        if (!requireOfficerAuthorized()) return
        viewModelScope.launch {
            repository.deleteMember(memberId)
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
        val groupId = uiState.value.activeGroup?.id ?: return
        if (amount <= 0.0) return
        viewModelScope.launch {
            val existing = uiState.value.allGroupTransactions.firstOrNull { it.id == existingId }
            val entity = TransactionEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                groupId = groupId,
                memberId = memberId,
                type = type.name,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            repository.saveTransaction(entity)
        }
    }

    fun deleteTransaction(transactionId: String) {
        if (!requireOfficerAuthorized()) return
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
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
                            periodLabel = strings.periodLabel(state.selectedPeriod),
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
                            periodLabel = strings.periodLabel(state.selectedPeriod),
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
                        periodLabel = strings.periodLabel(state.selectedPeriod),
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
                if (payload.groups.isEmpty()) {
                    repository.saveGroup(
                        SavingGroupEntity(
                            id = SINGLE_GROUP_ID,
                            name = MarathiBankingStrings.defaultGroupName
                        )
                    )
                }
                _messages.emit(strings.restoreSuccess)
            }.onFailure {
                _messages.emit(strings.operationFailed)
            }
        }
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

    private data class FilterParams(
        val period: PeriodFilter,
        val category: TransactionType?,
        val query: String
    )

    private data class OfficerAuthSnapshot(
        val loggedInOfficer: OfficerRole?,
        val hasPresidentPassword: Boolean,
        val hasSecretaryPassword: Boolean
    )

    companion object {
        const val SINGLE_GROUP_ID = "maratha_seva_sangh_majalgaon"
        private const val MIN_PASSWORD_LENGTH = 4
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L

        fun parseTransactionType(raw: String): TransactionType =
            runCatching { TransactionType.valueOf(raw) }.getOrDefault(TransactionType.MONTHLY_SAVING)

        fun parseMemberRole(raw: String): MemberRole =
            runCatching { MemberRole.valueOf(raw) }.getOrDefault(MemberRole.MEMBER)

        fun factory(
            repository: BachatGatRepository,
            preferences: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BachatGatViewModel(repository, preferences) as T
            }
        }
    }
}
