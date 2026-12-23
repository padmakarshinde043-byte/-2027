package com.bachatgat.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.ui.components.EmptyStateCard
import com.bachatgat.app.ui.components.PeriodSelectorRow
import com.bachatgat.app.ui.components.TransactionRowCard
import com.bachatgat.app.ui.components.fintechTextFieldColors
import com.bachatgat.app.ui.i18n.LocalAppStrings
import com.bachatgat.app.ui.theme.CrispInkSecondary
import com.bachatgat.app.ui.theme.FreshBlueLightContainer
import com.bachatgat.app.ui.theme.FreshBluePrimary
import com.bachatgat.app.ui.theme.PureWhiteSurface
import com.bachatgat.app.ui.theme.SoftGoldBorder
import com.bachatgat.app.ui.viewmodel.BachatGatUiState

@Composable
fun TransactionsScreen(
    uiState: BachatGatUiState,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onSelectCategory: (TransactionType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val memberNames = uiState.members.associate { it.id to it.name }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = strings.searchPlaceholder,
                    tint = FreshBluePrimary
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.cancel
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fintechTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .testTag("ledger_search_input")
        )

        Spacer(modifier = Modifier.height(4.dp))

        PeriodSelectorRow(
            selectedPeriod = uiState.selectedPeriod,
            onSelectPeriod = onSelectPeriod
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allSelected = uiState.selectedCategoryFilter == null
            FilterChip(
                selected = allSelected,
                onClick = { onSelectCategory(null) },
                shape = RoundedCornerShape(12.dp),
                label = {
                    Text(
                        text = strings.allCategories,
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
                    selected = allSelected,
                    borderColor = SoftGoldBorder,
                    selectedBorderColor = FreshBluePrimary
                ),
                modifier = Modifier.testTag("category_chip_all")
            )
            TransactionType.entries.forEach { type ->
                val isSelected = uiState.selectedCategoryFilter == type
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onSelectCategory(if (isSelected) null else type)
                    },
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            text = strings.transactionTypeLabel(type),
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
                        selected = isSelected,
                        borderColor = SoftGoldBorder,
                        selectedBorderColor = FreshBluePrimary
                    ),
                    modifier = Modifier.testTag("category_chip_${type.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (uiState.filteredTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = strings.noTransactionsYet,
                        subtitle = strings.noTransactionsHint
                    )
                }
            } else {
                items(uiState.filteredTransactions, key = { it.id }) { tx ->
                    val txEditable = uiState.canEditTransaction(tx)
                    TransactionRowCard(
                        transaction = tx,
                        memberName = tx.memberId?.let { memberNames[it] },
                        onClick = { if (txEditable) onEditTransaction(tx) },
                        onEditClick = if (txEditable) ({ onEditTransaction(tx) }) else null,
                        onDeleteClick = if (txEditable) ({ onDeleteTransaction(tx) }) else null
                    )
                }
            }
        }
    }
}
