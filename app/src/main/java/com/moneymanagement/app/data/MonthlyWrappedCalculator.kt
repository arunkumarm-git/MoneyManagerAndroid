package com.moneymanagement.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

enum class WrappedPersona {
    THE_SAVER,
    STREAK_MASTER,
    WEEKEND_SPENDER,
    STEADY_TRACKER,
}

data class WrappedCategoryShare(
    val name: String,
    val amount: Double,
    val percentage: Double,
)

data class WrappedDaySpend(
    val date: String,
    val amount: Double,
)

data class WrappedBudgetWin(
    val categoryName: String,
    val savedUnderBudget: Double,
)

data class MonthlyWrappedSummary(
    val year: Int,
    val month: Int,
    val hasEnoughData: Boolean,
    val transactionCount: Int,
    val activeSpendDays: Int,
    val totalIncome: Double,
    val totalExpense: Double,
    val netSavings: Double,
    val savingsRatePct: Double,
    val expenseDeltaPct: Double?,
    val incomeDeltaPct: Double?,
    val persona: WrappedPersona,
    val topCategories: List<WrappedCategoryShare>,
    val topMerchantName: String?,
    val topMerchantAmount: Double,
    val topMerchantCount: Int,
    val peakDayOfWeek: String?,
    val peakDayOfWeekAmount: Double,
    val biggestSpendDay: WrappedDaySpend?,
    val longestNoSpendStreakDays: Int,
    val biggestBudgetWin: WrappedBudgetWin?,
)

object MonthlyWrappedCalculator {

    private const val MIN_TRANSACTIONS_FOR_WRAPPED = 3

    fun buildMonthlyWrapped(
        year: Int,
        month: Int,
        allTransactions: List<TransactionRow>,
        categories: List<Category>,
    ): MonthlyWrappedSummary {
        val ym = YearMonth.of(year, month)
        val monthPrefix = "%04d-%02d".format(year, month)
        val prevYm = ym.minusMonths(1)
        val prevPrefix = "%04d-%02d".format(prevYm.year, prevYm.monthValue)

        val monthTxns = allTransactions.filter { it.txn.txnDate.startsWith(monthPrefix) }
        val prevTxns = allTransactions.filter { it.txn.txnDate.startsWith(prevPrefix) }

        val nonTransferTxns = monthTxns.filter {
            !it.txn.type.equals(Transaction.TYPE_TRANSFER, ignoreCase = true) &&
                !it.txn.isCardBillSettlement
        }
        val prevNonTransferTxns = prevTxns.filter {
            !it.txn.type.equals(Transaction.TYPE_TRANSFER, ignoreCase = true) &&
                !it.txn.isCardBillSettlement
        }

        val totalIncome = nonTransferTxns
            .filter { it.txn.type.equals(Transaction.TYPE_INCOME, ignoreCase = true) }
            .sumOf { it.txn.amount }
        val expenseTxns = nonTransferTxns
            .filter { it.txn.type.equals(Transaction.TYPE_EXPENSE, ignoreCase = true) }
        val totalExpense = expenseTxns.sumOf { it.txn.amount }

        val prevIncome = prevNonTransferTxns
            .filter { it.txn.type.equals(Transaction.TYPE_INCOME, ignoreCase = true) }
            .sumOf { it.txn.amount }
        val prevExpense = prevNonTransferTxns
            .filter { it.txn.type.equals(Transaction.TYPE_EXPENSE, ignoreCase = true) }
            .sumOf { it.txn.amount }

        val netSavings = totalIncome - totalExpense
        val savingsRatePct = if (totalIncome > 0.0) {
            ((netSavings / totalIncome) * 100.0).coerceIn(-999.0, 100.0)
        } else {
            0.0
        }

        val expenseDeltaPct = if (prevExpense > 0.0) {
            ((totalExpense - prevExpense) / prevExpense) * 100.0
        } else null
        val incomeDeltaPct = if (prevIncome > 0.0) {
            ((totalIncome - prevIncome) / prevIncome) * 100.0
        } else null

        val spendByDate = expenseTxns.groupBy { it.txn.txnDate }
            .mapValues { (_, list) -> list.sumOf { it.txn.amount } }
        val activeSpendDays = spendByDate.keys.size

        // Top 3 categories
        val categoryById = categories.associateBy { it.id }
        val topCategories = expenseTxns
            .groupBy { it.txn.categoryId }
            .map { (catId, list) ->
                val amt = list.sumOf { it.txn.amount }
                val pct = if (totalExpense > 0.0) (amt / totalExpense) * 100.0 else 0.0
                val name = catId?.let { categoryById[it]?.name } ?: "Other"
                WrappedCategoryShare(name = name, amount = amt, percentage = pct)
            }
            .sortedByDescending { it.amount }
            .take(3)

        // Top merchant / note
        val merchantGroup = expenseTxns
            .mapNotNull { row ->
                val label = row.txn.note?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                label to row.txn.amount
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.sum() to amounts.size }
            .maxByOrNull { it.value.first }

        // Peak day of week
        val dowSpend = expenseTxns.mapNotNull { row ->
            val d = runCatching { LocalDate.parse(row.txn.txnDate) }.getOrNull() ?: return@mapNotNull null
            d.dayOfWeek to row.txn.amount
        }.groupBy({ it.first }, { it.second })
            .mapValues { (_, list) -> list.sum() }

        val peakDowEntry = dowSpend.maxByOrNull { it.value }
        val peakDayOfWeek = peakDowEntry?.key?.getDisplayName(TextStyle.FULL, Locale.getDefault())
        val peakDayOfWeekAmount = peakDowEntry?.value ?: 0.0

        val biggestDayEntry = spendByDate.maxByOrNull { it.value }
        val biggestSpendDay = biggestDayEntry?.let { WrappedDaySpend(it.key, it.value) }

        // Longest no-spend streak within the month (up to today if current month)
        val today = LocalDate.now()
        val lastDayToCheck = if (ym == YearMonth.from(today)) today.dayOfMonth else ym.lengthOfMonth()
        var currentStreak = 0
        var longestStreak = 0
        for (day in 1..lastDayToCheck) {
            val dateStr = ym.atDay(day).toString()
            if (!spendByDate.containsKey(dateStr)) {
                currentStreak++
                if (currentStreak > longestStreak) longestStreak = currentStreak
            } else {
                currentStreak = 0
            }
        }

        // Biggest budget win (category with budget > 0 and highest remaining amount)
        val spentByCategory = expenseTxns.groupBy { it.txn.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.txn.amount } }
        val biggestBudgetWin = categories
            .filter { it.type.equals(Transaction.TYPE_EXPENSE, ignoreCase = true) && (it.monthlyBudget ?: 0.0) > 0.0 }
            .mapNotNull { cat ->
                val budget = cat.monthlyBudget ?: return@mapNotNull null
                val spent = spentByCategory[cat.id] ?: 0.0
                val saved = budget - spent
                if (saved > 0.0) WrappedBudgetWin(cat.name, saved) else null
            }
            .maxByOrNull { it.savedUnderBudget }

