package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AccountType {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val EASYPAISA = "EASYPAISA"
    const val JAZZCASH = "JAZZCASH"
    const val CUSTOM = "CUSTOM"
}

object TransactionType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER_OUT = "TRANSFER_OUT"
    const val TRANSFER_IN = "TRANSFER_IN"
    const val LOAN_GIVEN_OUT = "LOAN_GIVEN_OUT"
    const val LOAN_TAKEN_IN = "LOAN_TAKEN_IN"
    const val LOAN_PRINCIPAL_RECEIVED = "LOAN_PRINCIPAL_RECEIVED"
    const val LOAN_PRINCIPAL_PAID = "LOAN_PRINCIPAL_PAID"
    const val LOAN_INTEREST_RECEIVED = "LOAN_INTEREST_RECEIVED"
    const val LOAN_INTEREST_PAID = "LOAN_INTEREST_PAID"

    fun isStandardIncome(type: String): Boolean = type == INCOME || type == LOAN_INTEREST_RECEIVED
    fun isStandardExpense(type: String): Boolean = type == EXPENSE || type == LOAN_INTEREST_PAID
    fun isTransfer(type: String): Boolean = type == TRANSFER_OUT || type == TRANSFER_IN
    fun isLoanPrincipal(type: String): Boolean =
        type == LOAN_GIVEN_OUT || type == LOAN_TAKEN_IN ||
            type == LOAN_PRINCIPAL_RECEIVED || type == LOAN_PRINCIPAL_PAID

    fun isInflow(type: String): Boolean =
        type == INCOME || type == TRANSFER_IN || type == LOAN_TAKEN_IN ||
            type == LOAN_PRINCIPAL_RECEIVED || type == LOAN_INTEREST_RECEIVED

    fun isOutflow(type: String): Boolean =
        type == EXPENSE || type == TRANSFER_OUT || type == LOAN_GIVEN_OUT ||
            type == LOAN_PRINCIPAL_PAID || type == LOAN_INTEREST_PAID
}

object CategoryType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object LoanDirection {
    const val GIVEN = "GIVEN"
    const val TAKEN = "TAKEN"
}

object InterestType {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
    const val FIXED = "FIXED"
}

object LoanStatus {
    const val ACTIVE = "ACTIVE"
    const val PAID = "PAID"
    const val OVERDUE = "OVERDUE"
}

object LoanPaymentType {
    const val FULL = "FULL"
    const val PARTIAL = "PARTIAL"
    const val INSTALLMENT = "INSTALLMENT"
    const val INTEREST_ONLY = "INTEREST_ONLY"
}

object ReminderType {
    const val LOAN_DUE = "LOAN_DUE"
    const val INSTALLMENT = "INSTALLMENT"
    const val INTEREST = "INTEREST"
    const val OVERDUE = "OVERDUE"
    const val EXPECTED_INCOME = "EXPECTED_INCOME"
    const val DAILY_SUMMARY = "DAILY_SUMMARY"
    const val WEEKLY_SUMMARY = "WEEKLY_SUMMARY"
    const val CUSTOM = "CUSTOM"
}

object RepeatInterval {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
}

object LanguageMode {
    const val ROMAN_URDU = "ROMAN_URDU"
    const val ENGLISH = "ENGLISH"
}

object ThemeAccentMode {
    const val QUANTUM_ICE = "QUANTUM_ICE"
    const val VIOLET_PULSE = "VIOLET_PULSE"
    const val TITANIUM_SILVER = "TITANIUM_SILVER"
}

object DashboardSectionId {
    const val BALANCE = "BALANCE"
    const val TODAY_SUMMARY = "TODAY_SUMMARY"
    const val QUICK_ACTIONS = "QUICK_ACTIONS"
    const val MY_ACCOUNTS = "MY_ACCOUNTS"
    const val LOAN_SUMMARY = "LOAN_SUMMARY"
    const val MONTHLY_SUMMARY = "MONTHLY_SUMMARY"
    const val RECENT_TRANSACTIONS = "RECENT_TRANSACTIONS"
    const val REMINDERS = "REMINDERS"

    val DEFAULT_ORDER = listOf(
        BALANCE,
        TODAY_SUMMARY,
        QUICK_ACTIONS,
        MY_ACCOUNTS,
        LOAN_SUMMARY,
        MONTHLY_SUMMARY,
        RECENT_TRANSACTIONS,
        REMINDERS
    )
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accountType: String,
    val openingBalancePaisa: Long = 0L,
    val lowBalanceThresholdPaisa: Long = 100000L, // Rs. 1,000 default
    val iconKey: String = "wallet",
    val colorHex: Long = 0xFF7CE8FFL,
    val notes: String = "",
    val isArchived: Boolean = false,
    val isBalanceHidden: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [Index("parentId"), Index("type")]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameRomanUrdu: String = "",
    val type: String, // INCOME or EXPENSE
    val parentId: String? = null,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF7CE8FFL,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId", "monthKey"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val monthlyLimitPaisa: Long,
    val monthKey: String = "ALL", // "ALL" applies every month unless overridden
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [
        Index("accountId"),
        Index("categoryId"),
        Index("loanId"),
        Index("timestamp"),
        Index("transferGroupId")
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val amountPaisa: Long,
    val accountId: String,
    val toAccountId: String? = null,
    val transferGroupId: String? = null,
    val categoryId: String? = null,
    val loanId: String? = null,
    val loanPaymentId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String,
    val direction: String, // GIVEN or TAKEN
    val personName: String,
    val contactInfo: String = "",
    val principalPaisa: Long,
    val accountId: String,
    val loanDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val interestType: String = InterestType.NONE,
    val interestRateBps: Int = 0, // basis points: 500 = 5.00%
    val fixedInterestPaisa: Long = 0L,
    val installmentCount: Int = 1,
    val notes: String = "",
    val status: String = LoanStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loan_payments",
    indices = [
        Index("loanId"),
        Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class LoanPaymentEntity(
    @PrimaryKey val id: String,
    val loanId: String,
    val principalPaidPaisa: Long,
    val interestPaidPaisa: Long = 0L,
    val totalPaidPaisa: Long,
    val sourceAccountId: String,
    val paymentType: String, // FULL, PARTIAL, INSTALLMENT, INTEREST_ONLY
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val idempotencyKey: String,
    val remainingBalanceAfterPaisa: Long
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String = "",
    val type: String = ReminderType.CUSTOM,
    val relatedLoanId: String? = null,
    val scheduledAt: Long,
    val repeatInterval: String = RepeatInterval.NONE,
    val isCompleted: Boolean = false,
    val isEnabled: Boolean = true,
    val snoozedUntil: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ownerName: String = "",
    val currencyCode: String = "PKR",
    val languageMode: String = LanguageMode.ROMAN_URDU,
    val onboardingCompleted: Boolean = false,
    val hideBalances: Boolean = false,
    val themeAccent: String = ThemeAccentMode.QUANTUM_ICE,
    val dashboardOrderCsv: String = DashboardSectionId.DEFAULT_ORDER.joinToString(","),
    val hiddenDashboardSectionsCsv: String = "",
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val dailySummaryEnabled: Boolean = false,
    val weeklySummaryEnabled: Boolean = false,
    val autoLockSeconds: Int = 60,
    val biometricEnabled: Boolean = false,
    val pinEnabled: Boolean = false,
    val lastBackupAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
