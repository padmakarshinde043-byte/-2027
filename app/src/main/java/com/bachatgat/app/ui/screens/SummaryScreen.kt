package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.PeriodSummary
import com.bachatgat.app.ui.components.CashFlowBreakdownCard
import com.bachatgat.app.ui.components.EmptyStateCard
import com.bachatgat.app.ui.components.PeriodSelectorRow
import com.bachatgat.app.ui.components.TransactionRowCard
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
    onSelectPeriod: (PeriodFilter) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onViewAllTransactions: () -> Unit,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val memberNames = uiState.members.associate { it.id to it.name }
    val summary = uiState.periodSummary
    val overall = uiState.overallSummary
    val recentTransactions = uiState.periodTransactions.take(6)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PeriodSelectorRow(
                selectedPeriod = uiState.selectedPeriod,
                onSelectPeriod = onSelectPeriod
            )
        }

        item {
            HeroCorpusCard(
                overallSummary = overall,
                memberCount = uiState.members.size,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            MetricGridSection(
                summary = summary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            CashFlowBreakdownCard(
                summary = summary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportPdf,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = FreshOrangeContainer,
                        contentColor = FreshOrangeDeepText
                    ),
                    border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("summary_export_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = strings.exportPdf,
                        tint = FreshOrangeSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.exportPdfShort, style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = onExportExcel,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = FreshGreenContainer,
                        contentColor = FreshGreenDeepText
                    ),
                    border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("summary_export_excel_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = strings.exportExcel,
                        tint = FreshGreenAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.exportExcelShort, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.recentTransactions,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (uiState.periodTransactions.isNotEmpty()) {
                    TextButton(
                        onClick = onViewAllTransactions,
                        modifier = Modifier.testTag("summary_view_all_button")
                    ) {
                        Text(text = strings.viewAll, color = FreshBluePrimary)
                    }
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Description,
                    title = strings.noTransactionsYet,
                    subtitle = strings.noTransactionsHint,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(recentTransactions, key = { it.id }) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    memberName = tx.memberId?.let { memberNames[it] },
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroCorpusCard(
    overallSummary: PeriodSummary,
    memberCount: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = PureWhiteSurface,
        border = BorderStroke(1.5.dp, SoftGoldBorder),
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            SoftGoldChampagne,
                            PureWhiteSurface,
                            FreshSkyContainer.copy(alpha = 0.8f)
                        )
                    )
                )
                .drawBehind {
                    drawCircle(
                        color = WarmGoldAccent.copy(alpha = 0.10f),
                        radius = size.minDimension * 0.58f,
                        center = Offset(size.width * 0.94f, size.height * 0.14f)
                    )
                    drawCircle(
                        color = FreshSkyBlue.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.45f,
                        center = Offset(size.width * 0.08f, size.height * 0.92f)
                    )
                }
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.totalCorpus,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = FreshBlueLightContainer,
                        border = BorderStroke(1.dp, FreshBluePrimary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "$memberCount ${strings.membersCountSuffix}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = FreshBlueDeepText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = ReportGenerator.formatRupees(overallSummary.totalGroupCorpus),
                    style = MaterialTheme.typography.displaySmall,
                    color = FreshBluePrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMiniStat(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        label = strings.cashInHand,
                        value = ReportGenerator.formatRupees(overallSummary.cashInHand),
                        bgColor = FreshGreenContainer,
                        accentColor = FreshGreenAccent,
                        valueColor = FreshGreenDeepText,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniStat(
                        icon = Icons.Outlined.AccountBalance,
                        label = strings.bankBalance,
                        value = ReportGenerator.formatRupees(overallSummary.netBankBalance),
                        bgColor = FreshSkyContainer,
                        accentColor = FreshSkyBlue,
                        valueColor = FreshSkyDeepText,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniStat(
                        icon = Icons.Outlined.Payments,
                        label = strings.outstandingLoans,
                        value = ReportGenerator.formatRupees(overallSummary.outstandingLoans),
                        bgColor = FreshOrangeContainer,
                        accentColor = FreshOrangeSecondary,
                        valueColor = FreshOrangeDeepText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    icon: ImageVector,
    label: String,
    value: String,
    bgColor: Color,
    accentColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricGridSection(
    summary: PeriodSummary,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricTile(
                icon = Icons.Outlined.Savings,
                title = strings.monthlySavings,
                value = ReportGenerator.formatRupees(summary.totalSavings),
                tint = FreshGreenAccent,
                container = FreshGreenContainer,
                borderTint = FreshGreenAccent.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricTile(
                icon = Icons.Outlined.Payments,
                title = strings.loansDisbursed,
                value = ReportGenerator.formatRupees(summary.totalLoansDisbursed),
                tint = FreshOrangeSecondary,
                container = FreshOrangeContainer,
                borderTint = FreshOrangeSecondary.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricTile(
                icon = Icons.Outlined.Gavel,
                title = "${strings.interestEarned} व ${strings.lateFees}",
                value = ReportGenerator.formatRupees(summary.totalInterestEarned + summary.totalLateFees),
                tint = FreshSkyBlue,
                container = FreshSkyContainer,
                borderTint = FreshSkyBlue.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricTile(
                icon = Icons.Outlined.ReceiptLong,
                title = strings.otherExpenses,
                value = ReportGenerator.formatRupees(summary.totalOtherExpenses),
                tint = FreshBluePrimary,
                container = FreshBlueLightContainer,
                borderTint = FreshBluePrimary.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMetricTile(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color,
    container: Color,
    borderTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, borderTint),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
