package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.export.ReportGenerator
import com.bachatgat.app.data.local.ExternalBorrowingEntity
import com.bachatgat.app.data.model.ExternalInterestCalculator
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.CrispInkPrimary
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeContainer
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.FreshOrangeSecondary
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.viewmodel.BachatGatUiState
import kotlin.math.roundToInt

@Composable
fun ExternalBorrowingsScreen(
    uiState: BachatGatUiState,
    onBack: () -> Unit,
    onAddBorrowing: (
        sourceType: String,
        lenderName: String,
        principalAmount: Double,
        interestRatePercent: Double,
        rateBasis: String,
        intervalType: String,
        customDays: Int,
        note: String
    ) -> Unit,
    onRecordInterest: (borrowing: ExternalBorrowingEntity, amount: Double, note: String) -> Unit,
    onRecordRepayment: (borrowing: ExternalBorrowingEntity, amount: Double, note: String) -> Unit,
    onDeleteBorrowing: (ExternalBorrowingEntity) -> Unit,
    onRequestOfficerLogin: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val canEdit = uiState.canEdit
    val dash = uiState.monthlyDashboard
    val borrowings = uiState.externalBorrowings

    var showAddDialog by remember { mutableStateOf(false) }
    var interestTarget by remember { mutableStateOf<ExternalBorrowingEntity?>(null) }
    var repayTarget by remember { mutableStateOf<ExternalBorrowingEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ExternalBorrowingEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("external_borrowings_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            DetailSubScreenTopBar(
                title = strings.tileExternalBorrowings,
                subtitle = "बँक / इतर बचत गटाकडून घेतलेले कर्ज",
                onBack = onBack
            )
        }

        item(key = "summary_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, SoftGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "एकूण बाकी बाह्य कर्ज",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispInkSecondary
                            )
                            Text(
                                text = ReportGenerator.formatRupees(dash.totalExternalBorrowingBalance),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FreshOrangeDeepText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FreshOrangeContainer
                        ) {
                            Text(
                                text = "${dash.activeExternalBorrowingsCount} सक्रिय",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = FreshOrangeDeepText
                            )
                        }
                    }

                    HorizontalDivider(color = SoftGoldBorder.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${dash.marathiMonthYearLabel} व्याज खर्च:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispInkSecondary
                        )
                        Text(
                            text = ReportGenerator.formatRupees(dash.monthlyExternalBorrowingInterestOutflow),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrispInkPrimary
                        )
                    }

                    Text(
                        text = "टीप: नोंदवलेले व्याज आपोआप 'मासिक इतर खर्च' मध्ये अपडेट होते.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispInkSecondary
                    )

                    if (canEdit) {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_external_borrowing_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "नवीन बाह्य कर्ज नोंदवा",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestOfficerLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("external_borrowing_login_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("नोंदीसाठी अध्यक्ष / सचिव लॉगिन करा")
                        }
                    }
                }
            }
        }

        if (borrowings.isEmpty()) {
            item(key = "empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, SoftGoldBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                tint = CrispInkSecondary,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "अद्याप कोणतेही बाह्य कर्ज नोंदवलेले नाही.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrispInkSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(borrowings, key = { it.id }) { item ->
                ExternalBorrowingCard(
                    item = item,
                    canEdit = canEdit,
                    onPayInterest = { interestTarget = item },
                    onRepayPrincipal = { repayTarget = item },
                    onDelete = { deleteTarget = item }
                )
            }
        }
    }

    if (showAddDialog) {
        AddExternalBorrowingDialog(
            onDismiss = { showAddDialog = false },
            onSave = { sourceType, name, principal, rate, basis, interval, customDays, note ->
                onAddBorrowing(sourceType, name, principal, rate, basis, interval, customDays, note)
                showAddDialog = false
            }
        )
    }

    interestTarget?.let { target ->
        val suggested = ExternalInterestCalculator.calculateSuggestedInterest(
            remainingPrincipal = target.remainingPrincipal,
            interestRatePercent = target.interestRatePercent,
            rateBasis = target.interestRateBasis,
            intervalType = target.interestInterval,
            customDays = target.customIntervalDays
        )
        ExternalAmountActionDialog(
            title = "बाह्य कर्ज व्याज भरा",
            subtitle = "${target.lenderName} • बाकी: ${ReportGenerator.formatRupees(target.remainingPrincipal)}",
            helperText = "सुचवलेले व्याज: ${ReportGenerator.formatRupees(suggested)} (हे 'मासिक इतर खर्च' मध्ये जमा होईल)",
            defaultAmount = suggested,
            confirmLabel = "व्याज खर्च नोंदवा",
            maxAmount = null,
            onDismiss = { interestTarget = null },
            onConfirm = { amount, note ->
                onRecordInterest(target, amount, note)
                interestTarget = null
            }
        )
    }

    repayTarget?.let { target ->
        ExternalAmountActionDialog(
            title = "बाह्य कर्ज मुद्दल परतफेड",
            subtitle = "${target.lenderName} • बाकी: ${ReportGenerator.formatRupees(target.remainingPrincipal)}",
            helperText = "उपलब्ध शिल्लक: ${ReportGenerator.formatRupees(dash.availableBalance)}",
            defaultAmount = target.remainingPrincipal,
            confirmLabel = "परतफेड नोंदवा",
            maxAmount = target.remainingPrincipal,
            onDismiss = { repayTarget = null },
            onConfirm = { amount, note ->
                onRecordRepayment(target, amount, note)
                repayTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("खाते हटवायचे का?", fontWeight = FontWeight.Bold) },
            text = { Text("${target.lenderName} हे बाह्य कर्ज खाते सूचीमधून काढायचे का? (पूर्वीच्या रोजकीर्द नोंदी सुरक्षित राहतील.)") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBorrowing(target)
                        deleteTarget = null
                    }
                ) { Text("हटवा", color = FreshOrangeDeepText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("रद्द करा") }
            }
        )
    }
}