        // Weekend share for persona
        val weekendSpend = (dowSpend[DayOfWeek.SATURDAY] ?: 0.0) + (dowSpend[DayOfWeek.SUNDAY] ?: 0.0)
        val weekendShare = if (totalExpense > 0.0) weekendSpend / totalExpense else 0.0

        val persona = when {
            totalIncome > 0.0 && savingsRatePct >= 30.0 -> WrappedPersona.THE_SAVER
            longestStreak >= 7 -> WrappedPersona.STREAK_MASTER
            weekendShare >= 0.45 -> WrappedPersona.WEEKEND_SPENDER
            else -> WrappedPersona.STEADY_TRACKER
        }

        return MonthlyWrappedSummary(
            year = year,
            month = month,
            hasEnoughData = monthTxns.size >= MIN_TRANSACTIONS_FOR_WRAPPED,
            transactionCount = monthTxns.size,
            activeSpendDays = activeSpendDays,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netSavings = netSavings,
            savingsRatePct = savingsRatePct,
            expenseDeltaPct = expenseDeltaPct,
            incomeDeltaPct = incomeDeltaPct,
            persona = persona,
            topCategories = topCategories,
            topMerchantName = merchantGroup?.key,
            topMerchantAmount = merchantGroup?.value?.first ?: 0.0,
            topMerchantCount = merchantGroup?.value?.second ?: 0,
            peakDayOfWeek = peakDayOfWeek,
            peakDayOfWeekAmount = peakDayOfWeekAmount,
            biggestSpendDay = biggestSpendDay,
            longestNoSpendStreakDays = longestStreak,
            biggestBudgetWin = biggestBudgetWin,
        )
    }
}
