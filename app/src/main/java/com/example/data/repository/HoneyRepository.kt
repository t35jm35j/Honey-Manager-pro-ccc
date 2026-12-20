package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultData
import com.example.data.local.HoneyDatabase
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.LoanPaymentType
import com.example.data.local.LoanStatus
import com.example.data.local.ReminderEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserSettingsEntity
import com.example.domain.FinancialEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class FullDatabaseSnapshot(
    val exportedAt: Long,
    val appVersion: String,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<BudgetEntity>,
    val transactions: List<TransactionEntity>,
    val loans: List<LoanEntity>,
    val loanPayments: List<LoanPaymentEntity>,
    val reminders: List<ReminderEntity>,
    val settings: UserSettingsEntity?
)

class HoneyRepository(private val db: HoneyDatabase) {

    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val activeCategories: Flow<List<CategoryEntity>> = db.categoryDao().observeActive()
    val budgets: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val loans: Flow<List<LoanEntity>> = db.loanDao().observeAll()
    val loanPayments: Flow<List<LoanPaymentEntity>> = db.loanPaymentDao().observeAll()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val settings: Flow<UserSettingsEntity> = db.userSettingsDao().observe().map { it ?: UserSettingsEntity() }

    suspend fun ensureDefaultsSeeded() {
        db.withTransaction {
            val existingSettings = db.userSettingsDao().get()
            if (existingSettings == null) {
                db.userSettingsDao().upsert(UserSettingsEntity())
            }
            if (db.categoryDao().getAll().isEmpty()) {
                db.categoryDao().upsertAll(DefaultData.defaultCategories())
            }
        }
    }

    suspend fun ensureDefaultAccounts(openingBalances: Map<String, Long> = emptyMap()) {
        db.withTransaction {
            val existing = db.accountDao().getAll()
            if (existing.isEmpty()) {
                val now = System.currentTimeMillis()
                val defaults = DefaultData.defaultAccounts(now).map { acc ->
                    acc.copy(openingBalancePaisa = openingBalances[acc.id] ?: acc.openingBalancePaisa)
                }
                db.accountDao().upsertAll(defaults)
            } else if (openingBalances.isNotEmpty()) {
                existing.forEach { acc ->
                    val newOpening = openingBalances[acc.id]
                    if (newOpening != null) {
                        db.accountDao().update(acc.copy(openingBalancePaisa = newOpening, updatedAt = System.currentTimeMillis()))
                    }
                }
            }
        }
    }

