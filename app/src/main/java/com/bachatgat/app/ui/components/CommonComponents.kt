package com.bachatgat.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.R
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.SavingGroupEntity
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.OfficerRole
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.PeriodSummary
import com.bachatgat.app.data.model.TransactionType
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
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftGoldChampagne
import com.bachatgat.app.ui.theme.SoftWarmOutline
import com.bachatgat.app.ui.theme.WarmWhiteGoldenBg
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel

/**
 * Zero-overhead tactile hook; native Material ripple provides responsive feedback
 * without allocating per-card RenderNodes or press-state coroutine collectors.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.pressScaleFeedback(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true
): Modifier = this

@Composable
fun fintechTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = FreshBluePrimary,
    unfocusedBorderColor = SoftWarmOutline,
    focusedLabelColor = FreshBluePrimary,
    unfocusedLabelColor = CrispInkSecondary,
    cursorColor = FreshBluePrimary,
    focusedTextColor = CrispInkPrimary,
    unfocusedTextColor = CrispInkPrimary,
    focusedContainerColor = PureWhiteSurface,
    unfocusedContainerColor = WarmWhiteGoldenBg.copy(alpha = 0.6f)
)

/**
 * Crisp multi-color Google 'G' mark drawn purely with Jetpack Compose Canvas.
 */
@Composable
fun GoogleGIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}

fun transactionIcon(type: TransactionType): ImageVector = when (type) {
    TransactionType.MONTHLY_SAVING -> Icons.Outlined.Savings
    TransactionType.EXTRA_SAVING -> Icons.Outlined.Savings
    TransactionType.SAVING_REFUND -> Icons.Outlined.Payments
    TransactionType.LOAN_DISBURSED -> Icons.Outlined.Payments
    TransactionType.LOAN_REPAYMENT -> Icons.Outlined.AddCard
    TransactionType.LOAN_INTEREST -> Icons.Outlined.Percent
    TransactionType.LATE_FEE -> Icons.Outlined.Gavel
    TransactionType.BANK_DEPOSIT -> Icons.Outlined.AccountBalance
    TransactionType.BANK_WITHDRAWAL -> Icons.Outlined.AccountBalanceWallet
    TransactionType.BANK_LOAN_REPAYMENT -> Icons.Outlined.AccountBalance
    TransactionType.BANK_INTEREST_RECEIVED -> Icons.Outlined.Percent
    TransactionType.BANK_INTEREST_PAID -> Icons.Outlined.Percent
    TransactionType.OTHER_EXPENSE -> Icons.Outlined.ReceiptLong
    TransactionType.OTHER_INCOME -> Icons.Outlined.AttachMoney
    TransactionType.EXTERNAL_BORROWING -> Icons.Outlined.AccountBalance
    TransactionType.EXTERNAL_INVESTMENT_DISBURSED -> Icons.Outlined.TrendingUp
    TransactionType.EXTERNAL_INVESTMENT_PRINCIPAL_RETURN -> Icons.Outlined.Savings
    TransactionType.EXTERNAL_INVESTMENT_INTEREST -> Icons.Outlined.Percent
}

@Composable
fun transactionBadgeColors(type: TransactionType): Pair<Color, Color> = when (type) {
    TransactionType.MONTHLY_SAVING,
    TransactionType.EXTRA_SAVING,
    TransactionType.LOAN_REPAYMENT,
    TransactionType.OTHER_INCOME,
    TransactionType.EXTERNAL_BORROWING,
    TransactionType.BANK_INTEREST_RECEIVED,
    TransactionType.EXTERNAL_INVESTMENT_PRINCIPAL_RETURN,
    TransactionType.EXTERNAL_INVESTMENT_INTEREST -> FreshGreenContainer to FreshGreenAccent

    TransactionType.BANK_DEPOSIT,
    TransactionType.BANK_WITHDRAWAL -> FreshSkyContainer to FreshSkyBlue

    TransactionType.LOAN_INTEREST,
    TransactionType.LATE_FEE -> FreshBlueLightContainer to FreshBluePrimary

    TransactionType.LOAN_DISBURSED,
    TransactionType.SAVING_REFUND,
    TransactionType.BANK_LOAN_REPAYMENT,
    TransactionType.BANK_INTEREST_PAID,
    TransactionType.OTHER_EXPENSE,
    TransactionType.EXTERNAL_INVESTMENT_DISBURSED -> FreshOrangeContainer to FreshOrangeSecondary
}

