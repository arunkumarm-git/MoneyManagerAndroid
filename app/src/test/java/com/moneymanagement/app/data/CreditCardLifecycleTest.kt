package com.moneymanagement.app.data

import com.moneymanagement.app.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCardLifecycleTest {

    @Test
    fun consecutivePurchasesEditDeleteUndoComputeExactDeltas() {
        // First & second purchase on card 1 both add their full amounts
        val firstPurchaseDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = null,
            newType = "expense",
            newAmount = 1_200.0,
            newCreditCardId = 1L,
        )
        val secondPurchaseDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = null,
            newType = "expense",
            newAmount = 800.0,
            newCreditCardId = 1L,
        )
        assertEquals(mapOf(1L to 1_200.0), firstPurchaseDelta)
        assertEquals(mapOf(1L to 800.0), secondPurchaseDelta)

        // Editing amount updates net delta instead of double-counting
        val existingOnCard1 = Transaction(
            id = 10L,
            accountId = null,
            toAccountId = null,
            categoryId = 3L,
            creditCardId = 1L,
            type = "expense",
            amount = 1_200.0,
            note = "Purchase 1",
            txnDate = "2026-12-06",
            createdAt = "2026-12-06T12:00:00",
        )
        val editIncreaseDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = existingOnCard1,
            newType = "expense",
            newAmount = 1_500.0,
            newCreditCardId = 1L,
        )
        assertEquals(mapOf(1L to 300.0), editIncreaseDelta)

        // Switching purchase from card 1 to card 2 transfers balance between cards
        val switchCardDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = existingOnCard1,
            newType = "expense",
            newAmount = 1_200.0,
            newCreditCardId = 2L,
        )
        assertEquals(mapOf(1L to -1_200.0, 2L to 1_200.0), switchCardDelta)

        // Moving purchase from card 1 to bank account removes charge from card 1
        val moveToBankDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = existingOnCard1,
            newType = "expense",
            newAmount = 1_200.0,
            newCreditCardId = null,
        )
        assertEquals(mapOf(1L to -1_200.0), moveToBankDelta)

        // Deleting a card purchase reverses its charge so Undo produces zero net drift
        val deleteDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = existingOnCard1,
            newType = "expense",
            newAmount = 0.0,
            newCreditCardId = null,
        )
        val undoDelta = Calculations.creditCardBalanceDeltas(
            oldTxn = null,
            newType = existingOnCard1.type,
            newAmount = existingOnCard1.amount,
            newCreditCardId = existingOnCard1.creditCardId,
        )
        assertEquals(mapOf(1L to -1_200.0), deleteDelta)
        assertEquals(0.0, (deleteDelta[1L] ?: 0.0) + (undoDelta[1L] ?: 0.0), 1e-6)
    }

    @Test
    fun billPaymentUpdatesCurrentUsedAndTotalDueCorrectly() {
        val cardWithStatement = CreditCard(
            id = 1L,
            cardName = "Tata neu",
            bankName = "HDFC",
            lastFourDigits = "8378",
            creditLimit = 150_000.0,
            currentBalance = 54_023.0,
            totalDue = 40_000.0,
            minDue = 2_000.0,
            dueDate = "2026-12-25",
            isPaid = false,
            createdAt = "2026-12-01T10:00:00",
        )

        val partial = Calculations.applyCreditCardBillPayment(cardWithStatement, 15_000.0)
        assertEquals(39_023.0, partial.newCurrentBalance, 0.001)
        assertEquals(25_000.0, partial.newTotalDue, 0.001)
        assertFalse(partial.newIsPaid)

        val full = Calculations.applyCreditCardBillPayment(cardWithStatement, 40_000.0)
        assertEquals(14_023.0, full.newCurrentBalance, 0.001)
        assertEquals(40_000.0, full.newTotalDue, 0.001)
        assertTrue(full.newIsPaid)

        val cardWithoutStatementDue = cardWithStatement.copy(totalDue = 0.0, minDue = 0.0)
        val directPayDown = Calculations.applyCreditCardBillPayment(cardWithoutStatementDue, 10_000.0)
        assertEquals(44_023.0, directPayDown.newCurrentBalance, 0.001)
        assertEquals(0.0, directPayDown.newTotalDue, 0.001)
        assertFalse(directPayDown.newIsPaid)
    }

    @Test
    fun stickyLastUsedCreditCardPersistsForRepeatPurchases() {
        AppSettings.recordLastTransactionPaymentMethod("account", null)
        assertEquals("account", AppSettings.lastTransactionPaySource.value)
        assertNull(AppSettings.lastUsedCreditCardId.value)

        AppSettings.recordLastTransactionPaymentMethod("card", 7L)
        assertEquals("card", AppSettings.lastTransactionPaySource.value)
        assertEquals(7L, AppSettings.lastUsedCreditCardId.value)

        AppSettings.recordLastTransactionPaymentMethod("account", null)
        assertEquals("account", AppSettings.lastTransactionPaySource.value)
        assertEquals(7L, AppSettings.lastUsedCreditCardId.value)
    }

    @Test
    fun utilizationThresholdsRespectConfiguredPreferenceAcrossLimits() {
        val cardAt35Pct = CreditCard(
            id = 2L,
            cardName = "Regalia",
            bankName = "HDFC",
            lastFourDigits = "4321",
            creditLimit = 100_000.0,
            currentBalance = 35_000.0,
            totalDue = 0.0,
            minDue = 0.0,
            dueDate = null,
            isPaid = false,
            createdAt = "2026-12-01T10:00:00",
        )

        val riskAt30 = Calculations.evaluateCreditCardRisk(cardAt35Pct, emptyList(), emptyList(), utilizationThresholdPct = 30)
        assertTrue(riskAt30.isHighUtilization)
        assertFalse(riskAt30.isOverLimit)

        val riskAt50 = Calculations.evaluateCreditCardRisk(cardAt35Pct, emptyList(), emptyList(), utilizationThresholdPct = 50)
        assertFalse(riskAt50.isHighUtilization)

        // Adding 10,000 more reaches 45%: under 50% is SAFE, under 40% is HIGH_UTILIZATION
        val checkAt50 = Calculations.checkDebitVersusCardLimit(cardAt35Pct, 10_000.0, utilizationThresholdPct = 50)
        assertEquals(CreditLimitCheckStatus.SAFE, checkAt50.status)

        val checkAt30 = Calculations.checkDebitVersusCardLimit(cardAt35Pct, 10_000.0, utilizationThresholdPct = 30)
        assertEquals(CreditLimitCheckStatus.HIGH_UTILIZATION, checkAt30.status)

        // Adding 70,000 reaches 105%: EXCEEDS_AVAILABLE_LIMIT regardless of threshold
        val checkOverLimit = Calculations.checkDebitVersusCardLimit(cardAt35Pct, 70_000.0, utilizationThresholdPct = 90)
        assertEquals(CreditLimitCheckStatus.EXCEEDS_AVAILABLE_LIMIT, checkOverLimit.status)
    }
}