@Composable
private fun ExternalBorrowingCard(
    item: ExternalBorrowingEntity,
    canEdit: Boolean,
    onPayInterest: () -> Unit,
    onRepayPrincipal: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = item.status == ExternalBorrowingEntity.STATUS_ACTIVE && item.remainingPrincipal > 0.0
    val sourceLabel = when (item.sourceType) {
        ExternalBorrowingEntity.SOURCE_OTHER_GROUP -> "इतर बचत गट"
        ExternalBorrowingEntity.SOURCE_OTHER -> "इतर संस्था"
        else -> "बँक"
    }
    val basisLabel = if (item.interestRateBasis == ExternalInterestCalculator.BASIS_ANNUAL) "वार्षिक" else "मासिक"
    val intervalLabel = when (item.interestInterval) {
        ExternalInterestCalculator.INTERVAL_QUARTERLY -> "तिमाही"
        ExternalInterestCalculator.INTERVAL_CUSTOM_DAYS -> "${item.customIntervalDays} दिवस"
        else -> "मासिक"
    }
    val suggestedInterest = remember(item) {
        ExternalInterestCalculator.calculateSuggestedInterest(
            remainingPrincipal = item.remainingPrincipal,
            interestRatePercent = item.interestRatePercent,
            rateBasis = item.interestRateBasis,
            intervalType = item.interestInterval,
            customDays = item.customIntervalDays
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, SoftGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.lenderName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrispInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$sourceLabel • ${ReportGenerator.formatDate(item.startDateMillis)} • $basisLabel ${item.interestRatePercent}% ($intervalLabel)",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispInkSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) FreshOrangeContainer else FreshGreenContainer
                ) {
                    Text(
                        text = if (isActive) "चालू" else "पूर्ण",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) FreshOrangeDeepText else FreshGreenDeepText
                    )
                }
                if (canEdit) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "खाते हटवा",
                            tint = CrispInkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("मूळ कर्ज", style = MaterialTheme.typography.labelSmall, color = CrispInkSecondary)
                    Text(
                        text = ReportGenerator.formatRupees(item.principalAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispInkPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("बाकी मुद्दल", style = MaterialTheme.typography.labelSmall, color = CrispInkSecondary)
                    Text(
                        text = ReportGenerator.formatRupees(item.remainingPrincipal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isActive) FreshOrangeDeepText else FreshGreenDeepText
                    )
                }
            }

            if (isActive && suggestedInterest > 0.0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FreshBlueLightContainer
                ) {
                    Text(
                        text = "सुचवलेले $intervalLabel व्याज: ${ReportGenerator.formatRupees(suggestedInterest)}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FreshBlueDeepText
                    )
                }
            }

            if (item.note.isNotBlank()) {
                Text(
                    text = item.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispInkSecondary
                )
            }

            if (canEdit && isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPayInterest,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FreshOrangeSecondary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Percent,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = FreshOrangeDeepText
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("व्याज भरा", color = FreshOrangeDeepText, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRepayPrincipal,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("परतफेड", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddExternalBorrowingDialog(
    onDismiss: () -> Unit,
    onSave: (
        sourceType: String,
        lenderName: String,
        principalAmount: Double,
        interestRatePercent: Double,
        rateBasis: String,
        intervalType: String,
        customDays: Int,
        note: String
    ) -> Unit
) {
    var sourceType by remember { mutableStateOf(ExternalBorrowingEntity.SOURCE_BANK) }
    var lenderName by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("1.0") }
    var rateBasis by remember { mutableStateOf(ExternalInterestCalculator.BASIS_MONTHLY) }
    var intervalType by remember { mutableStateOf(ExternalInterestCalculator.INTERVAL_MONTHLY) }
    var customDaysText by remember { mutableStateOf("30") }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नवीन बाह्य कर्ज नोंद", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("कर्जाचा स्त्रोत", style = MaterialTheme.typography.labelMedium, color = CrispInkSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ExternalBorrowingEntity.SOURCE_BANK to "बँक",
                        ExternalBorrowingEntity.SOURCE_OTHER_GROUP to "इतर बचत गट",
                        ExternalBorrowingEntity.SOURCE_OTHER to "इतर"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = sourceType == key,
                            onClick = { sourceType = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FreshBlueLightContainer)
                        )
                    }
                }

                OutlinedTextField(
                    value = lenderName,
                    onValueChange = { lenderName = it; errorText = null },
                    label = { Text("बँक / गटाचे नाव") },
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it; errorText = null },
                    label = { Text("कर्ज रक्कम (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; errorText = null },
                    label = { Text("व्याजदर (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("व्याजदर प्रकार", style = MaterialTheme.typography.labelMedium, color = CrispInkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = rateBasis == ExternalInterestCalculator.BASIS_MONTHLY,
                        onClick = { rateBasis = ExternalInterestCalculator.BASIS_MONTHLY },
                        label = { Text("मासिक %") }
                    )
                    FilterChip(
                        selected = rateBasis == ExternalInterestCalculator.BASIS_ANNUAL,
                        onClick = { rateBasis = ExternalInterestCalculator.BASIS_ANNUAL },
                        label = { Text("वार्षिक %") }
                    )
                }

                Text("व्याज भरण्याचा कालावधी", style = MaterialTheme.typography.labelMedium, color = CrispInkSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = intervalType == ExternalInterestCalculator.INTERVAL_MONTHLY,
                        onClick = { intervalType = ExternalInterestCalculator.INTERVAL_MONTHLY },
                        label = { Text("दरमहा") }
                    )
                    FilterChip(
                        selected = intervalType == ExternalInterestCalculator.INTERVAL_QUARTERLY,
                        onClick = { intervalType = ExternalInterestCalculator.INTERVAL_QUARTERLY },
                        label = { Text("तिमाही") }
                    )
                    FilterChip(
                        selected = intervalType == ExternalInterestCalculator.INTERVAL_CUSTOM_DAYS,
                        onClick = { intervalType = ExternalInterestCalculator.INTERVAL_CUSTOM_DAYS },
                        label = { Text("ठराविक दिवस") }
                    )
                }

                if (intervalType == ExternalInterestCalculator.INTERVAL_CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { customDaysText = it.filter(Char::isDigit) },
                        label = { Text("कालावधी (दिवस)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fintechTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("टीप / खाते क्र. (ऐच्छिक)") },
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let {
                    Text(it, color = FreshOrangeDeepText, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val principal = principalText.trim().toDoubleOrNull() ?: 0.0
                    val rate = rateText.trim().toDoubleOrNull() ?: 0.0
                    val days = customDaysText.trim().toIntOrNull()?.coerceIn(1, 3650) ?: 30
                    if (lenderName.isBlank()) {
                        errorText = "कृपया बँक किंवा गटाचे नाव भरा."
                    } else if (principal <= 0.0) {
                        errorText = "कृपया योग्य कर्ज रक्कम भरा."
                    } else if (rate < 0.0 || rate > 50.0) {
                        errorText = "कृपया योग्य व्याजदर (0 ते 50%) भरा."
                    } else {
                        onSave(sourceType, lenderName.trim(), principal, rate, rateBasis, intervalType, days, noteText.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary)
            ) { Text("जतन करा") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        }
    )
}

@Composable
internal fun ExternalAmountActionDialog(
    title: String,
    subtitle: String,
    helperText: String,
    defaultAmount: Double,
    confirmLabel: String,
    maxAmount: Double?,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String) -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (defaultAmount > 0.0) defaultAmount.roundToInt().toString() else ""
        )
    }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CrispInkPrimary)
                Text(helperText, style = MaterialTheme.typography.bodySmall, color = FreshBlueDeepText)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = { Text("रक्कम (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("तपशील / पावती क्र. (ऐच्छिक)") },
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = FreshOrangeDeepText, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.trim().toDoubleOrNull() ?: 0.0
                    if (amount <= 0.0) {
                        errorText = "कृपया शून्यापेक्षा मोठी रक्कम भरा."
                    } else if (maxAmount != null && amount > maxAmount + 0.01) {
                        errorText = "रक्कम बाकी मुद्दलापेक्षा जास्त असू शकत नाही."
                    } else {
                        onConfirm(amount, noteText.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        }
    )
}
