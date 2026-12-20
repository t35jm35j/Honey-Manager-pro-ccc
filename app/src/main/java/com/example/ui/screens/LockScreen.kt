package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.PinSecurityManager
import com.example.ui.components.QuantumBackdrop
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.LocalHoneyAccent
import com.example.ui.theme.MonoFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TitaniumGlass

@Composable
fun LockScreen(
    pinSecurity: PinSecurityManager,
    biometricEnabled: Boolean,
    ownerName: String,
    onUnlocked: () -> Unit,
    onResetPinWithRecovery: () -> Unit
) {
    val accent = LocalHoneyAccent.current
    val context = LocalContext.current
    val activity = context as? Activity
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showRecovery by remember { mutableStateOf(false) }
    var recoveryInput by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        if (activity != null && biometricEnabled && pinSecurity.isBiometricAvailable()) {
            pinSecurity.promptBiometric(
                activity = activity,
                title = "Unlock Honey Manager",
                subtitle = "Authenticate to access your private vault",
                negativeText = "Use PIN",
                onSuccess = onUnlocked,
                onFallbackToPin = {},
                onError = { errorMsg = it }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (biometricEnabled && pinSecurity.isBiometricAvailable()) {
            triggerBiometric()
        }
    }

    fun tryDigit(d: String) {
        val lockout = pinSecurity.getLockoutRemainingSeconds()
        if (lockout > 0) {
            errorMsg = "Too many attempts. Try in ${lockout}s"
            return
        }
        if (pin.length < 4) {
            pin += d
            errorMsg = null
            if (pin.length == 4) {
                if (pinSecurity.verifyPin(pin)) {
                    onUnlocked()
                } else {
                    pin = ""
                    val rem = pinSecurity.getLockoutRemainingSeconds()
                    errorMsg = if (rem > 0) "Locked for ${rem}s" else "Wrong PIN — try again"
                }
            }
        }
    }

    QuantumBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 28.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hm_monogram_1797746858116),
                    contentDescription = "Honey Manager",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, accent.primaryBorder, RoundedCornerShape(20.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (ownerName.isNotBlank()) "Welcome, $ownerName" else "HONEY MANAGER",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter your 4-digit PIN to unlock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(26.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (filled) accent.primaryAccent else TitaniumGlass)
                                .border(1.5.dp, if (filled) accent.primaryAccent else GlassDivider, CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = ExpenseCoral)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(label = digit, onClick = { tryDigit(digit) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (biometricEnabled) accent.primaryAccent.copy(alpha = 0.14f) else TitaniumGlass.copy(alpha = 0.4f))
                            .border(1.dp, if (biometricEnabled) accent.primaryBorder else GlassDivider, CircleShape)
                            .clickable(enabled = biometricEnabled) { triggerBiometric() }
                            .testTag("lock_biometric_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Unlock with fingerprint",
                            tint = if (biometricEnabled) accent.primaryAccent else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    PinKeyButton(label = "0", onClick = { tryDigit("0") })
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(TitaniumGlass)
                            .border(1.dp, GlassDivider, CircleShape)
                            .clickable { if (pin.isNotEmpty()) pin = pin.dropLast(1) }
                            .testTag("lock_backspace_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Delete digit",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                if (pinSecurity.hasRecoveryCode()) {
                    TextButton(onClick = { showRecovery = true }) {
                        Text("Forgot PIN? Use Recovery Code", color = accent.primaryAccent)
                    }
                }
            }
        }
    }

    if (showRecovery) {
        AlertDialog(
            onDismissRequest = { showRecovery = false },
            title = { Text("Recover Access") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter the 8-character recovery code saved when you set up your PIN (format XXXX-XXXX).")
                    OutlinedTextField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it.uppercase(); recoveryError = null },
                        label = { Text("Recovery Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recoveryError != null) {
                        Text(recoveryError!!, color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinSecurity.verifyRecoveryCode(recoveryInput)) {
                        showRecovery = false
                        pinSecurity.removePin()
                        onResetPinWithRecovery()
                    } else {
                        recoveryError = "Invalid recovery code"
                    }
                }) {
                    Text("Reset PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecovery = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PinKeyButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(TitaniumGlass)
            .border(1.dp, GlassDivider, CircleShape)
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = MonoFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = TextPrimary
        )
    }
}
