package com.example.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.LanguageMode

object IconRegistry {
    val allKeys = listOf(
        "payments", "account_balance", "account_balance_wallet", "phone_android",
        "restaurant", "shopping_cart", "bolt", "directions_car", "shopping_bag",
        "local_hospital", "school", "home", "volunteer_activism", "receipt_long",
        "store", "laptop", "trending_up", "card_giftcard", "savings", "category"
    )

    fun get(key: String): ImageVector = when (key) {
        "payments" -> Icons.Rounded.Payments
        "account_balance" -> Icons.Rounded.AccountBalance
        "account_balance_wallet", "wallet" -> Icons.Rounded.AccountBalanceWallet
        "phone_android" -> Icons.Rounded.PhoneAndroid
        "restaurant" -> Icons.Rounded.Restaurant
        "shopping_cart" -> Icons.Rounded.ShoppingCart
        "bolt" -> Icons.Rounded.Bolt
        "directions_car" -> Icons.Rounded.DirectionsCar
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "local_hospital" -> Icons.Rounded.LocalHospital
        "school" -> Icons.Rounded.School
        "home" -> Icons.Rounded.Home
        "volunteer_activism" -> Icons.Rounded.VolunteerActivism
        "receipt_long" -> Icons.Rounded.ReceiptLong
        "store" -> Icons.Rounded.Store
        "laptop" -> Icons.Rounded.Laptop
        "trending_up" -> Icons.Rounded.TrendingUp
        "card_giftcard" -> Icons.Rounded.CardGiftcard
        "savings" -> Icons.Rounded.Savings
        else -> Icons.Rounded.Category
    }

    val colorPalette = listOf(
        0xFF7CE8FFL, 0xFF9B6BFFL, 0xFF34D399L, 0xFFFB7185L,
        0xFFFBBF24L, 0xFF60A5FAL, 0xFF2DD4BFL, 0xFFF472B6L,
        0xFFA78BFAL, 0xFFDCE4F2L
    )
}

/**
 * Bilingual string helper supporting Roman Urdu (default) and English seamlessly.
 */
class S(private val mode: String) {
    private val ru: Boolean get() = mode == LanguageMode.ROMAN_URDU
    fun t(romanUrdu: String, english: String): String = if (ru) romanUrdu else english

    val home get() = t("Home", "Home")
    val transactions get() = t("Hisab", "Transactions")
    val loans get() = t("Qarz", "Loans")
    val accounts get() = t("Accounts", "Accounts")
    val reports get() = t("Reports", "Reports")
    val reminders get() = t("Yaad Dehani", "Reminders")
    val categories get() = t("Categories", "Categories")
    val settings get() = t("Settings", "Settings")

    val totalBalance get() = t("Kul Balance", "Total Balance")
    val todaySummary get() = t("Aaj Ka Hisab", "Today's Summary")
    val income get() = t("Aamdani", "Income")
    val expense get() = t("Kharcha", "Expense")
    val transfer get() = t("Transfer", "Transfer")
    val addIncome get() = t("Aamdani Likhen", "Add Income")
    val addExpense get() = t("Kharcha Likhen", "Add Expense")
    val addLoan get() = t("Qarz Likhen", "Add Loan")
    val quickActions get() = t("Jaldi Kaam", "Quick Actions")
    val myAccounts get() = t("Mere Accounts", "My Accounts")
    val loanSummary get() = t("Qarz Ka Khulasa", "Loan Summary")
    val monthlySummary get() = t("Mahana Khulasa", "Monthly Summary")
    val recentTransactions get() = t("Haaliya Hisab", "Recent Transactions")
    val upcomingReminders get() = t("Aane Wali Yaad Dehani", "Upcoming Reminders")
    val receivable get() = t("Lena Hai", "Receivable")
    val payable get() = t("Dena Hai", "Payable")
    val netProfit get() = t("Nafa / Nuqsan", "Profit / Loss")
    val save get() = t("Mehfooz Karen", "Save")
    val cancel get() = t("Mansookh", "Cancel")
    val delete get() = t("Delete", "Delete")
    val edit get() = t("Tabdeel", "Edit")
    val seeAll get() = t("Sab Dekhen", "See All")
    val customize get() = t("Set Karen", "Customize")
}
