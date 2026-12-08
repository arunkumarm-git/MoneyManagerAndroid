package com.moneymanagement.app.data

import com.moneymanagement.app.settings.AppSettings
import java.time.LocalDate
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
        assertEquals(0.0, full.newTotalDue, 0.001)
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

    @Test
    fun emiCalculations_supportNoCostInterestBearingAndProgressTracking() {
        // No-Cost EMI (0% APR): 30,000 / 6 = 5,000
        assertEquals(5_000.0, calculateMonthlyEmiAmount(30_000.0, 0.0, 6), 0.01)

        // Reducing balance EMI: 120,000 @ 12% p.a. for 12 months => ~10,661.85
        assertEquals(10_661.85, calculateMonthlyEmiAmount(120_000.0, 12.0, 12), 0.05)

        // Invalid inputs safely yield 0.0
        assertEquals(0.0, calculateMonthlyEmiAmount(0.0, 12.0, 12), 0.001)
        assertEquals(0.0, calculateMonthlyEmiAmount(12_000.0, 12.0, 0), 0.001)

        val emiSchedule = RecurringTransaction(
            id = 9L,
            accountId = null,
            creditCardId = 1L,
            categoryId = 4L,
            type = "expense",
            amount = 5_000.0,
            frequency = "monthly",
            scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
            totalInstallments = 6,
            completedInstallments = 2,
            principalAmount = 30_000.0,
            interestRateApr = 0.0,
            startDate = "2026-10-05",
            nextDueDate = "2026-12-05",
            note = "Laptop EMI",
            createdAt = "2026-10-05T10:00:00",
        )
        assertTrue(emiSchedule.isEmi)
        assertEquals(4, emiSchedule.remainingInstallments)
        assertEquals(20_000.0, calculateRemainingEmiAmount(emiSchedule), 0.01)
        assertEquals(2f / 6f, calculateEmiProgressFraction(emiSchedule), 0.001f)
    }

    @Test
    fun rankCreditCardsForSpend_prefersHealthyCardAndFlagsOverdueAndHighUtilization() {
        val today = LocalDate.of(2026, 12, 10)
        val healthyCycleCard = CreditCard(
            id = 1L,
            cardName = "Millennia",
            bankName = "HDFC",
            creditLimit = 100_000.0,
            currentBalance = 10_000.0,
            totalDue = 0.0,
            isPaid = true,
            billingCycleDay = 9, // Cycle just reset yesterday -> longest interest-free window
            createdAt = "2026-01-01",
        )
        val nearDueCard = CreditCard(
            id = 2L,
            cardName = "Amazon Pay",
            bankName = "ICICI",
            creditLimit = 100_000.0,
            currentBalance = 12_000.0,
            totalDue = 5_000.0,
            dueDate = "2026-12-12", // Due in 2 days
            isPaid = false,
            billingCycleDay = 25,
            createdAt = "2026-01-01",
        )
        val tightCard = CreditCard(
            id = 3L,
            cardName = "Coral",
            bankName = "ICICI",
            creditLimit = 50_000.0,
            currentBalance = 40_000.0, // Already 80% used
            totalDue = 20_000.0,
            dueDate = "2026-12-08", // Overdue
            isPaid = false,
            createdAt = "2026-01-01",
        )

        val suggestions = Calculations.rankCreditCardsForSpend(
            cards = listOf(tightCard, nearDueCard, healthyCycleCard),
            spendAmount = 5_000.0,
            utilizationThresholdPct = 70,
            today = today,
        )

        assertEquals(3, suggestions.size)
        assertEquals(1L, suggestions.first().card.id)
        assertEquals(CardRecommendationTier.RECOMMENDED, suggestions.first().tier)
        assertEquals(CardRecommendationTier.GOOD, suggestions[1].tier)
        assertEquals(3L, suggestions.last().card.id)
        assertEquals(CardRecommendationTier.AVOID, suggestions.last().tier)
    }

    @Test
    fun blockedEmiPrincipal_reducesAvailableLimitUntilPaidAndRespectsOptOut() {
        val card = CreditCard(
            id = 10L,
            cardName = "Regalia",
            bankName = "HDFC",
            creditLimit = 100_000.0,
            currentBalance = 10_000.0,
            createdAt = "2026-01-01",
        )
        val blockingEmi = RecurringTransaction(
            id = 1L,
            accountId = null,
            creditCardId = 10L,
            categoryId = 2L,
            type = "expense",
            amount = 5_000.0,
            frequency = "monthly",
            scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
            totalInstallments = 6,
            completedInstallments = 2, // 4 remaining * 5,000 = 20,000 blocked
            principalAmount = 30_000.0,
            interestRateApr = 0.0,
            startDate = "2026-10-01",
            nextDueDate = "2027-01-01",
            blocksCardLimit = true,
            isActive = true,
            createdAt = "2026-10-01",
        )
        val nonBlockingEmi = blockingEmi.copy(id = 2L, blocksCardLimit = false)

        val blocked = Calculations.calculateBlockedEmiPrincipal(10L, listOf(blockingEmi, nonBlockingEmi))
        assertEquals(20_000.0, blocked, 0.01)
        assertEquals(30_000.0, Calculations.calculateCardEffectiveUsed(card, listOf(blockingEmi, nonBlockingEmi)), 0.01)
        assertEquals(70_000.0, Calculations.getCreditCardAvailableLimit(card, listOf(blockingEmi, nonBlockingEmi)), 0.01)
    }

    @Test
    fun interestFreeDaysAndEmiScheduleSummary_computeExpectedWindowAndTotals() {
        val today = LocalDate.of(2026, 12, 10)
        val nextStatement = Calculations.nextBillingCycleDate(billingCycleDay = 15, today = today)
        assertEquals(LocalDate.of(2026, 12, 15), nextStatement)
        // 5 days to statement + 20 grace days = 25 days
        assertEquals(25, Calculations.calculateInterestFreeDaysRemaining(15, today))

        val summary = calculateEmiScheduleSummary(
            principal = 24_000.0,
            tenureMonths = 6,
            monthlyAmount = 4_200.0,
            firstDueDate = LocalDate.of(2027, 1, 5),
            completedInstallments = 0,
        )
        assertEquals(25_200.0, summary.totalPayable, 0.01)
        assertEquals(1_200.0, summary.totalInterest, 0.01)
        assertEquals(6, summary.remainingInstallments)
        assertEquals(LocalDate.of(2027, 6, 5), summary.estimatedEndDate)
    }

    @Test
    fun cardPaymentSettlement_deductsBankBalanceWithoutDoubleCountingExpense() {
        val bank = Account(
            id = 1L,
            name = "HDFC Bank",
            type = "bank",
            initialBalance = 50_000.0,
            createdAt = "2026-12-01",
        )
        val cardPurchase = TransactionRow(
            txn = Transaction(
                id = 1L,
                accountId = null,
                toAccountId = null,
                categoryId = 2L,
                creditCardId = 10L,
                type = Transaction.TYPE_EXPENSE,
                amount = 12_000.0,
                note = "Groceries",
                txnDate = "2026-12-05",
                createdAt = "2026-12-05T10:00:00",
            ),
            categoryName = "Groceries",
            accountName = null,
            toAccountName = null,
            creditCardName = "HDFC Millennia",
        )
        val billSettlement = TransactionRow(
            txn = Transaction(
                id = 2L,
                accountId = 1L,
                toAccountId = null,
                categoryId = null,
                creditCardId = 10L,
                type = Transaction.TYPE_CARD_PAYMENT,
                amount = 12_000.0,
                note = "Credit Card Bill",
                txnDate = "2026-12-10",
                createdAt = "2026-12-10T10:00:00",
            ),
            categoryName = null,
            accountName = "HDFC Bank",
            toAccountName = null,
            creditCardName = "HDFC Millennia",
        )

        val txns = listOf(cardPurchase, billSettlement)
        // Bank cash goes down when bill is paid
        assertEquals(38_000.0, Calculations.calculateAccountBalance(bank, txns), 0.01)
        // Period metrics count the 12,000 purchase ONCE, not twice
        val metrics = Calculations.calculatePeriodMetrics(txns, "2026-12-01", "2026-12-31")
        assertEquals(12_000.0, metrics.expense, 0.01)
    }
}
