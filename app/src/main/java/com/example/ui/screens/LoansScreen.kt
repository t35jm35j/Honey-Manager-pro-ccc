package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AccountEntity
import com.example.data.local.InterestType
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentType
import com.example.data.local.LoanStatus
import com.example.domain.LoanWithSummary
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
import com.example.ui.theme.TitaniumSurface
import com.example.ui.theme.WarningAmber
import com.example.ui.util.S
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.util.Calendar
import java.util.UUID

@Composable
fun LoansScreen(
    state: HoneyUiState,
    strings: S,
    openCreateOnEntry: Boolean = false,
    onCreateConsumed: () -> Unit = {},
    onSaveLoan: (LoanEntity, Boolean) -> Unit,
    onRecordPayment: (
        loanId: String,
        principalPaidPaisa: Long,
        interestPaidPaisa: Long,
        sourceAccountId: String,
        paymentType: String,
        timestamp: Long,
        notes: String,
        idempotencyKey: String
    ) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit
) {
    val accent = LocalHoneyAccent.current
    var directionFilter by remember { mutableStateOf(LoanDirection.GIVEN) }
    var showCreateDialog by remember { mutableStateOf(openCreateOnEntry) }
    var paymentTarget by remember { mutableStateOf<LoanWithSummary?>(null) }
    var detailTarget by remember { mutableStateOf<LoanWithSummary?>(null) }
    var deleteConfirm by remember { mutableStateOf<LoanEntity?>(null) }

    if (openCreateOnEntry) {
        onCreateConsumed()
    }

    val activeAccounts = remember(state.accounts) { state.accounts.map { it.account }.filter { !it.isArchived } }
    val accMap = remember(state.accounts) { state.accounts.associate { it.account.id to it.account.name } }
    val filteredLoans = remember(state.loans, directionFilter) {
        state.loans.filter { it.loan.direction == directionFilter }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.loans, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassCard(
                        modifier = Modifier.weight(1f).testTag("loan_tab_given"),
                        borderAccent = if (directionFilter == LoanDirection.GIVEN) IncomeEmerald else null,
                        onClick = { directionFilter = LoanDirection.GIVEN }
                    ) {
                        Text(strings.receivable, style = MaterialTheme.typography.labelLarge, color = IncomeEmerald)
                        Spacer(modifier = Modifier.height(4.dp))
                        DualAmountText(state.totalReceivablePaisa, state.settings.currencyCode, state.settings.hideBalances, TextPrimary, TextSecondary, 16, 10)
                    }
                    GlassCard(
                        modifier = Modifier.weight(1f).testTag("loan_tab_taken"),
                        borderAccent = if (directionFilter == LoanDirection.TAKEN) accent.secondaryAccent else null,
                        onClick = { directionFilter = LoanDirection.TAKEN }
                    ) {
                        Text(strings.payable, style = MaterialTheme.typography.labelLarge, color = accent.secondaryAccent)
                        Spacer(modifier = Modifier.height(4.dp))
                        DualAmountText(state.totalPayablePaisa, state.settings.currencyCode, state.settings.hideBalances, TextPrimary, TextSecondary, 16, 10)
                    }
                }
            }

            if (filteredLoans.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Rounded.Handshake,
                        title = if (directionFilter == LoanDirection.GIVEN) "No Loans Given" else "No Loans Taken",
                        subtitle = "Track principal, interest, installments, and full payment history offline.",
                        actionText = "Add Loan",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(items = filteredLoans, key = { it.loan.id }) { item ->
                    val statusColor = when (item.effectiveStatus) {
                        LoanStatus.PAID -> IncomeEmerald
                        LoanStatus.OVERDUE -> ExpenseCoral
                        else -> WarningAmber
                    }
                    val paidRatio = if (item.loan.principalPaisa > 0L) {
                        (item.principalPaidPaisa.toFloat() / item.loan.principalPaisa.toFloat()).coerceIn(0f, 1f)
                    } else 1f

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = statusColor,
                        onClick = { detailTarget = item }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                GlassIconBadge(Icons.Rounded.Handshake, statusColor, size = 40.dp, iconSize = 20.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(item.loan.personName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${item.effectiveStatus} • ${item.loan.interestType}" +
                                            (item.loan.dueDate?.let { " • Due ${DateUtils.formatShortDate(it)}" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor
                                    )
                                }
                            }
                            if (item.effectiveStatus != LoanStatus.PAID) {
                                OutlinedButton(
                                    onClick = { paymentTarget = item },
                                    border = BorderStroke(1.dp, accent.primaryBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.width(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pay", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { paidRatio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = IncomeEmerald,
                            trackColor = statusColor.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Remaining Principal", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                DualAmountText(item.remainingPrincipalPaisa, state.settings.currencyCode, state.settings.hideBalances, TextPrimary, TextSecondary, 14, 9)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Interest Due", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                DualAmountText(item.remainingInterestPaisa, state.settings.currencyCode, state.settings.hideBalances, WarningAmber, TextSecondary, 14, 9)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = accent.primaryAccent,
            contentColor = ObsidianVoid,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 98.dp)
                .testTag("loan_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Loan")
        }
    }

    if (showCreateDialog) {
        CreateLoanDialog(
            defaultDirection = directionFilter,
            accounts = activeAccounts,
            currencyCode = state.settings.currencyCode,
            onDismiss = { showCreateDialog = false },
            onSave = { loan ->
                onSaveLoan(loan, false)
                showCreateDialog = false
            }
        )
    }

    paymentTarget?.let { target ->
        RecordLoanPaymentDialog(
            loanSummary = target,
            accounts = activeAccounts,
            currencyCode = state.settings.currencyCode,
            onDismiss = { paymentTarget = null },
            onSubmit = { principal, interest, accId, payType, ts, notes, idempKey ->
                onRecordPayment(target.loan.id, principal, interest, accId, payType, ts, notes, idempKey)
                paymentTarget = null
            }
        )
    }

    detailTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = { Text("${target.loan.personName} (${target.loan.direction})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (target.loan.contactInfo.isNotBlank()) {
                        Text("Contact: ${target.loan.contactInfo}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text("Principal:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    DualAmountText(target.loan.principalPaisa, state.settings.currencyCode, false, TextPrimary, TextSecondary, 16, 10)
                    Text("Total Outstanding:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    DualAmountText(target.totalOutstandingPaisa, state.settings.currencyCode, false, accent.primaryAccent, TextSecondary, 16, 10)
                    Text("Interest Rule: ${target.loan.interestType}" +
                        if (target.loan.interestType == InterestType.FIXED) " (${AmountFormatter.formatNumeric(target.loan.fixedInterestPaisa)})"
                        else if (target.loan.interestType != InterestType.NONE) " (${target.loan.interestRateBps / 100.0}%)"
                        else ""
                    )
                    Text("Installments: ${target.loan.installmentCount} • Suggested: ${AmountFormatter.formatNumeric(target.suggestedInstallmentPaisa)}")
                    if (target.loan.notes.isNotBlank()) Text("Notes: ${target.loan.notes}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Payment History (${target.payments.size})", style = MaterialTheme.typography.titleSmall, color = accent.primaryAccent)
                    if (target.payments.isEmpty()) {
                        Text("No payments recorded yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        target.payments.forEach { p ->
                            Text(
                                "• ${DateUtils.formatDate(p.timestamp)} | ${p.paymentType} | " +
                                    "P: ${AmountFormatter.formatNumeric(p.principalPaidPaisa)} + I: ${AmountFormatter.formatNumeric(p.interestPaidPaisa)} " +
                                    "(${accMap[p.sourceAccountId] ?: "Acc"})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (target.effectiveStatus != LoanStatus.PAID) {
                        Button(onClick = { detailTarget = null; paymentTarget = target }) { Text("Add Payment") }
                    }
                    IconButton(onClick = { detailTarget = null; deleteConfirm = target.loan }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete loan", tint = ExpenseCoral)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { detailTarget = null }) { Text("Close") }
            }
        )
    }

    deleteConfirm?.let { loan ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Delete Loan Record?") },
            text = { Text("This deletes the loan for '${loan.personName}' and all linked payment ledger records.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral, contentColor = ObsidianVoid),
                    onClick = { onDeleteLoan(loan); deleteConfirm = null }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CreateLoanDialog(
    defaultDirection: String,
    accounts: List<AccountEntity>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (LoanEntity) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalHoneyAccent.current
    val sym = AmountFormatter.currencySymbol(currencyCode)

    var direction by remember { mutableStateOf(defaultDirection) }
    var personName by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var principalInput by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var dueDate by remember { mutableStateOf<Long?>(DateUtils.addDays(System.currentTimeMillis(), 30)) }
    var interestType by remember { mutableStateOf(InterestType.NONE) }
    var rateOrFixedInput by remember { mutableStateOf("") }
    var installmentCountInput by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val principalPaisa = AmountFormatter.parseRupeesInputToPaisa(principalInput) ?: 0L

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(26.dp),
            color = TitaniumSurface,
            border = BorderStroke(1.dp, accent.primaryBorder)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add New Loan", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == LoanDirection.GIVEN,
                        onClick = { direction = LoanDirection.GIVEN },
                        label = { Text("Money Given") }
                    )
                    FilterChip(
                        selected = direction == LoanDirection.TAKEN,
                        onClick = { direction = LoanDirection.TAKEN },
                        label = { Text("Money Taken") }
                    )
                }
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("Person Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("loan_person_input")
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Phone / Contact (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalInput,
                    onValueChange = { principalInput = it },
                    label = { Text("Principal Amount ($sym) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("loan_amount_input")
                )
                if (principalPaisa > 0L) {
                    Text(AmountFormatter.formatRomanUrdu(principalPaisa), style = MaterialTheme.typography.bodySmall, color = accent.primaryAccent)
                }

                Text("Source / Receiving Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = { selectedAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueDate ?: System.currentTimeMillis() }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(y, m, d)
                                dueDate = cal.timeInMillis
                            },
                            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Due Date: ${dueDate?.let { DateUtils.formatDate(it) } ?: "None"}")
                }

                Text("Interest / Charge Type", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        InterestType.NONE, InterestType.DAILY, InterestType.WEEKLY,
                        InterestType.MONTHLY, InterestType.YEARLY, InterestType.FIXED
                    ).forEach { itType ->
                        FilterChip(selected = interestType == itType, onClick = { interestType = itType }, label = { Text(itType) })
                    }
                }

                if (interestType != InterestType.NONE) {
                    OutlinedTextField(
                        value = rateOrFixedInput,
                        onValueChange = { rateOrFixedInput = it },
                        label = {
                            Text(if (interestType == InterestType.FIXED) "Fixed Charge ($sym)" else "Interest Rate (%) per $interestType")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = installmentCountInput,
                    onValueChange = { if (it.all(Char::isDigit)) installmentCountInput = it },
                    label = { Text("Installments Count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) Text(errorMsg!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (personName.isBlank()) { errorMsg = "Enter person's name."; return@Button }
                            if (principalPaisa <= 0L) { errorMsg = "Enter a valid principal amount."; return@Button }
                            if (selectedAccountId.isBlank()) { errorMsg = "Select an account."; return@Button }
                            val rateBps = if (interestType != InterestType.NONE && interestType != InterestType.FIXED) {
                                ((rateOrFixedInput.toDoubleOrNull() ?: 0.0) * 100).toInt().coerceAtLeast(0)
                            } else 0
                            val fixedPaisa = if (interestType == InterestType.FIXED) {
                                AmountFormatter.parseRupeesInputToPaisa(rateOrFixedInput) ?: 0L
                            } else 0L
                            onSave(
                                LoanEntity(
                                    id = "loan_${UUID.randomUUID()}",
                                    direction = direction,
                                    personName = personName.trim(),
                                    contactInfo = contact.trim(),
                                    principalPaisa = principalPaisa,
                                    accountId = selectedAccountId,
                                    loanDate = System.currentTimeMillis(),
                                    dueDate = dueDate,
                                    interestType = interestType,
                                    interestRateBps = rateBps,
                                    fixedInterestPaisa = fixedPaisa,
                                    installmentCount = installmentCountInput.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                    notes = notes.trim()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("loan_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid)
                    ) { Text("Save Loan", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun RecordLoanPaymentDialog(
    loanSummary: LoanWithSummary,
    accounts: List<AccountEntity>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSubmit: (Long, Long, String, String, Long, String, String) -> Unit
) {
    val accent = LocalHoneyAccent.current
    val sym = AmountFormatter.currencySymbol(currencyCode)
    // Unique key per dialog instance prevents double-tap duplicate entries
    val idempotencyKey = remember(loanSummary.loan.id) { UUID.randomUUID().toString() }

    var payType by remember { mutableStateOf(LoanPaymentType.PARTIAL) }
    var principalInput by remember {
        mutableStateOf(AmountFormatter.paisaToInputString(loanSummary.remainingPrincipalPaisa))
    }
    var interestInput by remember {
        mutableStateOf(AmountFormatter.paisaToInputString(loanSummary.remainingInterestPaisa))
    }
    var selectedAccId by remember { mutableStateOf(loanSummary.loan.accountId.ifBlank { accounts.firstOrNull()?.id.orEmpty() }) }
    var notes by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment • ${loanSummary.loan.personName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        LoanPaymentType.FULL, LoanPaymentType.PARTIAL,
                        LoanPaymentType.INSTALLMENT, LoanPaymentType.INTEREST_ONLY
                    ).forEach { pt ->
                        FilterChip(
                            selected = payType == pt,
                            onClick = {
                                payType = pt
                                when (pt) {
                                    LoanPaymentType.FULL -> {
                                        principalInput = AmountFormatter.paisaToInputString(loanSummary.remainingPrincipalPaisa)
                                        interestInput = AmountFormatter.paisaToInputString(loanSummary.remainingInterestPaisa)
                                    }
                                    LoanPaymentType.INTEREST_ONLY -> {
                                        principalInput = "0"
                                        interestInput = AmountFormatter.paisaToInputString(loanSummary.remainingInterestPaisa)
                                    }
                                    LoanPaymentType.INSTALLMENT -> {
                                        principalInput = AmountFormatter.paisaToInputString(
                                            loanSummary.suggestedInstallmentPaisa.coerceAtMost(loanSummary.remainingPrincipalPaisa)
                                        )
                                    }
                                    else -> {}
                                }
                            },
                            label = { Text(pt.replace("_", " ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = principalInput,
                    onValueChange = { principalInput = it },
                    label = { Text("Principal Paid ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interestInput,
                    onValueChange = { interestInput = it },
                    label = { Text("Interest Paid ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Account", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(selected = selectedAccId == acc.id, onClick = { selectedAccId = acc.id }, label = { Text(acc.name) })
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !submitted,
                colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid),
                onClick = {
                    if (submitted) return@Button
                    val p = AmountFormatter.parseRupeesInputToPaisa(principalInput) ?: 0L
                    val i = AmountFormatter.parseRupeesInputToPaisa(interestInput) ?: 0L
                    if (p + i > 0L && selectedAccId.isNotBlank()) {
                        submitted = true
                        onSubmit(p, i, selectedAccId, payType, System.currentTimeMillis(), notes.trim(), idempotencyKey)
                    }
                }
            ) { Text("Confirm Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
