package com.moneymanagement.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalculationsDebtPayoffTest {

    @Test
    fun testEmptyDebtsReturnsZeroedPlan() {
        val comparison = Calculations.compareDebtPayoffStrategies(
            debts = emptyList(),
            monthlyBudget = 5000.0,
            startDate = LocalDate.of(2026, 1, 1),
        )

        assertEquals(0.0, comparison.totalDebt, 0.001)
        assertEquals(0.0, comparison.totalMinPaymentRequired, 0.001)
        assertEquals(0, comparison.avalanche.totalMonths)
        assertEquals(0, comparison.snowball.totalMonths)
        assertEquals("Debt Free!", comparison.avalanche.debtFreeDate)
        assertEquals(0.0, comparison.avalanche.totalInterestPaid, 0.001)
        assertEquals(0.0, comparison.snowball.totalInterestPaid, 0.001)
    }

    @Test
    fun testSingleDebtPayoffMatchesAcrossStrategies() {
        val debt = DebtSimulationInput(
            id = 1,
            name = "Credit Card A",
            debtType = "credit_card",
            balance = 12000.0,
            interestRateApr = 24.0,
            minPayment = 600.0,
        )

        val comparison = Calculations.compareDebtPayoffStrategies(
            debts = listOf(debt),
            monthlyBudget = 2500.0,
            startDate = LocalDate.of(2026, 1, 1),
        )

        assertEquals(12000.0, comparison.totalDebt, 0.001)
        assertEquals(comparison.avalanche.totalMonths, comparison.snowball.totalMonths)
        assertEquals(comparison.avalanche.totalInterestPaid, comparison.snowball.totalInterestPaid, 0.01)
        assertEquals(0.0, comparison.interestSavingsDifference, 0.01)
        assertTrue(comparison.avalanche.totalMonths > 0)
        assertTrue(comparison.avalanche.totalMonths <= 6) // ₹12k at ₹2.5k/month finishes in ~6 months
    }

    @Test
    fun testAvalancheSavesMoreInterestThanSnowball() {
        // High interest, large balance
        val cardHighApr = DebtSimulationInput(
            id = 1,
            name = "Revolving Credit Card",
            debtType = "credit_card",
            balance = 20000.0,
            interestRateApr = 42.0, // 42% APR
            minPayment = 1000.0,
        )

        // Low interest, small balance
        val loanLowApr = DebtSimulationInput(
            id = 2,
            name = "Personal Loan",
            debtType = "personal_loan",
            balance = 8000.0,
            interestRateApr = 12.0, // 12% APR
            minPayment = 500.0,
        )

        val debts = listOf(cardHighApr, loanLowApr)
        val monthlyBudget = 3000.0 // Min payment sum is 1500, extra accelerator is 1500

        val comparison = Calculations.compareDebtPayoffStrategies(
            debts = debts,
            monthlyBudget = monthlyBudget,
            startDate = LocalDate.of(2026, 1, 1),
        )

        assertEquals(28000.0, comparison.totalDebt, 0.001)
        assertEquals(1500.0, comparison.totalMinPaymentRequired, 0.001)

        // Avalanche targets 42% APR card first, so total interest paid must be less than Snowball
        assertTrue(
            "Avalanche should pay less or equal total interest than Snowball",
            comparison.avalanche.totalInterestPaid <= comparison.snowball.totalInterestPaid,
        )

        assertTrue(
            "Interest savings difference should be positive in favor of Avalanche",
            comparison.interestSavingsDifference >= 0.0,
        )

        assertEquals(DebtPayoffStrategy.AVALANCHE, comparison.recommendedStrategy)
    }

    @Test
    fun testSnowballEliminatesSmallerBalanceDebtFaster() {
        // Large balance, high APR
        val largeDebt = DebtSimulationInput(
            id = 1,
            name = "Big Card",
            debtType = "credit_card",
            balance = 30000.0,
            interestRateApr = 36.0,
            minPayment = 1500.0,
        )

        // Small balance, moderate APR
        val smallDebt = DebtSimulationInput(
            id = 2,
            name = "Small Loan",
            debtType = "personal_loan",
            balance = 5000.0,
            interestRateApr = 14.0,
            minPayment = 400.0,
        )

        val debts = listOf(largeDebt, smallDebt)
        val budget = 3500.0

        val snowballPlan = Calculations.simulateDebtPayoff(
            debts = debts,
            monthlyBudget = budget,
            strategy = DebtPayoffStrategy.SNOWBALL,
            startDate = LocalDate.of(2026, 1, 1),
        )

        val avalanchePlan = Calculations.simulateDebtPayoff(
            debts = debts,
            monthlyBudget = budget,
            strategy = DebtPayoffStrategy.AVALANCHE,
            startDate = LocalDate.of(2026, 1, 1),
        )

        // Find month when smallDebt (id=2) was fully cleared in Snowball
        val snowballSmallClearedMonth = snowballPlan.monthlySchedule.firstOrNull { step ->
            step.payments.any { it.debtId == 2L && it.isPaidOffThisMonth }
        }?.monthNumber ?: Int.MAX_VALUE

        // Find month when smallDebt (id=2) was fully cleared in Avalanche
        val avalancheSmallClearedMonth = avalanchePlan.monthlySchedule.firstOrNull { step ->
            step.payments.any { it.debtId == 2L && it.isPaidOffThisMonth }
        }?.monthNumber ?: Int.MAX_VALUE

        // In Snowball, the small debt receives the accelerator from month 1, so it clears sooner!
        assertTrue(
            "Snowball should clear the smaller debt in fewer or equal months than Avalanche",
            snowballSmallClearedMonth <= avalancheSmallClearedMonth,
        )
        // With ₹5,000 balance and ₹1,600+ accelerator in Snowball, it should clear within ~3 months
        assertTrue("Small debt should clear rapidly in Snowball", snowballSmallClearedMonth <= 3)
    }

    @Test
    fun testZeroAprLoanHandledWithoutDivisionByZeroOrNaN() {
        val zeroAprLoan = DebtSimulationInput(
            id = 1,
            name = "No Cost EMI Loan",
            debtType = "no_cost_emi",
            balance = 10000.0,
            interestRateApr = 0.0,
            minPayment = 1000.0,
        )

        val plan = Calculations.simulateDebtPayoff(
            debts = listOf(zeroAprLoan),
            monthlyBudget = 2000.0,
            strategy = DebtPayoffStrategy.AVALANCHE,
            startDate = LocalDate.of(2026, 1, 1),
        )

        assertEquals(0.0, plan.totalInterestPaid, 0.001)
        assertEquals(10000.0, plan.totalPrincipalPaid, 0.001)
        assertEquals(5, plan.totalMonths) // 10,000 / 2,000 = 5 months
        assertEquals(5, plan.monthlySchedule.size)
    }

    @Test
    fun testAcceleratorRolloverAcceleratesRemainingDebts() {
        val debt1 = DebtSimulationInput(
            id = 1,
            name = "Quick Debt",
            debtType = "loan",
            balance = 2000.0,
            interestRateApr = 10.0,
            minPayment = 500.0,
        )
        val debt2 = DebtSimulationInput(
            id = 2,
            name = "Longer Debt",
            debtType = "credit_card",
            balance = 10000.0,
            interestRateApr = 20.0,
            minPayment = 500.0,
        )

        val plan = Calculations.simulateDebtPayoff(
            debts = listOf(debt1, debt2),
            monthlyBudget = 2000.0, // extra 1000 accelerator
            strategy = DebtPayoffStrategy.SNOWBALL,
            startDate = LocalDate.of(2026, 1, 1),
        )

        // In month 1: debt1 gets 500 min + 1000 accelerator = 1500
        val month1Debt1 = plan.monthlySchedule[0].payments.first { it.debtId == 1L }
        assertTrue(month1Debt1.amountPaid >= 1500.0)

        // In month 2: debt1 clears, remaining funds roll over into debt2
        val month2Debt2 = plan.monthlySchedule[1].payments.first { it.debtId == 2L }
        assertTrue(
            "Debt 2 payment in month 2 should include rolled-over funds",
            month2Debt2.amountPaid > 500.0,
        )
    }

    @Test
    fun testInsufficientBudgetHandlesGracefully() {
        val debt1 = DebtSimulationInput(
            id = 1,
            name = "Card A",
            debtType = "credit_card",
            balance = 10000.0,
            interestRateApr = 24.0,
            minPayment = 1000.0,
        )
        val debt2 = DebtSimulationInput(
            id = 2,
            name = "Card B",
            debtType = "credit_card",
            balance = 10000.0,
            interestRateApr = 24.0,
            minPayment = 1000.0,
        )

        // Total min payment is 2,000, but budget is only 1,000
        val plan = Calculations.simulateDebtPayoff(
            debts = listOf(debt1, debt2),
            monthlyBudget = 1000.0,
            strategy = DebtPayoffStrategy.AVALANCHE,
            startDate = LocalDate.of(2026, 1, 1),
        )

        assertNotNull(plan)
        assertTrue(plan.monthlySchedule.isNotEmpty())
        // In month 1, total paid equals the available monthly budget
        assertEquals(1000.0, plan.monthlySchedule[0].totalPaid, 0.01)
    }

    @Test
    fun testDebtStrategiesProvideUsageAndBenefitDescriptions() {
        for (strategy in DebtPayoffStrategy.entries) {
            assertTrue("${strategy.name} tagline should not be blank", strategy.tagline.isNotBlank())
            assertTrue("${strategy.name} whatItDoes should not be blank", strategy.whatItDoes.isNotBlank())
            assertTrue("${strategy.name} whyUseful should not be blank", strategy.whyUseful.isNotBlank())
        }
    }
}
