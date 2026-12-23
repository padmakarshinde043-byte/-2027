package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.bachatgat.app.data.model.ConsolidatedGroupOpeningInput
import com.bachatgat.app.data.model.ConsolidatedMemberOpeningRow
import com.bachatgat.app.data.model.ConsolidatedOpeningMapper
import com.bachatgat.app.data.model.MasterRegisterCalculator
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EditableMemberOpeningFields(
    val memberId: String,
    val memberName: String,
    val totalSaving: String,
    val extraSaving: String,
    val savingRefund: String,
    val totalLoanTaken: String,
    val totalLoanRepaid: String,
    val loanInterestRate: Double,
    val totalInterestPaid: String,
    val totalFinePaid: String,
    val totalOtherInflow: String
)

private enum class OpeningDatePickerTarget {
    ESTABLISHMENT,
    CUTOFF
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidatedOpeningScreen(
    uiState: BachatGatUiState,
    initialInput: ConsolidatedGroupOpeningInput,
    onQuickAddMember: () -> Unit,
    onSaveConsolidated: (ConsolidatedGroupOpeningInput) -> Unit,
    onFinalizeConsolidated: (ConsolidatedGroupOpeningInput) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val activeGroup = uiState.activeGroup ?: return
    val isFinalized = activeGroup.openingFinalized
    val regularRate = activeGroup.interestRatePercent.takeIf { it > 0.0 } ?: 1.0
    val secondaryRate = activeGroup.secondaryInterestRatePercent.takeIf { it > 0.0 } ?: 2.0

    var establishmentDateMillis by remember(initialInput) {
        mutableLongStateOf(initialInput.establishmentDateMillis)
    }
    var cutoffDateMillis by remember(initialInput) {
        mutableLongStateOf(initialInput.cutoffDateMillis)
    }

    var bankBalanceText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.bankBalance)) }
    var bankLoanTakenText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.bankLoanTaken)) }
    var bankLoanRepaidText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.bankLoanRepaid)) }
    var bankIntRecText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.bankInterestReceived)) }
    var bankIntPaidText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.bankInterestPaid)) }
    var groupExpenseText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.totalGroupExpense)) }
    var groupOtherIncomeText by remember(initialInput) { mutableStateOf(formatInputNumber(initialInput.totalGroupOtherIncome)) }

    val memberFields = remember(initialInput) {
        mutableStateMapOf<String, EditableMemberOpeningFields>().apply {
            initialInput.memberRows.forEach { row ->
                put(row.memberId, row.toEditableFields())
            }
        }
    }

    // Preserve user edits while dynamically adding any newly created members from "+ नवीन सभासद"
    LaunchedEffect(uiState.members) {
        uiState.members.forEach { m ->
            val existing = memberFields[m.id]
            if (existing == null) {
                memberFields[m.id] = EditableMemberOpeningFields(
                    memberId = m.id,
                    memberName = m.name,
                    totalSaving = "",
                    extraSaving = "",
                    savingRefund = "",
                    totalLoanTaken = "",
                    totalLoanRepaid = "",
                    loanInterestRate = regularRate,
                    totalInterestPaid = "",
                    totalFinePaid = "",
                    totalOtherInflow = ""
                )
            } else if (existing.memberName != m.name) {
                memberFields[m.id] = existing.copy(memberName = m.name)
            }
        }
    }

    var activeDatePicker by remember { mutableStateOf<OpeningDatePickerTarget?>(null) }
    var showQuickFillDialog by remember { mutableStateOf(false) }
    var showConfirmSaveDialog by remember { mutableStateOf(false) }
    var showConfirmFinalizeDialog by remember { mutableStateOf(false) }

    val currentInput = remember(
        establishmentDateMillis,
        cutoffDateMillis,
        bankBalanceText,
        bankLoanTakenText,
        bankLoanRepaidText,
        bankIntRecText,
        bankIntPaidText,
        groupExpenseText,
        groupOtherIncomeText,
        uiState.members,
        memberFields.toMap()
    ) {
        val orderedRows = uiState.members.map { m ->
            val f = memberFields[m.id]
            ConsolidatedMemberOpeningRow(
                memberId = m.id,
                memberName = m.name,
                totalSaving = parseNonNegDouble(f?.totalSaving),
                extraSaving = parseNonNegDouble(f?.extraSaving),
                savingRefund = parseNonNegDouble(f?.savingRefund),
                totalLoanTaken = parseNonNegDouble(f?.totalLoanTaken),
                totalLoanRepaid = parseNonNegDouble(f?.totalLoanRepaid),
                loanInterestRate = f?.loanInterestRate ?: regularRate,
                totalInterestPaid = parseNonNegDouble(f?.totalInterestPaid),
                totalFinePaid = parseNonNegDouble(f?.totalFinePaid),
                totalOtherInflow = parseNonNegDouble(f?.totalOtherInflow)
            )
        }
        ConsolidatedGroupOpeningInput(
            establishmentDateMillis = establishmentDateMillis,
            cutoffDateMillis = cutoffDateMillis,
            bankBalance = parseNonNegDouble(bankBalanceText),
            bankLoanTaken = parseNonNegDouble(bankLoanTakenText),
            bankLoanRepaid = parseNonNegDouble(bankLoanRepaidText),
            bankInterestReceived = parseNonNegDouble(bankIntRecText),
            bankInterestPaid = parseNonNegDouble(bankIntPaidText),
            totalGroupExpense = parseNonNegDouble(groupExpenseText),
            totalGroupOtherIncome = parseNonNegDouble(groupOtherIncomeText),
            memberRows = orderedRows,
            hasExistingOpeningData = initialInput.hasExistingOpeningData
        )
    }

    val recon = remember(currentInput) {
        ConsolidatedOpeningMapper.computeReconciliation(currentInput)
    }
    val hasLoanRepaidError = remember(currentInput) {
        currentInput.memberRows.any { it.totalLoanRepaid > it.totalLoanTaken + 0.009 }
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.US) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header bar
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, SoftGoldBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("consolidated_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.backAction,
                            tint = FreshBluePrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.consolidatedOpeningTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshBlueDeepText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.consolidatedOpeningSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Finalized lock banner OR existing draft notice
        if (isFinalized) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FreshOrangeContainer,
                    border = BorderStroke(1.dp, FreshOrangeSecondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = "फायनलाईज झाले",
                            tint = FreshOrangeDeepText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "वन-टाइम सेटअप फायनलाईज झालेला आहे. यामध्ये आता बदल करता येणार नाहीत. चुकीने फायनलाईज झाले असल्यास सुपर अ‍ॅडमिनकडून रिसेट करून घ्या.",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshOrangeDeepText
                        )
                    }
                }
            }
        } else if (initialInput.hasExistingOpeningData) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FreshSkyContainer,
                    border = BorderStroke(1.dp, FreshSkyBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = FreshBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.consolidatedExistingNotice,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = FreshSkyDeepText
                        )
                    }
                }
            }
        }

        // Step 1: Establishment & Consolidated Cut-Off Date Card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OpeningDateChip(
                            label = strings.masterRegisterEstDateLabel,
                            dateText = dateFormatter.format(Date(establishmentDateMillis)),
                            bgColor = SoftGoldChampagne.copy(alpha = 0.75f),
                            borderColor = SoftGoldBorder,
                            textColor = FreshOrangeDeepText,
                            onClick = { activeDatePicker = OpeningDatePickerTarget.ESTABLISHMENT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("consolidated_pick_est_date")
                        )
                        OpeningDateChip(
                            label = strings.consolidatedCutoffDateLabel,
                            dateText = dateFormatter.format(Date(cutoffDateMillis)),
                            bgColor = FreshBlueLightContainer.copy(alpha = 0.75f),
                            borderColor = FreshBluePrimary.copy(alpha = 0.45f),
                            textColor = FreshBlueDeepText,
                            onClick = { activeDatePicker = OpeningDatePickerTarget.CUTOFF },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("consolidated_pick_cutoff_date")
                        )
                    }
                    Text(
                        text = strings.consolidatedCutoffHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Step 2: Member-Wise Consolidated Table (Cols 14..22)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.consolidatedMemberTableTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshBlueDeepText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val addMemberInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onQuickAddMember,
                            interactionSource = addMemberInteraction,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = FreshBlueLightContainer,
                                contentColor = FreshBlueDeepText
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(addMemberInteraction)
                                .testTag("consolidated_add_member_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GroupAdd,
                                contentDescription = strings.addMember,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.addMember,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val quickFillInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = { showQuickFillDialog = true },
                            interactionSource = quickFillInteraction,
                            enabled = uiState.members.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FreshGreenAccent.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FreshGreenDeepText),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScaleFeedback(quickFillInteraction, enabled = uiState.members.isNotEmpty())
                                .testTag("consolidated_quick_fill_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = strings.consolidatedQuickFillButton,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.consolidatedQuickFillButton,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = strings.consolidatedLoanHelperHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = FreshOrangeDeepText
                    )

                    if (uiState.members.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftGoldChampagne.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.noMembersYet,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = FreshOrangeDeepText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        ConsolidatedMemberEditableTable(
                            members = uiState.members.map { it.id to it.name },
                            memberFields = memberFields,
                            regularRate = regularRate,
                            secondaryRate = secondaryRate,
                            onFieldChange = { memberId, updated ->
                                memberFields[memberId] = updated
                            }
                        )
                    }

                    if (hasLoanRepaidError) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FreshOrangeContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.consolidatedLoanRepaidExceedsError,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshOrangeDeepText,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Step 3: Group-Level Bank, Borrowing & Expense Consolidated Fields
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = strings.consolidatedGroupSectionTitle,
                            tint = FreshBluePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.consolidatedGroupSectionTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshBlueDeepText
                        )
                    }

                    NumericOpeningField(
                        label = strings.consolidatedBankBalanceLabel,
                        value = bankBalanceText,
                        onValueChange = { bankBalanceText = filterDecimal(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("consolidated_bank_balance_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericOpeningField(
                            label = strings.consolidatedBankLoanTakenLabel,
                            value = bankLoanTakenText,
                            onValueChange = { bankLoanTakenText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                        NumericOpeningField(
                            label = strings.consolidatedBankLoanRepaidLabel,
                            value = bankLoanRepaidText,
                            onValueChange = { bankLoanRepaidText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericOpeningField(
                            label = strings.consolidatedBankIntRecLabel,
                            value = bankIntRecText,
                            onValueChange = { bankIntRecText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                        NumericOpeningField(
                            label = strings.consolidatedBankIntPaidLabel,
                            value = bankIntPaidText,
                            onValueChange = { bankIntPaidText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericOpeningField(
                            label = strings.consolidatedGroupExpenseLabel,
                            value = groupExpenseText,
                            onValueChange = { groupExpenseText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                        NumericOpeningField(
                            label = strings.consolidatedGroupOtherIncLabel,
                            value = groupOtherIncomeText,
                            onValueChange = { groupOtherIncomeText = filterDecimal(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Step 4: Live Reconciliation Check Card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(
                    1.2.dp,
                    if (recon.isBalanced) FreshGreenAccent.copy(alpha = 0.55f) else FreshOrangeSecondary.copy(alpha = 0.7f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.consolidatedReconTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = FreshBlueDeepText,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (recon.isBalanced) FreshGreenContainer else FreshOrangeContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (recon.isBalanced) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (recon.isBalanced) FreshGreenAccent else FreshOrangeSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (recon.isBalanced) strings.consolidatedReconOkBadge else strings.consolidatedReconWarnBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (recon.isBalanced) FreshGreenDeepText else FreshOrangeDeepText
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.6f))

                    ReconLineRow(
                        label = "एकूण संचित बचत (14 + 15 - 16)",
                        value = ReportGenerator.formatRupees(recon.netSavings),
                        valueColor = FreshGreenDeepText
                    )
                    ReconLineRow(
                        label = "एकूण येणे कर्ज बाकी (19)",
                        value = ReportGenerator.formatRupees(recon.totalOutstandingLoans),
                        valueColor = FreshBlueDeepText
                    )
                    ReconLineRow(
                        label = "बँक खात्यातील शिल्लक",
                        value = ReportGenerator.formatRupees(recon.bankBalance),
                        valueColor = FreshSkyDeepText
                    )
                    ReconLineRow(
                        label = strings.consolidatedCashAutoLabel,
                        value = ReportGenerator.formatRupees(recon.calculatedCashInHand),
                        valueColor = if (recon.isBalanced) FreshGreenDeepText else FreshOrangeDeepText,
                        highlightBg = if (recon.isBalanced) FreshGreenContainer.copy(alpha = 0.6f) else FreshOrangeContainer.copy(alpha = 0.75f)
                    )
                    HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.6f))
                    ReconLineRow(
                        label = strings.groupTotalCorpusStrip,
                        value = ReportGenerator.formatRupees(recon.totalCorpus),
                        valueColor = FreshBlueDeepText
                    )
                    ReconLineRow(
                        label = strings.perMemberShareStrip,
                        value = ReportGenerator.formatRupees(recon.perMemberShare),
                        valueColor = FreshOrangeDeepText
                    )

                    if (!recon.isBalanced) {
                        Text(
                            text = strings.consolidatedReconWarnBody,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = FreshOrangeDeepText
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val saveConsolidatedInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = { showConfirmSaveDialog = true },
                            interactionSource = saveConsolidatedInteraction,
                            enabled = !isFinalized && !hasLoanRepaidError && uiState.members.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (isFinalized) SoftGoldBorder else FreshBluePrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .pressScaleFeedback(
                                    saveConsolidatedInteraction,
                                    enabled = !isFinalized && !hasLoanRepaidError && uiState.members.isNotEmpty()
                                )
                                .testTag("consolidated_save_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = "सेव (ड्राफ्ट)",
                                tint = if (isFinalized) Color.Gray else FreshBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "सेव (ड्राफ्ट)",
                                color = if (isFinalized) Color.Gray else FreshBluePrimary,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { showConfirmFinalizeDialog = true },
                            enabled = !isFinalized && !hasLoanRepaidError && uiState.members.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshGreenAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("consolidated_finalize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "फायनलाईज",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isFinalized) "फायनलाईज झाले" else "फायनलाईज",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // DatePicker Modal
    activeDatePicker?.let { target ->
        val initialMillis = when (target) {
            OpeningDatePickerTarget.ESTABLISHMENT -> establishmentDateMillis
            OpeningDatePickerTarget.CUTOFF -> cutoffDateMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { chosen ->
                            when (target) {
                                OpeningDatePickerTarget.ESTABLISHMENT -> establishmentDateMillis = chosen
                                OpeningDatePickerTarget.CUTOFF -> cutoffDateMillis = chosen
                            }
                        }
                        activeDatePicker = null
                    }
                ) {
                    Text(strings.save, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) {
                    Text(strings.cancel, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Quick-Fill Savings Dialog (Months x Monthly Saving OR Direct Total Amount)
    if (showQuickFillDialog) {
        var monthsText by remember { mutableStateOf("") }
        var directAmountText by remember { mutableStateOf("") }
        val parsedMonths = monthsText.toIntOrNull()?.coerceIn(1, 360)
        val computedFromMonths = parsedMonths?.let { it * activeGroup.monthlySavingAmount }
        val finalAmount = parseNonNegDouble(directAmountText).takeIf { it > 0.0 } ?: (computedFromMonths ?: 0.0)

        AlertDialog(
            onDismissRequest = { showQuickFillDialog = false },
            title = {
                Text(
                    text = strings.consolidatedQuickFillTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${strings.monthlySavingDefault}: ${ReportGenerator.formatRupees(activeGroup.monthlySavingAmount)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshBlueDeepText
                    )
                    OutlinedTextField(
                        value = monthsText,
                        onValueChange = { raw ->
                            monthsText = raw.filter { it.isDigit() }.take(3)
                            val m = monthsText.toIntOrNull()
                            if (m != null && m > 0) {
                                directAmountText = formatInputNumber(m * activeGroup.monthlySavingAmount)
                            }
                        },
                        label = { Text(strings.consolidatedQuickFillMonthsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = directAmountText,
                        onValueChange = { directAmountText = filterDecimal(it) },
                        label = { Text(strings.consolidatedQuickFillAmountLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (finalAmount > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FreshGreenContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "प्रत्येक सभासदाची संकलित बचत: ${ReportGenerator.formatRupees(finalAmount)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshGreenDeepText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (finalAmount > 0.0) {
                            val formatted = formatInputNumber(finalAmount)
                            uiState.members.forEach { m ->
                                val cur = memberFields[m.id] ?: EditableMemberOpeningFields(
                                    memberId = m.id,
                                    memberName = m.name,
                                    totalSaving = "",
                                    extraSaving = "",
                                    savingRefund = "",
                                    totalLoanTaken = "",
                                    totalLoanRepaid = "",
                                    loanInterestRate = regularRate,
                                    totalInterestPaid = "",
                                    totalFinePaid = "",
                                    totalOtherInflow = ""
                                )
                                memberFields[m.id] = cur.copy(totalSaving = formatted)
                            }
                        }
                        showQuickFillDialog = false
                    },
                    enabled = finalAmount > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = FreshGreenAccent)
                ) {
                    Text(strings.consolidatedQuickFillApply, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickFillDialog = false }) {
                    Text(strings.cancel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Confirm Save Dialog
    if (showConfirmSaveDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmSaveDialog = false },
            title = {
                Text(
                    text = strings.consolidatedConfirmSaveTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.consolidatedConfirmSaveBody,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftGoldChampagne.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "अखेर दिनांक: ${dateFormatter.format(Date(cutoffDateMillis))}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshBlueDeepText
                            )
                            Text(
                                text = "एकूण बचत: ${ReportGenerator.formatRupees(recon.netSavings)} • बाकी कर्ज: ${ReportGenerator.formatRupees(recon.totalOutstandingLoans)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = FreshGreenDeepText
                            )
                            Text(
                                text = "बँक शिल्लक: ${ReportGenerator.formatRupees(recon.bankBalance)} • हाती रोख: ${ReportGenerator.formatRupees(recon.calculatedCashInHand)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (recon.isBalanced) FreshSkyDeepText else FreshOrangeDeepText
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmSaveDialog = false
                        onSaveConsolidated(currentInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreshGreenAccent)
                ) {
                    Text(strings.save, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSaveDialog = false }) {
                    Text(strings.cancel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Confirm Finalize (Permanent Lock) Dialog
    if (showConfirmFinalizeDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmFinalizeDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "महत्वाची सूचना",
                    tint = FreshOrangeDeepText,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = "माहिती फायनलाईज करायची का?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = FreshOrangeDeepText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "एकदा वन-टाइम सेटअप फायनलाईज केला की त्यामध्ये परत कोणताही बदल करता येणार नाही!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = FreshOrangeDeepText
                    )
                    Text(
                        text = "कृपया सर्व सभासदांची बचत, कर्ज, व्याज आणि बँक शिल्लक अचूक असल्याची खात्री करा. चुका असल्यास आत्ता फक्त 'सेव (ड्राफ्ट)' वापरा.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmFinalizeDialog = false
                        onFinalizeConsolidated(currentInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FreshOrangeDeepText),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_finalize_opening_button")
                ) {
                    Text("होय, फायनलाईज करा", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmFinalizeDialog = false }) {
                    Text(strings.cancel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ConsolidatedMemberEditableTable(
    members: List<Pair<String, String>>,
    memberFields: Map<String, EditableMemberOpeningFields>,
    regularRate: Double,
    secondaryRate: Double,
    onFieldChange: (String, EditableMemberOpeningFields) -> Unit
) {
    val hScroll = rememberScrollState()
    val wSr = 36.dp
    val wName = 132.dp
    val wNum = 86.dp
    val wRate = 68.dp

    val totalSavingSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalSaving) }
    val totalExtraSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.extraSaving) }
    val totalRefundSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.savingRefund) }
    val totalLoanTakenSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalLoanTaken) }
    val totalLoanRepaidSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalLoanRepaid) }
    val totalLoanBalSum = members.sumOf {
        val f = memberFields[it.first]
        (parseNonNegDouble(f?.totalLoanTaken) - parseNonNegDouble(f?.totalLoanRepaid)).coerceAtLeast(0.0)
    }
    val totalInterestSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalInterestPaid) }
    val totalFineSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalFinePaid) }
    val totalOtherSum = members.sumOf { parseNonNegDouble(memberFields[it.first]?.totalOtherInflow) }

    val hHeader = 44.dp
    val hRow = 42.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(1.dp, SoftGoldBorder, RoundedCornerShape(12.dp))
    ) {
        // Sticky Left Pane: Sr.No + Member Name
        Column(modifier = Modifier.width(wSr + wName)) {
            Row(modifier = Modifier.background(FreshBluePrimary)) {
                OpeningHeaderCell("अ.क्र.", wSr, FreshBluePrimary, Color.White, hHeader)
                OpeningHeaderCell("सभासदाचे नाव", wName, FreshBluePrimary, Color.White, hHeader)
            }
            members.forEachIndexed { idx, (_, memberName) ->
                val rowBg = if (idx % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f)
                Row(
                    modifier = Modifier.background(rowBg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpeningStaticCell("${idx + 1}", wSr, TextAlign.Center, FreshBlueDeepText, height = hRow)
                    OpeningStaticCell(memberName, wName, TextAlign.Start, MaterialTheme.colorScheme.onSurface, height = hRow)
                }
            }
            Row(modifier = Modifier.background(FreshBlueLightContainer)) {
                OpeningStaticCell("", wSr, TextAlign.Center, FreshBlueDeepText, height = hRow)
                OpeningStaticCell("एकूण :", wName, TextAlign.End, FreshBlueDeepText, height = hRow)
            }
        }

        // Crisp Sticky Divider
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .fillMaxHeight()
                .background(FreshBluePrimary.copy(alpha = 0.35f))
        )

        // Horizontally Scrollable Member Opening Data Columns
        Column(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(hScroll)
        ) {
            // Header Row
            Row(modifier = Modifier.background(FreshBlueLightContainer)) {
                OpeningHeaderCell("एकूण बचत\n(14)", wNum, FreshGreenContainer, FreshGreenDeepText, hHeader)
                OpeningHeaderCell("जा. बचत\n(15)", wNum, FreshGreenContainer, FreshGreenDeepText, hHeader)
                OpeningHeaderCell("बचत परत\n(16)", wNum, FreshOrangeContainer, FreshOrangeDeepText, hHeader)
                OpeningHeaderCell("घेतलेले कर्ज\n(17)", wNum, FreshBlueLightContainer, FreshBlueDeepText, hHeader)
                OpeningHeaderCell("परतफेड कर्ज\n(18)", wNum, FreshBlueLightContainer, FreshBlueDeepText, hHeader)
                OpeningHeaderCell("कर्ज बाकी\n(19)", wNum, SoftGoldChampagne, FreshOrangeDeepText, hHeader)
                OpeningHeaderCell("व्याजदर\n(%)", wRate, SoftGoldChampagne, FreshBlueDeepText, hHeader)
                OpeningHeaderCell("व्याज\n(20)", wNum, FreshSkyContainer, FreshSkyDeepText, hHeader)
                OpeningHeaderCell("दंड\n(21)", wNum, FreshSkyContainer, FreshSkyDeepText, hHeader)
                OpeningHeaderCell("इतर जमा\n(22)", wNum, FreshSkyContainer, FreshSkyDeepText, hHeader)
            }

            // Member Rows
            members.forEachIndexed { idx, (memberId, memberName) ->
                val f = memberFields[memberId] ?: EditableMemberOpeningFields(
                    memberId = memberId,
                    memberName = memberName,
                    totalSaving = "",
                    extraSaving = "",
                    savingRefund = "",
                    totalLoanTaken = "",
                    totalLoanRepaid = "",
                    loanInterestRate = regularRate,
                    totalInterestPaid = "",
                    totalFinePaid = "",
                    totalOtherInflow = ""
                )
                val taken = parseNonNegDouble(f.totalLoanTaken)
                val repaid = parseNonNegDouble(f.totalLoanRepaid)
                val remBal = (taken - repaid).coerceAtLeast(0.0)
                val isLoanErr = repaid > taken + 0.009
                val rowBg = if (idx % 2 == 0) PureWhiteSurface else SoftGoldChampagne.copy(alpha = 0.6f)

                Row(
                    modifier = Modifier.background(rowBg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpeningInputCell(
                        value = f.totalSaving,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(totalSaving = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.extraSaving,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(extraSaving = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.savingRefund,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(savingRefund = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.totalLoanTaken,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(totalLoanTaken = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.totalLoanRepaid,
                        width = wNum,
                        height = hRow,
                        isError = isLoanErr,
                        onValueChange = { onFieldChange(memberId, f.copy(totalLoanRepaid = filterDecimal(it))) }
                    )
                    OpeningStaticCell(
                        text = MasterRegisterCalculator.formatCompactAmount(remBal),
                        width = wNum,
                        align = TextAlign.End,
                        color = if (isLoanErr) Color(0xFFB71C1C) else if (remBal > 0.0) FreshOrangeDeepText else FreshGreenDeepText,
                        bg = if (remBal > 0.0) FreshOrangeContainer.copy(alpha = 0.45f) else Color.Transparent,
                        height = hRow
                    )
                    // Rate toggle chip (1% / 2%)
                    Box(
                        modifier = Modifier
                            .width(wRate)
                            .height(hRow)
                            .border(0.5.dp, SoftGoldBorder.copy(alpha = 0.6f))
                            .clickable {
                                val nextRate = if (kotlin.math.abs(f.loanInterestRate - regularRate) < 0.05) {
                                    secondaryRate
                                } else {
                                    regularRate
                                }
                                onFieldChange(memberId, f.copy(loanInterestRate = nextRate))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val rateText = if (f.loanInterestRate % 1.0 == 0.0) {
                            "${f.loanInterestRate.toInt()}%"
                        } else {
                            "${f.loanInterestRate}%"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (remBal > 0.0) FreshBlueLightContainer else SoftGoldChampagne
                        ) {
                            Text(
                                text = rateText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshBlueDeepText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    OpeningInputCell(
                        value = f.totalInterestPaid,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(totalInterestPaid = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.totalFinePaid,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(totalFinePaid = filterDecimal(it))) }
                    )
                    OpeningInputCell(
                        value = f.totalOtherInflow,
                        width = wNum,
                        height = hRow,
                        onValueChange = { onFieldChange(memberId, f.copy(totalOtherInflow = filterDecimal(it))) }
                    )
                }
            }

            // Totals Row
            Row(modifier = Modifier.background(FreshBlueLightContainer)) {
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalSavingSum), wNum, TextAlign.End, FreshGreenDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalExtraSum), wNum, TextAlign.End, FreshGreenDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalRefundSum), wNum, TextAlign.End, FreshOrangeDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalLoanTakenSum), wNum, TextAlign.End, FreshBlueDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalLoanRepaidSum), wNum, TextAlign.End, FreshBlueDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalLoanBalSum), wNum, TextAlign.End, FreshOrangeDeepText, height = hRow)
                OpeningStaticCell("-", wRate, TextAlign.Center, FreshBlueDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalInterestSum), wNum, TextAlign.End, FreshSkyDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalFineSum), wNum, TextAlign.End, FreshSkyDeepText, height = hRow)
                OpeningStaticCell(MasterRegisterCalculator.formatCompactAmount(totalOtherSum), wNum, TextAlign.End, FreshSkyDeepText, height = hRow)
            }
        }
    }
}

@Composable
private fun OpeningHeaderCell(
    text: String,
    width: Dp,
    bgColor: Color,
    textColor: Color,
    height: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bgColor)
            .border(0.5.dp, SoftGoldBorder),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                lineHeight = 13.sp
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun OpeningStaticCell(
    text: String,
    width: Dp,
    align: TextAlign,
    color: Color,
    bg: Color = Color.Transparent,
    height: Dp = 42.dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .border(0.5.dp, SoftGoldBorder.copy(alpha = 0.6f))
            .padding(horizontal = 5.dp),
        contentAlignment = when (align) {
            TextAlign.Start -> Alignment.CenterStart
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.Center
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            ),
            color = color,
            textAlign = align,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OpeningInputCell(
    value: String,
    width: Dp,
    isError: Boolean = false,
    height: Dp = 42.dp,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(if (isError) FreshOrangeContainer else PureWhiteSurface)
            .border(
                width = if (isError) 1.dp else 0.5.dp,
                color = if (isError) Color(0xFFB71C1C) else SoftGoldBorder.copy(alpha = 0.7f)
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                color = if (isError) Color(0xFFB71C1C) else FreshBlueDeepText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(FreshBluePrimary),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = "0",
                        style = TextStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.End
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OpeningDateChip(
    label: String,
    dateText: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = label,
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NumericOpeningField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        shape = RoundedCornerShape(12.dp),
        colors = fintechTextFieldColors(),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
        modifier = modifier
    )
}

@Composable
private fun ReconLineRow(
    label: String,
    value: String,
    valueColor: Color,
    highlightBg: Color = Color.Transparent
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightBg, RoundedCornerShape(8.dp))
            .padding(horizontal = if (highlightBg == Color.Transparent) 2.dp else 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = valueColor
        )
    }
}

private fun ConsolidatedMemberOpeningRow.toEditableFields() = EditableMemberOpeningFields(
    memberId = memberId,
    memberName = memberName,
    totalSaving = formatInputNumber(totalSaving),
    extraSaving = formatInputNumber(extraSaving),
    savingRefund = formatInputNumber(savingRefund),
    totalLoanTaken = formatInputNumber(totalLoanTaken),
    totalLoanRepaid = formatInputNumber(totalLoanRepaid),
    loanInterestRate = loanInterestRate,
    totalInterestPaid = formatInputNumber(totalInterestPaid),
    totalFinePaid = formatInputNumber(totalFinePaid),
    totalOtherInflow = formatInputNumber(totalOtherInflow)
)

private fun filterDecimal(raw: String): String {
    var dotSeen = false
    return buildString {
        raw.forEach { ch ->
            when {
                ch.isDigit() -> append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    append(ch)
                }
            }
        }
    }.take(11)
}

private fun parseNonNegDouble(raw: String?): Double =
    raw?.trim()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

private fun formatInputNumber(amount: Double): String {
    if (amount <= 0.005) return ""
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}
