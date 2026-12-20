package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryType
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TitaniumSurface
import com.example.ui.theme.TransferCyan
import com.example.ui.util.IconRegistry
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.util.Calendar

enum class EntryMode { INCOME, EXPENSE, TRANSFER }

@Composable
fun TransactionEntryDialog(
    initialMode: EntryMode,
    editingTransaction: TransactionEntity? = null,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSaveIncomeOrExpense: (
        existingId: String?,
        type: String,
        amountPaisa: Long,
        accountId: String,
        categoryId: String?,
        timestamp: Long,
        title: String,
        description: String,
        notes: String
    ) -> Unit,
    onSaveTransfer: (
        fromAccountId: String,
        toAccountId: String,
        amountPaisa: Long,
        timestamp: Long,
        title: String,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalHoneyAccent.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }

    var mode by remember {
        mutableStateOf(
            when (editingTransaction?.type) {
                TransactionType.INCOME -> EntryMode.INCOME
                TransactionType.EXPENSE -> EntryMode.EXPENSE
                else -> initialMode
            }
        )
    }
    var amountInput by remember {
        mutableStateOf(editingTransaction?.let { AmountFormatter.paisaToInputString(it.amountPaisa) } ?: "")
    }
    var title by remember { mutableStateOf(editingTransaction?.title ?: "") }
    var description by remember { mutableStateOf(editingTransaction?.description ?: "") }
    var notes by remember { mutableStateOf(editingTransaction?.notes ?: "") }
    var timestamp by remember { mutableLongStateOf(editingTransaction?.timestamp ?: System.currentTimeMillis()) }

    var selectedAccountId by remember {
        mutableStateOf(
            editingTransaction?.accountId ?: activeAccounts.firstOrNull()?.id.orEmpty()
        )
    }
    var toAccountId by remember {
        mutableStateOf(
            activeAccounts.firstOrNull { it.id != selectedAccountId }?.id
                ?: activeAccounts.firstOrNull()?.id.orEmpty()
        )
    }

    val filteredCats = remember(categories, mode) {
        val catType = if (mode == EntryMode.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { !it.isArchived && it.type == catType }
    }
    var selectedCategoryId by remember(mode) {
        mutableStateOf(
            editingTransaction?.categoryId?.takeIf { id -> filteredCats.any { it.id == id } }
                ?: filteredCats.firstOrNull()?.id
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedPaisa = AmountFormatter.parseRupeesInputToPaisa(amountInput) ?: 0L
    val sym = AmountFormatter.currencySymbol(currencyCode)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = TitaniumSurface,
            border = BorderStroke(1.dp, accent.primaryBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingTransaction != null) "Edit Transaction" else "New Entry",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                if (editingTransaction == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeChip("Income", mode == EntryMode.INCOME, IncomeEmerald, Modifier.weight(1f)) { mode = EntryMode.INCOME }
                        ModeChip("Expense", mode == EntryMode.EXPENSE, ExpenseCoral, Modifier.weight(1f)) { mode = EntryMode.EXPENSE }
                        ModeChip("Transfer", mode == EntryMode.TRANSFER, TransferCyan, Modifier.weight(1f)) { mode = EntryMode.TRANSFER }
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it; errorMsg = null },
                    label = { Text("Amount ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )

                if (parsedPaisa > 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.primaryAccent.copy(alpha = 0.08f))
                            .border(1.dp, accent.primaryBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        DualAmountText(
                            amountPaisa = parsedPaisa,
                            currencyCode = currencyCode,
                            numericFontSize = 14,
                            wordsFontSize = 11,
                            numericColor = accent.primaryAccent
                        )
                    }
                }

                if (activeAccounts.isEmpty()) {
                    Text("Please create an account first.", color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(
                        if (mode == EntryMode.TRANSFER) "From Account" else "Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.id,
                                onClick = {
                                    selectedAccountId = acc.id
                                    if (mode == EntryMode.TRANSFER && toAccountId == acc.id) {
                                        toAccountId = activeAccounts.firstOrNull { it.id != acc.id }?.id ?: acc.id
                                    }
                                },
                                label = { Text(acc.name) }
                            )
                        }
                    }

                    if (mode == EntryMode.TRANSFER) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = TransferCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("To Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeAccounts.forEach { acc ->
                                FilterChip(
                                    selected = toAccountId == acc.id,
                                    onClick = { toAccountId = acc.id },
                                    enabled = acc.id != selectedAccountId,
                                    label = { Text(acc.name) }
                                )
                            }
                        }
                    }
                }

                if (mode != EntryMode.TRANSFER && filteredCats.isNotEmpty()) {
                    Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredCats.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                leadingIcon = {
                                    Icon(IconRegistry.get(cat.iconKey), contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                // Date & Exact Time pickers
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    cal.set(Calendar.YEAR, y)
                                    cal.set(Calendar.MONTH, m)
                                    cal.set(Calendar.DAY_OF_MONTH, d)
                                    timestamp = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(DateUtils.formatDate(timestamp), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    cal.set(Calendar.HOUR_OF_DAY, h)
                                    cal.set(Calendar.MINUTE, min)
                                    timestamp = cal.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(DateUtils.formatTime(timestamp), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (mode == EntryMode.TRANSFER) "Reference Title (Optional)" else "Title (e.g., Grocery, Salary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                )

                if (mode != EntryMode.TRANSFER) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                }

                val buttonColor = when (mode) {
                    EntryMode.INCOME -> IncomeEmerald
                    EntryMode.EXPENSE -> ExpenseCoral
                    EntryMode.TRANSFER -> TransferCyan
                }

                Button(
                    onClick = {
                        if (parsedPaisa <= 0L) {
                            errorMsg = "Enter a valid amount greater than 0."
                            return@Button
                        }
                        if (selectedAccountId.isBlank()) {
                            errorMsg = "Select an account."
                            return@Button
                        }
                        if (mode == EntryMode.TRANSFER) {
                            if (selectedAccountId == toAccountId) {
                                errorMsg = "Select two different accounts."
                                return@Button
                            }
                            onSaveTransfer(selectedAccountId, toAccountId, parsedPaisa, timestamp, title, notes)
                        } else {
                            val type = if (mode == EntryMode.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
                            val autoTitle = title.ifBlank {
                                filteredCats.firstOrNull { it.id == selectedCategoryId }?.name
                                    ?: if (mode == EntryMode.INCOME) "Income" else "Expense"
                            }
                            onSaveIncomeOrExpense(
                                editingTransaction?.id,
                                type,
                                parsedPaisa,
                                selectedAccountId,
                                selectedCategoryId,
                                timestamp,
                                autoTitle,
                                description,
                                notes
                            )
                        }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("tx_save_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor, contentColor = ObsidianVoid)
                ) {
                    Text(
                        if (editingTransaction != null) "Update Entry" else "Save ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.04f))
            .border(1.dp, if (selected) color else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) color else TextSecondary
        )
    }
}
