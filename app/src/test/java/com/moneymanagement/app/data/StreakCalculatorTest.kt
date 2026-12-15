package com.moneymanagement.app.data

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalculatorTest {

    private fun txnRow(id: Long, type: String, date: String): TransactionRow =
        TransactionRow(
            txn = Transaction(
                id = id,
                accountId = 1L,
                toAccountId = null,
                categoryId = 1L,
                type = type,
                amount = 250.0,
                note = null,
                txnDate = date,
                createdAt = "${date}T10:00:00",
            ),
            categoryName = "Food",
            accountName = "Bank",
            toAccountName = null,
        )

    @Test
    fun computeMomentum_countsCombinedTransactionsAndNoSpendCheckIns() {
        val today = LocalDate.of(2026, 12, 13)
        val txns = listOf(
            txnRow(1L, Transaction.TYPE_EXPENSE, "2026-12-10"),
            txnRow(2L, Transaction.TYPE_EXPENSE, "2026-12-12"),
            txnRow(3L, Transaction.TYPE_TRANSFER, "2026-12-09"), // ignored
        )
        val checkIns = setOf("2026-12-11", "2026-12-13")

        val summary = StreakCalculator.computeMomentum(
            transactions = txns,
            noSpendCheckInDates = checkIns,
            today = today,
            locale = Locale.US,
        )

        assertEquals(4, summary.currentStreakDays)
        assertEquals(4, summary.longestStreakDays)
        assertEquals(4, summary.weeklyTrackedDays)
        assertTrue(summary.checkedInToday)
        assertFalse(summary.hasTransactionToday)
        assertFalse(summary.canCheckInNoSpendToday)
        assertEquals(7, summary.weeklyDays.size)
        assertTrue(summary.weeklyDays.last().isToday)
    }

    @Test
    fun computeMomentum_preservesYesterdayStreakAndAllowsNoSpendCheckInWhenIncomeLogged() {
        val today = LocalDate.of(2026, 12, 13)
        val txns = listOf(
            txnRow(1L, Transaction.TYPE_EXPENSE, "2026-12-11"),
            txnRow(2L, Transaction.TYPE_EXPENSE, "2026-12-12"),
            txnRow(3L, Transaction.TYPE_INCOME, "2026-12-13"), // income only -> no expense today
        )

        val summary = StreakCalculator.computeMomentum(
            transactions = txns,
            noSpendCheckInDates = emptySet(),
            today = today,
            locale = Locale.US,
        )

        assertEquals(3, summary.currentStreakDays)
        assertTrue(summary.hasTransactionToday)
        assertTrue(summary.canCheckInNoSpendToday)
    }

    @Test
    fun computeMomentum_keepsYesterdayStreakAliveBeforeTodayAction() {
        val today = LocalDate.of(2026, 12, 13)
        val txns = listOf(
            txnRow(1L, Transaction.TYPE_EXPENSE, "2026-12-11"),
            txnRow(2L, Transaction.TYPE_EXPENSE, "2026-12-12"),
        )

        val summary = StreakCalculator.computeMomentum(
            transactions = txns,
            noSpendCheckInDates = emptySet(),
            today = today,
            locale = Locale.US,
        )

        assertEquals(2, summary.currentStreakDays)
        assertFalse(summary.hasTransactionToday)
        assertFalse(summary.hasExpenseToday)
        assertTrue(summary.canCheckInNoSpendToday)
    }

    @Test
    fun computeMomentum_clearsNoSpendCheckInWhenExpenseExistsSameDay() {
        val today = LocalDate.of(2026, 12, 13)
        val txns = listOf(
            txnRow(1L, Transaction.TYPE_EXPENSE, "2026-12-12"),
            txnRow(2L, Transaction.TYPE_EXPENSE, "2026-12-13"),
        )

        val summary = StreakCalculator.computeMomentum(
            transactions = txns,
            noSpendCheckInDates = setOf("2026-12-13"),
            today = today,
            locale = Locale.US,
        )

        assertEquals(2, summary.currentStreakDays)
        assertTrue(summary.hasTransactionToday)
        assertTrue(summary.hasExpenseToday)
        assertFalse(summary.checkedInToday)
        assertFalse(summary.canCheckInNoSpendToday)
        assertFalse(summary.weeklyDays.last().isNoSpendCheckIn)
    }

    @Test
    fun computeGoalMilestones_tracksCheckpointsAndNearFinishState() {
        val quarter = StreakCalculator.computeGoalMilestones(currentAmount = 2000.0, targetAmount = 10000.0)
        assertEquals(20, quarter.percentage)
        assertEquals(25, quarter.nextMilestonePct)
        assertEquals(500.0, quarter.amountToNextMilestone, 0.01)
        assertFalse(quarter.isNearFinish)
        assertFalse(quarter.isComplete)

        val near = StreakCalculator.computeGoalMilestones(currentAmount = 8000.0, targetAmount = 10000.0)
        assertEquals(80, near.percentage)
        assertEquals(100, near.nextMilestonePct)
        assertEquals(2000.0, near.amountToFinish, 0.01)
        assertTrue(near.isNearFinish)
        assertFalse(near.isComplete)

        val done = StreakCalculator.computeGoalMilestones(currentAmount = 10500.0, targetAmount = 10000.0)
        assertEquals(100, done.percentage)
        assertNull(done.nextMilestonePct)
        assertEquals(0.0, done.amountToFinish, 0.01)
        assertTrue(done.isComplete)
        assertFalse(done.isNearFinish)
    }

    @Test
    fun computeEmergencyMilestones_identifiesNextMonthCheckpointAndShortfall() {
        val milestone = StreakCalculator.computeEmergencyMilestones(
            totalSaved = 45_000.0,
            monthlyBaseline = 20_000.0,
            targetMonths = 6,
        )
        assertEquals(listOf(1, 3, 6), milestone.milestoneMonths)
        assertEquals(3, milestone.nextMonthMilestone)
        assertEquals(15_000.0, milestone.amountToNextMonth, 0.01)

        val complete = StreakCalculator.computeEmergencyMilestones(
            totalSaved = 120_000.0,
            monthlyBaseline = 20_000.0,
            targetMonths = 6,
        )
        assertNull(complete.nextMonthMilestone)
        assertEquals(0.0, complete.amountToNextMonth, 0.01)
    }
}
