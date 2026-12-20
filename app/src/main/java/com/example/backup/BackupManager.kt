package com.example.backup

import android.util.Base64
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.repository.FullDatabaseSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupPreview(
    val fileName: String,
    val isEncrypted: Boolean,
    val snapshot: FullDatabaseSnapshot,
    val accountCount: Int,
    val totalBalancePaisa: Long,
    val transactionCount: Int,
    val loanCount: Int,
    val categoryCount: Int,
    val reminderCount: Int,
    val budgetCount: Int
)

/**
 * Manual-only backup serialization with optional AES-256-GCM password encryption.
 * File format (.hmbak): JSON envelope containing format version, encryption flag, salt, IV, and payload.
 */
object BackupManager {

    private const val FORMAT_ID = "HONEY_MANAGER_BACKUP"
    private const val FORMAT_VERSION = 1
    private const val ITERATIONS = 30_000

    fun encodeBackup(snapshot: FullDatabaseSnapshot, password: String?): ByteArray {
        val rawJson = snapshotToJson(snapshot).toString()
        val envelope = JSONObject().apply {
            put("format", FORMAT_ID)
            put("version", FORMAT_VERSION)
            put("exportedAt", snapshot.exportedAt)
            if (!password.isNullOrBlank()) {
                val random = SecureRandom()
                val salt = ByteArray(16).also { random.nextBytes(it) }
                val iv = ByteArray(12).also { random.nextBytes(it) }
                val key = deriveAesKey(password, salt)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
                val cipherText = cipher.doFinal(rawJson.toByteArray(Charsets.UTF_8))

                put("encrypted", true)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                put("payload", Base64.encodeToString(cipherText, Base64.NO_WRAP))
            } else {
                put("encrypted", false)
                put("payload", rawJson)
            }
        }
        return envelope.toString(2).toByteArray(Charsets.UTF_8)
    }

    fun isBackupEncrypted(bytes: ByteArray): Boolean {
        return try {
            val env = JSONObject(String(bytes, Charsets.UTF_8))
            env.optBoolean("encrypted", false)
        } catch (_: Exception) {
            false
        }
    }

    fun decodeBackup(bytes: ByteArray, fileName: String, password: String?): Result<BackupPreview> {
        return runCatching {
            val envelope = JSONObject(String(bytes, Charsets.UTF_8))
            val format = envelope.optString("format", "")
            require(format == FORMAT_ID) { "Invalid Honey Manager backup file." }

            val encrypted = envelope.optBoolean("encrypted", false)
            val rawJsonStr = if (encrypted) {
                require(!password.isNullOrBlank()) { "Password required to decrypt this backup." }
                val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
                val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
                val cipherText = Base64.decode(envelope.getString("payload"), Base64.NO_WRAP)
                val key = deriveAesKey(password, salt)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                val plain = try {
                    cipher.doFinal(cipherText)
                } catch (_: Exception) {
                    throw IllegalArgumentException("Wrong password or corrupted backup file.")
                }
                String(plain, Charsets.UTF_8)
            } else {
                envelope.getString("payload")
            }

            val snapshot = jsonToSnapshot(JSONObject(rawJsonStr))
            val balances = com.example.domain.FinancialEngine.calculateAccountBalances(
                snapshot.accounts, snapshot.transactions
            )
            val totalBal = com.example.domain.FinancialEngine.calculateTotalBalance(balances)

            BackupPreview(
                fileName = fileName,
                isEncrypted = encrypted,
                snapshot = snapshot,
                accountCount = snapshot.accounts.size,
                totalBalancePaisa = totalBal,
                transactionCount = snapshot.transactions.size,
                loanCount = snapshot.loans.size,
                categoryCount = snapshot.categories.size,
                reminderCount = snapshot.reminders.size,
                budgetCount = snapshot.budgets.size
            )
        }
    }

