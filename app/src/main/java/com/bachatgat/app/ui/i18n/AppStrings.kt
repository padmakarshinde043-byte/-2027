package com.bachatgat.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.bachatgat.app.data.model.AppLanguage
import com.bachatgat.app.data.model.MemberRole
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.TransactionType

data class AppStrings(
    val appTitle: String,
    val organizationName: String,
    val splashMotto: String,
    val defaultGroupName: String,
    // Tabs
    val summaryTab: String,
    val transactionsTab: String,
    val membersTab: String,
    val toolsTab: String,
    // Periods
    val thisMonth: String,
    val last3Months: String,
    val thisYear: String,
    val allTime: String,
    // Summary Metrics
    val financialSummary: String,
    val totalCorpus: String,
    val cashInHand: String,
    val bankBalance: String,
    val outstandingLoans: String,
    val monthlySavings: String,
    val loansDisbursed: String,
    val loanRepayments: String,
    val interestEarned: String,
    val lateFees: String,
    val bankDeposits: String,
    val bankWithdrawals: String,
    val otherExpenses: String,
    val otherIncome: String,
    val cashFlowBreakdown: String,
    val inflow: String,
    val outflow: String,
    val recentTransactions: String,
    val viewAll: String,
    // Actions
    val addTransaction: String,
    val editTransaction: String,
    val addMember: String,
    val editMember: String,
    val editGroupSettings: String,
    val delete: String,
    val save: String,
    val cancel: String,
    val confirmDeleteTitle: String,
    val confirmDeleteMemberMessage: String,
    val confirmDeleteTransactionMessage: String,
    // Empty states
    val noTransactionsYet: String,
    val noTransactionsHint: String,
    val noMembersYet: String,
    val noMembersHint: String,
    // Form labels
    val groupName: String,
    val monthlySavingDefault: String,
    val interestRateDefault: String,
    val lateFeeDefault: String,
    val bankNameOptional: String,
    val memberName: String,
    val phone: String,
    val role: String,
    val selectMember: String,
    val noMemberSelected: String,
    val category: String,
    val amount: String,
    val date: String,
    val note: String,
    val noteHint: String,
    val searchPlaceholder: String,
    val allCategories: String,
    // Member details
    val totalSavings: String,
    val activeLoan: String,
    val interestPaid: String,
    val memberPassbook: String,
    val memberTransactions: String,
    val recordForMember: String,
    // Roles
    val rolePresident: String,
    val roleSecretary: String,
    val roleTreasurer: String,
    val roleMember: String,
    // Settings & Reports
    val groupSettingsSection: String,
    val groupSettingsSubtitle: String,
    val reportsSection: String,
    val reportsSubtitle: String,
    val exportPdf: String,
    val exportPdfShort: String,
    val exportExcel: String,
    val exportExcelShort: String,
    val sharePdf: String,
    val backupSection: String,
    val backupSubtitle: String,
    val backupData: String,
    val restoreData: String,
    // Report labels
    val reportStatementTitle: String,
    val generatedOn: String,
    val memberAndNote: String,
    val metric: String,
    val direction: String,
    // Status messages
    val pdfExportSuccess: String,
    val excelExportSuccess: String,
    val backupSuccess: String,
    val restoreSuccess: String,
    val operationFailed: String,
    val invalidAmountError: String,
    val requiredFieldError: String,
    val membersCountSuffix: String,
    val entriesCountSuffix: String,
    // पदाधिकारी लॉगिन व सुरक्षा
    val officerLoginButton: String,
    val officerLoginTitle: String,
    val officerSetupPasswordTitle: String,
    val officerRoleSelectLabel: String,
    val officerSectionTitle: String,
    val officerSectionSubtitle: String,
    val officerPermissionBannerTitle: String,
    val officerPermissionBannerBody: String,
    val officerReadOnlyHint: String,
    val passwordLabel: String,
    val currentPasswordLabel: String,
    val newPasswordLabel: String,
    val confirmPasswordLabel: String,
    val passwordRuleHint: String,
    val passwordSetupHint: String,
    val passwordSetStatus: String,
    val passwordNotSetStatus: String,
    val createPasswordAction: String,
    val loginAction: String,
    val logoutAction: String,
    val changePasswordAction: String,
    val officerAccountTitle: String,
    val loggedInAsPrefix: String,
    val passwordTooShortError: String,
    val passwordMismatchError: String,
    val wrongPasswordError: String,
    val loginLockedError: String,
    val officerLoginRequiredMessage: String,
    val passwordCreatedSuccess: String,
    val passwordChangedSuccess: String,
    val loginSuccessMessage: String,
    val logoutSuccessMessage: String
) {
    fun officerRoleLabel(role: OfficerRole): String = when (role) {
        OfficerRole.PRESIDENT -> rolePresident
        OfficerRole.SECRETARY -> roleSecretary
    }
    fun transactionTypeLabel(type: TransactionType): String = when (type) {
        TransactionType.MONTHLY_SAVING -> monthlySavings
        TransactionType.LOAN_DISBURSED -> loansDisbursed
        TransactionType.LOAN_REPAYMENT -> loanRepayments
        TransactionType.LOAN_INTEREST -> interestEarned
        TransactionType.LATE_FEE -> lateFees
        TransactionType.BANK_DEPOSIT -> bankDeposits
        TransactionType.BANK_WITHDRAWAL -> bankWithdrawals
        TransactionType.OTHER_EXPENSE -> otherExpenses
        TransactionType.OTHER_INCOME -> otherIncome
    }

    fun periodLabel(period: PeriodFilter): String = when (period) {
        PeriodFilter.THIS_MONTH -> thisMonth
        PeriodFilter.LAST_3_MONTHS -> last3Months
        PeriodFilter.THIS_YEAR -> thisYear
        PeriodFilter.ALL_TIME -> allTime
    }

    fun roleLabel(role: MemberRole): String = when (role) {
        MemberRole.PRESIDENT -> rolePresident
        MemberRole.SECRETARY -> roleSecretary
        MemberRole.TREASURER -> roleTreasurer
        MemberRole.MEMBER -> roleMember
    }
}

