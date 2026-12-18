package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.export.MonthlyWhatsAppFormatter
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.model.MonthlyLedgerItemRow
import com.bachatgat.app.data.model.PaidEmiRow
import com.bachatgat.app.ui.components.pressScaleFeedback
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.CrispInkPrimary
import com.bachatgat.app.ui.theme.CrispInkSecondary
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
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel

/**
 * Shared horizontally-scrollable Paid EMI table showing all 7 columns cleanly
 * (# | सभासद | % | मुद्दल | व्याज | दंड | शिल्लक कर्ज) with zero header clipping.
 */
@Composable
fun PaidEmiEnhancedTableContent(
    paidEmis: List<PaidEmiRow>,
    emptyText: String
) {
    val strings = LocalAppStrings.current
    if (paidEmis.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val hScroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(hScroll)
    ) {
        Column(modifier = Modifier.width(540.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FreshBluePrimary)
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixedHeaderCell(strings.colSrNo, 38.dp)
                FixedHeaderCell(strings.colMember, 146.dp, TextAlign.Start)
                FixedHeaderCell(strings.colRateShort, 46.dp)
                FixedHeaderCell(strings.colPrincipal, 78.dp, TextAlign.End)
                FixedHeaderCell(strings.colInterest, 70.dp, TextAlign.End)
                FixedHeaderCell(strings.colFine, 58.dp, TextAlign.End)
                FixedHeaderCell(strings.colRemainingLoan, 88.dp, TextAlign.End)
            }

            paidEmis.forEachIndexed { idx, row ->
                val bg = if (idx % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.5f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bg)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FixedDataCell("${idx + 1}", 38.dp, bold = true)
                    FixedDataCell(row.memberName, 146.dp, TextAlign.Start)
                    FixedDataCell(
                        BachatGatViewModel.formatRate(row.interestRatePercent),
                        46.dp,
                        color = FreshBlueDeepText,
                        bold = true
                    )
                    FixedDataCell(
                        ReportGenerator.formatRupees(row.principalPaid),
                        78.dp,
                        TextAlign.End,
                        color = if (row.principalPaid > 0.0) FreshGreenDeepText else CrispInkSecondary,
                        bold = true
                    )
                    FixedDataCell(
                        ReportGenerator.formatRupees(row.interestPaid),
                        70.dp,
                        TextAlign.End,
                        color = FreshBlueDeepText,
                        bold = true
                    )
                    FixedDataCell(
                        ReportGenerator.formatRupees(row.finePaid),
                        58.dp,
                        TextAlign.End,
                        color = if (row.finePaid > 0.0) FreshOrangeDeepText else CrispInkSecondary,
                        bold = true
                    )
                    FixedDataCell(
                        ReportGenerator.formatRupees(row.remainingLoanAfterPayment),
                        88.dp,
                        TextAlign.End,
                        color = if (row.remainingLoanAfterPayment <= 0.01) FreshGreenDeepText else CrispInkPrimary,
                        bold = true
                    )
                }
                HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.55f), thickness = 0.7.dp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FreshBlueLightContainer)
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixedDataCell(strings.colTotalRow, 230.dp, TextAlign.Start, FreshBlueDeepText, bold = true)
                FixedDataCell(
                    ReportGenerator.formatRupees(paidEmis.sumOf { it.principalPaid }),
                    78.dp,
                    TextAlign.End,
                    FreshBlueDeepText,
                    bold = true
                )
                FixedDataCell(
                    ReportGenerator.formatRupees(paidEmis.sumOf { it.interestPaid }),
                    70.dp,
                    TextAlign.End,
                    FreshBlueDeepText,
                    bold = true
                )
                FixedDataCell(
                    ReportGenerator.formatRupees(paidEmis.sumOf { it.finePaid }),
                    58.dp,
                    TextAlign.End,
                    FreshBlueDeepText,
                    bold = true
                )
                FixedDataCell(
                    ReportGenerator.formatRupees(paidEmis.sumOf { it.remainingLoanAfterPayment }),
                    88.dp,
                    TextAlign.End,
                    FreshBlueDeepText,
                    bold = true
                )
            }
        }
    }
}

