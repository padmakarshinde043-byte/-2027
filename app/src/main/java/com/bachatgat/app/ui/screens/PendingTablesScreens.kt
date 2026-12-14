package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.model.PendingEmiRow
import com.bachatgat.app.data.model.PendingSavingRow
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

@Composable
fun DetailSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, SoftGoldBorder),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = strings.backAction,
                    tint = FreshBluePrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = FreshBlueDeepText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun BankingTableSectionCard(
    title: String,
    accentColor: Color = FreshBluePrimary,
    modifier: Modifier = Modifier,
    headerBanner: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (headerBanner != null) {
                Spacer(modifier = Modifier.height(6.dp))
                headerBanner()
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SoftGoldBorder),
                color = PureWhiteSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

@Composable
fun TableHeaderRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FreshBluePrimary)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun RowScope.TableHeaderCell(
    text: String,
    weight: Float,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = Color.White,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 2.dp)
    )
}

@Composable
fun TableDataRow(
    index: Int,
    content: @Composable RowScope.() -> Unit
) {
    val bg = if (index % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.5f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.55f), thickness = 0.7.dp)
    }
}

@Composable
fun TableFooterRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FreshBlueLightContainer)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun RowScope.TableDataCell(
    text: String,
    weight: Float,
    align: TextAlign = TextAlign.Center,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
        ),
        color = color,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 2.dp)
    )
}

