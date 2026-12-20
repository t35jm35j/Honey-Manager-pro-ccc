package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.AccountType
import com.example.data.local.LanguageMode
import com.example.ui.components.DualAmountText
import com.example.ui.components.GlassCard
import com.example.ui.components.QuantumBackdrop
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.MonoFont
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AmountFormatter
import java.util.UUID

/**
 * Guided first-time setup wizard covering all 11 specification steps:
 * Welcome -> Start -> Owner Name -> PIN -> Fingerprint -> Language -> Currency (PKR) ->
 * Default Accounts -> Opening Balances -> Custom Accounts -> Skip option.
 */
@Composable
fun SetupWizardScreen(
    biometricAvailable: Boolean,
    onComplete: (
        ownerName: String,
        languageMode: String,
        currencyCode: String,
        pin: String?,
        biometricEnabled: Boolean,
        openingBalances: Map<String, Long>,
        customAccounts: List<AccountEntity>,
        onRecoveryCode: (String) -> Unit
    ) -> Unit,
    onSkip: () -> Unit
) {
    val accent = LocalHoneyAccent.current
    var step by remember { mutableIntStateOf(0) } // 0..4
    var ownerName by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(false) }
    var languageMode by remember { mutableStateOf(LanguageMode.ROMAN_URDU) }
    var currencyCode by remember { mutableStateOf("PKR") }
    var customAccName by remember { mutableStateOf("") }
    var customAccBal by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var generatedRecovery by remember { mutableStateOf<String?>(null) }

    val defaultBalances = remember {
        mutableStateMapOf(
            "acc_cash" to "",
            "acc_bank" to "",
            "acc_easypaisa" to "",
            "acc_jazzcash" to ""
        )
    }
    val customAccounts = remember { mutableStateListOf<AccountEntity>() }

    QuantumBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            if (step > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { step -= 1; errorMsg = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text(
                        text = "Step $step of 4",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primaryAccent
                    )
                    TextButton(onClick = onSkip, modifier = Modifier.testTag("setup_skip_button")) {
                        Text("Skip", color = TextSecondary)
                    }
                }
                LinearProgressIndicator(
                    progress = { step / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent.primaryAccent,
                    trackColor = accent.primaryAccent.copy(alpha = 0.15f)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (step) {
                    0 -> {
                        Spacer(modifier = Modifier.height(36.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_hm_monogram_1797746858116),
                                contentDescription = "Honey Manager Logo",
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(1.5.dp, accent.primaryBorder, RoundedCornerShape(28.dp))
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Text("HONEY MANAGER", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Made by Honey", style = MaterialTheme.typography.titleMedium, color = accent.primaryAccent)
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        "Khush Aamdeed! / Welcome",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        "Apne income, expenses, loans (qarz), accounts aur reports ko 100% offline aur mehfooz tariqay se manage karen — Roman Urdu aur English mein.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    DualAmountText(
                                        amountPaisa = 10284500L,
                                        currencyCode = "PKR",
                                        numericFontSize = 18,
                                        wordsFontSize = 12
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Text("Profile & Language", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Apna naam (optional), zaban aur currency chunen.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = ownerName,
                                    onValueChange = { ownerName = it },
                                    label = { Text("Owner Name (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("setup_owner_input")
                                )
                                Text("Language / Zaban", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = languageMode == LanguageMode.ROMAN_URDU,
                                        onClick = { languageMode = LanguageMode.ROMAN_URDU },
                                        label = { Text("Roman Urdu") }
                                    )
                                    FilterChip(
                                        selected = languageMode == LanguageMode.ENGLISH,
                                        onClick = { languageMode = LanguageMode.ENGLISH },
                                        label = { Text("English") }
                                    )
                                }
                                Text("Default Currency", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("PKR", "USD", "AED", "SAR").forEach { cur ->
                                        FilterChip(
                                            selected = currencyCode == cur,
                                            onClick = { currencyCode = cur },
                                            label = { Text(cur) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Text("Security Lock (Optional)", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Apne financial records ko mehfooz rakhne ke liye 4-digit PIN set karen.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent.primaryAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("4-Digit App PIN (Leave blank to skip)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pinInput = it; errorMsg = null } },
                                    label = { Text("Create PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("setup_pin_input")
                                )
                                OutlinedTextField(
                                    value = pinConfirm,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pinConfirm = it; errorMsg = null } },
                                    label = { Text("Confirm PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (errorMsg != null) {
                                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                if (biometricAvailable) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = accent.primaryAccent)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Enable Fingerprint Lock", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        }
                                        Switch(checked = enableBiometric, onCheckedChange = { enableBiometric = it })
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        Text("Opening Balances", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Default accounts automatically create honge. Mojooda balance enter karen.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        val defaults = listOf(
                            "acc_cash" to "Cash in Hand",
                            "acc_bank" to "Bank Account",
                            "acc_easypaisa" to "Easypaisa",
                            "acc_jazzcash" to "JazzCash"
                        )
                        defaults.forEach { (id, label) ->
                            val input = defaultBalances[id].orEmpty()
                            val paisa = AmountFormatter.parseRupeesInputToPaisa(input) ?: 0L
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = input,
                                        onValueChange = { defaultBalances[id] = it },
                                        label = { Text("$label (${AmountFormatter.currencySymbol(currencyCode)})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (paisa > 0L) {
                                        Text(
                                            AmountFormatter.formatRomanUrdu(paisa),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent.primaryAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        Text("Custom Accounts (Optional)", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Extra bank, wallet ya saving account add karen.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = customAccName,
                                    onValueChange = { customAccName = it },
                                    label = { Text("Account Name (e.g., HBL, NayaPay, Meezan)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customAccBal,
                                    onValueChange = { customAccBal = it },
                                    label = { Text("Opening Balance") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (customAccName.isNotBlank()) {
                                            val bal = AmountFormatter.parseRupeesInputToPaisa(customAccBal) ?: 0L
                                            customAccounts.add(
                                                AccountEntity(
                                                    id = "acc_c_${UUID.randomUUID()}",
                                                    name = customAccName.trim(),
                                                    accountType = AccountType.CUSTOM,
                                                    openingBalancePaisa = bal,
                                                    iconKey = "account_balance_wallet"
                                                )
                                            )
                                            customAccName = ""
                                            customAccBal = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, accent.primaryBorder)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Account")
                                }
                            }
                        }
                        customAccounts.forEach { acc ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        AmountFormatter.formatNumeric(acc.openingBalancePaisa, AmountFormatter.currencySymbol(currencyCode)),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFont),
                                        color = accent.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (step == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { step = 1 },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("setup_start_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid)
                    ) {
                        Text("Start Setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip Setup & Configure Later", color = TextSecondary)
                    }
                }
            } else {
                Button(
                    onClick = {
                        when (step) {
                            2 -> {
                                if (pinInput.isNotEmpty() && (pinInput.length != 4 || pinInput != pinConfirm)) {
                                    errorMsg = "PIN must be 4 digits and match confirmation."
                                    return@Button
                                }
                                step = 3
                            }
                            4 -> {
                                val balMap = defaultBalances.mapValues {
                                    AmountFormatter.parseRupeesInputToPaisa(it.value) ?: 0L
                                }
                                onComplete(
                                    ownerName,
                                    languageMode,
                                    currencyCode,
                                    pinInput.takeIf { it.length == 4 },
                                    enableBiometric,
                                    balMap,
                                    customAccounts.toList()
                                ) { rec ->
                                    generatedRecovery = rec
                                }
                            }
                            else -> step += 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("setup_next_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primaryAccent, contentColor = ObsidianVoid)
                ) {
                    Text(if (step == 4) "Finish Setup" else "Continue", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(if (step == 4) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }

    if (generatedRecovery != null) {
        AlertDialog(
            onDismissRequest = { generatedRecovery = null },
            title = { Text("Save Your Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("If you ever forget your PIN, use this code to reset it offline:")
                    Text(
                        generatedRecovery!!,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFont),
                        color = accent.primaryAccent
                    )
                }
            },
            confirmButton = {
                Button(onClick = { generatedRecovery = null }) { Text("I Saved It") }
            }
        )
    }
}
