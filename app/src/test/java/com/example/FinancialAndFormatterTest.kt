package com.example

import com.example.data.local.AccountEntity
import com.example.data.local.AccountType
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryType
import com.example.data.local.InterestType
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.LoanPaymentType
import com.example.data.local.LoanStatus
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.FinancialEngine
import com.example.export.ExportManager
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class FinancialAndFormatterTest {

    @Test
    fun `pakistani grouping and roman urdu matches exact example`() {
        val paisa = 10284500L // Rs. 1,02,845
        assertEquals("Rs. 1,02,845", AmountFormatter.formatNumeric(paisa))
        assertEquals(
            "Ek Lakh Do Hazaar Aath Sau Pentaalis Rupay",
            AmountFormatter.formatRomanUrdu(paisa)
        )
    }

    @Test
    fun `crore and paisa formatting is accurate`() {
        val oneCrore = 1_00_00_000_00L // Rs. 1,00,00,000
        assertEquals("Rs. 1,00,00,000", AmountFormatter.formatNumeric(oneCrore))
        assertEquals("Ek Crore Rupay", AmountFormatter.formatRomanUrdu(oneCrore))

        val decimalAmt = 155050L // Rs. 1,550.50
        assertEquals("Rs. 1,550.50", AmountFormatter.formatNumeric(decimalAmt))
        assertTrue(AmountFormatter.formatRomanUrdu(decimalAmt).contains("Pachaas Paisay"))
    }

    @Test
    fun `transfers never double count balance or appear as income or expense`() {
        val cash = AccountEntity("a1", "Cash", AccountType.CASH, openingBalancePaisa = 500000L)
        val bank = AccountEntity("a2", "Bank", AccountType.BANK, openingBalancePaisa = 1000000L)
        val now = System.currentTimeMillis()
        val txs = listOf(
            TransactionEntity("t1", TransactionType.TRANSFER_OUT, 200000L, "a1", "a2", "g1", timestamp = now),
            TransactionEntity("t2", TransactionType.TRANSFER_IN, 200000L, "a2", "a1", "g1", timestamp = now),
            TransactionEntity("t3", TransactionType.INCOME, 300000L, "a2", timestamp = now),
            TransactionEntity("t4", TransactionType.EXPENSE, 100000L, "a1", timestamp = now)
        )
        val balances = FinancialEngine.calculateAccountBalances(listOf(cash, bank), txs)
        assertEquals(200000L, balances.first { it.account.id == "a1" }.balancePaisa) // 5k - 2k - 1k
        assertEquals(1500000L, balances.first { it.account.id == "a2" }.balancePaisa) // 10k + 2k + 3k
        assertEquals(1700000L, FinancialEngine.calculateTotalBalance(balances)) // 15k + 3k - 1k

        val start = DateUtils.startOfDay(now)
        val end = DateUtils.endOfDay(now)
        assertEquals(300000L, FinancialEngine.calculateIncome(txs, start, end))
        assertEquals(100000L, FinancialEngine.calculateExpense(txs, start, end))
    }

    @Test
    fun `loan interest calculation works for fixed and monthly rates`() {
        val baseTime = 1_700_000_000_000L
        val thirtyDaysLater = baseTime + 30L * 24 * 60 * 60 * 1000L

        val monthlyLoan = LoanEntity(
            id = "l1",
            direction = LoanDirection.GIVEN,
            personName = "Ali",
            principalPaisa = 1_000_000L, // Rs. 10,000
            accountId = "a1",
            loanDate = baseTime,
            dueDate = thirtyDaysLater + 86_400_000L,
            interestType = InterestType.MONTHLY,
            interestRateBps = 500 // 5%
        )
        val accruedMonthly = FinancialEngine.calculateAccruedInterestPaisa(monthlyLoan, monthlyLoan.principalPaisa, thirtyDaysLater)
        assertEquals(50_000L, accruedMonthly) // Rs. 500

        val fixedLoan = monthlyLoan.copy(
            id = "l2",
            interestType = InterestType.FIXED,
            fixedInterestPaisa = 150_000L
        )
        val summary = FinancialEngine.calculateLoanSummaries(
            listOf(fixedLoan),
            listOf(
                LoanPaymentEntity(
                    id = "p1", loanId = "l2",
                    principalPaidPaisa = 400_000L, interestPaidPaisa = 50_000L,
                    totalPaidPaisa = 450_000L, sourceAccountId = "a1",
                    paymentType = LoanPaymentType.PARTIAL,
                    idempotencyKey = "k1", remainingBalanceAfterPaisa = 600_000L
                )
            ),
            nowMillis = thirtyDaysLater
        ).first()
        assertEquals(600_000L, summary.remainingPrincipalPaisa)
        assertEquals(100_000L, summary.remainingInterestPaisa)
        assertEquals(700_000L, summary.totalOutstandingPaisa)
        assertEquals(LoanStatus.ACTIVE, summary.effectiveStatus)
    }

    @Test
    fun `category spending budgets and xlsx export produce valid output`() {
        val now = System.currentTimeMillis()
        val acc = AccountEntity("a1", "Cash", AccountType.CASH, openingBalancePaisa = 500000L)
        val cat = CategoryEntity("c1", "Food", "Khana", CategoryType.EXPENSE)
        val budget = BudgetEntity("b1", "c1", monthlyLimitPaisa = 200000L, monthKey = "ALL")
        val txs = listOf(
            TransactionEntity("t1", TransactionType.EXPENSE, 150000L, "a1", categoryId = "c1", timestamp = now, title = "Dinner")
        )
        val report = FinancialEngine.buildReport(
            "Test Report", DateUtils.startOfMonth(now), DateUtils.endOfMonth(now),
            listOf(acc), listOf(cat), listOf(budget), txs, emptyList()
        )
        assertEquals(1, report.categoryExpenses.size)
        assertEquals(200000L, report.categoryExpenses.first().budgetLimitPaisa)
        assertEquals(150000L, report.categoryExpenses.first().spentPaisa)

        val xlsx = ExportManager.generateExcelXlsx(report, listOf(acc), listOf(cat), emptyList(), "PKR")
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(xlsx)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries.add(e.name)
                e = zis.nextEntry
            }
        }
        assertTrue(entries.contains("xl/workbook.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet2.xml"))
    }
}
