package com.example.security

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Secure PIN storage using PBKDF2WithHmacSHA256 hashing with per-PIN random salt,
 * encrypted at rest using an Android Keystore AES-256-GCM master key.
 * Plain-text PINs are never persisted anywhere.
 */
class PinSecurityManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("honey_sec_store", Context.MODE_PRIVATE)
    private val keyAlias = "honey_manager_master_aes_v1"
    private val random = SecureRandom()

    fun hasPin(): Boolean {
        val stored = prefs.getString(KEY_PIN_BLOB, null)
        return !stored.isNullOrBlank()
    }

    fun setPin(pin: String): Boolean {
        if (pin.length < 4 || pin.length > 8 || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashPin(pin, salt)
        val payload = "${encodeB64(salt)}:${encodeB64(hash)}"
        val sealed = sealWithKeystore(payload)
        prefs.edit()
            .putString(KEY_PIN_BLOB, sealed)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val blob = prefs.getString(KEY_PIN_BLOB, null) ?: return false
        val payload = unsealWithKeystore(blob) ?: return false
        val parts = payload.split(":")
        if (parts.size != 2) return false
        val salt = decodeB64(parts[0]) ?: return false
        val expectedHash = decodeB64(parts[1]) ?: return false
        val actualHash = hashPin(pin, salt)
        val match = MessageDigest.isEqual(expectedHash, actualHash)
        if (match) {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).putLong(KEY_LOCKOUT_UNTIL, 0L).apply()
        } else {
            val fails = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val lockout = if (fails >= 5) System.currentTimeMillis() + 30_000L else 0L
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, fails).putLong(KEY_LOCKOUT_UNTIL, lockout).apply()
        }
        return match
    }

    fun removePin() {
        prefs.edit()
            .remove(KEY_PIN_BLOB)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun getLockoutRemainingSeconds(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val rem = until - System.currentTimeMillis()
        return if (rem > 0) ((rem + 999) / 1000).toInt() else 0
    }

    fun getFailedAttempts(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)

    fun saveRecoveryCode(code: String) {
        val clean = code.trim().uppercase()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashPin(clean, salt)
        val payload = "${encodeB64(salt)}:${encodeB64(hash)}"
        prefs.edit().putString(KEY_RECOVERY_BLOB, sealWithKeystore(payload)).apply()
    }

    fun verifyRecoveryCode(code: String): Boolean {
        val blob = prefs.getString(KEY_RECOVERY_BLOB, null) ?: return false
        val payload = unsealWithKeystore(blob) ?: return false
        val parts = payload.split(":")
        if (parts.size != 2) return false
        val salt = decodeB64(parts[0]) ?: return false
        val expected = decodeB64(parts[1]) ?: return false
        val actual = hashPin(code.trim().uppercase(), salt)
        return MessageDigest.isEqual(expected, actual)
    }

    fun generateNewRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val chars = (1..8).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        val formatted = "${chars.take(4)}-${chars.takeLast(4)}"
        saveRecoveryCode(formatted)
        return formatted
    }

    fun hasRecoveryCode(): Boolean = !prefs.getString(KEY_RECOVERY_BLOB, null).isNullOrBlank()

    fun isBiometricAvailable(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val bm = context.getSystemService(BiometricManager::class.java) ?: return false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                        BiometricManager.BIOMETRIC_SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
                }
            } else {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun promptBiometric(
        activity: Activity,
        title: String = "Unlock Honey Manager",
        subtitle: String = "Use fingerprint or tap Use PIN",
        negativeText: String = "Use PIN",
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFallbackToPin()
            return
        }
        try {
            val cancellationSignal = CancellationSignal()
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(
                    negativeText,
                    activity.mainExecutor
                ) { _, _ -> onFallbackToPin() }
                .build()

            prompt.authenticate(
                cancellationSignal,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ) {
                            onFallbackToPin()
                        } else {
                            onError(errString?.toString() ?: "Biometric unavailable")
                        }
                    }

                    override fun onAuthenticationFailed() {
                        // Prompt stays visible for retries; user can also tap Use PIN.
                    }
                }
            )
        } catch (e: Exception) {
            onFallbackToPin()
        }
    }

    private fun hashPin(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun getOrCreateMasterKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = keyStore.getKey(keyAlias, null) as? SecretKey
            if (existing != null) return existing
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun sealWithKeystore(plain: String): String {
        val key = getOrCreateMasterKey() ?: return "PBKDF2:$plain"
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            "KS:${encodeB64(iv)}:${encodeB64(enc)}"
        } catch (_: Exception) {
            "PBKDF2:$plain"
        }
    }

    private fun unsealWithKeystore(blob: String): String? {
        if (blob.startsWith("PBKDF2:")) return blob.removePrefix("PBKDF2:")
        if (!blob.startsWith("KS:")) return null
        val key = getOrCreateMasterKey() ?: return null
        return try {
            val parts = blob.removePrefix("KS:").split(":")
            if (parts.size != 2) return null
            val iv = decodeB64(parts[0]) ?: return null
            val data = decodeB64(parts[1]) ?: return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeB64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decodeB64(str: String): ByteArray? = try {
        Base64.decode(str, Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }

    companion object {
        private const val KEY_PIN_BLOB = "pin_hash_blob"
        private const val KEY_RECOVERY_BLOB = "recovery_hash_blob"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val PBKDF2_ITERATIONS = 20_000
    }
}
