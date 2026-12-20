package com.example.domain

import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryType
import com.example.data.local.InterestType
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.LoanStatus
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.util.DateUtils
import kotlin.math.max
import kotlin.math.roundToLong

data class AccountWithBalance(
    val account: AccountEntity,
    val balancePaisa: Long,
    val totalInflowPaisa: Long,
    val totalOutflowPaisa: Long,
    val transactionCount: Int,
    val isLowBalance: Boolean
)

data class LoanWithSummary(
    val loan: LoanEntity,
    val payments: List<LoanPaymentEntity>,
    val principalPaidPaisa: Long,
    val interestPaidPaisa: Long,
    val remainingPrincipalPaisa: Long,
    val accruedInterestPaisa: Long,
    val remainingInterestPaisa: Long,
    val totalOutstandingPaisa: Long,
    val effectiveStatus: String,
    val suggestedInstallmentPaisa: Long
)

data class CategorySpending(
    val category: CategoryEntity,
    val spentPaisa: Long,
    val budgetLimitPaisa: Long?,
    val transactionCount: Int,
    val percentageOfTotal: Float
)

data class PeriodReport(
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val interestReceivedPaisa: Long,
    val interestPaidPaisa: Long,
    val transferVolumePaisa: Long,
    val netProfitLossPaisa: Long,
    val loanGivenPaisa: Long,
    val loanTakenPaisa: Long,
    val categoryExpenses: List<CategorySpending>,
    val categoryIncomes: List<CategorySpending>,
    val accountSummaries: List<AccountReportRow>,
    val transactions: List<TransactionEntity>
)

data class AccountReportRow(
    val account: AccountEntity,
    val openingBalancePaisa: Long,
    val closingBalancePaisa: Long,
    val inflowPaisa: Long,
    val outflowPaisa: Long,
    val txCount: Int
)

/**
 * Pure, deterministic financial calculation engine.
 * All amounts use Long paisa (1 PKR = 100 paisa) for zero floating-point drift.
 */
object FinancialEngine {

    fun calculateAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountWithBalance> {
        val grouped = transactions.groupBy { it.accountId }
        return accounts.map { account ->
            val txs = grouped[account.id].orEmpty()
            var inflow = 0L
            var outflow = 0L
            for (tx in txs) {
                if (TransactionType.isInflow(tx.type)) {
                    inflow += tx.amountPaisa
                } else if (TransactionType.isOutflow(tx.type)) {
                    outflow += tx.amountPaisa
                }
            }
            val balance = account.openingBalancePaisa + inflow - outflow
            AccountWithBalance(
                account = account,
                balancePaisa = balance,
                totalInflowPaisa = inflow,
                totalOutflowPaisa = outflow,
                transactionCount = txs.size,
                isLowBalance = !account.isArchived &&
                    account.lowBalanceThresholdPaisa > 0L &&
                    balance <= account.lowBalanceThresholdPaisa
            )
        }
    }

    fun calculateTotalBalance(accountsWithBalance: List<AccountWithBalance>): Long {
        return accountsWithBalance.filter { !it.account.isArchived }.sumOf { it.balancePaisa }
    }

    fun calculateIncome(transactions: List<TransactionEntity>, start: Long, end: Long): Long {
        return transactions
            .asSequence()
            .filter { it.timestamp in start..end && TransactionType.isStandardIncome(it.type) }
            .sumOf { it.amountPaisa }
    }

    fun calculateExpense(transactions: List<TransactionEntity>, start: Long, end: Long): Long {
        return transactions
            .asSequence()
            .filter { it.timestamp in start..end && TransactionType.isStandardExpense(it.type) }
            .sumOf { it.amountPaisa }
    }

