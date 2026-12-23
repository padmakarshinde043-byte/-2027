package com.bachatgat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private val COL_SR_WIDTH = 34.dp
private val COL_NAME_WIDTH = 124.dp
private val COL_SAVING_WIDTH = 80.dp
private val COL_PRINCIPAL_WIDTH = 82.dp
private val COL_INTEREST_WIDTH = 78.dp
private val COL_FINE_WIDTH = 70.dp
private val COL_TOTAL_WIDTH = 88.dp

private val ROW_HEIGHT = 48.dp
private val HEADER_HEIGHT = 42.dp
private val FOOTER_HEIGHT = 34.dp

@Composable
fun MonthlyBatchEntryTable(
    yearMonthKey: String,
    monthLabel: String,
    rows: List<MonthlyBatchMemberRow>,
    isMonthEditable: Boolean,
    isSaving: Boolean = false,
    onSaveBatch: (List<BatchMemberEntryInput>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()

    val initialDrafts = remember(yearMonthKey, rows) {
        rows.associate { row ->
            row.memberId to EditableRowDraft(
                savingText = formatCellNumber(row.savingAmount),
                principalText = formatCellNumber(row.principalPaid),
                interestText = formatCellNumber(row.interestPaid),
                fineText = formatCellNumber(row.finePaid)
            )
        }
    }

    val drafts = remember(yearMonthKey, rows) {
        mutableStateMapOf<String, EditableRowDraft>().apply {
            putAll(initialDrafts)
        }
    }

    // Track if user edited any cell since last load/save (#9)
    var submittedSnapshotKey by remember(yearMonthKey, rows) { mutableStateOf<String?>(null) }
    val currentSnapshotKey by remember {
        derivedStateOf {
            rows.joinToString("|") { row ->
                val d = drafts[row.memberId]
                "${row.memberId}:${d?.savingText.orEmpty()}:${d?.principalText.orEmpty()}:${d?.interestText.orEmpty()}:${d?.fineText.orEmpty()}"
            }
        }
    }
    val initialSnapshotKey = remember(yearMonthKey, rows) {
        rows.joinToString("|") { row ->
            val d = initialDrafts[row.memberId]
            "${row.memberId}:${d?.savingText.orEmpty()}:${d?.principalText.orEmpty()}:${d?.interestText.orEmpty()}:${d?.fineText.orEmpty()}"
        }
    }

    val isDirty by remember(initialSnapshotKey) {
        derivedStateOf {
            val baseline = submittedSnapshotKey ?: initialSnapshotKey
            currentSnapshotKey != baseline
        }
    }

    LaunchedEffect(isSaving) {
        if (!isSaving && submittedSnapshotKey != null) {
            // keep baseline locked at submitted values until user edits again
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Ultra-compact Header (#13)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.batchEntryTitle} • $monthLabel",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    ),
                    color = FreshBlueDeepText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isMonthEditable) FreshSkyContainer else FreshOrangeContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMonthEditable) Icons.Outlined.SwipeRight else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (isMonthEditable) FreshBluePrimary else FreshOrangeDeepText,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isMonthEditable) strings.batchScrollHint else strings.monthLockedBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (isMonthEditable) FreshBlueDeepText else FreshOrangeDeepText,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isMonthEditable) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FreshOrangeContainer,
                    border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = strings.monthLockedBadge,
                            tint = FreshOrangeDeepText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.monthLockedMessage,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                    Triple(row, draft, savVal + prinVal + intVal + fineVal)
                }

                val sumSaving = rowValues.sumOf { (_, d, _) -> d.savingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumPrincipal = rowValues.sumOf { (_, d, _) -> d.principalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumInterest = rowValues.sumOf { (_, d, _) -> d.interestText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumFine = rowValues.sumOf { (_, d, _) -> d.fineText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
                val sumGrand = rowValues.sumOf { it.third }

                val zebraEven = PureWhiteSurface
                val zebraOdd = Color(0xFFF0F6F2) // soft crisp emerald tint (#14)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SoftGoldBorder),
                    color = PureWhiteSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_entry_table")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // LOCKED / STICKY HEADER ROW (#12) — does NOT scroll vertically
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .width(COL_SR_WIDTH + COL_NAME_WIDTH)
                                    .background(FreshBluePrimary)
                                    .height(HEADER_HEIGHT),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeaderCellBox(strings.colSrNo, COL_SR_WIDTH, HEADER_HEIGHT)
                                VerticalHeaderDivider(HEADER_HEIGHT)
                                HeaderCellBox(strings.colMemberName, COL_NAME_WIDTH, HEADER_HEIGHT, align = TextAlign.Start)
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(HEADER_HEIGHT)
                                    .background(Color.White.copy(alpha = 0.55f))
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(horizontalScroll)
                                    .background(FreshBluePrimary)
                                    .height(HEADER_HEIGHT),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeaderCellBox("बचत 🔒", COL_SAVING_WIDTH, HEADER_HEIGHT)
                                VerticalHeaderDivider(HEADER_HEIGHT)
                                Column(
                                    modifier = Modifier.width(COL_PRINCIPAL_WIDTH + COL_INTEREST_WIDTH + 1.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(19.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.colLoanInstallmentGroup,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.35f), thickness = 0.8.dp)
                                    Row(
                                        modifier = Modifier.height(22.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HeaderCellBox(strings.colPrincipal, COL_PRINCIPAL_WIDTH, 22.dp)
                                        VerticalHeaderDivider(22.dp)
                                        HeaderCellBox(strings.colInterest, COL_INTEREST_WIDTH, 22.dp)
                                    }
                                }
                                VerticalHeaderDivider(HEADER_HEIGHT)
                                HeaderCellBox(strings.colFine, COL_FINE_WIDTH, HEADER_HEIGHT)
                                VerticalHeaderDivider(HEADER_HEIGHT)
                                HeaderCellBox(strings.colGrandTotal, COL_TOTAL_WIDTH, HEADER_HEIGHT)
                            }
                        }

                        // VERTICALLY SCROLLABLE ROWS (Header stays locked above!) (#12 + #14)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                                .verticalScroll(verticalScroll)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                // Left Frozen Column (Sr + Member Name)
                                Column(modifier = Modifier.width(COL_SR_WIDTH + COL_NAME_WIDTH)) {
                                    rowValues.forEachIndexed { idx, (row, _, _) ->
                                        val rowBg = if (idx % 2 == 0) zebraEven else zebraOdd
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(ROW_HEIGHT)
                                                .background(rowBg),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.width(COL_SR_WIDTH),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 11.sp
                                                    ),
                                                    color = FreshBlueDeepText
                                                )
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .width(COL_NAME_WIDTH)
                                                    .padding(horizontal = 3.dp)
                                            ) {
                                                Text(
                                                    text = row.memberName,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.5.sp,
                                                        lineHeight = 13.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (row.activeLoanRemaining > 0.01) {
                                                    val halfTag = if (row.isHalfMonthInterestApplied) " ½" else ""
                                                    Text(
                                                        text = "कर्ज ${ReportGenerator.formatRupees(row.activeLoanRemaining)} (${BachatGatViewModel.formatRate(row.activeLoanRatePercent)})$halfTag",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.5.sp,
                                                            lineHeight = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = FreshOrangeDeepText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = Color(0xFFCBD5CE), thickness = 1.dp)
                                    }
                                }

                                // Vertical separator line
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height((ROW_HEIGHT + 1.dp) * rowValues.size)
                                        .background(FreshBluePrimary.copy(alpha = 0.4f))
                                )

                                // Right Horizontally Scrollable Data Cells
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(horizontalScroll)
                                ) {
                                    rowValues.forEachIndexed { idx, (row, draft, rowTotal) ->
                                        val rowBg = if (idx % 2 == 0) zebraEven else zebraOdd
                                        Row(
                                            modifier = Modifier
                                                .height(ROW_HEIGHT)
                                                .background(rowBg),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Saving column is LOCKED / read-only from Group Rule (#11)
                                            LockedSavingCell(
                                                value = draft.savingText.ifBlank { "—" },
                                                width = COL_SAVING_WIDTH
                                            )

                                            BatchNumberCell(
                                                value = draft.principalText,
                                                enabled = isMonthEditable && !isSaving,
                                                width = COL_PRINCIPAL_WIDTH,
                                                accentBorder = FreshBluePrimary.copy(alpha = 0.4f),
                                                testTag = "batch_principal_${row.memberId}",
                                                onValueChange = { next ->
                                                    drafts[row.memberId] = draft.copy(principalText = sanitizeDecimal(next))
                                                }
                                            )

                                            Spacer(modifier = Modifier.width(1.dp))

                                            BatchNumberCell(
                                                value = draft.interestText,
                                                enabled = isMonthEditable && !isSaving,
                                                width = COL_INTEREST_WIDTH,
                                                accentBorder = FreshSkyBlue.copy(alpha = 0.5f),
                                                testTag = "batch_interest_${row.memberId}",
                                                onValueChange = { next ->
                                                    drafts[row.memberId] = draft.copy(interestText = sanitizeDecimal(next))
                                                }
                                            )

                                            BatchNumberCell(
                                                value = draft.fineText,
                                                enabled = isMonthEditable && !isSaving,
                                                width = COL_FINE_WIDTH,
                                                accentBorder = FreshOrangeSecondary.copy(alpha = 0.5f),
                                                testTag = "batch_fine_${row.memberId}",
                                                onValueChange = { next ->
                                                    drafts[row.memberId] = draft.copy(fineText = sanitizeDecimal(next))
                                                }
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .width(COL_TOTAL_WIDTH)
                                                    .padding(horizontal = 3.dp),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = FreshGreenContainer.copy(alpha = 0.85f)
                                                ) {
                                                    Text(
                                                        text = ReportGenerator.formatRupees(rowTotal),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = FreshGreenDeepText,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = Color(0xFFCBD5CE), thickness = 1.dp)
                                    }
                                }
                            }
                        }

                        // Sticky Grand Total Footer Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FreshBlueLightContainer)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(COL_SR_WIDTH + COL_NAME_WIDTH)
                                    .height(FOOTER_HEIGHT)
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "${strings.colGrandTotal} (${rows.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FreshBlueDeepText,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(FOOTER_HEIGHT)
                                    .background(FreshBluePrimary.copy(alpha = 0.4f))
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(horizontalScroll)
                                    .height(FOOTER_HEIGHT),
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

                // Single Save All Button — ONLY active when user modified data (#9 + #10)
                val saveEnabled = isMonthEditable && isDirty && !isSaving
                val saveBatchInteraction = remember { MutableInteractionSource() }
                Button(
                    enabled = saveEnabled,
                    interactionSource = saveBatchInteraction,
                    onClick = {
                        if (!saveEnabled) return@Button
                        submittedSnapshotKey = currentSnapshotKey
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
                        contentColor = Color.White,
                        disabledContainerColor = SoftGoldChampagne,
                        disabledContentColor = Color(0xFF6B7280)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScaleFeedback(saveBatchInteraction, enabled = saveEnabled)
                        .testTag("batch_save_all_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = FreshBluePrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "जतन होत आहे...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = strings.batchSaveAllAction,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDirty) strings.batchSaveAllAction else "बदल करा (जतन करण्यासाठी)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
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
            .padding(horizontal = 3.dp),
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                lineHeight = 12.sp
            ),
            color = Color.White,
            textAlign = align,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VerticalHeaderDivider(height: Dp = HEADER_HEIGHT) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(Color.White.copy(alpha = 0.35f))
    )
}

@Composable
private fun LockedSavingCell(
    value: String,
    width: Dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .padding(horizontal = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    color = FreshGreenContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp)
                )
                .border(
                    width = 0.8.dp,
                    color = FreshGreenAccent.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "नियमाप्रमाणे लॉक",
                    tint = FreshGreenDeepText.copy(alpha = 0.7f),
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = FreshGreenDeepText,
                    maxLines = 1
                )
            }
        }
    }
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
                        .height(34.dp)
                        .background(
                            color = if (enabled) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (enabled) accentBorder else SoftGoldBorder,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    // Intentionally blank when empty — NO "0" prefill/placeholder (#8)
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
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = ReportGenerator.formatRupees(amount),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.5.sp
            ),
            color = highlight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatCellNumber(value: Double): String {
    if (value <= 0.0) return ""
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
