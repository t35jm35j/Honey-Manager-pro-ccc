package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.PeriodReport
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.EntryMode
import com.example.ui.components.GlassCard
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.S
import com.example.util.DateUtils

@Composable
fun TransactionsScreen(
    state: HoneyUiState,
    strings: S,
    onAddNew: (EntryMode) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onSharePdf: (PeriodReport) -> Unit,
    onBuildReport: (String, Long, Long) -> PeriodReport
) {
    val accent = LocalHoneyAccent.current
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, TRANSFER, LOAN
    var dateFilter by remember { mutableStateOf("ALL") } // ALL, TODAY, WEEK, MONTH, YEAR
    var accountFilterId by remember { mutableStateOf<String?>(null) }
    var categoryFilterId by remember { mutableStateOf<String?>(null) }

    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var deleteConfirmTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val accMap = remember(state.accounts) { state.accounts.associate { it.account.id to it.account } }

    val dateRange = remember(dateFilter) {
        val now = System.currentTimeMillis()
        when (dateFilter) {
            "TODAY" -> DateUtils.startOfDay(now) to DateUtils.endOfDay(now)
            "WEEK" -> DateUtils.startOfWeek(now) to DateUtils.endOfDay(now)
            "MONTH" -> DateUtils.startOfMonth(now) to DateUtils.endOfMonth(now)
            "YEAR" -> DateUtils.startOfYear(now) to DateUtils.endOfYear(now)
            else -> 0L to Long.MAX_VALUE
        }
    }

    val filtered = remember(state.transactions, search, typeFilter, dateRange, accountFilterId, categoryFilterId) {
        state.transactions.filter { tx ->
            val matchDate = tx.timestamp in dateRange.first..dateRange.second
            val matchAcc = accountFilterId == null || tx.accountId == accountFilterId
            val matchCat = categoryFilterId == null || tx.categoryId == categoryFilterId
            val matchType = when (typeFilter) {
                "INCOME" -> TransactionType.isStandardIncome(tx.type)
                "EXPENSE" -> TransactionType.isStandardExpense(tx.type)
                "TRANSFER" -> TransactionType.isTransfer(tx.type)
                "LOAN" -> TransactionType.isLoanPrincipal(tx.type)
                else -> true
            }
            val q = search.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                (catMap[tx.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                (accMap[tx.accountId]?.name?.lowercase()?.contains(q) == true)
            matchDate && matchAcc && matchCat && matchType && matchSearch
        }
    }

    val filteredIncome = filtered.filter { TransactionType.isStandardIncome(it.type) }.sumOf { it.amountPaisa }
    val filteredExpense = filtered.filter { TransactionType.isStandardExpense(it.type) }.sumOf { it.amountPaisa }

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.transactions, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("${filtered.size} records", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = {
                        val rep = onBuildReport(
                            "Filtered_${dateFilter}",
                            if (dateRange.first == 0L) (filtered.minOfOrNull { it.timestamp } ?: System.currentTimeMillis()) else dateRange.first,
                            if (dateRange.second == Long.MAX_VALUE) System.currentTimeMillis() else dateRange.second
                        )
                        onSharePdf(rep)
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export & share PDF", tint = accent.primaryAccent)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text("Search title, notes, account, category") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tx_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "INCOME" to "Income", "EXPENSE" to "Expense", "TRANSFER" to "Transfer", "LOAN" to "Loans").forEach { (k, lbl) ->
                        FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(lbl) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All Time", "TODAY" to "Today", "WEEK" to "Week", "MONTH" to "Month", "YEAR" to "Year").forEach { (k, lbl) ->
                        FilterChip(selected = dateFilter == k, onClick = { dateFilter = k }, label = { Text(lbl) })
                    }
                }
                if (state.accounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = accountFilterId == null, onClick = { accountFilterId = null }, label = { Text("All Accounts") })
                        state.accounts.forEach { awb ->
                            FilterChip(
                                selected = accountFilterId == awb.account.id,
                                onClick = { accountFilterId = if (accountFilterId == awb.account.id) null else awb.account.id },
                                label = { Text(awb.account.name) }
                            )
                        }
                    }
                }
                if (state.categories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = categoryFilterId == null, onClick = { categoryFilterId = null }, label = { Text("All Categories") })
                        state.categories.filter { !it.isArchived }.forEach { cat ->
                            FilterChip(
                                selected = categoryFilterId == cat.id,
                                onClick = { categoryFilterId = if (categoryFilterId == cat.id) null else cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassCard(modifier = Modifier.weight(1f), borderAccent = IncomeEmerald) {
                        Text("Income", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                        DualAmountText(filteredIncome, state.settings.currencyCode, state.settings.hideBalances, IncomeEmerald, TextSecondary, 15, 10)
                    }
                    GlassCard(modifier = Modifier.weight(1f), borderAccent = ExpenseCoral) {
                        Text("Expense", style = MaterialTheme.typography.bodySmall, color = ExpenseCoral)
                        DualAmountText(filteredExpense, state.settings.currencyCode, state.settings.hideBalances, ExpenseCoral, TextSecondary, 15, 10)
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No matching records",
                        subtitle = "Adjust filters or tap + to add an entry.",
                        actionText = "Add Entry",
                        onAction = { onAddNew(EntryMode.EXPENSE) }
                    )
                }
            } else {
                items(items = filtered, key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        categoryName = catMap[tx.categoryId]?.name,
                        accountName = accMap[tx.accountId]?.name ?: "Account",
                        iconKey = catMap[tx.categoryId]?.iconKey ?: "receipt_long",
                        currencyCode = state.settings.currencyCode,
                        hidden = state.settings.hideBalances,
                        onClick = { detailTx = tx }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { onAddNew(EntryMode.EXPENSE) },
            containerColor = accent.primaryAccent,
            contentColor = ObsidianVoid,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 98.dp)
                .testTag("tx_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
        }
    }

    detailTx?.let { tx ->
        val catName = catMap[tx.categoryId]?.name ?: "—"
        val accName = accMap[tx.accountId]?.name ?: "—"
        val canEdit = tx.type == TransactionType.INCOME || tx.type == TransactionType.EXPENSE
        AlertDialog(
            onDismissRequest = { detailTx = null },
            title = { Text(tx.title.ifBlank { tx.type.replace("_", " ") }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DualAmountText(tx.amountPaisa, state.settings.currencyCode, false, accent.primaryAccent, TextSecondary, 20, 12)
                    Text("Type: ${tx.type.replace("_", " ")}", style = MaterialTheme.typography.bodyMedium)
                    Text("Account: $accName", style = MaterialTheme.typography.bodyMedium)
                    if (catName != "—") Text("Category: $catName", style = MaterialTheme.typography.bodyMedium)
                    Text("Date & Time: ${DateUtils.formatDateTime(tx.timestamp)}", style = MaterialTheme.typography.bodyMedium)
                    if (tx.description.isNotBlank()) Text("Description: ${tx.description}", style = MaterialTheme.typography.bodyMedium)
                    if (tx.notes.isNotBlank()) Text("Notes: ${tx.notes}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canEdit) {
                        Button(onClick = { detailTx = null; onEditTransaction(tx) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }
                    TextButton(onClick = { detailTx = null; deleteConfirmTx = tx }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = ExpenseCoral)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = ExpenseCoral)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { detailTx = null }) { Text("Close") }
            }
        )
    }

    deleteConfirmTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTx = null },
            title = { Text("Confirm Delete") },
            text = {
                Text(
                    if (tx.transferGroupId != null) "This will delete BOTH sides of this transfer to keep balances accurate."
                    else "Permanently delete '${tx.title}'? Account balances will update automatically."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral, contentColor = ObsidianVoid),
                    onClick = {
                        onDeleteTransaction(tx)
                        deleteConfirmTx = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTx = null }) { Text("Cancel") }
            }
        )
    }
}
