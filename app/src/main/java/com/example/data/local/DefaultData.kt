package com.example.data.local

object DefaultData {
    fun defaultCategories(): List<CategoryEntity> = listOf(
        // Income categories
        CategoryEntity("cat_inc_salary", "Salary", "Tankhwah", CategoryType.INCOME, null, "payments", 0xFF34D399L, true, false, 1),
        CategoryEntity("cat_inc_business", "Business Profit", "Karobari Munafa", CategoryType.INCOME, null, "store", 0xFF7CE8FFL, true, false, 2),
        CategoryEntity("cat_inc_freelance", "Freelance", "Freelance", CategoryType.INCOME, null, "laptop", 0xFF60A5FAL, true, false, 3),
        CategoryEntity("cat_inc_investment", "Investment Return", "Munafa / Dividend", CategoryType.INCOME, null, "trending_up", 0xFFA78BFAL, true, false, 4),
        CategoryEntity("cat_inc_rental", "Rental Income", "Kiraya Aamdani", CategoryType.INCOME, null, "home", 0xFF38BDF8L, true, false, 5),
        CategoryEntity("cat_inc_gift", "Gift / Bonus", "Tohfa / Bonus", CategoryType.INCOME, null, "card_giftcard", 0xFFF472B6L, true, false, 6),
        CategoryEntity("cat_inc_other", "Other Income", "Deegar Aamdani", CategoryType.INCOME, null, "savings", 0xFF94A3B8L, true, false, 7),

        // Expense parent categories
        CategoryEntity("cat_exp_food", "Food & Dining", "Khana Peena", CategoryType.EXPENSE, null, "restaurant", 0xFFFB7185L, true, false, 10),
        CategoryEntity("cat_exp_grocery", "Groceries", "Rashan / Sabzi", CategoryType.EXPENSE, "cat_exp_food", "shopping_cart", 0xFFFDA4AFL, true, false, 11),
        CategoryEntity("cat_exp_bills", "Bills & Utilities", "Bijli / Gas / Internet", CategoryType.EXPENSE, null, "bolt", 0xFFFBBF24L, true, false, 12),
        CategoryEntity("cat_exp_electricity", "Electricity Bill", "Bijli Ka Bill", CategoryType.EXPENSE, "cat_exp_bills", "bolt", 0xFFFCD34DL, true, false, 13),
        CategoryEntity("cat_exp_mobile", "Mobile & Internet", "Load / Internet", CategoryType.EXPENSE, "cat_exp_bills", "phone_android", 0xFF38BDF8L, true, false, 14),
        CategoryEntity("cat_exp_transport", "Transport & Fuel", "Safar / Petrol", CategoryType.EXPENSE, null, "directions_car", 0xFF60A5FAL, true, false, 15),
        CategoryEntity("cat_exp_shopping", "Shopping", "Kharidari", CategoryType.EXPENSE, null, "shopping_bag", 0xFFC084FCL, true, false, 16),
        CategoryEntity("cat_exp_health", "Health & Medical", "Sehat / Dawa", CategoryType.EXPENSE, null, "local_hospital", 0xFF34D399L, true, false, 17),
        CategoryEntity("cat_exp_education", "Education", "Taleem / Fees", CategoryType.EXPENSE, null, "school", 0xFF7CE8FFL, true, false, 18),
        CategoryEntity("cat_exp_rent", "Home Rent", "Makaan Kiraya", CategoryType.EXPENSE, null, "home", 0xFFA78BFAL, true, false, 19),
        CategoryEntity("cat_exp_family", "Family & Charity", "Ghar / Sadqah", CategoryType.EXPENSE, null, "volunteer_activism", 0xFFF472B6L, true, false, 20),
        CategoryEntity("cat_exp_other", "Other Expense", "Deegar Kharcha", CategoryType.EXPENSE, null, "receipt_long", 0xFF94A3B8L, true, false, 21)
    )

    fun defaultAccounts(now: Long = System.currentTimeMillis()): List<AccountEntity> = listOf(
        AccountEntity(
            id = "acc_cash",
            name = "Cash in Hand",
            accountType = AccountType.CASH,
            openingBalancePaisa = 0L,
            lowBalanceThresholdPaisa = 100000L,
            iconKey = "payments",
            colorHex = 0xFF34D399L,
            notes = "Ghar aur jeb ka naqad paisa",
            createdAt = now,
            updatedAt = now
        ),
        AccountEntity(
            id = "acc_bank",
            name = "Bank Account",
            accountType = AccountType.BANK,
            openingBalancePaisa = 0L,
            lowBalanceThresholdPaisa = 500000L,
            iconKey = "account_balance",
            colorHex = 0xFF7CE8FFL,
            notes = "Primary bank account",
            createdAt = now + 1,
            updatedAt = now + 1
        ),
        AccountEntity(
            id = "acc_easypaisa",
            name = "Easypaisa",
            accountType = AccountType.EASYPAISA,
            openingBalancePaisa = 0L,
            lowBalanceThresholdPaisa = 100000L,
            iconKey = "phone_android",
            colorHex = 0xFF2DD4BFL,
            notes = "Easypaisa mobile wallet",
            createdAt = now + 2,
            updatedAt = now + 2
        ),
        AccountEntity(
            id = "acc_jazzcash",
            name = "JazzCash",
            accountType = AccountType.JAZZCASH,
            openingBalancePaisa = 0L,
            lowBalanceThresholdPaisa = 100000L,
            iconKey = "account_balance_wallet",
            colorHex = 0xFFFB7185L,
            notes = "JazzCash mobile wallet",
            createdAt = now + 3,
            updatedAt = now + 3
        )
    )
}
