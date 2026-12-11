package com.moneymanagement.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyWrappedCalculatorTest {

    private fun row(
        id: Long,
        type: String,
        amount: Double,
        date: String,
        categoryId: Long? = null,
        categoryName: String? = null,
        note: String? = null,
    ): TransactionRow = TransactionRow(
        txn = Transaction(
            id = id,
            accountId = 1L,
            toAccountId = null,
            categoryId = categoryId,
            type = type,
            amount = amount,
            note = note,
            txnDate = date,
            createdAt = "${date}T10:00:00",
        ),
        accountName = "Bank",
        toAccountName = null,
        categoryName = categoryName,
    )

    @Test
    fun buildMonthlyWrapped_requiresAtLeastThreeTransactions() {
        val summary = MonthlyWrappedCalculator.buildMonthlyWrapped(
            year = 2026,
            month = 2,
            allTransactions = listOf(
                row(1, Transaction.TYPE_INCOME, 1000.0, "2026-02-01"),
                row(2, Transaction.TYPE_EXPENSE, 200.0, "2026-02-02"),
            ),
            categories = emptyList(),
        )
        assertFalse(summary.hasEnoughData)
        assertEquals(2, summary.transactionCount)
    }

    @Test
    fun buildMonthlyWrapped_computesMetricsPersonaCategoriesAndStreak() {
        val categories = listOf(
            Category(id = 10L, name = "Food", type = "expense", monthlyBudget = 500.0, createdAt = "2026-01-01"),
            Category(id = 11L, name = "Rent", type = "expense", monthlyBudget = 1200.0, createdAt = "2026-01-01"),
        )
        val txns = listOf(
            // Previous month (Jan 2026) expense = 1000
            row(1, Transaction.TYPE_EXPENSE, 1000.0, "2026-01-15", categoryId = 10L, categoryName = "Food"),
            // Target month (Feb 2026) income = 5000, expense = 1500 -> savings rate 70% (THE_SAVER)
            row(2, Transaction.TYPE_INCOME, 5000.0, "2026-02-01"),
            row(3, Transaction.TYPE_EXPENSE, 1000.0, "2026-02-02", categoryId = 11L, categoryName = "Rent", note = "Landlord"),
            row(4, Transaction.TYPE_EXPENSE, 300.0, "2026-02-20", categoryId = 10L, categoryName = "Food", note = "Cafe"),
            row(5, Transaction.TYPE_EXPENSE, 200.0, "2026-02-21", categoryId = 10L, categoryName = "Food", note = "Cafe"),
        )

        val summary = MonthlyWrappedCalculator.buildMonthlyWrapped(
            year = 2026,
            month = 2,
            allTransactions = txns,
            categories = categories,
        )

        assertTrue(summary.hasEnoughData)
        assertEquals(5000.0, summary.totalIncome, 0.01)
        assertEquals(1500.0, summary.totalExpense, 0.01)
        assertEquals(3500.0, summary.netSavings, 0.01)
        assertEquals(70.0, summary.savingsRatePct, 0.01)
        assertEquals(50.0, summary.expenseDeltaPct ?: 0.0, 0.01)
        assertEquals(WrappedPersona.THE_SAVER, summary.persona)
        assertEquals("Rent", summary.topCategories.first().name)
        assertEquals("Landlord", summary.topMerchantName)
        // Feb 3..19 inclusive is 17 consecutive no-spend days
        assertEquals(17, summary.longestNoSpendStreakDays)
        assertEquals("Rent", summary.biggestBudgetWin?.categoryName)
        assertEquals(200.0, summary.biggestBudgetWin?.savedUnderBudget ?: 0.0, 0.01)
    }
}
