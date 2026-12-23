package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.model.LoanRiskLevel
import com.bachatgat.app.data.model.MemberLoanHistoryRow
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.components.pressScaleFeedback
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
import com.bachatgat.app.ui.viewmodel.BachatGatUiState
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel
import kotlin.math.roundToInt

@Composable
fun AllActiveLoansScreen(
    uiState: BachatGatUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val dash = uiState.monthlyDashboard

    // Group active loans by member so multiple 1% & 2% loans show cleanly stacked under the member
    val groupedByMember = remember(dash.allActiveLoans) {
        dash.allActiveLoans.groupBy { it.memberId }.entries.toList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.allActiveLoansTitle,
                subtitle = "${strings.tileAllActiveLoans}: ${ReportGenerator.formatRupees(dash.totalActiveLoansAmount)} (${dash.activeLoansCount})",
                onBack = onBack
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FreshSkyContainer.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, FreshSkyBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${strings.groupBalanceStrip}: ${ReportGenerator.formatRupees(dash.availableBalance)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshGreenDeepText
                    )
                    Text(
                        text = "${strings.allActiveLoansTitle}: ${ReportGenerator.formatRupees(dash.totalActiveLoansAmount)} (${dash.activeLoansCount})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBlueDeepText
                    )
                }
            }
        }

        item {
            BankingTableSectionCard(
                title = strings.allActiveLoansTableTitle,
                accentColor = FreshBluePrimary
            ) {
                if (groupedByMember.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noActiveLoansEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.55f)
                        TableHeaderCell(strings.colMember, 2.1f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 1.0f)
                        TableHeaderCell(strings.colInterestRate, 0.8f)
                    }
                    groupedByMember.forEachIndexed { memberIndex, (_, loans) ->
                        val firstLoan = loans.first()
                        val totalMemberLoan = loans.sumOf { it.remainingPrincipal }
                        val ratesLabel = loans
                            .map { it.interestRatePercent }
                            .distinct()
                            .sorted()
                            .joinToString("/") { BachatGatViewModel.formatRate(it) }
                        val hasHigherRate = loans.any {
                            it.interestRatePercent > (uiState.activeGroup?.interestRatePercent ?: 1.0)
                        }
                        TableDataRow(index = memberIndex) {
                            TableDataCell(
                                text = "${memberIndex + 1}",
                                weight = 0.55f,
                                bold = true
                            )
                            TableDataCell(
                                text = firstLoan.memberName,
                                weight = 2.1f,
                                align = TextAlign.Start
                            )
                            TableDataCell(
                                text = ReportGenerator.formatRupees(totalMemberLoan),
                                weight = 1.0f,
                                color = FreshBlueDeepText,
                                bold = true
                            )
                            TableDataCell(
                                text = ratesLabel,
                                weight = 0.8f,
                                color = if (hasHigherRate) FreshOrangeDeepText else FreshGreenDeepText,
                                bold = true
                            )
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.65f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.totalActiveLoansAmount),
                            1.0f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell("—", 0.8f, color = FreshBlueDeepText)
                    }
                }
            }
        }
    }
}