    fun calculateAccruedInterestPaisa(
        loan: LoanEntity,
        remainingPrincipalPaisa: Long,
        asOfMillis: Long = System.currentTimeMillis()
    ): Long {
        if (loan.interestType == InterestType.NONE) return 0L
        if (loan.interestType == InterestType.FIXED) return max(0L, loan.fixedInterestPaisa)
        if (loan.interestRateBps <= 0 || remainingPrincipalPaisa <= 0L) return 0L

        val endRef = if (loan.status == LoanStatus.PAID && loan.updatedAt > loan.loanDate) {
            loan.updatedAt
        } else {
            asOfMillis
        }
        val elapsedMillis = max(0L, endRef - loan.loanDate)
        val elapsedDays = elapsedMillis / (24.0 * 60.0 * 60.0 * 1000.0)
        val rateDecimal = loan.interestRateBps / 10000.0 // e.g., 500 bps -> 0.05 (5%)

        val periods = when (loan.interestType) {
            InterestType.DAILY -> elapsedDays
            InterestType.WEEKLY -> elapsedDays / 7.0
            InterestType.MONTHLY -> elapsedDays / 30.0
            InterestType.YEARLY -> elapsedDays / 365.0
            else -> 0.0
        }
        val effectivePeriods = if (elapsedDays >= 0.0) periods else 0.0
        return (remainingPrincipalPaisa.toDouble() * rateDecimal * effectivePeriods).roundToLong().coerceAtLeast(0L)
    }

