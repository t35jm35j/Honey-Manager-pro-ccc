package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.AccountType
import com.example.domain.AccountWithBalance
import com.example.domain.PeriodReport
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TransferCyan
import com.example.ui.theme.WarningAmber
import com.example.ui.util.IconRegistry
import com.example.ui.util.S
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.util.UUID

@Composable
fun AccountsScreen(
    state: HoneyUiState,
    strings: S,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteOrArchive: (AccountEntity) -> Unit,
    onUnarchive: (AccountEntity) -> Unit,
    onToggleHidden: (AccountEntity) -> Unit,
    onQuickTransfer: () -> Unit,
    onBuildAccountReport: (String, Long, Long) -> PeriodReport,
    onExportPdf: (PeriodReport) -> Unit,
    onExportExcel: (PeriodReport) -> Unit
) {
    val accent = LocalHoneyAccent.current
    var showEditDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var detailAccount by remember { mutableStateOf<AccountWithBalance?>(null) }
    var archiveConfirm by remember { mutableStateOf<AccountWithBalance?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        Text(strings.accounts, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Separate balance • Zero double-count transfers", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(onClick = onQuickTransfer, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = TransferCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Transfer", color = TransferCyan)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Total Active Balance", style = MaterialTheme.typography.labelLarge, color = accent.primaryAccent)
                    Spacer(modifier = Modifier.height(4.dp))
                    DualAmountText(state.totalBalancePaisa, state.settings.currencyCode, state.settings.hideBalances, TextPrimary, TextSecondary, 24, 12)
                }
            }

            if (state.accounts.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No Accounts Found",
                        subtitle = "Create Cash, Bank, Easypaisa, JazzCash, or custom accounts.",
                        actionText = "Create Account",
                        onAction = { editingAccount = null; showEditDialog = true }
                    )
                }
            } else {
                items(items = state.accounts, key = { it.account.id }) { awb ->
                    val acc = awb.account
                    val accColor = Color(acc.colorHex)
                    val isHidden = state.settings.hideBalances || acc.isBalanceHidden

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = if (awb.isLowBalance) WarningAmber else accColor,
                        onClick = { detailAccount = awb }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            GlassIconBadge(IconRegistry.get(acc.iconKey), accColor, size = 44.dp, iconSize = 22.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    if (acc.isArchived) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("(Archived)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                Text("${acc.accountType} • ${awb.transactionCount} entries", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                if (awb.isLowBalance) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Low balance alert", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
                                    }
                                }
                            }
                            IconButton(onClick = { onToggleHidden(acc) }) {
                                Icon(
                                    if (acc.isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle account visibility",
                                    tint = TextSecondary
                                )
                            }
                            IconButton(onClick = { editingAccount = acc; showEditDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit account", tint = TextSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        DualAmountText(awb.balancePaisa, state.settings.currencyCode, isHidden, TextPrimary, TextSecondary, 20, 11)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("In: ${AmountFormatter.formatNumeric(awb.totalInflowPaisa)}", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                            Text("Out: ${AmountFormatter.formatNumeric(awb.totalOutflowPaisa)}", style = MaterialTheme.typography.bodySmall, color = ExpenseCoral)
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingAccount = null; showEditDialog = true },
            containerColor = accent.primaryAccent,
            contentColor = ObsidianVoid,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 98.dp)
                .testTag("account_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add custom account")
        }
    }

    if (showEditDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            currencyCode = state.settings.currencyCode,
            onDismiss = { showEditDialog = false },
            onSave = { onSaveAccount(it); showEditDialog = false }
        )
    }

    detailAccount?.let { awb ->
        val acc = awb.account
        val accTxs = state.transactions.filter { it.accountId == acc.id }.take(15)
        AlertDialog(
            onDismissRequest = { detailAccount = null },
            title = { Text(acc.name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DualAmountText(awb.balancePaisa, state.settings.currencyCode, false, accent.primaryAccent, TextSecondary, 18, 11)
                    Text("Opening Balance: ${AmountFormatter.formatNumeric(acc.openingBalancePaisa)}", style = MaterialTheme.typography.bodySmall)
                    Text("Low Balance Alert: ${AmountFormatter.formatNumeric(acc.lowBalanceThresholdPaisa)}", style = MaterialTheme.typography.bodySmall)
                    if (acc.notes.isNotBlank()) Text("Notes: ${acc.notes}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val rep = onBuildAccountReport(
                                    "${acc.name} Statement",
                                    DateUtils.startOfMonth(),
                                    DateUtils.endOfMonth()
                                ).copy(
                                    accountSummaries = emptyList(),
                                    transactions = state.transactions.filter { it.accountId == acc.id }
                                )
                                onExportPdf(rep)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val rep = onBuildAccountReport(
                                    "${acc.name} Statement",
                                    DateUtils.startOfMonth(),
                                    DateUtils.endOfMonth()
                                ).copy(
                                    transactions = state.transactions.filter { it.accountId == acc.id }
                                )
                                onExportExcel(rep)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excel")
                        }
                    }
                    Text("Recent Activity (${accTxs.size})", style = MaterialTheme.typography.titleSmall, color = accent.primaryAccent)
                    accTxs.forEach { t ->
                        Text(
                            "• ${DateUtils.formatShortDate(t.timestamp)} | ${t.title} | ${AmountFormatter.formatNumeric(t.amountPaisa)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                if (acc.isArchived) {
                    Button(onClick = { onUnarchive(acc); detailAccount = null }) {
                        Icon(Icons.Rounded.Unarchive, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore")
                    }
                } else {
                    TextButton(onClick = { detailAccount = null; archiveConfirm = awb }) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = ExpenseCoral)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (awb.transactionCount > 0) "Archive" else "Delete", color = ExpenseCoral)
                    }
                }
            },
            dismissButton = { TextButton(onClick = { detailAccount = null }) { Text("Close") } }
        )
    }

    archiveConfirm?.let { awb ->
        AlertDialog(
            onDismissRequest = { archiveConfirm = null },
            title = { Text(if (awb.transactionCount > 0) "Archive Account?" else "Delete Account?") },
            text = {
                Text(
                    if (awb.transactionCount > 0)
                        "${awb.account.name} has ${awb.transactionCount} historical transactions. It will be safely archived so no financial history is ever lost."
                    else
                        "Delete empty account '${awb.account.name}' permanently?"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral, contentColor = ObsidianVoid),
                    onClick = { onDeleteOrArchive(awb.account); archiveConfirm = null }
                ) { Text(if (awb.transactionCount > 0) "Archive" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { archiveConfirm = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AccountEditorDialog(
    existing: AccountEntity?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (AccountEntity) -> Unit
) {
    val sym = AmountFormatter.currencySymbol(currencyCode)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.accountType ?: AccountType.CUSTOM) }
    var opening by remember { mutableStateOf(existing?.let { AmountFormatter.paisaToInputString(it.openingBalancePaisa) } ?: "") }
    var threshold by remember { mutableStateOf(existing?.let { AmountFormatter.paisaToInputString(it.lowBalanceThresholdPaisa) } ?: "1000") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: 0xFF7CE8FFL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Account" else "Edit Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_name_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(AccountType.CASH, AccountType.BANK, AccountType.EASYPAISA, AccountType.JAZZCASH, AccountType.CUSTOM).forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(
                    value = opening,
                    onValueChange = { opening = it },
                    label = { Text("Opening Balance ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = threshold,
                    onValueChange = { threshold = it },
                    label = { Text("Low Balance Warning ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconRegistry.colorPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (colorHex == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                .clickable { colorHex = hex }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Account Details / Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val icon = when (type) {
                        AccountType.CASH -> "payments"
                        AccountType.BANK -> "account_balance"
                        AccountType.EASYPAISA -> "phone_android"
                        AccountType.JAZZCASH -> "account_balance_wallet"
                        else -> "account_balance_wallet"
                    }
                    onSave(
                        (existing ?: AccountEntity(
                            id = "acc_${UUID.randomUUID()}",
                            name = name.trim(),
                            accountType = type
                        )).copy(
                            name = name.trim(),
                            accountType = type,
                            openingBalancePaisa = AmountFormatter.parseRupeesInputToPaisa(opening) ?: 0L,
                            lowBalanceThresholdPaisa = AmountFormatter.parseRupeesInputToPaisa(threshold) ?: 0L,
                            iconKey = icon,
                            colorHex = colorHex,
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("account_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
