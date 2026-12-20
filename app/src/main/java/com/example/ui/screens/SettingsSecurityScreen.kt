package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.backup.BackupPreview
import com.example.data.local.LanguageMode
import com.example.data.local.ThemeAccentMode
import com.example.ui.HoneyUiState
import com.example.ui.components.DualAmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.MonoFont
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils

@Composable
fun SettingsSecurityScreen(
    state: HoneyUiState,
    biometricAvailable: Boolean,
    pendingEncryptedBackup: Pair<ByteArray, String>?,
    backupPreview: BackupPreview?,
    onBack: () -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateTheme: (String) -> Unit,
    onUpdateOwnerName: (String) -> Unit,
    onUpdateNotifications: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSetPin: (Boolean, String?, (String) -> Unit) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onUpdateAutoLock: (Int) -> Unit,
    onLockNow: () -> Unit,
    onExportBackup: (Uri, String?) -> Unit,
    onLoadBackupUri: (Uri, String) -> Unit,
    onDecryptBackup: (String) -> Unit,
    onDismissBackup: () -> Unit,
    onRestoreMerge: (BackupPreview) -> Unit,
    onRestoreReplace: (BackupPreview) -> Unit,
    onClearAllData: () -> Unit
) {
    val accent = LocalHoneyAccent.current
    val s = state.settings

    var showOwnerDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var recoveryToDisplay by remember { mutableStateOf<String?>(null) }
    var showBackupPasswordDialog by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showReplaceWarning by remember { mutableStateOf<BackupPreview?>(null) }

    val backupExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) onExportBackup(uri, backupPassword.takeIf { it.isNotBlank() })
        backupPassword = ""
    }
    val backupImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onLoadBackupUri(uri, uri.lastPathSegment ?: "backup.hmbak")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Settings & Security", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
        }

        // Security Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Security & App Lock")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent.primaryAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("App PIN Lock", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(if (s.pinEnabled) "Active (PBKDF2 + Keystore)" else "Off", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Row {
                        TextButton(onClick = { showPinDialog = true }, modifier = Modifier.testTag("settings_pin_btn")) {
                            Text(if (s.pinEnabled) "Change" else "Enable")
                        }
                        if (s.pinEnabled) {
                            TextButton(onClick = { onSetPin(false, null) {} }) { Text("Off", color = ExpenseCoral) }
                        }
                    }
                }
                if (s.pinEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = accent.primaryAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (biometricAvailable) "Fingerprint Unlock" else "Biometric unavailable on device",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (biometricAvailable) TextPrimary else TextSecondary
                            )
                        }
                        Switch(
                            checked = s.biometricEnabled,
                            enabled = biometricAvailable,
                            onCheckedChange = onSetBiometric
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Auto-lock after background:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "30s", 60 to "1 min", 300 to "5 min").forEach { (sec, lbl) ->
                            FilterChip(selected = s.autoLockSeconds == sec, onClick = { onUpdateAutoLock(sec) }, label = { Text(lbl) })
                        }
                    }
                    OutlinedButton(onClick = onLockNow, modifier = Modifier.fillMaxWidth()) { Text("Lock App Now") }
                }
            }
        }

        // Personalization
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Language & Theme")
                OutlinedButton(onClick = { showOwnerDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Owner Name: ${s.ownerName.ifBlank { "Tap to set" }}")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Interface Language", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.languageMode == LanguageMode.ROMAN_URDU, onClick = { onUpdateLanguage(LanguageMode.ROMAN_URDU) }, label = { Text("Roman Urdu") })
                    FilterChip(selected = s.languageMode == LanguageMode.ENGLISH, onClick = { onUpdateLanguage(LanguageMode.ENGLISH) }, label = { Text("English") })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Glass Theme Accent", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.themeAccent == ThemeAccentMode.QUANTUM_ICE, onClick = { onUpdateTheme(ThemeAccentMode.QUANTUM_ICE) }, label = { Text("Ice Blue") })
                    FilterChip(selected = s.themeAccent == ThemeAccentMode.VIOLET_PULSE, onClick = { onUpdateTheme(ThemeAccentMode.VIOLET_PULSE) }, label = { Text("Violet Pulse") })
                    FilterChip(selected = s.themeAccent == ThemeAccentMode.TITANIUM_SILVER, onClick = { onUpdateTheme(ThemeAccentMode.TITANIUM_SILVER) }, label = { Text("Titanium Silver") })
                }
            }
        }

        // Notification Preferences
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Notification Settings")
                ToggleRow("Enable Local Notifications", s.notificationsEnabled) {
                    onUpdateNotifications(it, s.soundEnabled, s.vibrationEnabled, s.dailySummaryEnabled, s.weeklySummaryEnabled)
                }
                ToggleRow("Sound", s.soundEnabled) {
                    onUpdateNotifications(s.notificationsEnabled, it, s.vibrationEnabled, s.dailySummaryEnabled, s.weeklySummaryEnabled)
                }
                ToggleRow("Vibration", s.vibrationEnabled) {
                    onUpdateNotifications(s.notificationsEnabled, s.soundEnabled, it, s.dailySummaryEnabled, s.weeklySummaryEnabled)
                }
                ToggleRow("Daily Summary Alert", s.dailySummaryEnabled) {
                    onUpdateNotifications(s.notificationsEnabled, s.soundEnabled, s.vibrationEnabled, it, s.weeklySummaryEnabled)
                }
                ToggleRow("Weekly Summary Alert", s.weeklySummaryEnabled) {
                    onUpdateNotifications(s.notificationsEnabled, s.soundEnabled, s.vibrationEnabled, s.dailySummaryEnabled, it)
                }
            }
        }

        // Manual Backup & Restore
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderAccent = accent.secondaryAccent) {
                SectionHeader("Manual Backup & Restore")
                Text(
                    "Backup Mode: MANUAL ONLY (zero automatic cloud uploads). Protect your backup file with AES-256 encryption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                s.lastBackupAt?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Last manual backup: ${DateUtils.formatDateTime(it)}", style = MaterialTheme.typography.bodySmall, color = IncomeEmerald)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showBackupPasswordDialog = true },
                        modifier = Modifier.weight(1f).testTag("backup_export_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { backupImporter.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f).testTag("backup_import_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
        }

        // Storage, Clear Data, About
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Storage & About")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = accent.primaryAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Honey Manager v1.0.0", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Developer: Made by Honey", style = MaterialTheme.typography.bodySmall, color = accent.primaryAccent)
                        Text(
                            "Offline Database Size: ${String.format(java.util.Locale.US, "%.1f", state.storageBytes / 1024.0)} KB • " +
                                "${state.transactions.size} txs, ${state.loans.size} loans, ${state.accounts.size} accounts",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ExpenseCoral)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear All Financial Data", color = ExpenseCoral)
                }
            }
        }
    }

    if (showOwnerDialog) {
        var name by remember { mutableStateOf(s.ownerName) }
        AlertDialog(
            onDismissRequest = { showOwnerDialog = false },
            title = { Text("App Owner Name") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { onUpdateOwnerName(name); showOwnerDialog = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showOwnerDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (s.pinEnabled) "Change App PIN" else "Set 4-Digit App PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = it },
                        label = { Text("New 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    if (err != null) Text(err!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin1.length != 4 || pin1 != pin2) { err = "PIN must be 4 digits and match."; return@Button }
                    onSetPin(true, pin1) { rec -> recoveryToDisplay = rec }
                    showPinDialog = false
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (recoveryToDisplay != null) {
        AlertDialog(
            onDismissRequest = { recoveryToDisplay = null },
            title = { Text("Save Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keep this code safe to recover access if you forget your PIN:")
                    Text(recoveryToDisplay!!, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFont), color = accent.primaryAccent)
                }
            },
            confirmButton = { Button(onClick = { recoveryToDisplay = null }) { Text("Done") } }
        )
    }

    if (showBackupPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showBackupPasswordDialog = false },
            title = { Text("Export Manual Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optional password to encrypt the backup file with AES-256-GCM. Leave empty for unencrypted JSON backup.")
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text("Backup Password (Optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showBackupPasswordDialog = false
                    backupExporter.launch("HoneyManager_Backup_${System.currentTimeMillis()}.hmbak")
                }) { Text("Choose Folder & Save") }
            },
            dismissButton = { TextButton(onClick = { showBackupPasswordDialog = false }) { Text("Cancel") } }
        )
    }

    if (pendingEncryptedBackup != null) {
        var pw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissBackup,
            title = { Text("Encrypted Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password to decrypt '${pendingEncryptedBackup.second}':")
                    OutlinedTextField(
                        value = pw,
                        onValueChange = { pw = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = { Button(onClick = { onDecryptBackup(pw) }) { Text("Unlock Preview") } },
            dismissButton = { TextButton(onClick = onDismissBackup) { Text("Cancel") } }
        )
    }

    // Mandatory Restore Preview before Merge or Replace
    backupPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissBackup,
            title = { Text("Backup Restore Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("File: ${preview.fileName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Backup Date: ${DateUtils.formatDateTime(preview.snapshot.exportedAt)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Encrypted: ${if (preview.isEncrypted) "Yes (AES-256)" else "No"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    DualAmountText(preview.totalBalancePaisa, state.settings.currencyCode, false, accent.primaryAccent, TextSecondary, 16, 10)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Accounts: ${preview.accountCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Transactions: ${preview.transactionCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Loans: ${preview.loanCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Categories: ${preview.categoryCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Reminders: ${preview.reminderCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Budgets: ${preview.budgetCount}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onRestoreMerge(preview) }) { Text("Merge") }
                    OutlinedButton(onClick = { showReplaceWarning = preview }) { Text("Replace", color = ExpenseCoral) }
                }
            },
            dismissButton = { TextButton(onClick = onDismissBackup) { Text("Cancel") } }
        )
    }

    showReplaceWarning?.let { preview ->
        AlertDialog(
            onDismissRequest = { showReplaceWarning = null },
            title = { Text("WARNING: Replace All Data?", color = ExpenseCoral) },
            text = {
                Text("This will PERMANENTLY erase every current account, transaction, loan, category, and reminder on this device and replace them with the selected backup.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral, contentColor = ObsidianVoid),
                    onClick = {
                        onRestoreReplace(preview)
                        showReplaceWarning = null
                    }
                ) { Text("Yes, Replace All", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showReplaceWarning = null }) { Text("Cancel") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All App Data?", color = WarningAmber) },
            text = { Text("This deletes all transactions, loans, reminders, and custom records permanently. Default categories and accounts will be recreated.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral, contentColor = ObsidianVoid),
                    onClick = { onClearAllData(); showClearConfirm = false }
                ) { Text("Clear Everything") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
