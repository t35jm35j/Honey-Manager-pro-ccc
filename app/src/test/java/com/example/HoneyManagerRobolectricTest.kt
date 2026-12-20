package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.data.local.AccountEntity
import com.example.data.local.AccountType
import com.example.data.local.HoneyDatabase
import com.example.data.local.LoanDirection
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentType
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.HoneyRepository
import com.example.security.PinSecurityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HoneyManagerRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HoneyDatabase
    private lateinit var repo: HoneyRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HoneyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = HoneyRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `pin security hashes pin verifies correctly and recovers`() {
        val sec = PinSecurityManager(context)
        assertFalse(sec.hasPin())
        assertTrue(sec.setPin("4829"))
        assertTrue(sec.hasPin())
        assertTrue(sec.verifyPin("4829"))
        assertFalse(sec.verifyPin("1234"))

        val code = sec.generateNewRecoveryCode()
        assertTrue(sec.verifyRecoveryCode(code))
        assertFalse(sec.verifyRecoveryCode("XXXX-YYYY"))
    }

    @Test
    fun `duplicate loan payment idempotency is prevented`() = runTest {
        repo.ensureDefaultAccounts(mapOf("acc_cash" to 1000000L))
        val loan = LoanEntity(
            id = "loan_1",
            direction = LoanDirection.GIVEN,
            personName = "Hamza",
            principalPaisa = 500000L,
            accountId = "acc_cash"
        )
        repo.createLoan(loan)

        val first = repo.recordLoanPayment(
            loanId = "loan_1",
            principalPaidPaisa = 200000L,
            interestPaidPaisa = 0L,
            sourceAccountId = "acc_cash",
            paymentType = LoanPaymentType.PARTIAL,
            timestamp = System.currentTimeMillis(),
            notes = "Installment 1",
            idempotencyKey = "unique_key_1"
        )
        assertTrue(first.isSuccess)

        val duplicate = repo.recordLoanPayment(
            loanId = "loan_1",
            principalPaidPaisa = 200000L,
            interestPaidPaisa = 0L,
            sourceAccountId = "acc_cash",
            paymentType = LoanPaymentType.PARTIAL,
            timestamp = System.currentTimeMillis(),
            notes = "Accident duplicate",
            idempotencyKey = "unique_key_1"
        )
        assertTrue(duplicate.isFailure)
        assertEquals(1, db.loanPaymentDao().getForLoan("loan_1").size)
    }

    @Test
    fun `safe account deletion archives account with history`() = runTest {
        val acc = AccountEntity("acc_x", "Test Bank", AccountType.BANK, 100000L)
        repo.saveAccount(acc)
        repo.saveTransaction(
            TransactionEntity("tx_x", TransactionType.INCOME, 50000L, "acc_x", title = "Bonus")
        )
        val deleted = repo.deleteOrArchiveAccount(acc)
        assertFalse(deleted) // archived instead of hard-deleted
        val saved = db.accountDao().getById("acc_x")
        assertTrue(saved?.isArchived == true)
    }

    @Test
    fun `encrypted backup roundtrip merge and replace work accurately`() = runTest {
        repo.ensureDefaultsSeeded()
        repo.ensureDefaultAccounts(mapOf("acc_cash" to 250000L))
        repo.saveTransaction(
            TransactionEntity("tx_b1", TransactionType.INCOME, 100000L, "acc_cash", title = "Salary")
        )

        val snapshot = repo.createSnapshot()
        val encryptedBytes = BackupManager.encodeBackup(snapshot, "Honey@2026")
        assertTrue(BackupManager.isBackupEncrypted(encryptedBytes))

        val badDecode = BackupManager.decodeBackup(encryptedBytes, "test.hmbak", "WrongPass")
        assertTrue(badDecode.isFailure)

        val okPreview = BackupManager.decodeBackup(encryptedBytes, "test.hmbak", "Honey@2026").getOrThrow()
        assertEquals(1, okPreview.transactionCount)

        // Merge should not create duplicate records
        repo.mergeSnapshot(okPreview.snapshot)
        assertEquals(1, repo.transactions.first().size)

        // Clear then replace should restore everything
        repo.clearAllAppData()
        assertEquals(0, repo.transactions.first().size)
        repo.replaceWithSnapshot(okPreview.snapshot)
        assertEquals(1, repo.transactions.first().size)
    }
}
