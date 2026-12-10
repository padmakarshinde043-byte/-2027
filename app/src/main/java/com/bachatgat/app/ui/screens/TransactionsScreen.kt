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
import androidx.compose.ui.unit.dp
import com.bachatgat.app.data.local.TransactionEntity
import com.bachatgat.app.data.model.PeriodFilter
import com.bachatgat.app.data.model.TransactionType
import com.bachatgat.app.ui.components.EmptyStateCard
import com.bachatgat.app.ui.components.PeriodSelectorRow
import com.bachatgat.app.ui.components.TransactionRowCard
import com.bachatgat.app.ui.i18n.LocalAppStrings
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
                    contentDescription = strings.searchPlaceholder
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
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 3.dp)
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
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = uiState.selectedCategoryFilter == null,
                onClick = { onSelectCategory(null) },
                label = { Text(strings.allCategories) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("category_chip_all")
            )
            TransactionType.entries.forEach { type ->
                FilterChip(
                    selected = uiState.selectedCategoryFilter == type,
                    onClick = {
                        onSelectCategory(if (uiState.selectedCategoryFilter == type) null else type)
                    },
                    label = { Text(strings.transactionTypeLabel(type)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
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
                        onDeleteClick = if (txEditable) ({ onDeleteTransaction(tx) }) else null
                    )
                }
            }
        }
    }
}
