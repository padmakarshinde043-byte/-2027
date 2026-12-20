package com.bachatgat.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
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
import com.bachatgat.app.data.local.ExternalInvestmentEntity
import com.bachatgat.app.data.model.ExternalInterestCalculator
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.CrispInkPrimary
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueDeepText
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.FreshGreenAccent
import com.bachatgat.app.ui.theme.FreshGreenContainer
import com.bachatgat.app.ui.theme.FreshGreenDeepText
import com.bachatgat.app.ui.theme.FreshOrangeDeepText
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.viewmodel.BachatGatUiState

@Composable
fun ExternalInvestmentsScreen(
    uiState: BachatGatUiState,
    onBack: () -> Unit,
    onAddInvestment: (
        investmentType: String,
        institutionName: String,
        principalAmount: Double,
        interestRatePercent: Double,
        rateBasis: String,
        maturityMonths: Int,
        note: String
    ) -> Unit,
    onRecordInterest: (investment: ExternalInvestmentEntity, amount: Double, note: String) -> Unit,
    onRecordReturn: (investment: ExternalInvestmentEntity, amount: Double, note: String) -> Unit,
    onDeleteInvestment: (ExternalInvestmentEntity) -> Unit,
    onRequestOfficerLogin: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val canEdit = uiState.canEdit
    val dash = uiState.monthlyDashboard
    val investments = uiState.externalInvestments

    var showAddDialog by remember { mutableStateOf(false) }
    var interestTarget by remember { mutableStateOf<ExternalInvestmentEntity?>(null) }
    var returnTarget by remember { mutableStateOf<ExternalInvestmentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ExternalInvestmentEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("external_investments_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            DetailSubScreenTopBar(
                title = strings.tileExternalInvestments,
                subtitle = "बँक FD व इतर गटाला दिलेले कर्ज",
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
                                text = "एकूण सक्रिय बाह्य गुंतवणूक",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispInkSecondary
                            )
                            Text(
                                text = ReportGenerator.formatRupees(dash.totalExternalInvestmentBalance),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FreshGreenDeepText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FreshGreenContainer
                        ) {
                            Text(
                                text = "${dash.activeExternalInvestmentsCount} सक्रिय",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = FreshGreenDeepText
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
                            text = "${dash.marathiMonthYearLabel} व्याज उत्पन्न:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispInkSecondary
                        )
                        Text(
                            text = ReportGenerator.formatRupees(dash.monthlyExternalInvestmentInterestInflow),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrispInkPrimary
                        )
                    }

                    Text(
                        text = "टीप: ही रक्कम गटाच्या 'एकूण संचित निधी' मध्ये समाविष्ट आहे. मिळालेले व्याज आपोआप 'मासिक इतर उत्पन्न' मध्ये दिसते.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispInkSecondary
                    )

                    if (canEdit) {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_external_investment_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FreshGreenAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "नवीन गुंतवणूक / इतर गट कर्ज",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestOfficerLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("external_investment_login_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("नोंदीसाठी अध्यक्ष / सचिव लॉगिन करा")
                        }
                    }
                }
            }
        }

        if (investments.isEmpty()) {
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
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = CrispInkSecondary,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "अद्याप कोणतीही बाह्य गुंतवणूक किंवा FD नोंदवलेली नाही.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrispInkSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(investments, key = { it.id }) { item ->
                ExternalInvestmentCard(
                    item = item,
                    canEdit = canEdit,
                    onRecordInterest = { interestTarget = item },
                    onRecordReturn = { returnTarget = item },
                    onDelete = { deleteTarget = item }
                )
            }
        }
    }

    if (showAddDialog) {
        AddExternalInvestmentDialog(
            availableBalance = dash.availableBalance,
            onDismiss = { showAddDialog = false },
            onSave = { type, name, principal, rate, basis, maturityMonths, note ->
                onAddInvestment(type, name, principal, rate, basis, maturityMonths, note)
                showAddDialog = false
            }
        )
    }

    interestTarget?.let { target ->
        val suggested = ExternalInterestCalculator.calculateSuggestedInterest(
            remainingPrincipal = target.remainingPrincipal,
            interestRatePercent = target.interestRatePercent,
            rateBasis = target.interestRateBasis,
            intervalType = ExternalInterestCalculator.INTERVAL_MONTHLY
        )
        ExternalAmountActionDialog(
            title = "गुंतवणूक व्याज जमा करा",
            subtitle = "${target.institutionName} • शिल्लक: ${ReportGenerator.formatRupees(target.remainingPrincipal)}",
            helperText = "सुचवलेले मासिक व्याज: ${ReportGenerator.formatRupees(suggested)} (हे 'मासिक इतर उत्पन्न' मध्ये जमा होईल)",
            defaultAmount = suggested,
            confirmLabel = "व्याज उत्पन्न नोंदवा",
            maxAmount = null,
            onDismiss = { interestTarget = null },
            onConfirm = { amount, note ->
                onRecordInterest(target, amount, note)
                interestTarget = null
            }
        )
    }

    returnTarget?.let { target ->
        ExternalAmountActionDialog(
            title = "मुद्दल परत जमा (FD / इतर गट)",
            subtitle = "${target.institutionName} • बाकी मुद्दल: ${ReportGenerator.formatRupees(target.remainingPrincipal)}",
            helperText = "परत मिळालेली मुद्दल गटाच्या उपलब्ध शिल्लकेत जमा होईल.",
            defaultAmount = target.remainingPrincipal,
            confirmLabel = "मुद्दल जमा करा",
            maxAmount = target.remainingPrincipal,
            onDismiss = { returnTarget = null },
            onConfirm = { amount, note ->
                onRecordReturn(target, amount, note)
                returnTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("खाते हटवायचे का?", fontWeight = FontWeight.Bold) },
            text = { Text("${target.institutionName} ही गुंतवणूक सूचीमधून काढायची का? (पूर्वीच्या रोजकीर्द नोंदी सुरक्षित राहतील.)") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInvestment(target)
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
private fun ExternalInvestmentCard(
    item: ExternalInvestmentEntity,
    canEdit: Boolean,
    onRecordInterest: () -> Unit,
    onRecordReturn: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = item.status == ExternalInvestmentEntity.STATUS_ACTIVE && item.remainingPrincipal > 0.0
    val typeLabel = if (item.investmentType == ExternalInvestmentEntity.TYPE_OTHER_GROUP_LOAN) {
        "इतर गटाला कर्ज"
    } else {
        "बँक FD"
    }
    val basisLabel = if (item.interestRateBasis == ExternalInterestCalculator.BASIS_ANNUAL) "वार्षिक" else "मासिक"
    val suggestedInterest = remember(item) {
        ExternalInterestCalculator.calculateSuggestedInterest(
            remainingPrincipal = item.remainingPrincipal,
            interestRatePercent = item.interestRatePercent,
            rateBasis = item.interestRateBasis,
            intervalType = ExternalInterestCalculator.INTERVAL_MONTHLY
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
                        text = item.institutionName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrispInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$typeLabel • ${ReportGenerator.formatDate(item.startDateMillis)} • $basisLabel ${item.interestRatePercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispInkSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) FreshGreenContainer else FreshBlueLightContainer
                ) {
                    Text(
                        text = if (isActive) "चालू" else "पूर्ण",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) FreshGreenDeepText else FreshBlueDeepText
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
                    Text("मूळ गुंतवणूक", style = MaterialTheme.typography.labelSmall, color = CrispInkSecondary)
                    Text(
                        text = ReportGenerator.formatRupees(item.principalAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispInkPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("येणे बाकी मुद्दल", style = MaterialTheme.typography.labelSmall, color = CrispInkSecondary)
                    Text(
                        text = ReportGenerator.formatRupees(item.remainingPrincipal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = FreshGreenDeepText
                    )
                }
            }

            if (item.maturityDateMillis > 0L) {
                Text(
                    text = "मुदत तारीख: ${ReportGenerator.formatDate(item.maturityDateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispInkSecondary
                )
            }

            if (isActive && suggestedInterest > 0.0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FreshBlueLightContainer
                ) {
                    Text(
                        text = "अंदाजित मासिक व्याज: ${ReportGenerator.formatRupees(suggestedInterest)}",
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
                        onClick = onRecordInterest,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FreshGreenAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Percent,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = FreshGreenDeepText
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("व्याज जमा", color = FreshGreenDeepText, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRecordReturn,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FreshBluePrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Savings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("मुद्दल परत", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddExternalInvestmentDialog(
    availableBalance: Double,
    onDismiss: () -> Unit,
    onSave: (
        investmentType: String,
        institutionName: String,
        principalAmount: Double,
        interestRatePercent: Double,
        rateBasis: String,
        maturityMonths: Int,
        note: String
    ) -> Unit
) {
    var investmentType by remember { mutableStateOf(ExternalInvestmentEntity.TYPE_BANK_FD) }
    var institutionName by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("7.0") }
    var rateBasis by remember { mutableStateOf(ExternalInterestCalculator.BASIS_ANNUAL) }
    var maturityMonthsText by remember { mutableStateOf("12") }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नवीन बाह्य गुंतवणूक नोंद", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "उपलब्ध शिल्लक: ${ReportGenerator.formatRupees(availableBalance)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = FreshBlueDeepText
                )

                Text("गुंतवणूक प्रकार", style = MaterialTheme.typography.labelMedium, color = CrispInkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = investmentType == ExternalInvestmentEntity.TYPE_BANK_FD,
                        onClick = {
                            investmentType = ExternalInvestmentEntity.TYPE_BANK_FD
                            rateBasis = ExternalInterestCalculator.BASIS_ANNUAL
                            if (rateText == "1.0") rateText = "7.0"
                        },
                        label = { Text("बँक FD") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FreshGreenContainer)
                    )
                    FilterChip(
                        selected = investmentType == ExternalInvestmentEntity.TYPE_OTHER_GROUP_LOAN,
                        onClick = {
                            investmentType = ExternalInvestmentEntity.TYPE_OTHER_GROUP_LOAN
                            rateBasis = ExternalInterestCalculator.BASIS_MONTHLY
                            if (rateText == "7.0") rateText = "1.0"
                        },
                        label = { Text("इतर गट कर्ज") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FreshGreenContainer)
                    )
                }

                OutlinedTextField(
                    value = institutionName,
                    onValueChange = { institutionName = it; errorText = null },
                    label = { Text(if (investmentType == ExternalInvestmentEntity.TYPE_BANK_FD) "बँकेचे नाव" else "इतर बचत गटाचे नाव") },
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it; errorText = null },
                    label = { Text("रक्कम (₹)") },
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
                        selected = rateBasis == ExternalInterestCalculator.BASIS_ANNUAL,
                        onClick = { rateBasis = ExternalInterestCalculator.BASIS_ANNUAL },
                        label = { Text("वार्षिक %") }
                    )
                    FilterChip(
                        selected = rateBasis == ExternalInterestCalculator.BASIS_MONTHLY,
                        onClick = { rateBasis = ExternalInterestCalculator.BASIS_MONTHLY },
                        label = { Text("मासिक %") }
                    )
                }

                OutlinedTextField(
                    value = maturityMonthsText,
                    onValueChange = { maturityMonthsText = it.filter(Char::isDigit) },
                    label = { Text("मुदत (महिने, ऐच्छिक)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fintechTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("FD पावती क्र. / टीप (ऐच्छिक)") },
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
                    val months = maturityMonthsText.trim().toIntOrNull()?.coerceIn(0, 180) ?: 0
                    if (institutionName.isBlank()) {
                        errorText = "कृपया बँक किंवा गटाचे नाव भरा."
                    } else if (principal <= 0.0) {
                        errorText = "कृपया योग्य रक्कम भरा."
                    } else if (rate < 0.0 || rate > 50.0) {
                        errorText = "कृपया योग्य व्याजदर (0 ते 50%) भरा."
                    } else {
                        onSave(investmentType, institutionName.trim(), principal, rate, rateBasis, months, noteText.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FreshGreenAccent)
            ) { Text("जतन करा") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        }
    )
}