@Composable
fun MemberLoanDetailScreen(
    uiState: BachatGatUiState,
    memberLoanHistory: List<MemberLoanHistoryRow>,
    onSelectMember: (String) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val dash = uiState.monthlyDashboard
    val selectedMember = uiState.members.firstOrNull { it.id == uiState.selectedMemberForLoanViewId }
        ?: uiState.members.firstOrNull()
    val memberLoans = dash.allActiveLoans.filter { it.memberId == selectedMember?.id }
    val memberTotalLoan = memberLoans.sumOf { it.remainingPrincipal }
    val memberTotalInterest = memberLoans.sumOf { it.expectedMonthlyInterest }
    val memberPaidEmis = dash.paidEmis.filter { it.memberId == selectedMember?.id }

    var memberMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.memberLoansTitle,
                subtitle = selectedMember?.let {
                    "${it.name} (${strings.colLoan}: ${ReportGenerator.formatRupees(memberTotalLoan)})"
                },
                onBack = onBack
            )
        }

        // Member Picker Dropdown
        if (uiState.members.isNotEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedMember?.name ?: strings.chooseMemberToInspect,
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fintechTextFieldColors(),
                        label = { Text(strings.chooseMemberToInspect) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = strings.chooseMemberToInspect
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("member_loan_picker")
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { memberMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = memberMenuExpanded,
                        onDismissRequest = { memberMenuExpanded = false }
                    ) {
                        uiState.members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text(member.name) },
                                onClick = {
                                    onSelectMember(member.id)
                                    memberMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        // Table 1: Taken Active Loans (कर्ज रक्कम | व्याजदर | व्याज | भरणा तारीख)
        item {
            BankingTableSectionCard(
                title = strings.takenLoansTableTitle,
                accentColor = FreshBluePrimary
            ) {
                if (memberLoans.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noActiveLoansEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colLoanAmount, 1.15f)
                        TableHeaderCell(strings.colInterestRate, 0.75f)
                        TableHeaderCell(strings.colInterest, 0.9f)
                        TableHeaderCell(strings.colDueDate, 1.15f)
                    }
                    memberLoans.forEachIndexed { idx, loan ->
                        TableDataRow(index = idx) {
                            TableDataCell(ReportGenerator.formatRupees(loan.remainingPrincipal), 1.15f, bold = true)
                            TableDataCell(BachatGatViewModel.formatRate(loan.interestRatePercent), 0.75f, bold = true)
                            if (loan.isHalfMonthInterestApplied) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = ReportGenerator.formatRupees(loan.expectedMonthlyInterest),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = FreshOrangeDeepText,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.halfMonthInterestShortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FreshBluePrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                TableDataCell(
                                    ReportGenerator.formatRupees(loan.expectedMonthlyInterest),
                                    0.9f,
                                    color = FreshOrangeDeepText,
                                    bold = true
                                )
                            }
                            TableDataCell(loan.dueDateLabel, 1.15f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(
                            ReportGenerator.formatRupees(memberTotalLoan),
                            1.15f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell("—", 0.75f, color = FreshBlueDeepText)
                        TableDataCell(
                            ReportGenerator.formatRupees(memberTotalInterest),
                            0.9f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell("—", 1.15f, color = FreshBlueDeepText)
                    }
                }
            }
        }

        // Table 2: Current Month EMI & Fine (कर्ज | हप्ता | दंड | भरणा तारीख)
        item {
            BankingTableSectionCard(
                title = strings.emiAndFineTableTitle,
                accentColor = FreshSkyDeepText
            ) {
                if (memberLoans.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noPaidEntriesThisMonth,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colLoan, 1.05f)
                        TableHeaderCell(strings.colInstallment, 0.95f)
                        TableHeaderCell(strings.colFine, 0.75f)
                        TableHeaderCell(strings.colDueDate, 1.15f)
                    }
                    var totalPrincipalPaid = 0.0
                    var totalFine = 0.0
                    memberLoans.forEachIndexed { idx, loan ->
                        val paid = memberPaidEmis.firstOrNull { it.loanId == loan.loanId }
                        val pending = dash.pendingEmis.firstOrNull { it.loanId == loan.loanId }
                        val paidHapta = paid?.principalPaid ?: 0.0
                        val fineAmt = paid?.finePaid ?: pending?.calculatedFine ?: 0.0
                        totalPrincipalPaid += paidHapta
                        totalFine += fineAmt
                        TableDataRow(index = idx) {
                            TableDataCell(ReportGenerator.formatRupees(loan.remainingPrincipal), 1.05f, bold = true)
                            TableDataCell(
                                ReportGenerator.formatRupees(paidHapta),
                                0.95f,
                                color = if (paidHapta > 0) FreshGreenDeepText else MaterialTheme.colorScheme.onSurface,
                                bold = true
                            )
                            TableDataCell(
                                ReportGenerator.formatRupees(fineAmt),
                                0.75f,
                                color = if (fineAmt > 0) FreshOrangeDeepText else MaterialTheme.colorScheme.onSurface,
                                bold = true
                            )
                            TableDataCell(loan.dueDateLabel, 1.15f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(
                            ReportGenerator.formatRupees(memberTotalLoan),
                            1.05f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(totalPrincipalPaid),
                            0.95f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(totalFine),
                            0.75f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell("—", 1.15f, color = FreshBlueDeepText)
                    }
                }
            }
        }

        // Table 3: Complete Loan Installment History (uncapped)
        item {
            BankingTableSectionCard(
                title = "${strings.allEmisHistoryTableTitle} (${memberLoanHistory.size})",
                accentColor = FreshGreenDeepText
            ) {
                if (memberLoanHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noLoanHistoryEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSavingMonth, 1.25f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 0.9f)
                        TableHeaderCell(strings.colPaidInstallment, 0.85f)
                        TableHeaderCell(strings.colRateShort, 0.5f)
                        TableHeaderCell(strings.colInterest, 0.75f)
                        TableHeaderCell(strings.colFine, 0.6f)
                    }
                    memberLoanHistory.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell(row.monthLabel, 1.25f, TextAlign.Start)
                            TableDataCell(ReportGenerator.formatRupees(row.loanAmountRef), 0.9f, bold = true)
                            TableDataCell(
                                ReportGenerator.formatRupees(row.principalPaid),
                                0.85f,
                                color = if (row.principalPaid > 0.0) FreshGreenDeepText else MaterialTheme.colorScheme.onSurfaceVariant,
                                bold = true
                            )
                            TableDataCell(BachatGatViewModel.formatRate(row.interestRatePercent), 0.5f, bold = true)
                            TableDataCell(ReportGenerator.formatRupees(row.interestPaid), 0.75f, bold = true)
                            TableDataCell(ReportGenerator.formatRupees(row.finePaid), 0.6f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.15f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(
                            ReportGenerator.formatRupees(memberLoanHistory.sumOf { it.principalPaid }),
                            0.85f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell("—", 0.5f, color = FreshBlueDeepText)
                        TableDataCell(
                            ReportGenerator.formatRupees(memberLoanHistory.sumOf { it.interestPaid }),
                            0.75f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(memberLoanHistory.sumOf { it.finePaid }),
                            0.6f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoanRequestRiskScreen(
    uiState: BachatGatUiState,
    onSubmitLoanRequest: (memberId: String, amount: Double, rate: Double, note: String) -> Unit,
    onApproveRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    onOfficerLoginClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val group = uiState.activeGroup ?: return
    val dash = uiState.monthlyDashboard

    var selectedMemberId by remember(uiState.members) {
        mutableStateOf(uiState.members.firstOrNull()?.id.orEmpty())
    }
    var memberDropdownOpen by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var selectedRate by remember(group) { mutableStateOf(group.interestRatePercent) }
    var amountError by remember { mutableStateOf(false) }

    val selectedMemberName = uiState.members.firstOrNull { it.id == selectedMemberId }?.name
        ?: strings.selectMember

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.loanRequestAndRiskTitle,
                subtitle = "${strings.groupBalanceStrip}: ${ReportGenerator.formatRupees(dash.availableBalance)}",
                onBack = onBack
            )
        }

        // Card 1: New Loan Request (Open to ANY member)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.newLoanRequestTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshBluePrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (uiState.members.isEmpty()) {
                        Text(
                            text = strings.noMembersYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedMemberName,
                                onValueChange = {},
                                readOnly = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fintechTextFieldColors(),
                                label = { Text(strings.colMember) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = strings.selectMember
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("loan_req_member_dropdown")
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { memberDropdownOpen = true }
                            )
                            DropdownMenu(
                                expanded = memberDropdownOpen,
                                onDismissRequest = { memberDropdownOpen = false }
                            ) {
                                uiState.members.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.name) },
                                        onClick = {
                                            selectedMemberId = m.id
                                            memberDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = it
                                amountError = false
                            },
                            label = { Text(strings.colLoanAmount) },
                            shape = RoundedCornerShape(12.dp),
                            colors = fintechTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = amountError,
                            supportingText = if (amountError) {
                                { Text(strings.invalidAmountError) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("loan_req_amount_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.colInterestRate}:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val rateOptions = listOf(
                                group.interestRatePercent,
                                group.secondaryInterestRatePercent
                            ).distinct()
                            rateOptions.forEach { rate ->
                                val isRateSelected = selectedRate == rate
                                FilterChip(
                                    selected = isRateSelected,
                                    onClick = { selectedRate = rate },
                                    shape = RoundedCornerShape(12.dp),
                                    label = { Text(BachatGatViewModel.formatRate(rate)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FreshBlueLightContainer,
                                        selectedLabelColor = FreshBluePrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isRateSelected,
                                        borderColor = SoftGoldBorder,
                                        selectedBorderColor = FreshBluePrimary
                                    ),
                                    modifier = Modifier.testTag("loan_req_rate_${rate.toInt()}")
                                )
                            }
                        }

                        val submitInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                val parsed = amountText.toDoubleOrNull()
                                if (parsed == null || parsed <= 0.0 || selectedMemberId.isBlank()) {
                                    amountError = true
                                } else {
                                    onSubmitLoanRequest(selectedMemberId, parsed, selectedRate, "")
                                    amountText = ""
                                }
                            },
                            interactionSource = submitInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshGreenAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressScaleFeedback(submitInteraction)
                                .testTag("loan_req_submit_button")
                        ) {
                            Text(
                                text = strings.submitLoanRequestAction,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Pending Loan Requests List (Approval strictly President/Secretary)
        item {
            BankingTableSectionCard(
                title = "${strings.requestedMembersListTitle} (${dash.pendingLoanRequests.size})",
                accentColor = FreshOrangeDeepText,
                headerBanner = if (!uiState.canEdit && dash.pendingLoanRequests.isNotEmpty()) {
                    {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FreshOrangeContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = strings.officerLoginButton,
                                    tint = FreshOrangeDeepText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "मंजुरी / रद्द फक्त अध्यक्ष व सचिव करू शकतात",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FreshOrangeDeepText
                                )
                            }
                        }
                    }
                } else null
            ) {
                if (dash.pendingLoanRequests.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noLoanRequestsEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.45f)
                        TableHeaderCell(strings.colMember, 1.7f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 0.9f)
                        TableHeaderCell(strings.colRateShort, 0.55f)
                        if (uiState.canEdit) {
                            TableHeaderCell(strings.colAction, 1.05f)
                        }
                    }
                    dash.pendingLoanRequests.forEachIndexed { idx, req ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.45f, bold = true)
                            TableDataCell(req.memberName, 1.7f, TextAlign.Start)
                            TableDataCell(ReportGenerator.formatRupees(req.requestedAmount), 0.9f, bold = true)
                            TableDataCell(BachatGatViewModel.formatRate(req.interestRatePercent), 0.55f, bold = true)
                            if (uiState.canEdit) {
                                Row(
                                    modifier = Modifier.weight(1.05f),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { onApproveRequest(req.requestId) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = FreshGreenContainer,
                                        border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("approve_req_${req.requestId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = strings.approveAndDisburseAction,
                                            tint = FreshGreenDeepText,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onRejectRequest(req.requestId) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = FreshOrangeContainer,
                                        border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("reject_req_${req.requestId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.rejectRequestAction,
                                            tint = FreshOrangeDeepText,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Current Loan Risk Meter (प्रत्येकी वाटा + जोखीम तक्ता)
        item {
            BankingTableSectionCard(
                title = strings.currentLoanRiskTitle,
                accentColor = FreshBluePrimary,
                headerBanner = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftGoldChampagne,
                        border = BorderStroke(1.dp, SoftGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.perMemberSharePrefix} ${ReportGenerator.formatRupees(dash.perMemberShare)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = FreshBlueDeepText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                        )
                    }
                }
            ) {
                if (dash.riskRows.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noMembersYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.45f)
                        TableHeaderCell(strings.colMember, 1.75f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 0.95f)
                        TableHeaderCell(strings.colRateShort, 0.65f)
                        TableHeaderCell(strings.colRisk, 0.8f)
                    }
                    dash.riskRows.forEachIndexed { idx, row ->
                        val (riskBg, riskColor) = when (row.riskLevel) {
                            LoanRiskLevel.NONE -> FreshGreenContainer to FreshGreenDeepText
                            LoanRiskLevel.MODERATE -> SoftGoldChampagne to FreshOrangeDeepText
                            LoanRiskLevel.HIGH -> FreshOrangeContainer to FreshOrangeDeepText
                        }
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.45f, bold = true)
                            TableDataCell(row.memberName, 1.75f, TextAlign.Start)
                            TableDataCell(ReportGenerator.formatRupees(row.totalActiveLoan), 0.95f, bold = true)
                            TableDataCell(
                                text = "${row.riskPercent.roundToInt()}%",
                                weight = 0.65f,
                                color = riskColor,
                                bold = true
                            )
                            Box(
                                modifier = Modifier.weight(0.8f),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = riskBg
                                ) {
                                    Text(
                                        text = strings.riskLabel(row.riskLevel),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = riskColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupRulesNoticesScreen(
    uiState: BachatGatUiState,
    onEditGroupSettings: () -> Unit,
    onAddNoticeClick: () -> Unit,
    onDeleteNotice: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val group = uiState.activeGroup ?: return

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.rulesAndNoticesTitle,
                subtitle = group.name,
                onBack = onBack
            )
        }

        // Active Financial Rules Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.activeRulesCardTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FreshBluePrimary
                        )
                        if (uiState.canEdit) {
                            Surface(
                                onClick = onEditGroupSettings,
                                shape = RoundedCornerShape(10.dp),
                                color = FreshBlueLightContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = strings.editGroupSettings,
                                        tint = FreshBlueDeepText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "बदला",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = FreshBlueDeepText
                                    )
                                }
                            }
                        }
                    }

                    RuleLineItem(strings.monthlySavingDefault, "${ReportGenerator.formatRupees(group.monthlySavingAmount)} ${strings.perMonthSuffix}")
                    RuleLineItem(strings.interestRateDefault, BachatGatViewModel.formatRate(group.interestRatePercent))
                    RuleLineItem(strings.secondaryInterestRateDefault, BachatGatViewModel.formatRate(group.secondaryInterestRatePercent))
                    RuleLineItem(strings.dueDayOfMonthLabel, "${group.dueDayOfMonth} ${strings.dayOfMonthSuffix}")
                    RuleLineItem(strings.dailyFineLabel, "${ReportGenerator.formatRupees(group.dailyFineAmount)} ${strings.perDaySuffix}")
                    if (group.bankName.isNotBlank()) {
                        RuleLineItem(strings.bankNameOptional, group.bankName)
                    }
                }
            }
        }

        // Notices Section Header + Add Notice CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Campaign,
                        contentDescription = strings.noticesBoardTitle,
                        tint = FreshOrangeSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.noticesBoardTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (uiState.canEdit) {
                    val addNoticeInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onAddNoticeClick,
                        interactionSource = addNoticeInteraction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary),
                        modifier = Modifier
                            .height(48.dp)
                            .pressScaleFeedback(addNoticeInteraction)
                            .testTag("add_notice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = strings.addNoticeAction,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addNoticeAction)
                    }
                }
            }
        }

        if (uiState.groupNotices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, SoftGoldBorder)
                ) {
                    Text(
                        text = strings.noNoticesYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    )
                }
            }
        } else {
            items(uiState.groupNotices.size, key = { uiState.groupNotices[it].id }) { index ->
                val notice = uiState.groupNotices[index]
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, SoftGoldBorder)
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FreshBlueDeepText
                                )
                                Text(
                                    text = buildString {
                                        append(ReportGenerator.formatDate(notice.createdAtMillis))
                                        if (notice.createdByRole.isNotBlank()) {
                                            append(" • ")
                                            append(notice.createdByRole)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (uiState.canEdit) {
                                IconButton(
                                    onClick = { onDeleteNotice(notice.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = FreshOrangeDeepText
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = notice.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleLineItem(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SoftGoldChampagne.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = FreshBlueDeepText
            )
        }
    }
}
