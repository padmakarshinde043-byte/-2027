package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.model.BatchMemberEntryInput
import com.bachatgat.app.data.model.DashboardDetailPage
import com.bachatgat.app.data.model.DashboardMode
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.FreshSkyBlue
import com.bachatgat.app.ui.theme.FreshSkyContainer
import com.bachatgat.app.ui.theme.FreshSkyDeepText
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftGoldChampagne
import com.bachatgat.app.ui.theme.WarmGoldAccent
import com.bachatgat.app.ui.viewmodel.BachatGatUiState

@Composable
fun SummaryScreen(
    uiState: BachatGatUiState,
    dashboardMode: DashboardMode,
    onSelectDashboardMode: (DashboardMode) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenDetailPage: (DashboardDetailPage) -> Unit,
    onOpenLedgerFiltered: (TransactionType?) -> Unit,
    onOpenMembersTab: () -> Unit,
    onExportPdf: () -> Unit,
    onSaveMonthlyBatch: (List<BatchMemberEntryInput>) -> Unit,
    onQuickBorrowFunds: () -> Unit,
    onQuickCollectSaving: () -> Unit,
    onQuickDisburseLoan: () -> Unit,
    onQuickCollectEmi: () -> Unit,
    onQuickOtherTransaction: () -> Unit,
    onQuickAddMember: () -> Unit,
    onQuickAddNotice: () -> Unit,
    onOpenConsolidatedOpening: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val dash = uiState.monthlyDashboard

    val inspectedMemberId = uiState.selectedMemberForLoanViewId
    val selectedMemberLoan = if (inspectedMemberId != null) {
        val fromLoans = dash.allActiveLoans
            .filter { it.memberId == inspectedMemberId }
            .sumOf { it.remainingPrincipal }
        if (fromLoans > 0.0) {
            fromLoans
        } else {
            uiState.memberFinancials.firstOrNull { it.memberId == inspectedMemberId }?.activeLoanBalance ?: 0.0
        }
    } else {
        0.0
    }
    val selectedMemberName = uiState.members.firstOrNull { it.id == inspectedMemberId }?.name

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. View Info / Enter Data Mode Switcher — ONLY visible after President/Secretary logs in!
        if (uiState.canEdit) {
            item {
                DashboardModeSwitcher(
                    currentMode = dashboardMode,
                    canEdit = uiState.canEdit,
                    onSelectMode = onSelectDashboardMode
                )
            }
        }

        // 2. Saving Month Selector (बचत महिना: महिना वर्ष)
        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        if (dashboardMode == DashboardMode.ENTER_DATA && uiState.canEdit) {
            // Officer Data Entry Mode: Horizontally scrollable Batch Member Entry Table + Quick Actions
            item {
                MonthlyBatchEntryTable(
                    yearMonthKey = dash.yearMonthKey,
                    monthLabel = dash.marathiMonthYearLabel,
                    rows = uiState.batchEntryRows,
                    isMonthEditable = uiState.isSelectedMonthEditable,
                    onSaveBatch = onSaveMonthlyBatch
                )
            }
            item {
                OfficerEnterDataPanel(
                    monthLabel = dash.marathiMonthYearLabel,
                    availableBalance = dash.availableBalance,
                    pendingSavingsCount = dash.pendingSavings.size,
                    pendingEmiCount = dash.pendingEmis.size,
                    pendingLoanRequestsCount = dash.pendingLoanRequests.size,
                    onQuickBorrowFunds = onQuickBorrowFunds,
                    onQuickCollectSaving = onQuickCollectSaving,
                    onQuickDisburseLoan = onQuickDisburseLoan,
                    onQuickCollectEmi = onQuickCollectEmi,
                    onQuickOtherTransaction = onQuickOtherTransaction,
                    onQuickAddMember = onQuickAddMember,
                    onQuickAddNotice = onQuickAddNotice,
                    onOpenConsolidatedOpening = onOpenConsolidatedOpening,
                    onReviewLoanRequests = { onOpenDetailPage(DashboardDetailPage.LOAN_REQUEST_RISK) },
                    onOpenPendingSavings = { onOpenDetailPage(DashboardDetailPage.PENDING_SAVINGS) },
                    onOpenPendingEmi = { onOpenDetailPage(DashboardDetailPage.PENDING_EMI) }
                )
            }
        } else {
            // 3. Five Prominent Financial Summary Strips (पांढऱ्या-गोल्डन रचनेत)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, SoftGoldBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        PureWhiteSurface,
                                        SoftGoldChampagne.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FinancialSummaryStripRow(
                            icon = Icons.Outlined.AccountBalance,
                            label = strings.groupTotalCorpusStrip,
                            value = ReportGenerator.formatRupees(dash.totalGroupCorpus),
                            accentColor = FreshBluePrimary,
                            containerColor = FreshBlueLightContainer.copy(alpha = 0.7f),
                            valueColor = FreshBlueDeepText,
                            testTag = "strip_total_corpus"
                        )
                        FinancialSummaryStripRow(
                            icon = Icons.Outlined.PieChart,
                            label = strings.perMemberShareStrip,
                            value = ReportGenerator.formatRupees(dash.perMemberShare),
                            accentColor = FreshSkyBlue,
                            containerColor = FreshSkyContainer.copy(alpha = 0.8f),
                            valueColor = FreshSkyDeepText,
                            testTag = "strip_per_member_share"
                        )
                        FinancialSummaryStripRow(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            label = strings.groupBalanceStrip,
                            value = ReportGenerator.formatRupees(dash.availableBalance),
                            accentColor = FreshGreenAccent,
                            containerColor = FreshGreenContainer.copy(alpha = 0.8f),
                            valueColor = FreshGreenDeepText,
                            testTag = "strip_available_balance"
                        )
                        FinancialSummaryStripRow(
                            icon = Icons.Outlined.CreditScore,
                            label = strings.groupTotalLoansStrip,
                            value = ReportGenerator.formatRupees(dash.totalActiveLoansAmount),
                            accentColor = FreshOrangeSecondary,
                            containerColor = FreshOrangeContainer.copy(alpha = 0.8f),
                            valueColor = FreshOrangeDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.ALL_ACTIVE_LOANS) },
                            testTag = "strip_total_loans"
                        )
                        FinancialSummaryStripRow(
                            icon = Icons.Outlined.MonetizationOn,
                            label = if (selectedMemberName != null) {
                                "${strings.selectedMemberLoanStrip} ($selectedMemberName)"
                            } else {
                                strings.selectedMemberLoanStrip
                            },
                            value = ReportGenerator.formatRupees(selectedMemberLoan),
                            accentColor = WarmGoldAccent,
                            containerColor = SoftGoldChampagne,
                            valueColor = FreshOrangeDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.MEMBER_LOANS) },
                            testTag = "strip_member_loan"
                        )
                    }
                }
            }

            // 4. Two-Column Dashboard Tile Grid (सर्व मुख्य सुविधा एका दृष्टिक्षेपात)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    // Row 1: Member Loan Details | Monthly Loan Disbursement
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardFeatureTile(
                            title = strings.tileMemberLoanDetail,
                            primaryValue = ReportGenerator.formatRupees(selectedMemberLoan),
                            badgeText = null,
                            icon = Icons.Outlined.CreditScore,
                            accentColor = FreshBluePrimary,
                            badgeContainer = FreshBlueLightContainer,
                            badgeContent = FreshBlueDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.MEMBER_LOANS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_member_loans")
                        )
                        DashboardFeatureTile(
                            title = strings.tileMonthlyLoanDisbursement,
                            primaryValue = ReportGenerator.formatRupees(dash.monthlyDisbursedAmount),
                            badgeText = "(${dash.monthlyDisbursedCount})",
                            icon = Icons.Outlined.Payments,
                            accentColor = FreshSkyBlue,
                            badgeContainer = FreshSkyContainer,
                            badgeContent = FreshSkyDeepText,
                            onClick = { onOpenLedgerFiltered(TransactionType.LOAN_DISBURSED) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_monthly_disbursed")
                        )
                    }

                    // Row 2: Pending Savings (count) | Pending Loan EMI (count)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardFeatureTile(
                            title = strings.tilePendingSavings,
                            primaryValue = "(${dash.pendingSavings.size})",
                            badgeText = if (dash.pendingSavings.isEmpty()) "पूर्ण" else "बाकी",
                            icon = Icons.Outlined.Savings,
                            accentColor = if (dash.pendingSavings.isEmpty()) FreshGreenAccent else FreshOrangeSecondary,
                            badgeContainer = if (dash.pendingSavings.isEmpty()) FreshGreenContainer else FreshOrangeContainer,
                            badgeContent = if (dash.pendingSavings.isEmpty()) FreshGreenDeepText else FreshOrangeDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.PENDING_SAVINGS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_pending_savings")
                        )
                        DashboardFeatureTile(
                            title = strings.tilePendingEmi,
                            primaryValue = "(${dash.pendingEmis.size})",
                            badgeText = if (dash.pendingEmis.isEmpty()) "पूर्ण" else "बाकी",
                            icon = Icons.Outlined.PendingActions,
                            accentColor = if (dash.pendingEmis.isEmpty()) FreshGreenAccent else FreshOrangeSecondary,
                            badgeContainer = if (dash.pendingEmis.isEmpty()) FreshGreenContainer else FreshOrangeContainer,
                            badgeContent = if (dash.pendingEmis.isEmpty()) FreshGreenDeepText else FreshOrangeDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.PENDING_EMI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_pending_emi")
                        )
                    }

                    // Row 3: Monthly Other Expense | Monthly Other Income
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardFeatureTile(
                            title = strings.tileMonthlyOtherExpense,
                            primaryValue = ReportGenerator.formatRupees(dash.monthlyExpenseAmount),
                            badgeText = "(${dash.monthlyExpenseCount})",
                            icon = Icons.Outlined.TrendingDown,
                            accentColor = FreshOrangeSecondary,
                            badgeContainer = FreshOrangeContainer,
                            badgeContent = FreshOrangeDeepText,
                            onClick = { onOpenLedgerFiltered(TransactionType.OTHER_EXPENSE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_monthly_expense")
                        )
                        DashboardFeatureTile(
                            title = strings.tileMonthlyOtherIncome,
                            primaryValue = ReportGenerator.formatRupees(dash.monthlyIncomeAmount),
                            badgeText = "(${dash.monthlyIncomeCount})",
                            icon = Icons.Outlined.TrendingUp,
                            accentColor = FreshGreenAccent,
                            badgeContainer = FreshGreenContainer,
                            badgeContent = FreshGreenDeepText,
                            onClick = { onOpenLedgerFiltered(TransactionType.OTHER_INCOME) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_monthly_income")
                        )
                    }

                    // Row 4: Loan Request & Risk | All Active Loans
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardFeatureTile(
                            title = strings.tileLoanRequestAndRisk,
                            primaryValue = "(${dash.pendingLoanRequests.size})",
                            badgeText = "जोखीम तक्ता",
                            icon = Icons.Outlined.Assessment,
                            accentColor = FreshOrangeSecondary,
                            badgeContainer = FreshOrangeContainer,
                            badgeContent = FreshOrangeDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.LOAN_REQUEST_RISK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_loan_request_risk")
                        )
                        DashboardFeatureTile(
                            title = strings.tileAllActiveLoans,
                            primaryValue = ReportGenerator.formatRupees(dash.totalActiveLoansAmount),
                            badgeText = "(${dash.activeLoansCount})",
                            icon = Icons.Outlined.ReceiptLong,
                            accentColor = FreshBluePrimary,
                            badgeContainer = FreshBlueLightContainer,
                            badgeContent = FreshBlueDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.ALL_ACTIVE_LOANS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_all_active_loans")
                        )
                    }

                    // Row 5: Group Rules & Notices | Monthly Report Download
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DashboardFeatureTile(
                            title = strings.tileGroupRulesNotices,
                            primaryValue = "${uiState.groupNotices.size} सूचना",
                            badgeText = "नियम",
                            icon = Icons.Outlined.Gavel,
                            accentColor = FreshSkyBlue,
                            badgeContainer = FreshSkyContainer,
                            badgeContent = FreshSkyDeepText,
                            onClick = { onOpenDetailPage(DashboardDetailPage.GROUP_RULES_NOTICES) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_rules_notices")
                        )
                        DashboardFeatureTile(
                            title = strings.tileMonthlyReportDownload,
                            primaryValue = strings.exportPdfShort,
                            badgeText = "${uiState.members.size} ${strings.membersCountSuffix}",
                            icon = Icons.Outlined.PictureAsPdf,
                            accentColor = FreshGreenAccent,
                            badgeContainer = FreshGreenContainer,
                            badgeContent = FreshGreenDeepText,
                            onClick = onExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_monthly_report")
                        )
                    }

                    // Prominent Full-Width Card: 23-Column Master Register (जमा - खर्च पुस्तक व खाते वही)
                    Surface(
                        onClick = { onOpenDetailPage(DashboardDetailPage.MASTER_REGISTER) },
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.2.dp, FreshBluePrimary.copy(alpha = 0.45f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tile_master_register_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(FreshBlueLightContainer.copy(alpha = 0.55f), SoftGoldChampagne.copy(alpha = 0.7f))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FreshBluePrimary,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.ReceiptLong,
                                            contentDescription = strings.masterRegisterTitle,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.masterRegisterTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = FreshBlueDeepText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.masterRegisterSubtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FreshGreenContainer,
                                border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = strings.masterRegisterCardBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshGreenDeepText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Quick Member Count Banner
                    Surface(
                        onClick = onOpenMembersTab,
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, SoftGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tile_total_members_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.GroupAdd,
                                    contentDescription = strings.tileTotalMembers,
                                    tint = FreshBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.tileTotalMembers,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FreshBlueLightContainer
                            ) {
                                Text(
                                    text = "${uiState.members.size} ${strings.membersCountSuffix}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshBlueDeepText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardModeSwitcher(
    currentMode: DashboardMode,
    canEdit: Boolean,
    onSelectMode: (DashboardMode) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftGoldChampagne.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SoftGoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val viewSelected = currentMode == DashboardMode.VIEW_INFO
            Surface(
                onClick = { onSelectMode(DashboardMode.VIEW_INFO) },
                shape = RoundedCornerShape(12.dp),
                color = if (viewSelected) FreshBluePrimary else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("mode_view_info")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = strings.viewInfoMode,
                        tint = if (viewSelected) Color.White else FreshBlueDeepText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.viewInfoMode,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (viewSelected) Color.White else FreshBlueDeepText
                    )
                }
            }

            val enterSelected = currentMode == DashboardMode.ENTER_DATA && canEdit
            Surface(
                onClick = { onSelectMode(DashboardMode.ENTER_DATA) },
                shape = RoundedCornerShape(12.dp),
                color = if (enterSelected) FreshGreenAccent else PureWhiteSurface.copy(alpha = 0.7f),
                border = if (!enterSelected) BorderStroke(1.dp, SoftGoldBorder) else null,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("mode_enter_data")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (canEdit) Icons.Outlined.EditNote else Icons.Outlined.Lock,
                        contentDescription = strings.enterDataMode,
                        tint = if (enterSelected) Color.White else FreshOrangeDeepText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.enterDataMode,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (enterSelected) Color.White else FreshOrangeDeepText
                    )
                }
            }
        }
    }
}