@Composable
fun BrandTopHeader(
    activeGroup: SavingGroupEntity,
    groupCode: String = activeGroup.id,
    loggedInMemberLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PureWhiteSurface,
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // SmartBachat Plus Deep Navy -> Emerald -> Gold brand accent hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(FreshBluePrimary, FreshGreenAccent, FreshOrangeSecondary, FreshBluePrimary)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FreshBluePrimary,
                    border = BorderStroke(1.2.dp, FreshOrangeSecondary.copy(alpha = 0.7f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.smart_bachat_logo),
                        contentDescription = activeGroup.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("app_brand_logo")
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeGroup.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = FreshBlueDeepText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("app_brand_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (groupCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = FreshBlueLightContainer
                            ) {
                                Text(
                                    text = "[ ${strings.groupCodeBadgePrefix} $groupCode ]",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FreshBlueDeepText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!loggedInMemberLabel.isNullOrBlank()) {
                            Text(
                                text = loggedInMemberLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = FreshGreenDeepText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = SoftGoldBorder, thickness = 1.dp)
        }
    }
}

@Composable
fun PeriodSelectorRow(
    selectedPeriod: PeriodFilter,
    onSelectPeriod: (PeriodFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PeriodFilter.entries.forEach { period ->
            val selected = period == selectedPeriod
            FilterChip(
                selected = selected,
                onClick = { onSelectPeriod(period) },
                shape = RoundedCornerShape(12.dp),
                label = {
                    Text(
                        text = strings.periodLabel(period),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = PureWhiteSurface,
                    labelColor = CrispInkSecondary,
                    selectedContainerColor = FreshBlueLightContainer,
                    selectedLabelColor = FreshBluePrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = SoftGoldBorder,
                    selectedBorderColor = FreshBluePrimary
                ),
                modifier = Modifier.testTag("period_chip_${period.name.lowercase()}")
            )
        }
    }
}

@Composable
fun CashFlowBreakdownCard(
    summary: PeriodSummary,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val savingsColor = FreshGreenAccent
    val otherInflowColor = FreshSkyBlue
    val outflowColor = FreshOrangeSecondary
    val trackColor = SoftGoldChampagne

    val totalVolume = (summary.totalInflow + summary.totalOutflow).coerceAtLeast(1.0)
    val savingsRatio = (summary.totalSavings / totalVolume).toFloat().coerceIn(0f, 1f)
    val otherInflowRatio = ((summary.totalInflow - summary.totalSavings) / totalVolume).toFloat().coerceIn(0f, 1f)
    val outflowRatio = (summary.totalOutflow / totalVolume).toFloat().coerceIn(0f, 1f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.cashFlowBreakdown,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = CrispInkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FreshBlueLightContainer
                ) {
                    Text(
                        text = "${summary.transactionCount} ${strings.entriesCountSuffix}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBluePrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius
                )
                if (summary.totalInflow + summary.totalOutflow > 0.0) {
                    var currentX = 0f
                    val gap = 3.dp.toPx()

                    val w1 = (size.width * savingsRatio).coerceAtLeast(if (savingsRatio > 0f) 8f else 0f)
                    if (w1 > 0f) {
                        drawRoundRect(
                            color = savingsColor,
                            topLeft = Offset(currentX, 0f),
                            size = Size(w1.coerceAtMost(size.width - currentX), size.height),
                            cornerRadius = radius
                        )
                        currentX += w1 + gap
                    }

                    val w2 = (size.width * otherInflowRatio).coerceAtLeast(if (otherInflowRatio > 0f) 8f else 0f)
                    if (w2 > 0f && currentX < size.width) {
                        drawRoundRect(
                            color = otherInflowColor,
                            topLeft = Offset(currentX, 0f),
                            size = Size(w2.coerceAtMost(size.width - currentX), size.height),
                            cornerRadius = radius
                        )
                        currentX += w2 + gap
                    }

                    val w3 = (size.width * outflowRatio).coerceAtLeast(if (outflowRatio > 0f) 8f else 0f)
                    if (w3 > 0f && currentX < size.width) {
                        drawRoundRect(
                            color = outflowColor,
                            topLeft = Offset(currentX, 0f),
                            size = Size((size.width - currentX).coerceAtLeast(0f), size.height),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(FreshGreenContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDownward,
                            contentDescription = strings.inflow,
                            tint = FreshGreenAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.inflow,
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispInkSecondary
                        )
                        Text(
                            text = ReportGenerator.formatRupees(summary.totalInflow),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshGreenAccent
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.outflow,
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispInkSecondary
                        )
                        Text(
                            text = ReportGenerator.formatRupees(summary.totalOutflow),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshOrangeSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(FreshOrangeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = strings.outflow,
                            tint = FreshOrangeSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    transaction: TransactionEntity,
    memberName: String?,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val type = BachatGatViewModel.parseTransactionType(transaction.type)
    val (badgeBg, badgeFg) = transactionBadgeColors(type)
    val amountColor = if (type.isCashInflow) FreshGreenAccent else FreshOrangeSecondary
    val prefix = if (type.isCashInflow) "+" else "−"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("transaction_card_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = transactionIcon(type),
                    contentDescription = strings.transactionTypeLabel(type),
                    tint = badgeFg,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.transactionTypeLabel(type),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = CrispInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = buildString {
                    if (!memberName.isNullOrBlank()) {
                        append(memberName)
                        append(" • ")
                    }
                    append(ReportGenerator.formatDate(transaction.dateMillis))
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispInkSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefix${ReportGenerator.formatRupees(transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = amountColor
                )
            }

            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_transaction_${transaction.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = CrispInkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(FreshBlueLightContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = FreshBluePrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = CrispInkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispInkSecondary
            )
        }
    }
}