/**
 * Standard Maharashtra Cooperative Banking (सहकार व बँकिंग) Marathi terminology
 * dedicated exclusively to Maratha Seva Sangh Bachat Gat, Majalgaon.
 */
val MarathiBankingStrings = AppStrings(
    appTitle = "मराठा सेवा संघ बचत गट, माजलगाव",
    organizationName = "मराठा सेवा संघ बचत गट, माजलगाव",
    splashMotto = "बहुजन हिताय, बहुजन सुखाय",
    defaultGroupName = "मराठा सेवा संघ बचत गट, माजलगाव",
    // मुख्य विभाग
    summaryTab = "गोषवारा",
    transactionsTab = "रोजकीर्द",
    membersTab = "सभासद खाते",
    toolsTab = "अहवाल व नियम",
    // कालावधी
    thisMonth = "चालू महिना",
    last3Months = "तिमाही",
    thisYear = "आर्थिक वर्ष",
    allTime = "आजअखेर",
    // आर्थिक विवरण व ताळेबंद संज्ञा
    financialSummary = "आर्थिक गोषवारा",
    totalCorpus = "एकूण संचित निधी",
    cashInHand = "हाती शिल्लक",
    bankBalance = "बँक शिल्लक",
    outstandingLoans = "येणे कर्ज शिल्लक",
    monthlySavings = "मासिक वर्गणी जमा",
    loansDisbursed = "कर्ज वितरण",
    loanRepayments = "कर्ज हप्ता वसुली",
    interestEarned = "व्याज वसुली",
    lateFees = "दंडनीय आकार",
    bankDeposits = "बँक भरणा",
    bankWithdrawals = "बँकेतून रक्कम काढणे",
    otherExpenses = "प्रशासकीय व इतर खर्च",
    otherIncome = "संकीर्ण उत्पन्न",
    cashFlowBreakdown = "कालावधीतील जमा-नावे तपशील",
    inflow = "एकूण जमा",
    outflow = "एकूण नावे",
    recentTransactions = "अलीकडील नोंदी",
    viewAll = "संपूर्ण रोजकीर्द",
    // कृती
    addTransaction = "नोंद करा",
    editTransaction = "नोंद दुरुस्ती",
    addMember = "नवीन सभासद",
    editMember = "सभासद माहिती दुरुस्ती",
    editGroupSettings = "नियम व तपशील बदला",
    delete = "रद्द / हटवा",
    save = "जतन करा",
    cancel = "रद्द करा",
    confirmDeleteTitle = "खात्री करा",
    confirmDeleteMemberMessage = "हा सभासद खात्यातून कमी करायचा का? मागील रोजकीर्द नोंदी सुरक्षित राहतील.",
    confirmDeleteTransactionMessage = "ही आर्थिक नोंद रोजकीर्दीतून कायमची हटवायची का?",
    // रिक्त अवस्था
    noTransactionsYet = "या कालावधीत कोणतीही नोंद नाही",
    noTransactionsHint = "वर्गणी, कर्ज वितरण, वसुली, बँक भरणा किंवा खर्च नोंदवण्यासाठी 'नोंद करा' बटण वापरा.",
    noMembersYet = "अद्याप सभासद नोंदवलेले नाहीत",
    noMembersHint = "प्रत्येक सभासदाचे वैयक्तिक पासबुक व येणे कर्ज शिल्लक पाहण्यासाठी सभासद जोडा.",
    // अर्ज व तपशील संज्ञा
    groupName = "बचत गटाचे नाव",
    monthlySavingDefault = "मासिक वर्गणी दर (₹)",
    interestRateDefault = "मासिक व्याजदर (%)",
    lateFeeDefault = "विलंब दंड आकार (₹)",
    bankNameOptional = "संलग्न बँकेचे नाव (ऐच्छिक)",
    memberName = "सभासदाचे पूर्ण नाव",
    phone = "भ्रमणध्वनी क्रमांक",
    role = "पदनाम",
    selectMember = "सभासद खाते निवडा",
    noMemberSelected = "गट खाते (थेट गटाचा व्यवहार)",
    category = "खाते शीर्ष / प्रकार",
    amount = "रक्कम (₹)",
    date = "व्यवहार दिनांक",
    note = "तपशील / पावती क्रमांक",
    noteHint = "उदा., मासिक हप्ता पावती क्र. १०२, बँक चलन",
    searchPlaceholder = "सभासदाचे नाव किंवा तपशील शोधा...",
    allCategories = "सर्व नोंदी",
    // सभासद पासबुक
    totalSavings = "संचित बचत",
    activeLoan = "बाकी कर्ज मुद्दल",
    interestPaid = "भरलेले व्याज",
    memberPassbook = "सभासद पासबुक",
    memberTransactions = "खाते उतारा",
    recordForMember = "नोंद करा",
    // पदाधिकारी
    rolePresident = "अध्यक्ष",
    roleSecretary = "सचिव",
    roleTreasurer = "खजिनदार",
    roleMember = "सभासद",
    // गट नियम व अहवाल
    groupSettingsSection = "गट नियम व बँक तपशील",
    groupSettingsSubtitle = "मासिक वर्गणी दर, व्याजदर, विलंब दंड आणि संलग्न बँकेची माहिती अद्ययावत करा.",
    reportsSection = "आर्थिक अहवाल व उतारे",
    reportsSubtitle = "निवडलेल्या कालावधीतील प्रमाणित खाते उतारा व आर्थिक पत्रक तयार करा.",
    exportPdf = "पीडीएफ उतारा जतन करा",
    exportPdfShort = "पीडीएफ उतारा",
    exportExcel = "एक्सेल पत्रक जतन करा",
    exportExcelShort = "एक्सेल पत्रक",
    sharePdf = "पीडीएफ पाठवा",
    backupSection = "माहिती सुरक्षितता व पुनर्प्राप्ती",
    backupSubtitle = "गटाची सर्व सभासद खाती व रोजकीर्द नोंदींची सुरक्षित प्रत मोबाईलवर जतन करा.",
    backupData = "बॅकअप जतन करा",
    restoreData = "बॅकअप पुनर्प्राप्त करा",
    // अहवाल शीर्षके
    reportStatementTitle = "मराठा सेवा संघ बचत गट, माजलगाव • खाते उतारा",
    generatedOn = "अहवाल दिनांक",
    memberAndNote = "सभासद / तपशील",
    metric = "आर्थिक बाब",
    direction = "जमा / नावे",
    // संदेश
    pdfExportSuccess = "पीडीएफ खाते उतारा यशस्वीरित्या जतन झाला.",
    excelExportSuccess = "एक्सेल आर्थिक पत्रक यशस्वीरित्या जतन झाले.",
    backupSuccess = "माहितीचा सुरक्षित बॅकअप यशस्वीरित्या जतन झाला.",
    restoreSuccess = "बॅकअपमधून सर्व माहिती यशस्वीरित्या पुनर्प्राप्त झाली.",
    operationFailed = "क्रिया पूर्ण होऊ शकली नाही. कृपया पुन्हा प्रयत्न करा.",
    invalidAmountError = "कृपया शून्यापेक्षा मोठी योग्य रक्कम प्रविष्ट करा.",
    requiredFieldError = "ही माहिती भरणे आवश्यक आहे.",
    membersCountSuffix = "सभासद",
    entriesCountSuffix = "नोंदी",
    // पदाधिकारी लॉगिन व सुरक्षा
    officerLoginButton = "पदाधिकारी लॉगिन",
    officerLoginTitle = "पदाधिकारी प्रवेश (लॉगिन)",
    officerSetupPasswordTitle = "पदाधिकारी पासवर्ड तयार करा",
    officerRoleSelectLabel = "पदनाम निवडा (अधिकृत प्रवेश)",
    officerSectionTitle = "पदाधिकारी सुरक्षा व प्रवेश नियंत्रण",
    officerSectionSubtitle = "सभासद माहिती नोंदणी व खात्यातील बदल करण्याचा अधिकार केवळ अध्यक्ष व सचिव यांनाच आहे.",
    officerPermissionBannerTitle = "मर्यादित अधिकार (फक्त पाहण्यासाठी)",
    officerPermissionBannerBody = "सभासद माहिती भरण्याचा किंवा बदलण्याचा अधिकार फक्त अध्यक्ष आणि सचिव यांनाच आहे. कृपया लॉगिन करा.",
    officerReadOnlyHint = "केवळ अध्यक्ष व सचिव बदल करू शकतात",
    passwordLabel = "पासवर्ड प्रविष्ट करा",
    currentPasswordLabel = "सध्याचा पासवर्ड",
    newPasswordLabel = "नवीन पासवर्ड",
    confirmPasswordLabel = "पासवर्डची पुष्टी करा",
    passwordRuleHint = "किमान ४ अक्षरे किंवा अंक आवश्यक आहेत.",
    passwordSetupHint = "या पदनामासाठी अद्याप पासवर्ड तयार केलेला नाही. खाली नवीन पासवर्ड सेट करा.",
    passwordSetStatus = "पासवर्ड तयार आहे",
    passwordNotSetStatus = "पासवर्ड सेट करावा",
    createPasswordAction = "पासवर्ड जतन करा व प्रवेश घ्या",
    loginAction = "प्रवेश करा",
    logoutAction = "बाहेर पडा (लॉगआउट)",
    changePasswordAction = "पासवर्ड बदला",
    officerAccountTitle = "पदाधिकारी खाते",
    loggedInAsPrefix = "अधिकृत प्रवेश:",
    passwordTooShortError = "पासवर्ड किमान ४ अक्षरे किंवा अंकांचा असावा.",
    passwordMismatchError = "दोन्ही पासवर्ड जुळत नाहीत.",
    wrongPasswordError = "प्रविष्ट केलेला पासवर्ड चुकीचा आहे.",
    loginLockedError = "अनेक चुकीचे प्रयत्न झाले आहेत. कृपया ३० सेकंदांनी पुन्हा प्रयत्न करा.",
    officerLoginRequiredMessage = "ही कृती करण्यासाठी अध्यक्ष किंवा सचिव लॉगिन आवश्यक आहे.",
    passwordCreatedSuccess = "पासवर्ड यशस्वीरित्या तयार झाला आणि प्रवेश मिळाला.",
    passwordChangedSuccess = "पासवर्ड यशस्वीरित्या बदलला गेला.",
    loginSuccessMessage = "पदाधिकारी प्रवेश यशस्वी झाला.",
    logoutSuccessMessage = "तुम्ही सुरक्षितपणे बाहेर पडला आहात."
)

fun stringsForLanguage(@Suppress("UNUSED_PARAMETER") language: AppLanguage): AppStrings =
    MarathiBankingStrings

val LocalAppStrings = staticCompositionLocalOf { MarathiBankingStrings }
