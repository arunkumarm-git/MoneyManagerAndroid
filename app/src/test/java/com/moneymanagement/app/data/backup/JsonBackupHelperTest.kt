package com.moneymanagement.app.data.backup

import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.Debt
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.SavingsGoal
import com.moneymanagement.app.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupHelperTest {

    @Test
    fun exportAndParseV5RoundTripsCreditCardsNullableAccountAndFullEntities() {
        val accounts = listOf(
            Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 50_000.0, createdAt = "2026-12-01T10:00:00"),
        )
        val categories = listOf(
            Category(id = 2L, name = "Shopping", type = "expense", monthlyBudget = 15_000.0, createdAt = "2026-12-01T10:00:00"),
        )
        val creditCards = listOf(
            CreditCard(
                id = 7L,
                cardName = "Tata neu",
                bankName = "HDFC",
                lastFourDigits = "8378",
                creditLimit = 150_000.0,
                currentBalance = 54_023.0,
                totalDue = 12_000.0,
                minDue = 600.0,
                dueDate = "2026-12-25",
                isPaid = false,
                billingCycleDay = 12,
                colorHex = "#7C3AED",
                linkedAccountId = 1L,
                createdAt = "2026-12-01T10:00:00",
            ),
        )
        val transactions = listOf(
            Transaction(
                id = 10L,
                accountId = null,
                toAccountId = null,
                categoryId = 2L,
                creditCardId = 7L,
                type = "expense",
                amount = 2_499.0,
                note = "Amazon order",
                txnDate = "2026-12-06",
                createdAt = "2026-12-06T11:00:00",
                tags = "Credit Card",
            ),
        )
        val debts = listOf(
            Debt(
                id = 3L,
                name = "Tata neu",
                debtType = "credit_card",
                balance = 54_023.0,
                interestRateApr = 42.0,
                minPayment = 600.0,
                linkedCreditCardId = 7L,
                colorHex = "#EF4444",
                createdAt = "2026-12-01T10:00:00",
                updatedAt = "2026-12-06T10:00:00",
            ),
        )
        val recurring = listOf(
            RecurringTransaction(
                id = 4L,
                accountId = 1L,
                toAccountId = null,
                categoryId = 2L,
                type = "expense",
                amount = 649.0,
                frequency = "monthly",
                startDate = "2026-12-01",
                nextDueDate = "2027-01-01",
                note = "Streaming",
                autoApply = true,
                isActive = true,
                createdAt = "2026-12-01T10:00:00",
            ),
            RecurringTransaction(
                id = 5L,
                accountId = null,
                toAccountId = null,
                creditCardId = 7L,
                categoryId = 2L,
                type = "expense",
                amount = 4_250.0,
                frequency = "monthly",
                scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
                totalInstallments = 12,
                completedInstallments = 4,
                principalAmount = 48_000.0,
                interestRateApr = 12.0,
                startDate = "2026-08-15",
                nextDueDate = "2026-12-15",
                note = "Laptop EMI",
                autoApply = true,
                isActive = true,
                blocksCardLimit = true,
                createdAt = "2026-08-15T10:00:00",
            ),
        )
        val goals = listOf(
            SavingsGoal(
                id = 5L,
                name = "Emergency Vacation",
                targetAmount = 100_000.0,
                currentAmount = 25_000.0,
                targetDate = "2027-06-01",
                colorHex = "#3B82F6",
                createdAt = "2026-12-01T10:00:00",
            ),
        )

        val json = JsonBackupHelper.exportToJson(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            creditCards = creditCards,
            debts = debts,
            recurringTransactions = recurring,
            savingsGoals = goals,
        )
        val parsed = JsonBackupHelper.parseFromJson(json)

        assertEquals(5, parsed.version)
        assertEquals(1, parsed.creditCards.size)
        val restoredCard = parsed.creditCards[0]
        assertEquals("Tata neu", restoredCard.cardName)
        assertEquals("HDFC", restoredCard.bankName)
        assertEquals("8378", restoredCard.lastFourDigits)
        assertEquals(150_000.0, restoredCard.creditLimit, 0.001)
        assertEquals(54_023.0, restoredCard.currentBalance, 0.001)
        assertEquals(12_000.0, restoredCard.totalDue, 0.001)
        assertEquals(600.0, restoredCard.minDue, 0.001)
        assertEquals("2026-12-25", restoredCard.dueDate)
        assertFalse(restoredCard.isPaid)
        assertEquals(12, restoredCard.billingCycleDay)
        assertEquals(1L, restoredCard.linkedAccountId)

        assertEquals(1, parsed.transactions.size)
        val restoredTxn = parsed.transactions[0]
        assertNull(restoredTxn.accountId)
        assertEquals(7L, restoredTxn.creditCardId)
        assertEquals("Credit Card", restoredTxn.tags)

        assertEquals(1, parsed.debts.size)
        assertEquals(7L, parsed.debts[0].linkedCreditCardId)
        assertEquals(2, parsed.recurringTransactions.size)
        val restoredStandard = parsed.recurringTransactions[0]
        assertEquals(1L, restoredStandard.accountId)
        assertNull(restoredStandard.creditCardId)
        assertEquals(RecurringTransaction.SCHEDULE_KIND_STANDARD, restoredStandard.scheduleKind)
        assertFalse(restoredStandard.blocksCardLimit)
        val restoredEmi = parsed.recurringTransactions[1]
        assertNull(restoredEmi.accountId)
        assertEquals(7L, restoredEmi.creditCardId)
        assertEquals(RecurringTransaction.SCHEDULE_KIND_EMI, restoredEmi.scheduleKind)
        assertEquals(12, restoredEmi.totalInstallments)
        assertEquals(4, restoredEmi.completedInstallments)
        assertEquals(48_000.0, restoredEmi.principalAmount ?: 0.0, 0.001)
        assertEquals(12.0, restoredEmi.interestRateApr ?: 0.0, 0.001)
        assertTrue(restoredEmi.blocksCardLimit)
        assertEquals(1, parsed.savingsGoals.size)
    }

    @Test
    fun parseLegacyV4BackupWithoutCreditCardsRemainsCompatible() {
        val legacyJson = """
            {
              "version": 4,
              "exportedAt": "2026-10-01T10:00:00",
              "accounts": [
                { "id": 1, "name": "Bank Account", "type": "bank", "initialBalance": 10000.0, "createdAt": "2026-10-01T10:00:00" }
              ],
              "categories": [
                { "id": 1, "name": "Food", "type": "expense", "monthlyBudget": null, "createdAt": "2026-10-01T10:00:00" }
              ],
              "transactions": [
                { "id": 1, "accountId": 1, "toAccountId": null, "categoryId": 1, "type": "expense", "amount": 250.0, "note": "Lunch", "txnDate": "2026-10-01", "createdAt": "2026-10-01T12:00:00" }
              ]
            }
        """.trimIndent()

        val parsed = JsonBackupHelper.parseFromJson(legacyJson)
        assertEquals(4, parsed.version)
        assertTrue(parsed.creditCards.isEmpty())
        assertTrue(parsed.debts.isEmpty())
        assertTrue(parsed.recurringTransactions.isEmpty())
        assertTrue(parsed.savingsGoals.isEmpty())
        assertEquals(1, parsed.transactions.size)
        assertEquals(1L, parsed.transactions[0].accountId)
        assertNull(parsed.transactions[0].creditCardId)
    }
}