@Composable
private fun FixedHeaderCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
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
            .width(width)
            .padding(horizontal = 3.dp)
    )
}

@Composable
private fun FixedDataCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    align: TextAlign = TextAlign.Center,
    color: Color = CrispInkPrimary,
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
            .width(width)
            .padding(horizontal = 3.dp)
    )
}

@Composable
fun MonthlyReportScreen(
    uiState: BachatGatUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onExportPdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val dash = uiState.monthlyDashboard
    val todayLabel = remember { MonthlyWhatsAppFormatter.formatTodayDate() }
    val fmt = ReportGenerator::formatRupees

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.monthlyReportTitle,
                subtitle = "${strings.reportGeneratedDateLabel} $todayLabel",
                onBack = onBack
            )
        }

        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        // Primary Action Row: PDF Download & One-Click WhatsApp Share (Original M3 buttons)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val pdfInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onExportPdf,
                    interactionSource = pdfInteraction,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FreshBluePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pressScaleFeedback(pdfInteraction)
                        .testTag("monthly_report_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = strings.exportPdfShort,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.exportPdfShort,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }

                val shareInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onShareWhatsApp,
                    interactionSource = shareInteraction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreshGreenAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pressScaleFeedback(shareInteraction)
                        .testTag("monthly_report_whatsapp_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = strings.shareWhatsAppAction,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.shareWhatsAppAction,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Original M3 Cooperative Banking Monthly Fund Flow Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Royal Blue Header Band
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(FreshBlueDeepText, FreshBluePrimary)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.flowSectionTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = dash.marathiMonthYearLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WarmGoldAccent.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, WarmGoldAccent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = todayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFEF3C7),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatementFlowRow(
                            label = strings.flowOpeningBalance,
                            value = fmt(dash.openingLiquidBalance),
                            valueColor = CrispInkPrimary
                        )
                        HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.7f))

                        StatementFlowRow(
                            label = strings.flowMonthlyInflow,
                            value = fmt(dash.monthlyTotalInflow),
                            valueColor = FreshGreenDeepText,
                            highlight = true
                        )

                        // Inflow Breakdown Chips Grid
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FreshGreenContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BreakdownMiniCell(strings.colSaving, fmt(dash.monthlySavingsInflow), Modifier.weight(1f))
                                    BreakdownMiniCell(strings.colPrincipal, fmt(dash.monthlyPrincipalInflow), Modifier.weight(1f))
                                    BreakdownMiniCell(strings.colInterest, fmt(dash.monthlyInterestInflow), Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BreakdownMiniCell(strings.colFine, fmt(dash.monthlyFineInflow), Modifier.weight(1f))
                                    BreakdownMiniCell(strings.otherIncome, fmt(dash.monthlyOtherInflow), Modifier.weight(1f))
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        StatementFlowRow(
                            label = strings.flowTotalAvailable,
                            value = fmt(dash.totalAvailableFunds),
                            valueColor = FreshBlueDeepText,
                            highlight = true
                        )
                        HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.7f))

                        StatementFlowRow(
                            label = strings.flowMonthlyDisbursed,
                            value = fmt(dash.monthlyDisbursedAmount),
                            valueColor = FreshOrangeDeepText
                        )
                        StatementFlowRow(
                            label = strings.flowMonthlyOtherExpense,
                            value = fmt(dash.monthlyOtherOutflow),
                            valueColor = FreshOrangeDeepText
                        )
                        StatementFlowRow(
                            label = strings.flowTotalOutflow,
                            value = fmt(dash.monthlyTotalOutflow),
                            valueColor = FreshOrangeDeepText,
                            highlight = true
                        )

                        Spacer(modifier = Modifier.height(2.dp))
                        // Highlighted Closing Balance Banner
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FreshBlueLightContainer,
                            border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("monthly_report_closing_balance")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = strings.flowClosingBalance,
                                        tint = FreshBluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.flowClosingBalance,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = FreshBlueDeepText
                                    )
                                }
                                Text(
                                    text = fmt(dash.closingLiquidBalance),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshBluePrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Table 1: Savings Collected
        item {
            BankingTableSectionCard(
                title = "${strings.paidSavingsSectionTitle} (${dash.paidSavings.size})",
                accentColor = FreshGreenDeepText
            ) {
                if (dash.paidSavings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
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
                        TableHeaderCell(strings.colSrNo, 0.5f)
                        TableHeaderCell(strings.colMember, 2.2f, TextAlign.Start)
                        TableHeaderCell(strings.colSaving, 1.0f, TextAlign.End)
                        TableHeaderCell(strings.colFine, 0.8f, TextAlign.End)
                    }
                    dash.paidSavings.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.5f, bold = true)
                            TableDataCell(row.memberName, 2.2f, TextAlign.Start)
                            TableDataCell(fmt(row.amountPaid), 1.0f, TextAlign.End, FreshGreenDeepText, bold = true)
                            TableDataCell(
                                fmt(row.finePaid),
                                0.8f,
                                TextAlign.End,
                                if (row.finePaid > 0.0) FreshOrangeDeepText else CrispInkSecondary,
                                bold = true
                            )
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.7f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(fmt(dash.paidSavings.sumOf { it.amountPaid }), 1.0f, TextAlign.End, FreshBlueDeepText, bold = true)
                        TableDataCell(fmt(dash.paidSavings.sumOf { it.finePaid }), 0.8f, TextAlign.End, FreshBlueDeepText, bold = true)
                    }
                }
            }
        }

        // Table 2: Loan EMIs Paid (with % and remaining balance, horizontally scrollable)
        item {
            BankingTableSectionCard(
                title = "${strings.paidEmiSectionTitle} (${dash.paidEmis.size})",
                accentColor = FreshBluePrimary
            ) {
                PaidEmiEnhancedTableContent(
                    paidEmis = dash.paidEmis,
                    emptyText = strings.noPaidEntriesThisMonth
                )
            }
        }

        // Table 3: Loans Disbursed in Selected Month
        item {
            BankingTableSectionCard(
                title = "${strings.monthlyDisbursementsTitle} (${dash.monthlyDisbursementItems.size})",
                accentColor = FreshOrangeDeepText
            ) {
                if (dash.monthlyDisbursementItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noMonthlyDisbursementsEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.5f)
                        TableHeaderCell(strings.colMember, 2.1f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 1.05f, TextAlign.End)
                        TableHeaderCell(strings.colRateShort, 0.65f)
                    }
                    dash.monthlyDisbursementItems.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.5f, bold = true)
                            TableDataCell(row.memberName, 2.1f, TextAlign.Start)
                            TableDataCell(fmt(row.amount), 1.05f, TextAlign.End, FreshOrangeDeepText, bold = true)
                            TableDataCell(BachatGatViewModel.formatRate(row.interestRatePercent), 0.65f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.6f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(fmt(dash.monthlyDisbursedAmount), 1.05f, TextAlign.End, FreshBlueDeepText, bold = true)
                        TableDataCell("—", 0.65f, color = FreshBlueDeepText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementFlowRow(
    label: String,
    value: String,
    valueColor: Color,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            },
            color = CrispInkPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (highlight) {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            },
            color = valueColor
        )
    }
}