    private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }

    internal fun snapshotToJson(s: FullDatabaseSnapshot): JSONObject = JSONObject().apply {
        put("exportedAt", s.exportedAt)
        put("appVersion", s.appVersion)
        put("accounts", JSONArray().apply {
            s.accounts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("name", a.name); put("accountType", a.accountType)
                    put("openingBalancePaisa", a.openingBalancePaisa)
                    put("lowBalanceThresholdPaisa", a.lowBalanceThresholdPaisa)
                    put("iconKey", a.iconKey); put("colorHex", a.colorHex); put("notes", a.notes)
                    put("isArchived", a.isArchived); put("isBalanceHidden", a.isBalanceHidden)
                    put("createdAt", a.createdAt); put("updatedAt", a.updatedAt)
                })
            }
        })
        put("categories", JSONArray().apply {
            s.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("nameRomanUrdu", c.nameRomanUrdu)
                    put("type", c.type); put("parentId", c.parentId ?: JSONObject.NULL)
                    put("iconKey", c.iconKey); put("colorHex", c.colorHex)
                    put("isDefault", c.isDefault); put("isArchived", c.isArchived); put("sortOrder", c.sortOrder)
                })
            }
        })
        put("budgets", JSONArray().apply {
            s.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("categoryId", b.categoryId)
                    put("monthlyLimitPaisa", b.monthlyLimitPaisa); put("monthKey", b.monthKey)
                    put("updatedAt", b.updatedAt)
                })
            }
        })
        put("transactions", JSONArray().apply {
            s.transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("type", t.type); put("amountPaisa", t.amountPaisa)
                    put("accountId", t.accountId); put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                    put("transferGroupId", t.transferGroupId ?: JSONObject.NULL)
                    put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("loanId", t.loanId ?: JSONObject.NULL)
                    put("loanPaymentId", t.loanPaymentId ?: JSONObject.NULL)
                    put("timestamp", t.timestamp); put("title", t.title)
                    put("description", t.description); put("notes", t.notes)
                    put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                })
            }
        })
        put("loans", JSONArray().apply {
            s.loans.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("direction", l.direction); put("personName", l.personName)
                    put("contactInfo", l.contactInfo); put("principalPaisa", l.principalPaisa)
                    put("accountId", l.accountId); put("loanDate", l.loanDate)
                    put("dueDate", l.dueDate ?: JSONObject.NULL); put("interestType", l.interestType)
                    put("interestRateBps", l.interestRateBps); put("fixedInterestPaisa", l.fixedInterestPaisa)
                    put("installmentCount", l.installmentCount); put("notes", l.notes)
                    put("status", l.status); put("createdAt", l.createdAt); put("updatedAt", l.updatedAt)
                })
            }
        })
        put("loanPayments", JSONArray().apply {
            s.loanPayments.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("loanId", p.loanId)
                    put("principalPaidPaisa", p.principalPaidPaisa); put("interestPaidPaisa", p.interestPaidPaisa)
                    put("totalPaidPaisa", p.totalPaidPaisa); put("sourceAccountId", p.sourceAccountId)
                    put("paymentType", p.paymentType); put("timestamp", p.timestamp)
                    put("notes", p.notes); put("idempotencyKey", p.idempotencyKey)
                    put("remainingBalanceAfterPaisa", p.remainingBalanceAfterPaisa)
                })
            }
        })
        put("reminders", JSONArray().apply {
            s.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("title", r.title); put("message", r.message)
                    put("type", r.type); put("relatedLoanId", r.relatedLoanId ?: JSONObject.NULL)
                    put("scheduledAt", r.scheduledAt); put("repeatInterval", r.repeatInterval)
                    put("isCompleted", r.isCompleted); put("isEnabled", r.isEnabled)
                    put("snoozedUntil", r.snoozedUntil ?: JSONObject.NULL); put("createdAt", r.createdAt)
                })
            }
        })
        if (s.settings != null) {
            val st = s.settings
            put("settings", JSONObject().apply {
                put("ownerName", st.ownerName); put("currencyCode", st.currencyCode)
                put("languageMode", st.languageMode); put("onboardingCompleted", st.onboardingCompleted)
                put("hideBalances", st.hideBalances); put("themeAccent", st.themeAccent)
                put("dashboardOrderCsv", st.dashboardOrderCsv)
                put("hiddenDashboardSectionsCsv", st.hiddenDashboardSectionsCsv)
                put("notificationsEnabled", st.notificationsEnabled)
                put("soundEnabled", st.soundEnabled); put("vibrationEnabled", st.vibrationEnabled)
                put("dailySummaryEnabled", st.dailySummaryEnabled)
                put("weeklySummaryEnabled", st.weeklySummaryEnabled)
                put("autoLockSeconds", st.autoLockSeconds)
                put("biometricEnabled", st.biometricEnabled); put("pinEnabled", st.pinEnabled)
            })
        }
    }

    internal fun jsonToSnapshot(o: JSONObject): FullDatabaseSnapshot {
        fun JSONObject.optNullStr(key: String): String? =
            if (isNull(key) || !has(key)) null else optString(key).takeIf { it.isNotEmpty() }

        val accounts = mutableListOf<AccountEntity>()
        o.optJSONArray("accounts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                accounts.add(
                    AccountEntity(
                        id = a.getString("id"), name = a.getString("name"),
                        accountType = a.getString("accountType"),
                        openingBalancePaisa = a.optLong("openingBalancePaisa", 0L),
                        lowBalanceThresholdPaisa = a.optLong("lowBalanceThresholdPaisa", 100000L),
                        iconKey = a.optString("iconKey", "wallet"),
                        colorHex = a.optLong("colorHex", 0xFF7CE8FFL),
                        notes = a.optString("notes", ""),
                        isArchived = a.optBoolean("isArchived", false),
                        isBalanceHidden = a.optBoolean("isBalanceHidden", false),
                        createdAt = a.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = a.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val categories = mutableListOf<CategoryEntity>()
        o.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                categories.add(
                    CategoryEntity(
                        id = c.getString("id"), name = c.getString("name"),
                        nameRomanUrdu = c.optString("nameRomanUrdu", ""),
                        type = c.getString("type"), parentId = c.optNullStr("parentId"),
                        iconKey = c.optString("iconKey", "category"),
                        colorHex = c.optLong("colorHex", 0xFF7CE8FFL),
                        isDefault = c.optBoolean("isDefault", false),
                        isArchived = c.optBoolean("isArchived", false),
                        sortOrder = c.optInt("sortOrder", 0)
                    )
                )
            }
        }
        val budgets = mutableListOf<BudgetEntity>()
        o.optJSONArray("budgets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                budgets.add(
                    BudgetEntity(
                        id = b.getString("id"), categoryId = b.getString("categoryId"),
                        monthlyLimitPaisa = b.getLong("monthlyLimitPaisa"),
                        monthKey = b.optString("monthKey", "ALL"),
                        updatedAt = b.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val transactions = mutableListOf<TransactionEntity>()
        o.optJSONArray("transactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                transactions.add(
                    TransactionEntity(
                        id = t.getString("id"), type = t.getString("type"),
                        amountPaisa = t.getLong("amountPaisa"),
                        accountId = t.getString("accountId"),
                        toAccountId = t.optNullStr("toAccountId"),
                        transferGroupId = t.optNullStr("transferGroupId"),
                        categoryId = t.optNullStr("categoryId"),
                        loanId = t.optNullStr("loanId"),
                        loanPaymentId = t.optNullStr("loanPaymentId"),
                        timestamp = t.getLong("timestamp"),
                        title = t.optString("title", ""),
                        description = t.optString("description", ""),
                        notes = t.optString("notes", ""),
                        createdAt = t.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = t.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val loans = mutableListOf<LoanEntity>()
        o.optJSONArray("loans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val l = arr.getJSONObject(i)
                loans.add(
                    LoanEntity(
                        id = l.getString("id"), direction = l.getString("direction"),
                        personName = l.getString("personName"),
                        contactInfo = l.optString("contactInfo", ""),
                        principalPaisa = l.getLong("principalPaisa"),
                        accountId = l.getString("accountId"),
                        loanDate = l.getLong("loanDate"),
                        dueDate = if (l.isNull("dueDate") || !l.has("dueDate")) null else l.optLong("dueDate"),
                        interestType = l.optString("interestType", "NONE"),
                        interestRateBps = l.optInt("interestRateBps", 0),
                        fixedInterestPaisa = l.optLong("fixedInterestPaisa", 0L),
                        installmentCount = l.optInt("installmentCount", 1),
                        notes = l.optString("notes", ""),
                        status = l.optString("status", "ACTIVE"),
                        createdAt = l.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = l.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val loanPayments = mutableListOf<LoanPaymentEntity>()
        o.optJSONArray("loanPayments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                loanPayments.add(
                    LoanPaymentEntity(
                        id = p.getString("id"), loanId = p.getString("loanId"),
                        principalPaidPaisa = p.optLong("principalPaidPaisa", 0L),
                        interestPaidPaisa = p.optLong("interestPaidPaisa", 0L),
                        totalPaidPaisa = p.getLong("totalPaidPaisa"),
                        sourceAccountId = p.getString("sourceAccountId"),
                        paymentType = p.getString("paymentType"),
                        timestamp = p.getLong("timestamp"),
                        notes = p.optString("notes", ""),
                        idempotencyKey = p.getString("idempotencyKey"),
                        remainingBalanceAfterPaisa = p.optLong("remainingBalanceAfterPaisa", 0L)
                    )
                )
            }
        }
        val reminders = mutableListOf<ReminderEntity>()
        o.optJSONArray("reminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                reminders.add(
                    ReminderEntity(
                        id = r.getString("id"), title = r.getString("title"),
                        message = r.optString("message", ""),
                        type = r.optString("type", "CUSTOM"),
                        relatedLoanId = r.optNullStr("relatedLoanId"),
                        scheduledAt = r.getLong("scheduledAt"),
                        repeatInterval = r.optString("repeatInterval", "NONE"),
                        isCompleted = r.optBoolean("isCompleted", false),
                        isEnabled = r.optBoolean("isEnabled", true),
                        snoozedUntil = if (r.isNull("snoozedUntil") || !r.has("snoozedUntil")) null else r.optLong("snoozedUntil"),
                        createdAt = r.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val settings = o.optJSONObject("settings")?.let { st ->
            UserSettingsEntity(
                id = 1,
                ownerName = st.optString("ownerName", ""),
                currencyCode = st.optString("currencyCode", "PKR"),
                languageMode = st.optString("languageMode", "ROMAN_URDU"),
                onboardingCompleted = st.optBoolean("onboardingCompleted", true),
                hideBalances = st.optBoolean("hideBalances", false),
                themeAccent = st.optString("themeAccent", "QUANTUM_ICE"),
                dashboardOrderCsv = st.optString("dashboardOrderCsv", UserSettingsEntity().dashboardOrderCsv),
                hiddenDashboardSectionsCsv = st.optString("hiddenDashboardSectionsCsv", ""),
                notificationsEnabled = st.optBoolean("notificationsEnabled", true),
                soundEnabled = st.optBoolean("soundEnabled", true),
                vibrationEnabled = st.optBoolean("vibrationEnabled", true),
                dailySummaryEnabled = st.optBoolean("dailySummaryEnabled", false),
                weeklySummaryEnabled = st.optBoolean("weeklySummaryEnabled", false),
                autoLockSeconds = st.optInt("autoLockSeconds", 60),
                biometricEnabled = st.optBoolean("biometricEnabled", false),
                pinEnabled = st.optBoolean("pinEnabled", false)
            )
        }
        return FullDatabaseSnapshot(
            exportedAt = o.optLong("exportedAt", System.currentTimeMillis()),
            appVersion = o.optString("appVersion", "1.0.0"),
            accounts = accounts,
            categories = categories,
            budgets = budgets,
            transactions = transactions,
            loans = loans,
            loanPayments = loanPayments,
            reminders = reminders,
            settings = settings
        )
    }
}
