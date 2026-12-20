package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HoneyManagerApp
import com.example.backup.BackupManager
import com.example.backup.BackupPreview
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DashboardSectionId
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.LoanPaymentType
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserSettingsEntity
import com.example.domain.AccountWithBalance
import com.example.domain.FinancialEngine
import com.example.domain.LoanWithSummary
import com.example.domain.PeriodReport
import com.example.export.ExportManager
import com.example.notifications.NotificationHelper
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class HoneyUiState(
    val isReady: Boolean = false,
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val accounts: List<AccountWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val loans: List<LoanWithSummary> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val totalBalancePaisa: Long = 0L,
    val todayIncomePaisa: Long = 0L,
    val todayExpensePaisa: Long = 0L,
    val monthIncomePaisa: Long = 0L,
    val monthExpensePaisa: Long = 0L,
    val totalReceivablePaisa: Long = 0L,
    val totalPayablePaisa: Long = 0L,
    val overdueLoanCount: Int = 0,
    val dashboardOrder: List<String> = DashboardSectionId.DEFAULT_ORDER,
    val hiddenSections: Set<String> = emptySet(),
    val storageBytes: Long = 0L
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HoneyManagerApp
    val repository = app.repository
    val pinSecurity = app.pinSecurity

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    private var lastBackgroundedAt: Long = 0L

    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    private val _pendingEncryptedBytes = MutableStateFlow<Pair<ByteArray, String>?>(null)
    val pendingEncryptedBytes: StateFlow<Pair<ByteArray, String>?> = _pendingEncryptedBytes.asStateFlow()

    private data class CoreBundle(
        val settings: UserSettingsEntity,
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val budgets: List<BudgetEntity>,
        val transactions: List<TransactionEntity>
    )

    private val coreFlow = combine(
        repository.settings,
        repository.accounts,
        repository.categories,
        repository.budgets,
        repository.transactions
    ) { settings, accounts, categories, budgets, transactions ->
        CoreBundle(settings, accounts, categories, budgets, transactions)
    }

    val uiState: StateFlow<HoneyUiState> = combine(
        coreFlow,
        repository.loans,
        repository.loanPayments,
        repository.reminders,
        _storageBytes
    ) { core, loans, loanPayments, reminders, storage ->
        val now = System.currentTimeMillis()
        val accountsWithBal = FinancialEngine.calculateAccountBalances(core.accounts, core.transactions)
        val totalBal = FinancialEngine.calculateTotalBalance(accountsWithBal)
        val todayStart = DateUtils.startOfDay(now)
        val todayEnd = DateUtils.endOfDay(now)
        val monthStart = DateUtils.startOfMonth(now)
        val monthEnd = DateUtils.endOfMonth(now)

        val todayInc = FinancialEngine.calculateIncome(core.transactions, todayStart, todayEnd)
        val todayExp = FinancialEngine.calculateExpense(core.transactions, todayStart, todayEnd)
        val monthInc = FinancialEngine.calculateIncome(core.transactions, monthStart, monthEnd)
        val monthExp = FinancialEngine.calculateExpense(core.transactions, monthStart, monthEnd)

        val loanSummaries = FinancialEngine.calculateLoanSummaries(loans, loanPayments, now)
        val receivable = loanSummaries
            .filter { it.loan.direction == LoanDirection.GIVEN && it.effectiveStatus != "PAID" }
            .sumOf { it.totalOutstandingPaisa }
        val payable = loanSummaries
            .filter { it.loan.direction == LoanDirection.TAKEN && it.effectiveStatus != "PAID" }
            .sumOf { it.totalOutstandingPaisa }
        val overdue = loanSummaries.count { it.effectiveStatus == "OVERDUE" }

        val parsedOrder = core.settings.dashboardOrderCsv
            .split(",")
            .map { it.trim() }
            .filter { it in DashboardSectionId.DEFAULT_ORDER }
        val completeOrder = (parsedOrder + DashboardSectionId.DEFAULT_ORDER.filter { it !in parsedOrder })
        val hidden = core.settings.hiddenDashboardSectionsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        HoneyUiState(
            isReady = true,
            settings = core.settings,
            accounts = accountsWithBal,
            categories = core.categories,
            budgets = core.budgets,
            transactions = core.transactions,
            loans = loanSummaries,
            loanPayments = loanPayments,
            reminders = reminders,
            totalBalancePaisa = totalBal,
            todayIncomePaisa = todayInc,
            todayExpensePaisa = todayExp,
            monthIncomePaisa = monthInc,
            monthExpensePaisa = monthExp,
            totalReceivablePaisa = receivable,
            totalPayablePaisa = payable,
            overdueLoanCount = overdue,
            dashboardOrder = completeOrder,
            hiddenSections = hidden,
            storageBytes = storage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HoneyUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            val s = repository.getSettings()
            if (s.pinEnabled && pinSecurity.hasPin()) {
                _isLocked.value = true
            }
            refreshStorageBytes()
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundedAt = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val state = uiState.value
        val s = state.settings
        if (!s.pinEnabled || !pinSecurity.hasPin()) return
        if (lastBackgroundedAt <= 0L) return
        val elapsedSec = (System.currentTimeMillis() - lastBackgroundedAt) / 1000L
        if (elapsedSec >= s.autoLockSeconds.coerceAtLeast(10)) {
            _isLocked.value = true
        }
    }

    fun unlockApp() {
        _isLocked.value = false
        lastBackgroundedAt = System.currentTimeMillis()
    }

    fun lockNow() {
        if (pinSecurity.hasPin()) {
            _isLocked.value = true
        }
    }

    fun notify(message: String) {
        _toast.tryEmit(message)
    }

    fun refreshStorageBytes() {
        viewModelScope.launch(Dispatchers.IO) {
            val path = app.getDatabasePath("honey_manager.db").absolutePath
            _storageBytes.value = repository.getDatabaseStorageBytes(path)
        }
    }

    // --- Onboarding ---
    fun completeSetup(
        ownerName: String,
        languageMode: String,
        currencyCode: String,
        pin: String?,
        biometricEnabled: Boolean,
        openingBalances: Map<String, Long>,
        customAccounts: List<AccountEntity>,
        recoveryCodeCallback: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.ensureDefaultAccounts(openingBalances)
            customAccounts.forEach { repository.saveAccount(it) }
            var pinEnabled = false
            if (!pin.isNullOrBlank() && pinSecurity.setPin(pin)) {
                pinEnabled = true
                val rec = pinSecurity.generateNewRecoveryCode()
                recoveryCodeCallback?.invoke(rec)
            }
            repository.updateSettings {
                it.copy(
                    ownerName = ownerName.trim(),
                    languageMode = languageMode,
                    currencyCode = currencyCode,
                    pinEnabled = pinEnabled,
                    biometricEnabled = biometricEnabled && pinEnabled && pinSecurity.isBiometricAvailable(),
                    onboardingCompleted = true
                )
            }
            refreshStorageBytes()
            notify("Welcome to Honey Manager!")
        }
    }

    fun skipSetup() {
        viewModelScope.launch {
            repository.ensureDefaultAccounts()
            repository.updateSettings { it.copy(onboardingCompleted = true) }
            refreshStorageBytes()
        }
    }

    // --- Settings & Customization ---
    fun toggleHideBalances() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hideBalances = !it.hideBalances) }
        }
    }

    fun updateLanguage(mode: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(languageMode = mode) }
        }
    }

    fun updateThemeAccent(accent: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeAccent = accent) }
        }
    }

    fun updateOwnerName(name: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(ownerName = name.trim()) }
            notify("Profile name updated")
        }
    }

    fun updateCurrency(code: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(currencyCode = code) }
        }
    }

    fun updateDashboardLayout(order: List<String>, hidden: Set<String>) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    dashboardOrderCsv = order.joinToString(","),
                    hiddenDashboardSectionsCsv = hidden.joinToString(",")
                )
            }
            notify("Dashboard layout saved")
        }
    }

    fun updateNotificationPrefs(
        enabled: Boolean,
        sound: Boolean,
        vibration: Boolean,
        dailySummary: Boolean,
        weeklySummary: Boolean
    ) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    notificationsEnabled = enabled,
                    soundEnabled = sound,
                    vibrationEnabled = vibration,
                    dailySummaryEnabled = dailySummary,
                    weeklySummaryEnabled = weeklySummary
                )
            }
            notify("Notification settings saved")
        }
    }

    fun updateAutoLockSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(autoLockSeconds = seconds) }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(biometricEnabled = enabled) }
        }
    }

    fun setPinEnabled(enabled: Boolean, newPin: String? = null, onRecoveryGenerated: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            if (enabled && !newPin.isNullOrBlank()) {
                val ok = pinSecurity.setPin(newPin)
                if (ok) {
                    val rec = pinSecurity.generateNewRecoveryCode()
                    repository.updateSettings { it.copy(pinEnabled = true) }
                    onRecoveryGenerated?.invoke(rec)
                    notify("App PIN secured")
                } else {
                    notify("Enter a valid 4–8 digit PIN")
                }
            } else if (!enabled) {
                pinSecurity.removePin()
                repository.updateSettings { it.copy(pinEnabled = false, biometricEnabled = false) }
                notify("App PIN disabled")
            }
        }
    }

    // --- Transactions & Transfers ---
    fun saveIncomeOrExpense(
        existingId: String? = null,
        type: String,
        amountPaisa: Long,
        accountId: String,
        categoryId: String?,
        timestamp: Long,
        title: String,
        description: String,
        notes: String
    ) {
        if (amountPaisa <= 0L) {
            notify("Amount must be greater than zero")
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                id = existingId ?: "tx_${UUID.randomUUID()}",
                type = type,
                amountPaisa = amountPaisa,
                accountId = accountId,
                categoryId = categoryId,
                timestamp = timestamp,
                title = title.trim(),
                description = description.trim(),
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now
            )
            repository.saveTransaction(tx)
            refreshStorageBytes()
            notify(if (type == TransactionType.INCOME) "Income saved" else "Expense saved")
        }
    }

    fun addTransfer(
        fromAccountId: String,
        toAccountId: String,
        amountPaisa: Long,
        timestamp: Long,
        title: String,
        notes: String
    ) {
        if (fromAccountId == toAccountId) {
            notify("Select two different accounts")
            return
        }
        if (amountPaisa <= 0L) {
            notify("Transfer amount must be positive")
            return
        }
        viewModelScope.launch {
            repository.addTransfer(fromAccountId, toAccountId, amountPaisa, timestamp, title, notes)
            refreshStorageBytes()
            notify("Transfer completed")
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransactionSafely(tx)
            refreshStorageBytes()
            notify("Record deleted")
        }
    }

    // --- Accounts ---
    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account)
            notify("Account saved")
        }
    }

    fun deleteOrArchiveAccount(account: AccountEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteOrArchiveAccount(account)
            notify(
                if (deleted) "${account.name} deleted"
                else "${account.name} archived (history preserved)"
            )
        }
    }

    fun unarchiveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.unarchiveAccount(account)
            notify("${account.name} restored")
        }
    }

    fun toggleAccountHidden(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account.copy(isBalanceHidden = !account.isBalanceHidden))
        }
    }

    // --- Loans ---
    fun saveLoan(loan: LoanEntity, isEdit: Boolean = false) {
        viewModelScope.launch {
            if (isEdit) {
                repository.updateLoanDetails(loan)
                notify("Loan updated")
            } else {
                repository.createLoan(loan)
                if (loan.dueDate != null) {
                    val reminder = ReminderEntity(
                        id = "rem_loan_${loan.id}",
                        title = if (loan.direction == LoanDirection.GIVEN) "Collect from ${loan.personName}" else "Pay to ${loan.personName}",
                        message = "Loan due date reminder",
                        type = "LOAN_DUE",
                        relatedLoanId = loan.id,
                        scheduledAt = loan.dueDate
                    )
                    repository.saveReminder(reminder)
                    NotificationHelper.scheduleReminder(app, reminder)
                }
                notify("Loan saved")
            }
            refreshStorageBytes()
        }
    }

    fun recordLoanPayment(
        loanId: String,
        principalPaidPaisa: Long,
        interestPaidPaisa: Long,
        sourceAccountId: String,
        paymentType: String = LoanPaymentType.PARTIAL,
        timestamp: Long,
        notes: String,
        idempotencyKey: String
    ) {
        viewModelScope.launch {
            val res = repository.recordLoanPayment(
                loanId = loanId,
                principalPaidPaisa = principalPaidPaisa,
                interestPaidPaisa = interestPaidPaisa,
                sourceAccountId = sourceAccountId,
                paymentType = paymentType,
                timestamp = timestamp,
                notes = notes,
                idempotencyKey = idempotencyKey
            )
            res.onSuccess {
                notify("Payment recorded")
                refreshStorageBytes()
            }.onFailure { err ->
                notify(err.message ?: "Could not record payment")
            }
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoanWithHistory(loan)
            notify("Loan deleted")
            refreshStorageBytes()
        }
    }

    // --- Categories & Budgets ---
    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.saveCategory(category)
            notify("Category saved")
        }
    }

    fun deleteOrArchiveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteOrArchiveCategory(category)
            notify(
                if (deleted) "${category.name} deleted"
                else "${category.name} archived (history preserved)"
            )
        }
    }

    fun restoreDefaultCategories() {
        viewModelScope.launch {
            repository.restoreDefaultCategories()
            notify("Default categories restored")
        }
    }

    fun saveCategoryBudget(categoryId: String, monthlyLimitPaisa: Long) {
        viewModelScope.launch {
            repository.saveBudget(categoryId, monthlyLimitPaisa, "ALL")
            notify("Monthly budget updated")
        }
    }

    // --- Reminders ---
    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.saveReminder(reminder)
            NotificationHelper.scheduleReminder(app, reminder)
            notify("Reminder saved")
        }
    }

    fun toggleReminderComplete(reminder: ReminderEntity) {
        viewModelScope.launch {
            val updated = reminder.copy(isCompleted = !reminder.isCompleted)
            repository.saveReminder(updated)
            if (updated.isCompleted) NotificationHelper.cancelReminder(app, updated)
            else NotificationHelper.scheduleReminder(app, updated)
        }
    }

    fun snoozeReminder(reminder: ReminderEntity, minutes: Int = 60) {
        viewModelScope.launch {
            val target = System.currentTimeMillis() + minutes * 60_000L
            val updated = reminder.copy(snoozedUntil = target, isCompleted = false, isEnabled = true)
            repository.saveReminder(updated)
            NotificationHelper.scheduleReminder(app, updated)
            notify("Snoozed for ${minutes} min")
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            NotificationHelper.cancelReminder(app, reminder)
            repository.deleteReminder(reminder)
            notify("Reminder deleted")
        }
    }

    // --- Reports ---
    fun buildReport(label: String, start: Long, end: Long): PeriodReport {
        val state = uiState.value
        return FinancialEngine.buildReport(
            label = label,
            start = start,
            end = end,
            accounts = state.accounts.map { it.account },
            categories = state.categories,
            budgets = state.budgets,
            allTransactions = state.transactions,
            loans = state.loans.map { it.loan }
        )
    }

    fun exportReportPdf(report: PeriodReport, shareOnly: Boolean, targetUri: Uri? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val pdfBytes = ExportManager.generateReportPdf(
                context = app,
                report = report,
                accounts = state.accounts.associate { it.account.id to it.account },
                categories = state.categories.associateBy { it.id },
                currencyCode = state.settings.currencyCode,
                ownerName = state.settings.ownerName
            )
            if (targetUri != null) {
                ExportManager.writeToUri(app, targetUri, pdfBytes)
                    .onSuccess { notify("PDF exported successfully") }
                    .onFailure { notify(it.message ?: "PDF export failed") }
            } else if (shareOnly) {
                withContext(Dispatchers.Main) {
                    ExportManager.shareBytesAsFile(
                        context = app,
                        bytes = pdfBytes,
                        fileName = "HoneyManager_${report.label.replace(" ", "_")}.pdf",
                        mimeType = "application/pdf",
                        chooserTitle = "Share PDF Report"
                    )
                }
            }
        }
    }

    fun exportReportExcel(report: PeriodReport, shareOnly: Boolean, targetUri: Uri? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val xlsxBytes = ExportManager.generateExcelXlsx(
                report = report,
                accounts = state.accounts.map { it.account },
                categories = state.categories,
                loans = state.loans.map { it.loan },
                currencyCode = state.settings.currencyCode
            )
            if (targetUri != null) {
                ExportManager.writeToUri(app, targetUri, xlsxBytes)
                    .onSuccess { notify("Excel (.xlsx) exported successfully") }
                    .onFailure { notify(it.message ?: "Excel export failed") }
            } else if (shareOnly) {
                withContext(Dispatchers.Main) {
                    ExportManager.shareBytesAsFile(
                        context = app,
                        bytes = xlsxBytes,
                        fileName = "HoneyManager_${report.label.replace(" ", "_")}.xlsx",
                        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        chooserTitle = "Share Excel Report"
                    )
                }
            }
        }
    }

    // --- Manual Backup & Restore ---
    fun exportBackupToUri(uri: Uri, password: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val snapshot = repository.createSnapshot()
                val bytes = BackupManager.encodeBackup(snapshot, password)
                ExportManager.writeToUri(app, uri, bytes).getOrThrow()
                repository.updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) }
            }.onSuccess {
                notify("Manual backup saved")
            }.onFailure {
                notify(it.message ?: "Backup failed")
            }
        }
    }

    fun loadBackupFromUri(uri: Uri, displayName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            ExportManager.readFromUri(app, uri).onSuccess { bytes ->
                if (BackupManager.isBackupEncrypted(bytes)) {
                    _pendingEncryptedBytes.value = bytes to displayName
                } else {
                    BackupManager.decodeBackup(bytes, displayName, null)
                        .onSuccess { _backupPreview.value = it }
                        .onFailure { notify(it.message ?: "Invalid backup file") }
                }
            }.onFailure {
                notify(it.message ?: "Could not open backup")
            }
        }
    }

    fun decryptPendingBackup(password: String) {
        val pair = _pendingEncryptedBytes.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.decodeBackup(pair.first, pair.second, password)
                .onSuccess {
                    _pendingEncryptedBytes.value = null
                    _backupPreview.value = it
                }
                .onFailure {
                    notify(it.message ?: "Wrong password")
                }
        }
    }

    fun dismissPendingBackup() {
        _pendingEncryptedBytes.value = null
        _backupPreview.value = null
    }

    fun restoreBackupMerge(preview: BackupPreview) {
        viewModelScope.launch {
            repository.mergeSnapshot(preview.snapshot)
            _backupPreview.value = null
            refreshStorageBytes()
            notify("Backup merged without duplicates")
        }
    }

    fun restoreBackupReplace(preview: BackupPreview) {
        viewModelScope.launch {
            repository.replaceWithSnapshot(preview.snapshot)
            _backupPreview.value = null
            refreshStorageBytes()
            notify("All data replaced from backup")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllAppData()
            refreshStorageBytes()
            notify("All financial data cleared")
        }
    }
}
