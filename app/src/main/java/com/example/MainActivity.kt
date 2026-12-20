package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.TransactionEntity
import com.example.ui.MainViewModel
import com.example.ui.components.EntryMode
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.QuantumBackdrop
import com.example.ui.components.TransactionEntryDialog
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsSecurityScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.HoneyManagerTheme
import com.example.ui.util.S

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HoneyManagerRoot(viewModel = viewModel)
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }
}

@Composable
fun HoneyManagerRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val pendingEncrypted by viewModel.pendingEncryptedBytes.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentRoute by remember { mutableStateOf("home") }
    var openLoanCreate by remember { mutableStateOf(false) }

    var entryDialogMode by remember { mutableStateOf<EntryMode?>(null) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val strings = remember(state.settings.languageMode) { S(state.settings.languageMode) }
    val dockRoutes = setOf("home", "transactions", "loans", "accounts")

    if (currentRoute != "home" && !showSplash && state.settings.onboardingCompleted && !isLocked) {
        BackHandler {
            currentRoute = "home"
        }
    }

    HoneyManagerTheme(themeAccent = state.settings.themeAccent) {
        Crossfade(
            targetState = when {
                showSplash || !state.isReady -> "SPLASH"
                !state.settings.onboardingCompleted -> "SETUP"
                isLocked -> "LOCK"
                else -> "APP"
            },
            label = "rootStage"
        ) { stage ->
            when (stage) {
                "SPLASH" -> SplashScreen(onFinished = { showSplash = false })

                "SETUP" -> SetupWizardScreen(
                    biometricAvailable = viewModel.pinSecurity.isBiometricAvailable(),
                    onComplete = { owner, lang, cur, pin, bio, opens, customs, onRec ->
                        viewModel.completeSetup(owner, lang, cur, pin, bio, opens, customs, onRec)
                    },
                    onSkip = { viewModel.skipSetup() }
                )

                "LOCK" -> LockScreen(
                    pinSecurity = viewModel.pinSecurity,
                    biometricEnabled = state.settings.biometricEnabled,
                    ownerName = state.settings.ownerName,
                    onUnlocked = { viewModel.unlockApp() },
                    onResetPinWithRecovery = {
                        viewModel.setPinEnabled(false)
                        viewModel.unlockApp()
                        currentRoute = "settings"
                    }
                )

                else -> {
                    QuantumBackdrop {
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.padding(bottom = if (currentRoute in dockRoutes) 84.dp else 16.dp)
                                )
                            }
                        ) { _ ->
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (currentRoute) {
                                    "home" -> DashboardScreen(
                                        state = state,
                                        strings = strings,
                                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                                        onQuickAction = { mode ->
                                            editingTx = null
                                            entryDialogMode = mode
                                        },
                                        onQuickAddLoan = {
                                            openLoanCreate = true
                                            currentRoute = "loans"
                                        },
                                        onNavigate = { currentRoute = it },
                                        onEditTransaction = { tx ->
                                            if (tx.type == "INCOME" || tx.type == "EXPENSE") {
                                                editingTx = tx
                                                entryDialogMode = if (tx.type == "INCOME") EntryMode.INCOME else EntryMode.EXPENSE
                                            } else {
                                                currentRoute = "transactions"
                                            }
                                        },
                                        onSaveDashboardLayout = { order, hidden ->
                                            viewModel.updateDashboardLayout(order, hidden)
                                        }
                                    )

                                    "transactions" -> TransactionsScreen(
                                        state = state,
                                        strings = strings,
                                        onAddNew = { mode ->
                                            editingTx = null
                                            entryDialogMode = mode
                                        },
                                        onEditTransaction = { tx ->
                                            editingTx = tx
                                            entryDialogMode = if (tx.type == "INCOME") EntryMode.INCOME else EntryMode.EXPENSE
                                        },
                                        onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        onSharePdf = { rep -> viewModel.exportReportPdf(rep, true, null) },
                                        onBuildReport = { lbl, s, e -> viewModel.buildReport(lbl, s, e) }
                                    )

                                    "loans" -> LoansScreen(
                                        state = state,
                                        strings = strings,
                                        openCreateOnEntry = openLoanCreate,
                                        onCreateConsumed = { openLoanCreate = false },
                                        onSaveLoan = { loan, isEdit -> viewModel.saveLoan(loan, isEdit) },
                                        onRecordPayment = { id, p, i, acc, pt, ts, notes, key ->
                                            viewModel.recordLoanPayment(id, p, i, acc, pt, ts, notes, key)
                                        },
                                        onDeleteLoan = { viewModel.deleteLoan(it) }
                                    )

                                    "accounts" -> AccountsScreen(
                                        state = state,
                                        strings = strings,
                                        onSaveAccount = { viewModel.saveAccount(it) },
                                        onDeleteOrArchive = { viewModel.deleteOrArchiveAccount(it) },
                                        onUnarchive = { viewModel.unarchiveAccount(it) },
                                        onToggleHidden = { viewModel.toggleAccountHidden(it) },
                                        onQuickTransfer = {
                                            editingTx = null
                                            entryDialogMode = EntryMode.TRANSFER
                                        },
                                        onBuildAccountReport = { lbl, s, e -> viewModel.buildReport(lbl, s, e) },
                                        onExportPdf = { rep -> viewModel.exportReportPdf(rep, true, null) },
                                        onExportExcel = { rep -> viewModel.exportReportExcel(rep, true, null) }
                                    )

                                    "reports" -> ReportsScreen(
                                        state = state,
                                        onBack = { currentRoute = "home" },
                                        onBuildReport = { lbl, s, e -> viewModel.buildReport(lbl, s, e) },
                                        onExportPdf = { rep, share, uri -> viewModel.exportReportPdf(rep, share, uri) },
                                        onExportExcel = { rep, share, uri -> viewModel.exportReportExcel(rep, share, uri) }
                                    )

                                    "reminders" -> RemindersScreen(
                                        state = state,
                                        onBack = { currentRoute = "home" },
                                        onSaveReminder = { viewModel.saveReminder(it) },
                                        onToggleComplete = { viewModel.toggleReminderComplete(it) },
                                        onSnooze = { r, mins -> viewModel.snoozeReminder(r, mins) },
                                        onDelete = { viewModel.deleteReminder(it) }
                                    )

                                    "categories" -> CategoriesScreen(
                                        state = state,
                                        onBack = { currentRoute = "home" },
                                        onSaveCategory = { viewModel.saveCategory(it) },
                                        onDeleteOrArchiveCategory = { viewModel.deleteOrArchiveCategory(it) },
                                        onSaveBudget = { id, limit -> viewModel.saveCategoryBudget(id, limit) },
                                        onRestoreDefaults = { viewModel.restoreDefaultCategories() }
                                    )

                                    "settings" -> SettingsSecurityScreen(
                                        state = state,
                                        biometricAvailable = viewModel.pinSecurity.isBiometricAvailable(),
                                        pendingEncryptedBackup = pendingEncrypted,
                                        backupPreview = backupPreview,
                                        onBack = { currentRoute = "home" },
                                        onUpdateLanguage = { viewModel.updateLanguage(it) },
                                        onUpdateTheme = { viewModel.updateThemeAccent(it) },
                                        onUpdateOwnerName = { viewModel.updateOwnerName(it) },
                                        onUpdateNotifications = { en, snd, vib, daily, weekly ->
                                            viewModel.updateNotificationPrefs(en, snd, vib, daily, weekly)
                                        },
                                        onSetPin = { en, pin, cb -> viewModel.setPinEnabled(en, pin, cb) },
                                        onSetBiometric = { viewModel.setBiometricEnabled(it) },
                                        onUpdateAutoLock = { viewModel.updateAutoLockSeconds(it) },
                                        onLockNow = { viewModel.lockNow() },
                                        onExportBackup = { uri, pw -> viewModel.exportBackupToUri(uri, pw) },
                                        onLoadBackupUri = { uri, name -> viewModel.loadBackupFromUri(uri, name) },
                                        onDecryptBackup = { pw -> viewModel.decryptPendingBackup(pw) },
                                        onDismissBackup = { viewModel.dismissPendingBackup() },
                                        onRestoreMerge = { viewModel.restoreBackupMerge(it) },
                                        onRestoreReplace = { viewModel.restoreBackupReplace(it) },
                                        onClearAllData = { viewModel.clearAllData() }
                                    )
                                }

                                if (currentRoute in dockRoutes) {
                                    FloatingGlassDock(
                                        currentRoute = currentRoute,
                                        homeLabel = strings.home,
                                        transactionsLabel = strings.transactions,
                                        loansLabel = strings.loans,
                                        accountsLabel = strings.accounts,
                                        onNavigate = { currentRoute = it },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        entryDialogMode?.let { mode ->
            TransactionEntryDialog(
                initialMode = mode,
                editingTransaction = editingTx,
                accounts = state.accounts.map { it.account },
                categories = state.categories,
                currencyCode = state.settings.currencyCode,
                onDismiss = {
                    entryDialogMode = null
                    editingTx = null
                },
                onSaveIncomeOrExpense = { id, type, amt, acc, cat, ts, title, desc, notes ->
                    viewModel.saveIncomeOrExpense(id, type, amt, acc, cat, ts, title, desc, notes)
                },
                onSaveTransfer = { from, to, amt, ts, title, notes ->
                    viewModel.addTransfer(from, to, amt, ts, title, notes)
                }
            )
        }
    }
}