    fun calculateLoanSummaries(
        loans: List<LoanEntity>,
        payments: List<LoanPaymentEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<LoanWithSummary> {
        val paymentMap = payments.groupBy { it.loanId }
        return loans.map { loan ->
            val loanPayments = paymentMap[loan.id].orEmpty().sortedByDescending { it.timestamp }
            val principalPaid = loanPayments.sumOf { it.principalPaidPaisa }
            val interestPaid = loanPayments.sumOf { it.interestPaidPaisa }
            val remainingPrincipal = (loan.principalPaisa - principalPaid).coerceAtLeast(0L)

            // Calculate simple interest over original principal when fixed or elapsed period
            val accruedInterest = if (remainingPrincipal == 0L && loan.interestType != InterestType.FIXED) {
                interestPaid
            } else {
                calculateAccruedInterestPaisa(loan, loan.principalPaisa, nowMillis)
            }
            val remainingInterest = (accruedInterest - interestPaid).coerceAtLeast(0L)
            val totalOutstanding = remainingPrincipal + remainingInterest

            val effectiveStatus = when {
                remainingPrincipal == 0L && remainingInterest == 0L -> LoanStatus.PAID
                loan.dueDate != null && nowMillis > DateUtils.endOfDay(loan.dueDate) -> LoanStatus.OVERDUE
                else -> LoanStatus.ACTIVE
            }

            val count = max(1, loan.installmentCount)
            val suggested = if (remainingPrincipal > 0L) {
                val baseTotal = loan.principalPaisa +
                    if (loan.interestType == InterestType.FIXED) loan.fixedInterestPaisa else accruedInterest
                val raw = (baseTotal / count.toLong()).coerceAtLeast(1L)
                raw.coerceAtMost(totalOutstanding.coerceAtLeast(remainingPrincipal))
            } else 0L

            LoanWithSummary(
                loan = loan,
                payments = loanPayments,
                principalPaidPaisa = principalPaid,
                interestPaidPaisa = interestPaid,
                remainingPrincipalPaisa = remainingPrincipal,
                accruedInterestPaisa = accruedInterest,
                remainingInterestPaisa = remainingInterest,
                totalOutstandingPaisa = totalOutstanding,
                effectiveStatus = effectiveStatus,
                suggestedInstallmentPaisa = suggested
            )
        }
    }

    fun calculateCategorySpending(
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        transactions: List<TransactionEntity>,
        type: String,
        start: Long,
        end: Long,
        monthKey: String
    ): List<CategorySpending> {
        val catList = categories.filter { it.type == type }
        val txTypeMatch: (String) -> Boolean = if (type == CategoryType.EXPENSE) {
            { it == TransactionType.EXPENSE }
        } else {
            { it == TransactionType.INCOME }
        }

        val filtered = transactions.filter { it.timestamp in start..end && txTypeMatch(it.type) }
        val total = filtered.sumOf { it.amountPaisa }.coerceAtLeast(0L)
        val byCat = filtered.groupBy { it.categoryId }

        val budgetByCat = budgets
            .filter { it.monthKey == monthKey || it.monthKey == "ALL" }
            .sortedBy { if (it.monthKey == monthKey) 0 else 1 }
            .associateBy { it.categoryId }

        return catList.mapNotNull { cat ->
            val catTxs = byCat[cat.id].orEmpty()
            val spent = catTxs.sumOf { it.amountPaisa }
            val budgetLimit = budgetByCat[cat.id]?.monthlyLimitPaisa
            if (spent == 0L && budgetLimit == null) return@mapNotNull null
            val pct = if (total > 0L) (spent.toFloat() / total.toFloat()) else 0f
            CategorySpending(
                category = cat,
                spentPaisa = spent,
                budgetLimitPaisa = budgetLimit,
                transactionCount = catTxs.size,
                percentageOfTotal = pct
            )
        }.sortedByDescending { it.spentPaisa }
    }

    fun buildReport(
        label: String,
        start: Long,
        end: Long,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        allTransactions: List<TransactionEntity>,
        loans: List<LoanEntity>
    ): PeriodReport {
        val periodTxs = allTransactions.filter { it.timestamp in start..end }
        val income = periodTxs.filter { TransactionType.isStandardIncome(it.type) }.sumOf { it.amountPaisa }
        val expense = periodTxs.filter { TransactionType.isStandardExpense(it.type) }.sumOf { it.amountPaisa }
        val interestReceived = periodTxs.filter { it.type == TransactionType.LOAN_INTEREST_RECEIVED }.sumOf { it.amountPaisa }
        val interestPaid = periodTxs.filter { it.type == TransactionType.LOAN_INTEREST_PAID }.sumOf { it.amountPaisa }
        // Only count one side of transfers (TRANSFER_OUT) to avoid double counting
        val transferVolume = periodTxs.filter { it.type == TransactionType.TRANSFER_OUT }.sumOf { it.amountPaisa }

        val loanGiven = loans.filter { it.direction == LoanDirection.GIVEN && it.loanDate in start..end }.sumOf { it.principalPaisa }
        val loanTaken = loans.filter { it.direction == LoanDirection.TAKEN && it.loanDate in start..end }.sumOf { it.principalPaisa }

        val monthKey = DateUtils.currentMonthKey(start)
        val catExpenses = calculateCategorySpending(categories, budgets, allTransactions, CategoryType.EXPENSE, start, end, monthKey)
        val catIncomes = calculateCategorySpending(categories, budgets, allTransactions, CategoryType.INCOME, start, end, monthKey)

        val accountRows = accounts.map { acc ->
            val accTxs = periodTxs.filter { it.accountId == acc.id }
            val priorTxs = allTransactions.filter { it.accountId == acc.id && it.timestamp < start }
            val priorDelta = priorTxs.sumOf {
                when {
                    TransactionType.isInflow(it.type) -> it.amountPaisa
                    TransactionType.isOutflow(it.type) -> -it.amountPaisa
                    else -> 0L
                }
            }
            val opening = acc.openingBalancePaisa + priorDelta
            val inflow = accTxs.filter { TransactionType.isInflow(it.type) }.sumOf { it.amountPaisa }
            val outflow = accTxs.filter { TransactionType.isOutflow(it.type) }.sumOf { it.amountPaisa }
            AccountReportRow(
                account = acc,
                openingBalancePaisa = opening,
                closingBalancePaisa = opening + inflow - outflow,
                inflowPaisa = inflow,
                outflowPaisa = outflow,
                txCount = accTxs.size
            )
        }

        return PeriodReport(
            label = label,
            startMillis = start,
            endMillis = end,
            totalIncomePaisa = income,
            totalExpensePaisa = expense,
            interestReceivedPaisa = interestReceived,
            interestPaidPaisa = interestPaid,
            transferVolumePaisa = transferVolume,
            netProfitLossPaisa = income - expense,
            loanGivenPaisa = loanGiven,
            loanTakenPaisa = loanTaken,
            categoryExpenses = catExpenses,
            categoryIncomes = catIncomes,
            accountSummaries = accountRows,
            transactions = periodTxs.sortedByDescending { it.timestamp }
        )
    }
}