@Composable
private fun BreakdownMiniCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PureWhiteSurface,
        border = BorderStroke(1.dp, SoftGoldBorder.copy(alpha = 0.8f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CrispInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = FreshGreenDeepText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MonthlyDisbursementsScreen(
    uiState: BachatGatUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val dash = uiState.monthlyDashboard
    val fmt = ReportGenerator::formatRupees

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = strings.monthlyDisbursementsTitle,
                subtitle = "${fmt(dash.monthlyDisbursedAmount)} (${dash.monthlyDisbursementItems.size})",
                onBack = onBack
            )
        }

        item {
            SavingMonthSelectorBar(
                monthYearLabel = dash.marathiMonthYearLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FreshSkyContainer.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, FreshSkyBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.groupBalanceStrip,
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshSkyDeepText
                        )
                        Text(
                            text = fmt(dash.availableBalance),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshGreenDeepText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.tileMonthlyLoanDisbursement,
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshSkyDeepText
                        )
                        Text(
                            text = "${fmt(dash.monthlyDisbursedAmount)} (${dash.monthlyDisbursementItems.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshBlueDeepText
                        )
                    }
                }
            }
        }

        item {
            BankingTableSectionCard(
                title = strings.monthlyDisbursementsTableTitle,
                accentColor = FreshBluePrimary
            ) {
                if (dash.monthlyDisbursementItems.isEmpty()) {
                    EmptyMonthSectionBox(
                        icon = Icons.Outlined.ReceiptLong,
                        message = strings.noMonthlyDisbursementsEmpty
                    )
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.5f)
                        TableHeaderCell(strings.colMember, 2.0f, TextAlign.Start)
                        TableHeaderCell(strings.colLoan, 1.05f, TextAlign.End)
                        TableHeaderCell(strings.colRateShort, 0.65f)
                    }
                    dash.monthlyDisbursementItems.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.5f, bold = true)
                            TableDataCell(row.memberName, 2.0f, TextAlign.Start)
                            TableDataCell(fmt(row.amount), 1.05f, TextAlign.End, FreshOrangeDeepText, bold = true)
                            TableDataCell(BachatGatViewModel.formatRate(row.interestRatePercent), 0.65f, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 2.5f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(fmt(dash.monthlyDisbursedAmount), 1.05f, TextAlign.End, FreshBlueDeepText, bold = true)
                        TableDataCell("—", 0.65f, color = FreshBlueDeepText)
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyOtherLedgerScreen(
    title: String,
    emptyMessage: String,
    monthLabel: String,
    items: List<MonthlyLedgerItemRow>,
    isIncome: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val fmt = ReportGenerator::formatRupees
    val totalAmount = items.sumOf { it.amount }
    val accent = if (isIncome) FreshGreenDeepText else FreshOrangeDeepText
    val icon = if (isIncome) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown
    val badgeBg = if (isIncome) FreshGreenContainer else FreshOrangeContainer

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            DetailSubScreenTopBar(
                title = title,
                subtitle = "${fmt(totalAmount)} (${items.size})",
                onBack = onBack
            )
        }

        item {
            SavingMonthSelectorBar(
                monthYearLabel = monthLabel,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        item {
            BankingTableSectionCard(
                title = title,
                accentColor = accent
            ) {
                if (items.isEmpty()) {
                    EmptyMonthSectionBox(
                        icon = icon,
                        message = emptyMessage,
                        iconBg = badgeBg,
                        iconTint = accent
                    )
                } else {
                    TableHeaderRow {
                        TableHeaderCell(strings.colSrNo, 0.45f)
                        TableHeaderCell(strings.colDateShort, 0.95f)
                        TableHeaderCell(strings.colParticulars, 1.8f, TextAlign.Start)
                        TableHeaderCell(strings.colAmountShort, 1.0f, TextAlign.End)
                    }
                    items.forEachIndexed { idx, row ->
                        TableDataRow(index = idx) {
                            TableDataCell("${idx + 1}", 0.45f, bold = true)
                            TableDataCell(ReportGenerator.formatDate(row.dateMillis), 0.95f)
                            TableDataCell(row.title, 1.8f, TextAlign.Start)
                            TableDataCell(fmt(row.amount), 1.0f, TextAlign.End, accent, bold = true)
                        }
                    }
                    TableFooterRow {
                        TableDataCell(strings.colTotalRow, 3.2f, TextAlign.Start, FreshBlueDeepText, bold = true)
                        TableDataCell(fmt(totalAmount), 1.0f, TextAlign.End, FreshBlueDeepText, bold = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMonthSectionBox(
    icon: ImageVector,
    message: String,
    iconBg: Color = FreshBlueLightContainer,
    iconTint: Color = FreshBluePrimary
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = iconBg,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = message,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = CrispInkSecondary,
            textAlign = TextAlign.Center
        )
    }
}