@Composable
fun RulesSummaryStrip(
    activeGroup: SavingGroupEntity,
    showMonthlySaving: Boolean
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FreshSkyContainer.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, FreshSkyBlue.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showMonthlySaving) {
                Text(
                    text = "${strings.currentSavingRulePrefix} ${ReportGenerator.formatRupees(activeGroup.monthlySavingAmount)} ${strings.perMonthSuffix}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = FreshSkyDeepText
                )
            }
            Text(
                text = "${strings.currentDailyFinePrefix} ${ReportGenerator.formatRupees(activeGroup.dailyFineAmount)} ${strings.perDaySuffix}  •  ${strings.currentDueDatePrefix} ${activeGroup.dueDayOfMonth} ${strings.dayOfMonthSuffix}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = FreshBlueDeepText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PendingSavingsScreen(
    uiState: BachatGatUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickCollectPendingSaving: (PendingSavingRow) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val group = uiState.activeGroup ?: return
    val dash = uiState.monthlyDashboard

    val canCollectInMonth = uiState.canEdit && uiState.isSelectedMonthEditable

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = "${strings.tilePendingSavings} (${dash.pendingSavings.size})",
                subtitle = dash.marathiMonthYearLabel,
                onBack = onBack
            )
        }
        item {
            RulesSummaryStrip(activeGroup = group, showMonthlySaving = true)
        }
        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        // Table 1: Pending Savings
        item {
            BankingTableSectionCard(
                title = strings.pendingSavingsSectionTitle,
                accentColor = FreshOrangeDeepText
            ) {
                if (dash.pendingSavings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.allSavingsCollectedEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FreshGreenDeepText,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.55f)
                        TableHeaderCell(strings.colMember, 1.9f, TextAlign.Start)
                        TableHeaderCell(strings.colSaving, 0.9f)
                        TableHeaderCell(strings.colFine, 0.75f)
                        if (canCollectInMonth) {
                            TableHeaderCell(strings.colAction, 0.85f)
                        }
                    }
                    dash.pendingSavings.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.55f, bold = true)
                            TableDataCell(row.memberName, 1.9f, TextAlign.Start)
                            TableDataCell(ReportGenerator.formatRupees(row.expectedAmount), 0.9f, bold = true)
                            TableDataCell(
                                text = ReportGenerator.formatRupees(row.calculatedFine),
                                weight = 0.75f,
                                color = if (row.calculatedFine > 0) FreshOrangeDeepText else MaterialTheme.colorScheme.onSurface,
                                bold = true
                            )
                            if (canCollectInMonth) {
                                Box(
                                    modifier = Modifier.weight(0.85f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        onClick = { onQuickCollectPendingSaving(row) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = FreshGreenContainer,
                                        border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("collect_saving_${row.memberId}")
                                    ) {
                                        Text(
                                            text = strings.collectNowAction,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = FreshGreenDeepText,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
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

        // Table 2: Paid Savings
        item {
            BankingTableSectionCard(
                title = "${strings.paidSavingsSectionTitle} (${dash.paidSavings.size})",
                accentColor = FreshGreenDeepText
            ) {
                if (dash.paidSavings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noPaidEntriesThisMonth,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.55f)
                        TableHeaderCell(strings.colMember, 2.2f, TextAlign.Start)
                        TableHeaderCell(strings.colSaving, 1.0f)
                        TableHeaderCell(strings.colFine, 0.85f)
                    }
                    dash.paidSavings.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.55f, bold = true)
                            TableDataCell(row.memberName, 2.2f, TextAlign.Start)
                            TableDataCell(
                                ReportGenerator.formatRupees(row.amountPaid),
                                1.0f,
                                color = FreshGreenDeepText,
                                bold = true
                            )
                            TableDataCell(ReportGenerator.formatRupees(row.finePaid), 0.85f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.75f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.paidSavings.sumOf { it.amountPaid }),
                            1.0f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.paidSavings.sumOf { it.finePaid }),
                            0.85f,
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
fun PendingEmiScreen(
    uiState: BachatGatUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickCollectPendingEmi: (PendingEmiRow) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val group = uiState.activeGroup ?: return
    val dash = uiState.monthlyDashboard

    val canCollectInMonth = uiState.canEdit && uiState.isSelectedMonthEditable

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = "${strings.tilePendingEmi} (${dash.pendingEmis.size})",
                subtitle = dash.marathiMonthYearLabel,
                onBack = onBack
            )
        }
        item {
            RulesSummaryStrip(activeGroup = group, showMonthlySaving = false)
        }
        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        // Table 1: Pending EMI
        item {
            BankingTableSectionCard(
                title = strings.pendingEmiSectionTitle,
                accentColor = FreshOrangeDeepText
            ) {
                if (dash.pendingEmis.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.allEmisCollectedEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FreshGreenDeepText,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.45f)
                        TableHeaderCell(strings.colMember, 1.5f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 0.9f)
                        TableHeaderCell(strings.colRateShort, 0.55f)
                        TableHeaderCell(strings.colInterest, 0.75f)
                        TableHeaderCell(strings.colFine, 0.65f)
                        if (canCollectInMonth) {
                            TableHeaderCell(strings.colAction, 0.7f)
                        }
                    }
                    dash.pendingEmis.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.45f, bold = true)
                            TableDataCell(row.memberName, 1.5f, TextAlign.Start)
                            TableDataCell(ReportGenerator.formatRupees(row.remainingLoan), 0.9f, bold = true)
                            TableDataCell(BachatGatViewModel.formatRate(row.interestRatePercent), 0.55f, bold = true)
                            if (row.isHalfMonthInterestApplied) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = ReportGenerator.formatRupees(row.expectedInterest),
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
                                    ReportGenerator.formatRupees(row.expectedInterest),
                                    0.75f,
                                    color = FreshOrangeDeepText,
                                    bold = true
                                )
                            }
                            TableDataCell(
                                ReportGenerator.formatRupees(row.calculatedFine),
                                0.65f,
                                color = if (row.calculatedFine > 0) FreshOrangeDeepText else MaterialTheme.colorScheme.onSurface,
                                bold = true
                            )
                            if (canCollectInMonth) {
                                Box(
                                    modifier = Modifier.weight(0.7f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        onClick = { onQuickCollectPendingEmi(row) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = FreshGreenContainer,
                                        border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("collect_emi_${row.loanId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = strings.collectNowAction,
                                            tint = FreshGreenDeepText,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Table 2: Paid EMI
        item {
            BankingTableSectionCard(
                title = "${strings.paidEmiSectionTitle} (${dash.paidEmis.size})",
                accentColor = FreshGreenDeepText
            ) {
                if (dash.paidEmis.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noPaidEntriesThisMonth,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.45f)
                        TableHeaderCell(strings.colMember, 1.85f, TextAlign.Start)
                        TableHeaderCell(strings.colInstallment, 0.9f)
                        TableHeaderCell(strings.colInterest, 0.85f)
                        TableHeaderCell(strings.colFine, 0.7f)
                    }
                    dash.paidEmis.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.45f, bold = true)
                            TableDataCell(row.memberName, 1.85f, TextAlign.Start)
                            TableDataCell(
                                ReportGenerator.formatRupees(row.principalPaid),
                                0.9f,
                                color = FreshGreenDeepText,
                                bold = true
                            )
                            TableDataCell(
                                ReportGenerator.formatRupees(row.interestPaid),
                                0.85f,
                                color = FreshBlueDeepText,
                                bold = true
                            )
                            TableDataCell(ReportGenerator.formatRupees(row.finePaid), 0.7f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.3f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.paidEmis.sumOf { it.principalPaid }),
                            0.9f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.paidEmis.sumOf { it.interestPaid }),
                            0.85f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                        TableDataCell(
                            ReportGenerator.formatRupees(dash.paidEmis.sumOf { it.finePaid }),
                            0.7f,
                            color = FreshBlueDeepText,
                            bold = true
                        )
                    }
                }
            }
        }
    }
}
