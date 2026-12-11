package com.moneymanagement.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CreditCardBillBreakdownTest {

    @Test
    fun calculateCreditCardBillBreakdown_combinesRegularPurchasesAndActiveEmi() {
        val card = CreditCard(
            id = 1L,
            cardName = "HDFC Millennia",
            bankName = "HDFC",
            creditLimit = 100_000.0,
            currentBalance = 2_400.0,
            totalDue = 0.0,
            createdAt = "2026-01-01T00:00:00",
        )
        val emi = RecurringTransaction(
            id = 10L,
            creditCardId = 1L,
            categoryId = null,
            type = Transaction.TYPE_EXPENSE,
            amount = 3_200.0,
            frequency = "monthly",
            scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
            totalInstallments = 18,
            completedInstallments = 0,
            principalAmount = 54_000.0,
            startDate = "2026-01-01",
            nextDueDate = "2026-02-01",
            note = "Laptop EMI",
            blocksCardLimit = true,
            createdAt = "2026-01-01T00:00:00",
        )

        val breakdown = Calculations.calculateCreditCardBillBreakdown(card, listOf(emi))

        assertEquals(2_400.0, breakdown.regularSpendBalance, 0.01)
        assertEquals(3_200.0, breakdown.monthlyEmiTotal, 0.01)
        assertEquals(5_600.0, breakdown.estimatedMonthlyBillTotal, 0.01)
        assertEquals(54_000.0, breakdown.blockedEmiPrincipal, 0.01)
        assertEquals(43_600.0, breakdown.availableLimit, 0.01)
    }
}