@Composable
fun SavingMonthSelectorBar(
    monthYearLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, FreshSkyBlue.copy(alpha = 0.45f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("month_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = strings.backAction,
                    tint = FreshBluePrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = strings.savingMonthPrefix,
                    tint = FreshSkyBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${strings.savingMonthPrefix} $monthYearLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = FreshBlueDeepText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("month_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = strings.savingMonthPrefix,
                    tint = FreshBluePrimary
                )
            }
        }
    }
}

@Composable
private fun FinancialSummaryStripRow(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    valueColor: Color,
    testTag: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PureWhiteSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                ),
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DashboardFeatureTile(
    title: String,
    primaryValue: String,
    badgeText: String?,
    icon: ImageVector,
    accentColor: Color,
    badgeContainer: Color,
    badgeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = badgeContent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                ),
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OfficerEnterDataPanel(
    monthLabel: String,
    availableBalance: Double,
    pendingSavingsCount: Int,
    pendingEmiCount: Int,
    pendingLoanRequestsCount: Int,
    onQuickBorrowFunds: () -> Unit,
    onQuickCollectSaving: () -> Unit,
    onQuickDisburseLoan: () -> Unit,
    onQuickCollectEmi: () -> Unit,
    onQuickOtherTransaction: () -> Unit,
    onQuickAddMember: () -> Unit,
    onQuickAddNotice: () -> Unit,
    onOpenConsolidatedOpening: () -> Unit,
    onReviewLoanRequests: () -> Unit,
    onOpenPendingSavings: () -> Unit,
    onOpenPendingEmi: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = FreshGreenContainer.copy(alpha = 0.75f)),
            border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.enterDataPanelTitle} ($monthLabel)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshGreenDeepText
                    )
                    Text(
                        text = "${strings.availableBalanceLabel} ${ReportGenerator.formatRupees(availableBalance)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBlueDeepText
                    )
                }
            }
        }

        Surface(
            onClick = onOpenConsolidatedOpening,
            shape = RoundedCornerShape(14.dp),
            color = PureWhiteSurface,
            border = BorderStroke(1.2.dp, FreshGreenAccent.copy(alpha = 0.55f)),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("enter_consolidated_opening_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(FreshGreenContainer.copy(alpha = 0.55f), SoftGoldChampagne.copy(alpha = 0.65f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = FreshGreenAccent,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.HistoryEdu,
                                contentDescription = strings.consolidatedOpeningTitle,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.consolidatedOpeningTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshGreenDeepText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.consolidatedOpeningSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FreshBlueLightContainer
                ) {
                    Text(
                        text = strings.consolidatedOpeningBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBlueDeepText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DashboardFeatureTile(
                title = strings.quickDisburseLoan,
                primaryValue = "नवीन कर्ज",
                badgeText = "१% / २%",
                icon = Icons.Outlined.AddCard,
                accentColor = FreshBluePrimary,
                badgeContainer = FreshBlueLightContainer,
                badgeContent = FreshBlueDeepText,
                onClick = onQuickDisburseLoan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_disburse_loan")
            )
            DashboardFeatureTile(
                title = strings.quickBorrowFunds,
                primaryValue = "उसने घ्या",
                badgeText = "बाह्य निधी",
                icon = Icons.Outlined.AccountBalance,
                accentColor = FreshGreenAccent,
                badgeContainer = FreshGreenContainer,
                badgeContent = FreshGreenDeepText,
                onClick = onQuickBorrowFunds,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_borrow_funds")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DashboardFeatureTile(
                title = strings.quickCollectSaving,
                primaryValue = "बाकी: $pendingSavingsCount",
                badgeText = "जमा",
                icon = Icons.Outlined.Savings,
                accentColor = FreshGreenAccent,
                badgeContainer = FreshGreenContainer,
                badgeContent = FreshGreenDeepText,
                onClick = onQuickCollectSaving,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_collect_saving")
            )
            DashboardFeatureTile(
                title = strings.quickCollectEmi,
                primaryValue = "बाकी: $pendingEmiCount",
                badgeText = "हप्ता+व्याज",
                icon = Icons.Outlined.Payments,
                accentColor = FreshSkyBlue,
                badgeContainer = FreshSkyContainer,
                badgeContent = FreshSkyDeepText,
                onClick = onQuickCollectEmi,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_collect_emi")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DashboardFeatureTile(
                title = strings.addMember,
                primaryValue = "सभासद नोंद",
                badgeText = "+",
                icon = Icons.Outlined.GroupAdd,
                accentColor = FreshBluePrimary,
                badgeContainer = FreshBlueLightContainer,
                badgeContent = FreshBlueDeepText,
                onClick = onQuickAddMember,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_add_member")
            )
            DashboardFeatureTile(
                title = strings.quickOtherEntry,
                primaryValue = "रोजकीर्द",
                badgeText = "जमा/नावे",
                icon = Icons.Outlined.AccountBalanceWallet,
                accentColor = WarmGoldAccent,
                badgeContainer = SoftGoldChampagne,
                badgeContent = FreshOrangeDeepText,
                onClick = onQuickOtherTransaction,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_other_tx")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DashboardFeatureTile(
                title = strings.tileLoanRequestAndRisk,
                primaryValue = "मागणी: $pendingLoanRequestsCount",
                badgeText = "मंजुरी",
                icon = Icons.Outlined.Assessment,
                accentColor = FreshOrangeSecondary,
                badgeContainer = FreshOrangeContainer,
                badgeContent = FreshOrangeDeepText,
                onClick = onReviewLoanRequests,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_review_requests")
            )
            DashboardFeatureTile(
                title = strings.quickAddNotice,
                primaryValue = "सूचना फलक",
                badgeText = "नियम",
                icon = Icons.Outlined.Campaign,
                accentColor = FreshSkyBlue,
                badgeContainer = FreshSkyContainer,
                badgeContent = FreshSkyDeepText,
                onClick = onQuickAddNotice,
                modifier = Modifier
                    .weight(1f)
                    .testTag("enter_add_notice")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                onClick = onOpenPendingSavings,
                shape = RoundedCornerShape(12.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, SoftGoldBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tilePendingSavings,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshBlueDeepText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "($pendingSavingsCount)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshOrangeDeepText
                    )
                }
            }
            Surface(
                onClick = onOpenPendingEmi,
                shape = RoundedCornerShape(12.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, SoftGoldBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tilePendingEmi,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshBlueDeepText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "($pendingEmiCount)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshOrangeDeepText
                    )
                }
            }
        }
    }
}