    suspend fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        db.withTransaction {
            val current = db.userSettingsDao().get() ?: UserSettingsEntity()
            db.userSettingsDao().upsert(transform(current).copy(id = 1, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun saveSettings(settings: UserSettingsEntity) {
        db.userSettingsDao().upsert(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun getSettings(): UserSettingsEntity {
        return db.userSettingsDao().get() ?: UserSettingsEntity()
    }

    // --- Accounts ---
    suspend fun saveAccount(account: AccountEntity) {
        db.accountDao().upsert(account.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun countTransactionsForAccount(accountId: String): Int {
        return db.transactionDao().countForAccount(accountId)
    }

    /**
     * Safely deletes an account only if it has zero historical transactions;
     * otherwise archives it to preserve complete financial history.
     * Returns true if hard-deleted, false if archived.
     */
    suspend fun deleteOrArchiveAccount(account: AccountEntity): Boolean {
        return db.withTransaction {
            val count = db.transactionDao().countForAccount(account.id)
            if (count == 0) {
                db.accountDao().delete(account)
                true
            } else {
                db.accountDao().update(account.copy(isArchived = true, updatedAt = System.currentTimeMillis()))
                false
            }
        }
    }

    suspend fun unarchiveAccount(account: AccountEntity) {
        db.accountDao().update(account.copy(isArchived = false, updatedAt = System.currentTimeMillis()))
    }

    // --- Categories & Budgets ---
    suspend fun saveCategory(category: CategoryEntity) {
        db.categoryDao().upsert(category)
    }

    suspend fun countTransactionsForCategory(categoryId: String): Int {
        return db.transactionDao().countForCategory(categoryId)
    }

    suspend fun deleteOrArchiveCategory(category: CategoryEntity): Boolean {
        return db.withTransaction {
            val txCount = db.transactionDao().countForCategory(category.id)
            if (txCount == 0) {
                db.categoryDao().delete(category)
                true
            } else {
                db.categoryDao().upsert(category.copy(isArchived = true))
                false
            }
        }
    }

    suspend fun restoreDefaultCategories() {
        db.withTransaction {
            DefaultData.defaultCategories().forEach { def ->
                val existing = db.categoryDao().getById(def.id)
                if (existing == null) {
                    db.categoryDao().upsert(def)
                } else if (existing.isArchived) {
                    db.categoryDao().upsert(existing.copy(isArchived = false))
                }
            }
        }
    }

    suspend fun saveBudget(categoryId: String, monthlyLimitPaisa: Long, monthKey: String = "ALL") {
        db.withTransaction {
            val existing = db.budgetDao().getForCategory(categoryId, monthKey)
            val entity = if (existing != null) {
                existing.copy(monthlyLimitPaisa = monthlyLimitPaisa, updatedAt = System.currentTimeMillis())
            } else {
                BudgetEntity(
                    id = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    monthlyLimitPaisa = monthlyLimitPaisa,
                    monthKey = monthKey,
                    updatedAt = System.currentTimeMillis()
                )
            }
            db.budgetDao().upsert(entity)
        }
    }

    suspend fun deleteBudget(budget: BudgetEntity) {
        db.budgetDao().delete(budget)
    }

    // --- Transactions & Transfers ---
    suspend fun saveTransaction(tx: TransactionEntity) {
        db.transactionDao().upsert(tx.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun addTransfer(
        fromAccountId: String,
        toAccountId: String,
        amountPaisa: Long,
        timestamp: Long,
        title: String,
        notes: String
    ) {
        require(fromAccountId != toAccountId) { "Source and destination accounts must differ." }
        require(amountPaisa > 0L) { "Transfer amount must be greater than zero." }
        val groupId = "trf_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            val fromAcc = db.accountDao().getById(fromAccountId)
            val toAcc = db.accountDao().getById(toAccountId)
            val label = title.ifBlank {
                "Transfer: ${fromAcc?.name ?: "Account"} → ${toAcc?.name ?: "Account"}"
            }
            val outTx = TransactionEntity(
                id = "${groupId}_out",
                type = TransactionType.TRANSFER_OUT,
                amountPaisa = amountPaisa,
                accountId = fromAccountId,
                toAccountId = toAccountId,
                transferGroupId = groupId,
                timestamp = timestamp,
                title = label,
                description = "To ${toAcc?.name ?: "Account"}",
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
            val inTx = TransactionEntity(
                id = "${groupId}_in",
                type = TransactionType.TRANSFER_IN,
                amountPaisa = amountPaisa,
                accountId = toAccountId,
                toAccountId = fromAccountId,
                transferGroupId = groupId,
                timestamp = timestamp,
                title = label,
                description = "From ${fromAcc?.name ?: "Account"}",
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
            db.transactionDao().upsert(outTx)
            db.transactionDao().upsert(inTx)
        }
    }

    suspend fun deleteTransactionSafely(tx: TransactionEntity) {
        db.withTransaction {
            if (tx.transferGroupId != null) {
                db.transactionDao().deleteByTransferGroup(tx.transferGroupId)
            } else if (tx.loanPaymentId != null) {
                db.transactionDao().deleteByLoanPayment(tx.loanPaymentId)
                val payments = if (tx.loanId != null) db.loanPaymentDao().getForLoan(tx.loanId) else emptyList()
                val match = payments.firstOrNull { it.id == tx.loanPaymentId }
                if (match != null) {
                    db.loanPaymentDao().delete(match)
                    refreshLoanStatus(match.loanId)
                }
            } else {
                db.transactionDao().deleteById(tx.id)
            }
        }
    }

    // --- Loans & Payments ---
    suspend fun createLoan(loan: LoanEntity) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val savedLoan = loan.copy(createdAt = now, updatedAt = now)
            db.loanDao().upsert(savedLoan)

            val txType = if (loan.direction == LoanDirection.GIVEN) {
                TransactionType.LOAN_GIVEN_OUT
            } else {
                TransactionType.LOAN_TAKEN_IN
            }
            val title = if (loan.direction == LoanDirection.GIVEN) {
                "Loan Given: ${loan.personName}"
            } else {
                "Loan Taken: ${loan.personName}"
            }
            db.transactionDao().upsert(
                TransactionEntity(
                    id = "tx_loan_open_${loan.id}",
                    type = txType,
                    amountPaisa = loan.principalPaisa,
                    accountId = loan.accountId,
                    loanId = loan.id,
                    timestamp = loan.loanDate,
                    title = title,
                    description = loan.notes.ifBlank { "Loan principal" },
                    notes = loan.notes,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun updateLoanDetails(loan: LoanEntity) {
        db.withTransaction {
            db.loanDao().upsert(loan.copy(updatedAt = System.currentTimeMillis()))
            val openTx = db.transactionDao().getById("tx_loan_open_${loan.id}")
            if (openTx != null) {
                val txType = if (loan.direction == LoanDirection.GIVEN) {
                    TransactionType.LOAN_GIVEN_OUT
                } else {
                    TransactionType.LOAN_TAKEN_IN
                }
                val title = if (loan.direction == LoanDirection.GIVEN) {
                    "Loan Given: ${loan.personName}"
                } else {
                    "Loan Taken: ${loan.personName}"
                }
                db.transactionDao().upsert(
                    openTx.copy(
                        type = txType,
                        amountPaisa = loan.principalPaisa,
                        accountId = loan.accountId,
                        timestamp = loan.loanDate,
                        title = title,
                        notes = loan.notes,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            refreshLoanStatus(loan.id)
        }
    }

    /**
     * Records a loan payment atomically with idempotency protection to prevent duplicate entries.
     * Principal and interest are recorded as separate ledger transactions.
     */
    suspend fun recordLoanPayment(
        loanId: String,
        principalPaidPaisa: Long,
        interestPaidPaisa: Long,
        sourceAccountId: String,
        paymentType: String,
        timestamp: Long,
        notes: String,
        idempotencyKey: String
    ): Result<LoanPaymentEntity> {
        val total = principalPaidPaisa + interestPaidPaisa
        if (total <= 0L) return Result.failure(IllegalArgumentException("Payment amount must be positive."))

        return runCatching {
            db.withTransaction {
                val existingDuplicate = db.loanPaymentDao().getByIdempotencyKey(idempotencyKey)
                if (existingDuplicate != null) {
                    throw IllegalStateException("Duplicate payment prevented.")
                }

                val loan = db.loanDao().getById(loanId)
                    ?: throw IllegalStateException("Loan record not found.")

                val priorPayments = db.loanPaymentDao().getForLoan(loanId)
                val priorPrincipalPaid = priorPayments.sumOf { it.principalPaidPaisa }
                val remainingBefore = (loan.principalPaisa - priorPrincipalPaid).coerceAtLeast(0L)
                if (principalPaidPaisa > remainingBefore && paymentType != LoanPaymentType.INTEREST_ONLY) {
                    throw IllegalArgumentException("Principal payment exceeds remaining balance.")
                }

                val remainingAfter = (remainingBefore - principalPaidPaisa).coerceAtLeast(0L)
                val paymentId = "lp_${UUID.randomUUID()}"
                val payment = LoanPaymentEntity(
                    id = paymentId,
                    loanId = loanId,
                    principalPaidPaisa = principalPaidPaisa,
                    interestPaidPaisa = interestPaidPaisa,
                    totalPaidPaisa = total,
                    sourceAccountId = sourceAccountId,
                    paymentType = paymentType,
                    timestamp = timestamp,
                    notes = notes,
                    idempotencyKey = idempotencyKey,
                    remainingBalanceAfterPaisa = remainingAfter
                )
                db.loanPaymentDao().insertStrict(payment)

                val now = System.currentTimeMillis()
                if (principalPaidPaisa > 0L) {
                    val txType = if (loan.direction == LoanDirection.GIVEN) {
                        TransactionType.LOAN_PRINCIPAL_RECEIVED
                    } else {
                        TransactionType.LOAN_PRINCIPAL_PAID
                    }
                    val title = if (loan.direction == LoanDirection.GIVEN) {
                        "Loan Recovery: ${loan.personName}"
                    } else {
                        "Loan Repayment: ${loan.personName}"
                    }
                    db.transactionDao().upsert(
                        TransactionEntity(
                            id = "tx_lp_p_$paymentId",
                            type = txType,
                            amountPaisa = principalPaidPaisa,
                            accountId = sourceAccountId,
                            loanId = loanId,
                            loanPaymentId = paymentId,
                            timestamp = timestamp,
                            title = title,
                            description = "Principal • $paymentType",
                            notes = notes,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }

                if (interestPaidPaisa > 0L) {
                    val txType = if (loan.direction == LoanDirection.GIVEN) {
                        TransactionType.LOAN_INTEREST_RECEIVED
                    } else {
                        TransactionType.LOAN_INTEREST_PAID
                    }
                    val title = if (loan.direction == LoanDirection.GIVEN) {
                        "Interest Received: ${loan.personName}"
                    } else {
                        "Interest Paid: ${loan.personName}"
                    }
                    db.transactionDao().upsert(
                        TransactionEntity(
                            id = "tx_lp_i_$paymentId",
                            type = txType,
                            amountPaisa = interestPaidPaisa,
                            accountId = sourceAccountId,
                            loanId = loanId,
                            loanPaymentId = paymentId,
                            timestamp = timestamp,
                            title = title,
                            description = "Interest • $paymentType",
                            notes = notes,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }

                refreshLoanStatus(loanId)
                payment
            }
        }
    }

    suspend fun deleteLoanWithHistory(loan: LoanEntity) {
        db.withTransaction {
            db.transactionDao().deleteByLoan(loan.id)
            db.loanPaymentDao().deleteByLoan(loan.id)
            db.loanDao().delete(loan)
        }
    }

    private suspend fun refreshLoanStatus(loanId: String) {
        val loan = db.loanDao().getById(loanId) ?: return
        val payments = db.loanPaymentDao().getForLoan(loanId)
        val summary = FinancialEngine.calculateLoanSummaries(listOf(loan), payments).firstOrNull() ?: return
        val newStatus = if (summary.remainingPrincipalPaisa == 0L && summary.remainingInterestPaisa == 0L) {
            LoanStatus.PAID
        } else {
            summary.effectiveStatus
        }
        if (newStatus != loan.status) {
            db.loanDao().upsert(loan.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
        }
    }

    // --- Reminders ---
    suspend fun saveReminder(reminder: ReminderEntity) {
        db.reminderDao().upsert(reminder)
    }

    suspend fun deleteReminder(reminder: ReminderEntity) {
        db.reminderDao().delete(reminder)
    }

    // --- Backup Snapshot & Restore ---
    suspend fun createSnapshot(appVersion: String = "1.0.0"): FullDatabaseSnapshot {
        return db.withTransaction {
            FullDatabaseSnapshot(
                exportedAt = System.currentTimeMillis(),
                appVersion = appVersion,
                accounts = db.accountDao().getAll(),
                categories = db.categoryDao().getAll(),
                budgets = db.budgetDao().getAll(),
                transactions = db.transactionDao().getAll(),
                loans = db.loanDao().getAll(),
                loanPayments = db.loanPaymentDao().getAll(),
                reminders = db.reminderDao().getAll(),
                settings = db.userSettingsDao().get()
            )
        }
    }

    /**
     * Merges backup records using stable IDs without creating duplicates.
     */
    suspend fun mergeSnapshot(snapshot: FullDatabaseSnapshot) {
        db.withTransaction {
            snapshot.accounts.forEach { db.accountDao().insertIgnore(it) }
            snapshot.categories.forEach { db.categoryDao().insertIgnore(it) }
            snapshot.budgets.forEach { db.budgetDao().insertIgnore(it) }
            snapshot.loans.forEach { db.loanDao().insertIgnore(it) }
            snapshot.loanPayments.forEach { db.loanPaymentDao().insertIgnore(it) }
            snapshot.transactions.forEach { db.transactionDao().insertIgnore(it) }
            snapshot.reminders.forEach { db.reminderDao().insertIgnore(it) }
            val current = db.userSettingsDao().get()
            if (current == null && snapshot.settings != null) {
                db.userSettingsDao().upsert(snapshot.settings.copy(id = 1))
            }
        }
    }

    /**
     * Replaces all existing data atomically with the backup snapshot.
     */
    suspend fun replaceWithSnapshot(snapshot: FullDatabaseSnapshot) {
        db.withTransaction {
            db.transactionDao().clearAll()
            db.loanPaymentDao().clearAll()
            db.loanDao().clearAll()
            db.budgetDao().clearAll()
            db.reminderDao().clearAll()
            db.categoryDao().clearAll()
            db.accountDao().clearAll()

            db.accountDao().upsertAll(snapshot.accounts)
            db.categoryDao().upsertAll(snapshot.categories)
            db.budgetDao().upsertAll(snapshot.budgets)
            db.loansUpsert(snapshot.loans)
            db.loanPaymentDao().upsertAll(snapshot.loanPayments)
            db.transactionDao().upsertAll(snapshot.transactions)
            db.reminderDao().upsertAll(snapshot.reminders)
            if (snapshot.settings != null) {
                db.userSettingsDao().upsert(snapshot.settings.copy(id = 1, onboardingCompleted = true))
            }
        }
    }

    private suspend fun HoneyDatabase.loansUpsert(list: List<LoanEntity>) {
        if (list.isNotEmpty()) loanDao().upsertAll(list)
    }

    suspend fun clearAllAppData() {
        db.withTransaction {
            db.transactionDao().clearAll()
            db.loanPaymentDao().clearAll()
            db.loanDao().clearAll()
            db.budgetDao().clearAll()
            db.reminderDao().clearAll()
            db.categoryDao().clearAll()
            db.accountDao().clearAll()
            db.categoryDao().upsertAll(DefaultData.defaultCategories())
            db.accountDao().upsertAll(DefaultData.defaultAccounts())
            val prev = db.userSettingsDao().get()
            db.userSettingsDao().upsert(
                UserSettingsEntity(
                    onboardingCompleted = prev?.onboardingCompleted ?: true,
                    languageMode = prev?.languageMode ?: "ROMAN_URDU",
                    currencyCode = prev?.currencyCode ?: "PKR"
                )
            )
        }
    }

    suspend fun getDatabaseStorageBytes(dbFilePath: String?): Long {
        if (dbFilePath.isNullOrBlank()) return 0L
        return try {
            val f = java.io.File(dbFilePath)
            val wal = java.io.File("$dbFilePath-wal")
            val shm = java.io.File("$dbFilePath-shm")
            (if (f.exists()) f.length() else 0L) +
                (if (wal.exists()) wal.length() else 0L) +
                (if (shm.exists()) shm.length() else 0L)
        } catch (_: Exception) {
            0L
        }
    }
}
