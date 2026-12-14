package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.model.BatchMemberEntryInput
import com.bachatgat.app.data.model.MonthlyBatchMemberRow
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
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.theme.SoftGoldChampagne
import com.bachatgat.app.ui.viewmodel.BachatGatViewModel

private data class EditableRowDraft(
    val savingText: String,
    val principalText: String,
    val interestText: String,
    val fineText: String
)

private val COL_SR_WIDTH = 40.dp
private val COL_NAME_WIDTH = 136.dp
private val COL_SAVING_WIDTH = 86.dp
private val COL_PRINCIPAL_WIDTH = 84.dp
private val COL_INTEREST_WIDTH = 80.dp
private val COL_FINE_WIDTH = 74.dp
private val COL_TOTAL_WIDTH = 96.dp

@Composable
fun MonthlyBatchEntryTable(
    yearMonthKey: String,
    monthLabel: String,
    rows: List<MonthlyBatchMemberRow>,
    isMonthEditable: Boolean,
    onSaveBatch: (List<BatchMemberEntryInput>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val horizontalScroll = rememberScrollState()

    val drafts = remember(yearMonthKey, rows) {
        mutableStateMapOf<String, EditableRowDraft>().apply {
            rows.forEach { row ->
                put(
                    row.memberId,
                    EditableRowDraft(
                        savingText = formatCellNumber(row.savingAmount),
                        principalText = formatCellNumber(row.principalPaid),
                        interestText = formatCellNumber(row.interestPaid),
                        fineText = formatCellNumber(row.finePaid)
                    )
                )
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.batchEntryTitle} ($monthLabel)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBlueDeepText
                    )
                    Text(
                        text = strings.batchEntrySubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isMonthEditable) FreshSkyContainer else FreshOrangeContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMonthEditable) Icons.Outlined.SwipeRight else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (isMonthEditable) FreshBluePrimary else FreshOrangeDeepText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isMonthEditable) strings.batchScrollHint else strings.monthLockedBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isMonthEditable) FreshBlueDeepText else FreshOrangeDeepText,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isMonthEditable) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FreshOrangeContainer,
                    border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = strings.monthLockedBadge,
                            tint = FreshOrangeDeepText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.monthLockedMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = FreshOrangeDeepText
                        )
                    }
                }
            }

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noMembersYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val rowValues = rows.map { row ->
                    val draft = drafts[row.memberId] ?: EditableRowDraft(
                        savingText = formatCellNumber(row.savingAmount),
                        principalText = formatCellNumber(row.principalPaid),
                        interestText = formatCellNumber(row.interestPaid),
                        fineText = formatCellNumber(row.finePaid)
                    )
                    val savVal = draft.savingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val prinVal = draft.principalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val intVal = draft.interestText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val fineVal = draft.fineText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val rowTotal = savVal + prinVal + intVal + fineVal
                    Triple(row, draft, rowTotal)
                }

                val sumSaving = rowValues.sumOf { (_, d, _) -> d.savingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumPrincipal = rowValues.sumOf { (_, d, _) -> d.principalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumInterest = rowValues.sumOf { (_, d, _) -> d.interestText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumFine = rowValues.sumOf { (_, d, _) -> d.fineText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumGrand = rowValues.sumOf { it.third }

                val rowHeight = 56.dp
                val footerHeight = 40.dp

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SoftGoldBorder),
                    color = PureWhiteSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_entry_table")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Sticky Left Pane: Sr.No + Member Name
                        Column(modifier = Modifier.width(COL_SR_WIDTH + COL_NAME_WIDTH)) {
                            Row(
                                modifier = Modifier
                                    .background(FreshBluePrimary)
                                    .height(50.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeaderCellBox(strings.colSrNo, COL_SR_WIDTH, height = 50.dp)
                                VerticalHeaderDivider()
                                HeaderCellBox(strings.colMemberName, COL_NAME_WIDTH, height = 50.dp, align = TextAlign.Start)
                            }

                            rowValues.forEachIndexed { idx, (row, _, _) ->
                                val rowBg = if (idx % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f)
                                Row(
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .background(rowBg),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.width(COL_SR_WIDTH),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = FreshBlueDeepText
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .width(COL_NAME_WIDTH)
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = row.memberName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.activeLoanRemaining > 0.01) {
                                            val halfTag = if (row.isHalfMonthInterestApplied) {
                                                " • ${strings.halfMonthInterestShortBadge}"
                                            } else ""
                                            Text(
                                                text = "कर्ज: ${ReportGenerator.formatRupees(row.activeLoanRemaining)} (${BachatGatViewModel.formatRate(row.activeLoanRatePercent)})$halfTag",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = FreshOrangeDeepText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(footerHeight)
                                    .background(FreshBlueLightContainer)
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "${strings.colGrandTotal} (${rows.size})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshBlueDeepText,
                                    maxLines = 1
                                )
                            }
                        }

                        // Crisp Sticky Divider
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(FreshBluePrimary.copy(alpha = 0.35f))
                        )

                        // Horizontally Scrollable Numeric Entry Columns
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScroll)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(FreshBluePrimary)
                                    .height(50.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeaderCellBox(strings.colSavingAmount, COL_SAVING_WIDTH, height = 50.dp)
                                VerticalHeaderDivider()
                                Column(
                                    modifier = Modifier.width(COL_PRINCIPAL_WIDTH + COL_INTEREST_WIDTH + 1.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.colLoanInstallmentGroup,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.35f), thickness = 1.dp)
                                    Row(
                                        modifier = Modifier.height(25.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HeaderCellBox(strings.colPrincipal, COL_PRINCIPAL_WIDTH, height = 25.dp)
                                        VerticalHeaderDivider(height = 25.dp)
                                        HeaderCellBox(strings.colInterest, COL_INTEREST_WIDTH, height = 25.dp)
                                    }
                                }
                                VerticalHeaderDivider()
                                HeaderCellBox(strings.colFine, COL_FINE_WIDTH, height = 50.dp)
                                VerticalHeaderDivider()
                                HeaderCellBox(strings.colGrandTotal, COL_TOTAL_WIDTH, height = 50.dp)
                            }

                            rowValues.forEachIndexed { idx, (row, draft, rowTotal) ->
                                val rowBg = if (idx % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f)
                                Row(
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .background(rowBg),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BatchNumberCell(
                                        value = draft.savingText,
                                        enabled = isMonthEditable,
                                        width = COL_SAVING_WIDTH,
                                        accentBorder = FreshGreenAccent.copy(alpha = 0.45f),
                                        testTag = "batch_saving_${row.memberId}",
                                        onValueChange = { next ->
                                            drafts[row.memberId] = draft.copy(savingText = sanitizeDecimal(next))
                                        }
                                    )

                                    BatchNumberCell(
                                        value = draft.principalText,
                                        enabled = isMonthEditable,
                                        width = COL_PRINCIPAL_WIDTH,
                                        accentBorder = FreshBluePrimary.copy(alpha = 0.35f),
                                        testTag = "batch_principal_${row.memberId}",
                                        onValueChange = { next ->
                                            drafts[row.memberId] = draft.copy(principalText = sanitizeDecimal(next))
                                        }
                                    )

                                    Spacer(modifier = Modifier.width(1.dp))

                                    BatchNumberCell(
                                        value = draft.interestText,
                                        enabled = isMonthEditable,
                                        width = COL_INTEREST_WIDTH,
                                        accentBorder = FreshSkyBlue.copy(alpha = 0.45f),
                                        testTag = "batch_interest_${row.memberId}",
                                        onValueChange = { next ->
                                            drafts[row.memberId] = draft.copy(interestText = sanitizeDecimal(next))
                                        }
                                    )

                                    BatchNumberCell(
                                        value = draft.fineText,
                                        enabled = isMonthEditable,
                                        width = COL_FINE_WIDTH,
                                        accentBorder = FreshOrangeSecondary.copy(alpha = 0.45f),
                                        testTag = "batch_fine_${row.memberId}",
                                        onValueChange = { next ->
                                            drafts[row.memberId] = draft.copy(fineText = sanitizeDecimal(next))
                                        }
                                    )

                                    Box(
                                        modifier = Modifier
                                            .width(COL_TOTAL_WIDTH)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = FreshGreenContainer.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = ReportGenerator.formatRupees(rowTotal),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = FreshGreenDeepText,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.7f), thickness = 0.8.dp)
                            }

                            Row(
                                modifier = Modifier
                                    .height(footerHeight)
                                    .background(FreshBlueLightContainer),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FooterAmountCell(sumSaving, COL_SAVING_WIDTH)
                                FooterAmountCell(sumPrincipal, COL_PRINCIPAL_WIDTH)
                                Spacer(modifier = Modifier.width(1.dp))
                                FooterAmountCell(sumInterest, COL_INTEREST_WIDTH)
                                FooterAmountCell(sumFine, COL_FINE_WIDTH)
                                FooterAmountCell(sumGrand, COL_TOTAL_WIDTH, highlight = FreshGreenDeepText)
                            }
                        }
                    }
                }

                // Single Save All Button
                val saveBatchInteraction = remember { MutableInteractionSource() }
                Button(
                    enabled = isMonthEditable,
                    interactionSource = saveBatchInteraction,
                    onClick = {
                        val payload = rows.map { row ->
                            val draft = drafts[row.memberId]
                            BatchMemberEntryInput(
                                memberId = row.memberId,
                                activeLoanId = row.activeLoanId,
                                savingAmount = draft?.savingText?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                principalPaid = draft?.principalText?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                interestPaid = draft?.interestText?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                finePaid = draft?.fineText?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            )
                        }
                        onSaveBatch(payload)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreshGreenAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScaleFeedback(saveBatchInteraction, enabled = isMonthEditable)
                        .testTag("batch_save_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = strings.batchSaveAllAction,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.batchSaveAllAction,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCellBox(
    text: String,
    width: Dp,
    height: Dp,
    align: TextAlign = TextAlign.Center
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .padding(horizontal = 4.dp),
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            textAlign = align,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VerticalHeaderDivider(height: Dp = 50.dp) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(Color.White.copy(alpha = 0.35f))
    )
}

@Composable
private fun BatchNumberCell(
    value: String,
    enabled: Boolean,
    width: Dp,
    accentBorder: Color,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 3.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(FreshBluePrimary),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(
                            color = if (enabled) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(7.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (enabled) accentBorder else SoftGoldBorder,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun FooterAmountCell(
    amount: Double,
    width: Dp,
    highlight: Color = FreshBlueDeepText
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = ReportGenerator.formatRupees(amount),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = highlight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatCellNumber(value: Double): String {
    if (value <= 0.0) return "0"
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

private fun sanitizeDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !hasDot) {
            hasDot = true
            sb.append(ch)
        }
    }
    return sb.toString().take(10)
}
