package com.moneymanagement.app.data

import com.moneymanagement.app.R
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.UiText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class TimeRangePreset(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    LAST_3_MONTHS("Last 3 Months"),
    LAST_6_MONTHS("Last 6 Months"),
    THIS_YEAR("This Year (YTD)"),
    ALL_TIME("All Time"),
    CUSTOM("Custom Range");

    val displayName: String get() = label
}

data class MonthPoint(val year: Int, val month: Int, val income: Double, val expense: Double)
data class TrendPoint(val label: String, val income: Double, val expense: Double, val net: Double)
data class CategoryTotal(
    val categoryId: Long,
    val name: String,
    val total: Double,
    val percentage: Double = 0.0,
    val count: Int = 0,
)
data class BudgetStatusRow(val id: Long, val name: String, val budget: Double?, val spent: Double, val remaining: Double?)

val Category.budget: Double? get() = monthlyBudget

data class PeriodMetrics(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val totalTransfers: Double = 0.0,
    val netSavings: Double = 0.0,
    val savingsRate: Double = 0.0,
    val dailyAverageSpend: Double = 0.0,
    val transactionCount: Int = 0,
    val averageTransactionSize: Double = 0.0,
    val largestExpense: Double = 0.0,
    val daysCount: Int = 0,
) {
    val income: Double get() = totalIncome
    val expense: Double get() = totalExpense
    val transfers: Double get() = totalTransfers
    val savingsRatePct: Double get() = savingsRate
    val averageTransactionAmount: Double get() = averageTransactionSize
}

data class SmartInsight(
    val id: String,
    val iconType: String,
    val title: String,
    val description: String,
    val highlightText: String,
    val isPositive: Boolean? = null,
    val titleUi: UiText = UiText.Plain(title),
    val descriptionUi: UiText = UiText.Plain(description),
    val highlightUi: UiText = UiText.Plain(highlightText),
) {
    enum class InsightType { POSITIVE, WARNING, NEUTRAL }

    val type: InsightType
        get() = when (isPositive) {
            true -> InsightType.POSITIVE
            false -> InsightType.WARNING
            null -> InsightType.NEUTRAL
        }

    val icon: String
        get() = when (iconType) {
            "trend_down" -> "📉"
            "trend_up" -> "📈"
            "pie" -> "📊"
            "store" -> "🏪"
            "calendar" -> "📅"
            "savings" -> "💰"
            else -> "💡"
        }
}

data class MerchantSpend(
    val merchant: String,
    val totalAmount: Double,
    val count: Int,
    val percentage: Double,
    val merchantUi: UiText = UiText.Plain(merchant),
) {
    val merchantName: String get() = merchant
}

data class DayOfWeekSpend(
    val dayOfWeek: DayOfWeek,
    val dayName: String,
    val totalAmount: Double,
    val averageAmount: Double,
    val count: Int,
)

data class AccountSpendShare(
    val accountId: Long,
    val accountName: String,
    val accountType: String,
    val expenseAmount: Double,
    val incomeAmount: Double,
    val expensePercentage: Double,
)

/**
 * Pure, in-memory ports of financial queries and analytical calculations.
 * Transaction dates are stored as ISO "yyyy-MM-dd" strings, which sort/compare correctly
 * as plain strings for fast range checks.
 */
object Calculations {

    fun calculateAccountBalance(account: Account, txns: List<Transaction>): Double {
        var balance = account.initialBalance
        for (t in txns) {
            val absAmount = kotlin.math.abs(t.amount)
            when {
                t.accountId == account.id && t.type == "income" -> balance += absAmount
                t.accountId == account.id && (t.type == "expense" || t.type == Transaction.TYPE_CARD_PAYMENT) -> balance -= absAmount
                t.accountId == account.id && t.type == "transfer" -> balance -= absAmount
                t.toAccountId == account.id && t.type == "transfer" -> balance += absAmount
            }
        }
        return balance
    }

    fun accountBalance(account: Account, txns: List<TransactionRow>): Double {
        return calculateAccountBalance(account, txns.map { it.txn })
    }

    fun totalBalance(accounts: List<Account>, txns: List<TransactionRow>): Double =
        accounts.sumOf { accountBalance(it, txns) }

    fun monthRange(year: Int, month: Int): Pair<String, String> {
        val start = "%04d-%02d-01".format(year, month)
        val lastDay = YearMonth.of(year, month).lengthOfMonth()
        val end = "%04d-%02d-%02d".format(year, month, lastDay)
        return start to end
    }

    fun getDateRangeForPreset(
        preset: TimeRangePreset,
        viewYear: Int = LocalDate.now().year,
        viewMonth: Int = LocalDate.now().monthValue,
        customStart: String? = null,
        customEnd: String? = null,
    ): Pair<String, String> {
        val today = LocalDate.now()
        return when (preset) {
            TimeRangePreset.THIS_MONTH -> monthRange(viewYear, viewMonth)
            TimeRangePreset.LAST_30_DAYS -> {
                val start = today.minusDays(29).toString()
                val end = today.toString()
                start to end
            }
            TimeRangePreset.LAST_3_MONTHS -> {
                val start = today.minusMonths(3).plusDays(1).toString()
                val end = today.toString()
                start to end
            }
            TimeRangePreset.LAST_6_MONTHS -> {
                val start = today.minusMonths(6).plusDays(1).toString()
                val end = today.toString()
                start to end
            }
            TimeRangePreset.THIS_YEAR -> {
                val start = "${today.year}-01-01"
                val end = today.toString()
                start to end
            }
            TimeRangePreset.ALL_TIME -> "1970-01-01" to "2099-12-31"
            TimeRangePreset.CUSTOM -> {
                val s = customStart ?: today.minusDays(30).toString()
                val e = customEnd ?: today.toString()
                if (s <= e) s to e else e to s
            }
        }
    }

    fun getPrecedingDateRange(startDate: String, endDate: String): Pair<String, String> {
        val s = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: LocalDate.now()
        val e = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
        val days = (ChronoUnit.DAYS.between(s, e) + 1).coerceAtLeast(1)
        val prevEnd = s.minusDays(1)
        val prevStart = prevEnd.minusDays(days - 1)
        return prevStart.toString() to prevEnd.toString()
    }

    fun calculatePeriodMetrics(
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
    ): PeriodMetrics {
        var income = 0.0
        var expense = 0.0
        var transfers = 0.0
        var count = 0
        var maxExpense = 0.0

        for (row in txns) {
            val t = row.txn
            val date = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (date < startDate || date > endDate) continue
            if (t.type == Transaction.TYPE_CARD_PAYMENT) continue

            count++
            val absAmount = kotlin.math.abs(t.amount)
            when (t.type) {
                "income" -> income += absAmount
                "expense" -> {
                    expense += absAmount
                    if (absAmount > maxExpense) maxExpense = absAmount
                }
                "transfer" -> transfers += absAmount
            }
        }

        val netSavings = income - expense
        val savingsRate = if (income > 0.0) ((netSavings / income) * 100.0).coerceIn(-100.0, 100.0) else if (expense > 0.0) -100.0 else 0.0

        val sDate = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: LocalDate.now()
        val eDate = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
        val days = (ChronoUnit.DAYS.between(sDate, eDate) + 1).coerceAtLeast(1).toInt()
        val dailyAvg = expense / days
        val avgTxn = if (count > 0) (income + expense + transfers) / count else 0.0

        return PeriodMetrics(
            totalIncome = income,
            totalExpense = expense,
            totalTransfers = transfers,
            netSavings = netSavings,
            savingsRate = savingsRate,
            dailyAverageSpend = dailyAvg,
            transactionCount = count,
            averageTransactionSize = avgTxn,
            largestExpense = maxExpense,
            daysCount = days,
        )
    }

    fun monthSummary(txns: List<TransactionRow>, year: Int, month: Int): Pair<Double, Double> {
        val (start, end) = monthRange(year, month)
        var income = 0.0
        var expense = 0.0
        for (row in txns) {
            val t = row.txn
            val date = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (date < start || date > end) continue
            val absAmount = kotlin.math.abs(t.amount)
            when (t.type) {
                "income" -> income += absAmount
                "expense" -> expense += absAmount
            }
        }
        return income to expense
    }

    fun monthlyTrend(txns: List<TransactionRow>, months: Int, endYear: Int, endMonth: Int): List<MonthPoint> {
        val results = mutableListOf<MonthPoint>()
        var y = endYear
        var m = endMonth
        repeat(months) {
            val (income, expense) = monthSummary(txns, y, m)
            results.add(MonthPoint(y, m, income, expense))
            m -= 1
            if (m == 0) {
                m = 12
                y -= 1
            }
        }
        return results.reversed()
    }

    fun calculateTrend(
        txns: List<TransactionRow>,
        preset: TimeRangePreset,
        endDate: String,
        viewYear: Int,
        viewMonth: Int,
    ): List<TrendPoint> {
        return when (preset) {
            TimeRangePreset.THIS_MONTH -> {
                // Divide month into 4 weeks/intervals
                val daysInMonth = YearMonth.of(viewYear, viewMonth).lengthOfMonth()
                val intervals = listOf(
                    1 to 7,
                    8 to 14,
                    15 to 21,
                    22 to daysInMonth,
                )
                intervals.mapIndexed { idx, (startD, endD) ->
                    val sStr = "%04d-%02d-%02d".format(viewYear, viewMonth, startD)
                    val eStr = "%04d-%02d-%02d".format(viewYear, viewMonth, endD)
                    val m = calculatePeriodMetrics(txns, sStr, eStr)
                    TrendPoint(
                        label = "W${idx + 1} (${startD}-${endD})",
                        income = m.totalIncome,
                        expense = m.totalExpense,
                        net = m.netSavings,
                    )
                }
            }
            TimeRangePreset.LAST_30_DAYS -> {
                // 5 intervals of 6 days each
                val endL = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
                val list = mutableListOf<TrendPoint>()
                for (i in 4 downTo 0) {
                    val s = endL.minusDays((i * 6 + 5).toLong())
                    val e = endL.minusDays((i * 6).toLong())
                    val m = calculatePeriodMetrics(txns, s.toString(), e.toString())
                    val label = "${s.dayOfMonth}/${s.monthValue}-${e.dayOfMonth}/${e.monthValue}"
                    list.add(TrendPoint(label = label, income = m.totalIncome, expense = m.totalExpense, net = m.netSavings))
                }
                list
            }
            TimeRangePreset.LAST_3_MONTHS -> {
                // 3 months
                val endL = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
                val locale = LocaleHelper.currentLocale()
                monthlyTrend(txns, 3, endL.year, endL.monthValue).map {
                    val label = Month.of(it.month).getDisplayName(TextStyle.SHORT, locale)
                    TrendPoint(label = label, income = it.income, expense = it.expense, net = it.income - it.expense)
                }
            }
            TimeRangePreset.LAST_6_MONTHS -> {
                val endL = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
                val locale = LocaleHelper.currentLocale()
                monthlyTrend(txns, 6, endL.year, endL.monthValue).map {
                    val label = Month.of(it.month).getDisplayName(TextStyle.SHORT, locale)
                    TrendPoint(label = label, income = it.income, expense = it.expense, net = it.income - it.expense)
                }
            }
            TimeRangePreset.THIS_YEAR -> {
                val currentMonth = LocalDate.now().monthValue
                val locale = LocaleHelper.currentLocale()
                monthlyTrend(txns, currentMonth, LocalDate.now().year, currentMonth).map {
                    val label = Month.of(it.month).getDisplayName(TextStyle.SHORT, locale)
                    TrendPoint(label = label, income = it.income, expense = it.expense, net = it.income - it.expense)
                }
            }
            else -> {
                // Default 6 months
                val endL = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: LocalDate.now()
                val locale = LocaleHelper.currentLocale()
                monthlyTrend(txns, 6, endL.year, endL.monthValue).map {
                    val label = Month.of(it.month).getDisplayName(TextStyle.SHORT, locale)
                    TrendPoint(label = label, income = it.income, expense = it.expense, net = it.income - it.expense)
                }
            }
        }
    }

    fun categoryBreakdown(
        txns: List<TransactionRow>,
        categories: List<Category>,
        year: Int,
        month: Int,
        type: String,
    ): List<CategoryTotal> {
        val (start, end) = monthRange(year, month)
        return calculateCategoryBreakdown(txns, categories, start, end, type)
    }

    fun calculateCategoryBreakdown(
        txns: List<TransactionRow>,
        categories: List<Category>,
        startDate: String,
        endDate: String,
        type: String,
    ): List<CategoryTotal> {
        val totals = linkedMapOf<Long, Double>()
        val counts = linkedMapOf<Long, Int>()

        for (row in txns) {
            val t = row.txn
            if (t.type != type) continue
            val date = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (date < startDate || date > endDate) continue
            val catId = t.categoryId ?: continue
            totals[catId] = (totals[catId] ?: 0.0) + t.amount
            counts[catId] = (counts[catId] ?: 0) + 1
        }

        val totalAmount = totals.values.sum().let { if (it <= 0.0) 1.0 else it }
        val catById = categories.associateBy { it.id }

        return totals.entries
            .mapNotNull { (id, total) ->
                catById[id]?.let { cat ->
                    val pct = (total / totalAmount) * 100.0
                    CategoryTotal(
                        categoryId = id,
                        name = cat.name,
                        total = total,
                        percentage = pct,
                        count = counts[id] ?: 0,
                    )
                }
            }
            .sortedByDescending { it.total }
    }

    fun calculateTopMerchants(
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
        limit: Int = 5,
    ): List<MerchantSpend> {
        val merchantTotals = mutableMapOf<String, Double>()
        val merchantCounts = mutableMapOf<String, Int>()
        val merchantUiByKey = mutableMapOf<String, UiText>()

        var totalSpend = 0.0
        for (row in txns) {
            val t = row.txn
            if (t.type != "expense") continue
            val date = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (date < startDate || date > endDate) continue

            val rawName = t.note?.trim()
            val (merchantName, merchantUi) = if (!rawName.isNullOrBlank()) {
                val cleaned = cleanMerchantName(rawName)
                cleaned to UiText.Plain(cleaned)
            } else {
                val catName = row.categoryName ?: "Other"
                catName to DisplayNameMapper.categoryUiText(catName)
            }

            merchantTotals[merchantName] = (merchantTotals[merchantName] ?: 0.0) + t.amount
            merchantCounts[merchantName] = (merchantCounts[merchantName] ?: 0) + 1
            merchantUiByKey.putIfAbsent(merchantName, merchantUi)
            totalSpend += t.amount
        }

        if (totalSpend <= 0.0) totalSpend = 1.0

        return merchantTotals.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (name, total) ->
                MerchantSpend(
                    merchant = name,
                    totalAmount = total,
                    count = merchantCounts[name] ?: 1,
                    percentage = (total / totalSpend) * 100.0,
                    merchantUi = merchantUiByKey[name] ?: UiText.Plain(name),
                )
            }
    }

    private fun cleanMerchantName(note: String): String {
        var clean = note
        // Strip common prefixes like "UPI/", "POS/", "Txn:", etc.
        clean = clean.replace("(?i)^upi\\/[0-9]+\\/".toRegex(), "")
        clean = clean.replace("(?i)^vpa\\s+".toRegex(), "")
        clean = clean.replace("(?i)^bill payment:\\s*".toRegex(), "")
        clean = clean.replace("(?i)^sms txn\\s*\\(?".toRegex(), "").replace(")", "")
        return if (clean.length > 25) clean.take(25) + "…" else clean
    }

    fun calculateDayOfWeekSpending(
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
    ): List<DayOfWeekSpend> {
        val dayTotals = mutableMapOf<DayOfWeek, Double>()
        val dayCounts = mutableMapOf<DayOfWeek, Int>()

        DayOfWeek.entries.forEach {
            dayTotals[it] = 0.0
            dayCounts[it] = 0
        }

        for (row in txns) {
            val t = row.txn
            if (t.type != "expense") continue
            val dateStr = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (dateStr < startDate || dateStr > endDate) continue

            val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: continue
            val dow = date.dayOfWeek
            dayTotals[dow] = (dayTotals[dow] ?: 0.0) + t.amount
            dayCounts[dow] = (dayCounts[dow] ?: 0) + 1
        }

        val locale = LocaleHelper.currentLocale()
        return DayOfWeek.entries.map { dow ->
            val total = dayTotals[dow] ?: 0.0
            val count = dayCounts[dow] ?: 0
            val avg = if (count > 0) total / count else 0.0
            val name = dow.getDisplayName(TextStyle.SHORT, locale)
            DayOfWeekSpend(
                dayOfWeek = dow,
                dayName = name,
                totalAmount = total,
                averageAmount = avg,
                count = count,
            )
        }
    }

    fun calculateAccountSpendShare(
        txns: List<TransactionRow>,
        accounts: List<Account>,
        startDate: String,
        endDate: String,
        creditCards: List<CreditCard> = emptyList(),
    ): List<AccountSpendShare> {
        val expTotals = mutableMapOf<Long, Double>()
        val incTotals = mutableMapOf<Long, Double>()
        val cardExpTotals = mutableMapOf<Long, Double>()

        var totalExp = 0.0
        for (row in txns) {
            val t = row.txn
            val dateStr = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (dateStr < startDate || dateStr > endDate) continue

            val accId = t.accountId
            val ccId = t.creditCardId
            when (t.type) {
                "expense" -> {
                    if (accId != null) {
                        expTotals[accId] = (expTotals[accId] ?: 0.0) + t.amount
                    } else if (ccId != null && creditCards.isNotEmpty()) {
                        cardExpTotals[ccId] = (cardExpTotals[ccId] ?: 0.0) + t.amount
                    }
                    totalExp += t.amount
                }
                "income" -> {
                    if (accId != null) {
                        incTotals[accId] = (incTotals[accId] ?: 0.0) + t.amount
                    }
                }
            }
        }

        if (totalExp <= 0.0) totalExp = 1.0

        val accountRows = accounts.map { acc ->
            val exp = expTotals[acc.id] ?: 0.0
            val inc = incTotals[acc.id] ?: 0.0
            val pct = (exp / totalExp) * 100.0
            AccountSpendShare(
                accountId = acc.id,
                accountName = acc.name,
                accountType = acc.type,
                expenseAmount = exp,
                incomeAmount = inc,
                expensePercentage = pct,
            )
        }
        val cardRows = creditCards.map { card ->
            val exp = cardExpTotals[card.id] ?: 0.0
            AccountSpendShare(
                accountId = -card.id,
                accountName = card.cardName,
                accountType = "card",
                expenseAmount = exp,
                incomeAmount = 0.0,
                expensePercentage = (exp / totalExp) * 100.0,
            )
        }
        return (accountRows + cardRows)
            .filter { it.expenseAmount > 0.0 || it.incomeAmount > 0.0 }
            .sortedByDescending { it.expenseAmount }
    }

    fun budgetStatus(
        categories: List<Category>,
        txns: List<TransactionRow>,
        year: Int,
        month: Int,
    ): List<BudgetStatusRow> {
        val (start, end) = monthRange(year, month)
        return calculateBudgetStatus(categories, txns, start, end)
    }

    fun calculateBudgetStatus(
        categories: List<Category>,
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
    ): List<BudgetStatusRow> {
        val breakdown = calculateCategoryBreakdown(txns, categories, startDate, endDate, "expense").associateBy { it.categoryId }
        return categories.filter { it.type == "expense" }.map { cat ->
            val spent = breakdown[cat.id]?.total ?: 0.0
            val budget = cat.monthlyBudget
            BudgetStatusRow(
                id = cat.id,
                name = cat.name,
                budget = budget,
                spent = spent,
                remaining = if (budget != null) budget - spent else null,
            )
        }
    }

    fun generateSmartInsights(
        currentMetrics: PeriodMetrics,
        previousMetrics: PeriodMetrics,
        categoryBreakdown: List<CategoryTotal>,
        topMerchants: List<MerchantSpend>,
        dayOfWeekSpend: List<DayOfWeekSpend>,
        budgetStatuses: List<BudgetStatusRow>,
        currencySymbol: String = "₹",
    ): List<SmartInsight> {
        val list = mutableListOf<SmartInsight>()

        // 1. Period Comparison Insight
        if (previousMetrics.totalExpense > 0.0 && currentMetrics.totalExpense > 0.0) {
            val diff = currentMetrics.totalExpense - previousMetrics.totalExpense
            val pctDiff = (diff / previousMetrics.totalExpense) * 100.0
            val isLower = diff < 0
            val absPctInt = kotlin.math.abs(pctDiff).toInt()
            val absDiffInt = kotlin.math.abs(diff).toInt()
            val diffStr = "$absPctInt%"
            val title = if (isLower) "Spending is Down $diffStr 🎉" else "Spending is Up $diffStr"
            val desc = if (isLower) {
                "You spent $currencySymbol$absDiffInt less compared to the previous period."
            } else {
                "You spent $currencySymbol$absDiffInt more compared to the previous period."
            }
            list.add(
                SmartInsight(
                    id = "period_compare",
                    iconType = if (isLower) "trend_down" else "trend_up",
                    title = title,
                    description = desc,
                    highlightText = if (isLower) "$diffStr saved" else "+$diffStr",
                    isPositive = isLower,
                    titleUi = UiText.Res(
                        if (isLower) R.string.insight_spend_down_title else R.string.insight_spend_up_title,
                        absPctInt,
                    ),
                    descriptionUi = UiText.Res(
                        if (isLower) R.string.insight_spend_down_desc else R.string.insight_spend_up_desc,
                        currencySymbol,
                        absDiffInt,
                    ),
                    highlightUi = if (isLower) {
                        UiText.Res(R.string.insight_spend_down_highlight, absPctInt)
                    } else {
                        UiText.Plain("+$diffStr")
                    },
                )
            )
        }

        // 2. Top Category Dominance
        val topCat = categoryBreakdown.firstOrNull()
        if (topCat != null && topCat.percentage > 0) {
            val pctInt = topCat.percentage.toInt()
            val pctStr = "$pctInt%"
            val catUi = DisplayNameMapper.categoryUiText(topCat.name)
            list.add(
                SmartInsight(
                    id = "top_category",
                    iconType = "pie",
                    title = "${topCat.name} is Your #1 Expense",
                    description = "${topCat.name} accounts for $pctStr of your total outflow ($currencySymbol${topCat.total.toInt()} across ${topCat.count} transactions).",
                    highlightText = "$pctStr of total",
                    isPositive = null,
                    titleUi = UiText.Res(R.string.insight_top_cat_title, catUi),
                    descriptionUi = UiText.Res(
                        R.string.insight_top_cat_desc,
                        catUi,
                        pctInt,
                        currencySymbol,
                        topCat.total.toInt(),
                        UiText.Plural(R.plurals.insight_txns_count, topCat.count, topCat.count),
                    ),
                    highlightUi = UiText.Res(R.string.insight_top_cat_highlight, pctInt),
                )
            )
        }

        // 3. Top Payee / Merchant
        val topMerchant = topMerchants.firstOrNull()
        if (topMerchant != null && topMerchant.totalAmount > 0) {
            val paymentsPlural = UiText.Plural(R.plurals.insight_payments_count, topMerchant.count, topMerchant.count)
            list.add(
                SmartInsight(
                    id = "top_merchant",
                    iconType = "store",
                    title = "Most Frequent Payee: ${topMerchant.merchant}",
                    description = "Spent $currencySymbol${topMerchant.totalAmount.toInt()} across ${topMerchant.count} payments (${topMerchant.percentage.toInt()}% of total expenses).",
                    highlightText = "${topMerchant.count} payments",
                    isPositive = null,
                    titleUi = UiText.Res(R.string.insight_top_merchant_title, topMerchant.merchantUi),
                    descriptionUi = UiText.Res(
                        R.string.insight_top_merchant_desc,
                        currencySymbol,
                        topMerchant.totalAmount.toInt(),
                        paymentsPlural,
                        topMerchant.percentage.toInt(),
                    ),
                    highlightUi = paymentsPlural,
                )
            )
        }

        // 4. Weekend vs Weekday Spend
        val weekendSpend = dayOfWeekSpend.filter { it.dayOfWeek == DayOfWeek.SATURDAY || it.dayOfWeek == DayOfWeek.SUNDAY }.sumOf { it.totalAmount }
        val weekdaySpend = dayOfWeekSpend.filter { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }.sumOf { it.totalAmount }
        val totalDaysSpend = weekendSpend + weekdaySpend
        if (totalDaysSpend > 0) {
            val weekendPct = ((weekendSpend / totalDaysSpend) * 100.0).toInt()
            val peakDay = dayOfWeekSpend.maxByOrNull { it.totalAmount }
            if (peakDay != null && peakDay.totalAmount > 0) {
                val fullDayName = peakDay.dayOfWeek.getDisplayName(TextStyle.FULL, LocaleHelper.currentLocale())
                list.add(
                    SmartInsight(
                        id = "day_pattern",
                        iconType = "calendar",
                        title = "Peak Spend on ${fullDayName}s",
                        description = "Highest outflow occurs on ${peakDay.dayName} ($currencySymbol${peakDay.totalAmount.toInt()}). Weekend spending represents $weekendPct% of total.",
                        highlightText = "Peak: ${peakDay.dayName}",
                        isPositive = null,
                        titleUi = UiText.Res(R.string.insight_peak_day_title, fullDayName),
                        descriptionUi = UiText.Res(
                            R.string.insight_peak_day_desc,
                            peakDay.dayName,
                            currencySymbol,
                            peakDay.totalAmount.toInt(),
                            weekendPct,
                        ),
                        highlightUi = UiText.Res(R.string.insight_peak_day_highlight, peakDay.dayName),
                    )
                )
            }
        }

        // 5. Budget Health
        val budgeted = budgetStatuses.filter { it.budget != null }
        if (budgeted.isNotEmpty()) {
            val exceeded = budgeted.count { it.spent > (it.budget ?: 0.0) }
            val onTrack = budgeted.size - exceeded
            val title = if (exceeded == 0) "All Budgets On Track ✨" else "$exceeded Budget${if (exceeded > 1) "s" else ""} Exceeded ⚠️"
            val desc = if (exceeded == 0) {
                "All ${budgeted.size} budgeted categories are currently within limits."
            } else {
                "$onTrack of ${budgeted.size} categories are on track, while $exceeded need attention."
            }
            list.add(
                SmartInsight(
                    id = "budget_health",
                    iconType = "savings",
                    title = title,
                    description = desc,
                    highlightText = "$onTrack/${budgeted.size} OK",
                    isPositive = exceeded == 0,
                    titleUi = if (exceeded == 0) {
                        UiText.Res(R.string.insight_budget_ok_title)
                    } else {
                        UiText.Plural(R.plurals.insight_budget_exceeded_title, exceeded, exceeded)
                    },
                    descriptionUi = if (exceeded == 0) {
                        UiText.Res(R.string.insight_budget_ok_desc, budgeted.size)
                    } else {
                        UiText.Res(R.string.insight_budget_exceeded_desc, onTrack, budgeted.size, exceeded)
                    },
                    highlightUi = UiText.Res(R.string.insight_budget_highlight, onTrack, budgeted.size),
                )
            )
        }

        return list
    }

    /**
     * Collects all available transaction tags, always starting with [DEFAULT_TRANSACTION_TAGS]
     * followed by any additional user-created tags present in [txns].
     */
    fun collectAvailableTags(txns: List<TransactionRow>): List<String> {
        val ordered = mutableListOf<String>()
        val seenLower = HashSet<String>()
        for (defaultTag in DEFAULT_TRANSACTION_TAGS) {
            if (seenLower.add(defaultTag.lowercase(Locale.getDefault()))) {
                ordered.add(defaultTag)
            }
        }
        for (row in txns) {
            for (tag in parseTransactionTags(row.txn.tags)) {
                if (seenLower.add(tag.lowercase(Locale.getDefault()))) {
                    ordered.add(tag)
                }
            }
        }
        return ordered
    }

    fun filterTransactions(
        txns: List<TransactionRow>,
        startDate: String? = null,
        endDate: String? = null,
        type: String? = null, // "expense", "income", "transfer", or null for all
        accountId: Long? = null,
        categoryId: Long? = null,
        searchQuery: String? = null,
        sortBy: String = "DATE_DESC", // "DATE_DESC", "DATE_ASC", "AMOUNT_DESC", "AMOUNT_ASC"
        creditCardId: Long? = null,
        tag: String? = null,
        localizedCategoryName: ((String) -> String)? = null,
        localizedAccountName: ((String) -> String)? = null,
        localizedTagName: ((String) -> String)? = null,
    ): List<TransactionRow> {
        val locale = LocaleHelper.currentLocale()
        val q = searchQuery?.trim()?.lowercase(locale)

        val filtered = txns.filter { row ->
            val t = row.txn
            val dateStr = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate

            // Date Range
            if (startDate != null && dateStr < startDate) return@filter false
            if (endDate != null && dateStr > endDate) return@filter false

            // Type
            if (!type.isNullOrBlank() && type != "all" && !t.type.equals(type, ignoreCase = true)) return@filter false

            // Account
            if (accountId != null && t.accountId != accountId && t.toAccountId != accountId) return@filter false

            // Credit Card
            if (creditCardId != null && t.creditCardId != creditCardId) return@filter false

            // Category
            if (categoryId != null && t.categoryId != categoryId) return@filter false

            // Tag
            if (!tag.isNullOrBlank() && !hasTransactionTag(t.tags, tag)) return@filter false

            // Search Query (matches both canonical and localized display names)
            if (!q.isNullOrBlank()) {
                val matchesNote = t.note?.lowercase(locale)?.contains(q) == true
                val matchesCat = row.categoryName?.let { raw ->
                    raw.lowercase(locale).contains(q) ||
                        (localizedCategoryName?.invoke(raw)?.lowercase(locale)?.contains(q) == true)
                } == true
                val matchesAcc = row.accountName?.let { raw ->
                    raw.lowercase(locale).contains(q) ||
                        (localizedAccountName?.invoke(raw)?.lowercase(locale)?.contains(q) == true)
                } == true
                val matchesToAcc = row.toAccountName?.let { raw ->
                    raw.lowercase(locale).contains(q) ||
                        (localizedAccountName?.invoke(raw)?.lowercase(locale)?.contains(q) == true)
                } == true
                val matchesCard = row.creditCardName?.lowercase(locale)?.contains(q) == true
                val matchesTags = parseTransactionTags(t.tags).any { rawTag ->
                    rawTag.lowercase(locale).contains(q) ||
                        (localizedTagName?.invoke(rawTag)?.lowercase(locale)?.contains(q) == true)
                }
                val matchesAmt = t.amount.toString().contains(q)
                if (!matchesNote && !matchesCat && !matchesAcc && !matchesToAcc && !matchesCard && !matchesTags && !matchesAmt) {
                    return@filter false
                }
            }

            true
        }

        return when (sortBy.uppercase(Locale.ROOT)) {
            "DATE_ASC" -> filtered.sortedWith(compareBy({ it.txn.txnDate }, { it.txn.id }))
            "AMOUNT_DESC" -> filtered.sortedWith(compareByDescending<TransactionRow> { it.txn.amount }.thenByDescending { it.txn.txnDate })
            "AMOUNT_ASC" -> filtered.sortedWith(compareBy<TransactionRow> { it.txn.amount }.thenByDescending { it.txn.txnDate })
            else -> filtered.sortedWith(compareByDescending<TransactionRow> { it.txn.txnDate }.thenByDescending { it.txn.id })
        }
    }

    // ─────────────────────────────────────────────────────────
    // Emergency Fund Financial Health & Distribution Models
    // ─────────────────────────────────────────────────────────
    fun calculateEmergencyFundMetrics(
        allocations: List<EmergencyFundAllocation>,
        txns: List<TransactionRow>,
        targetMonths: Int = 6,
        customTarget: Double = 0.0,
        expenseOverride: Double = 0.0,
    ): EmergencyFundAnalysis {
        val totalSaved = allocations.sumOf { it.amount }

        // Compute monthly expenses
        val monthlyExpense = if (expenseOverride > 0.0) {
            expenseOverride
        } else {
            // Compute average monthly expenses over the last 3 completed or active months
            val now = LocalDate.now()
            val recentExpenses = (0..2).map { offset ->
                val ym = YearMonth.from(now.minusMonths(offset.toLong()))
                monthSummary(txns, ym.year, ym.monthValue).second
            }.filter { it > 0.0 }

            if (recentExpenses.isNotEmpty()) {
                recentExpenses.average()
            } else {
                // If no transaction data exists, use 25000 as a sensible baseline
                25000.0
            }
        }

        val targetAmount = if (customTarget > 0.0) customTarget else (targetMonths * monthlyExpense)
        val coverageMonths = if (monthlyExpense > 0.0) totalSaved / monthlyExpense else 0.0
        val progressPercent = if (targetAmount > 0.0) ((totalSaved / targetAmount) * 100.0).toFloat().coerceIn(0f, 100f) else 0f

        val healthStatus = when {
            coverageMonths >= 6.0 || (targetAmount > 0.0 && totalSaved >= targetAmount) -> EmergencyHealthStatus.SECURE
            coverageMonths >= 3.0 || (targetAmount > 0.0 && totalSaved >= 0.5 * targetAmount) -> EmergencyHealthStatus.STRONG
            else -> EmergencyHealthStatus.BUILDING
        }

        // Storage distribution breakdown
        val typeGroups = allocations.groupBy { it.storageType }
        val breakdown = listOf(
            StorageTypeMeta("bank_savings", "High-Yield Bank Savings", "🏦", "#3B82F6"),
            StorageTypeMeta("liquid_fund", "Liquid Mutual Funds", "💧", "#06B6D4"),
            StorageTypeMeta("fixed_deposit", "Fixed Deposits / HYSA", "📜", "#8B5CF6"),
            StorageTypeMeta("cash", "Cash on Hand", "💵", "#10B981"),
            StorageTypeMeta("other", "Other Liquid Reserves", "🪙", "#F59E0B"),
        ).mapNotNull { meta ->
            val list = typeGroups[meta.type] ?: emptyList()
            val sum = list.sumOf { it.amount }
            if (sum > 0.0 || list.isNotEmpty()) {
                val pct = if (totalSaved > 0.0) (sum / totalSaved) * 100.0 else 0.0
                StorageTypeBreakdown(
                    type = meta.type,
                    displayName = meta.displayName,
                    icon = meta.icon,
                    amount = sum,
                    count = list.size,
                    percentage = pct,
                    colorHex = meta.colorHex,
                )
            } else null
        }

        // 3-Bucket Rule recommendations
        val instantCashAmount = allocations.filter { it.storageType == "cash" || it.storageType == "bank_savings" }.sumOf { it.amount }
        val instantCashMonths = if (monthlyExpense > 0.0) instantCashAmount / monthlyExpense else 0.0

        val (recommendation, recommendationUi) = when {
            totalSaved == 0.0 ->
                "Start by storing 1 month of living expenses in an instant-access bank account or cash." to
                    UiText.Res(R.string.ef_rec_start)
            instantCashMonths < 1.0 ->
                "Keep at least 1-2 months in instant savings or cash for immediate liquidity without penalty." to
                    UiText.Res(R.string.ef_rec_instant_cash)
            coverageMonths < 3.0 ->
                "You're building momentum! Aim for 3 months to protect against unexpected medical or home costs." to
                    UiText.Res(R.string.ef_rec_under_3m)
            coverageMonths < 6.0 ->
                "Strong safety net! Consider moving surplus into liquid mutual funds or fixed deposits for yield." to
                    UiText.Res(R.string.ef_rec_under_6m)
            else ->
                "Elite protection! Your 6+ months safety net gives you complete financial resilience." to
                    UiText.Res(R.string.ef_rec_elite)
        }

        return EmergencyFundAnalysis(
            totalSaved = totalSaved,
            targetAmount = targetAmount,
            targetMonths = targetMonths,
            monthlyExpense = monthlyExpense,
            coverageMonths = coverageMonths,
            progressPercent = progressPercent,
            healthStatus = healthStatus,
            storageBreakdown = breakdown,
            recommendation = recommendation,
            recommendationUi = recommendationUi,
        )
    }

    // --- Credit Card & Balance Safety Checks ---

    /**
     * Computes remaining EMI principal that reserves credit limit on [cardId] for active
     * EMI plans with `blocksCardLimit = true`.
     */
    fun calculateBlockedEmiPrincipal(
        cardId: Long,
        recurringTransactions: List<RecurringTransaction>,
    ): Double {
        var totalBlocked = 0.0
        for (rec in recurringTransactions) {
            if (!rec.isActive || !rec.isEmi || rec.creditCardId != cardId || !rec.blocksCardLimit) continue
            val totalInstallments = rec.totalInstallments ?: continue
            if (totalInstallments <= 0) continue
            val remaining = rec.remainingInstallments
            if (remaining <= 0) continue
            val totalPrincipal = rec.principalAmount?.takeIf { it > 0.0 }
                ?: (totalInstallments * kotlin.math.abs(rec.amount))
            totalBlocked += totalPrincipal * (remaining.toDouble() / totalInstallments.toDouble())
        }
        return totalBlocked
    }

    /**
     * Returns regular card spend plus any limit-blocking EMI principal on [card].
     */
    fun calculateCardEffectiveUsed(
        card: CreditCard,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
    ): Double = card.currentBalance + calculateBlockedEmiPrincipal(card.id, recurringTransactions)

    fun getCreditCardAvailableLimit(
        card: CreditCard,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
    ): Double {
        if (card.creditLimit <= 0.0) return 0.0
        val effectiveUsed = calculateCardEffectiveUsed(card, recurringTransactions)
        return (card.creditLimit - effectiveUsed).coerceAtLeast(0.0)
    }

    fun calculateCreditCardBillBreakdown(
        card: CreditCard,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
    ): CreditCardBillBreakdown {
        val regularSpend = card.currentBalance.coerceAtLeast(0.0)
        val activeEmis = recurringTransactions.filter { rec ->
            rec.isActive &&
                rec.isEmi &&
                rec.creditCardId == card.id &&
                (rec.totalInstallments == null || rec.completedInstallments < rec.totalInstallments)
        }
        val monthlyEmiTotal = activeEmis.sumOf { kotlin.math.abs(it.amount) }
        val blockedEmi = calculateBlockedEmiPrincipal(card.id, recurringTransactions)
        val avail = getCreditCardAvailableLimit(card, recurringTransactions)
        return CreditCardBillBreakdown(
            regularSpendBalance = regularSpend,
            activeEmis = activeEmis,
            monthlyEmiTotal = monthlyEmiTotal,
            estimatedMonthlyBillTotal = regularSpend + monthlyEmiTotal,
            blockedEmiPrincipal = blockedEmi,
            availableLimit = avail,
        )
    }

    fun checkDebitVersusCardLimit(
        card: CreditCard,
        debitAmount: Double,
        utilizationThresholdPct: Int = 70,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
    ): CreditDebitCheckResult {
        val effectiveUsed = calculateCardEffectiveUsed(card, recurringTransactions)
        if (card.creditLimit <= 0.0) {
            return CreditDebitCheckResult(
                status = CreditLimitCheckStatus.NO_LIMIT_SET,
                availableLimit = 0.0,
                resultingBalance = effectiveUsed + debitAmount,
                resultingUtilization = 0.0,
                excessAmount = 0.0,
                warningMessage = null,
            )
        }
        val available = (card.creditLimit - effectiveUsed).coerceAtLeast(0.0)
        val resultingBalance = effectiveUsed + debitAmount
        val resultingUtil = resultingBalance / card.creditLimit

        return when {
            resultingBalance > card.creditLimit -> {
                val excess = resultingBalance - card.creditLimit
                val excessStr = "%,.2f".format(Locale.US, excess)
                val availableStr = "%,.2f".format(Locale.US, available)
                CreditDebitCheckResult(
                    status = CreditLimitCheckStatus.EXCEEDS_AVAILABLE_LIMIT,
                    availableLimit = available,
                    resultingBalance = resultingBalance,
                    resultingUtilization = resultingUtil,
                    excessAmount = excess,
                    warningMessage = "Debit exceeds credit limit by $excessStr. Remaining available limit was $availableStr.",
                    warningUi = UiText.Res(R.string.cc_check_exceeds_limit, excessStr, availableStr),
                )
            }
            resultingUtil >= (utilizationThresholdPct.coerceIn(1, 99) / 100.0) -> {
                val pct = (resultingUtil * 100).toInt()
                CreditDebitCheckResult(
                    status = CreditLimitCheckStatus.HIGH_UTILIZATION,
                    availableLimit = available,
                    resultingBalance = resultingBalance,
                    resultingUtilization = resultingUtil,
                    excessAmount = 0.0,
                    warningMessage = "High utilization alert: This transaction pushes card usage to $pct% of your limit.",
                    warningUi = UiText.Res(R.string.cc_check_high_utilization, pct),
                )
            }
            else -> {
                CreditDebitCheckResult(
                    status = CreditLimitCheckStatus.SAFE,
                    availableLimit = available,
                    resultingBalance = resultingBalance,
                    resultingUtilization = resultingUtil,
                    excessAmount = 0.0,
                    warningMessage = null,
                )
            }
        }
    }

    /**
     * Estimates the next billing statement date for [billingCycleDay] on or after [today].
     */
    fun nextBillingCycleDate(
        billingCycleDay: Int?,
        today: LocalDate = LocalDate.now(),
    ): LocalDate? {
        if (billingCycleDay == null || billingCycleDay !in 1..31) return null
        val safeThisMonth = billingCycleDay.coerceAtMost(today.lengthOfMonth())
        return if (today.dayOfMonth <= safeThisMonth) {
            today.withDayOfMonth(safeThisMonth)
        } else {
            val nextMonth = today.plusMonths(1)
            nextMonth.withDayOfMonth(billingCycleDay.coerceAtMost(nextMonth.lengthOfMonth()))
        }
    }

    /**
     * Estimates approximate interest-free days remaining (days to statement close + 20-day grace).
     */
    fun calculateInterestFreeDaysRemaining(
        billingCycleDay: Int?,
        today: LocalDate = LocalDate.now(),
    ): Int? {
        val nextStatement = nextBillingCycleDate(billingCycleDay, today) ?: return null
        val daysToStatement = ChronoUnit.DAYS.between(today, nextStatement).toInt().coerceAtLeast(0)
        return daysToStatement + 20
    }

    /**
     * Ranks saved credit cards for a prospective [spendAmount] by available limit,
     * resulting utilization, bill due urgency, and statement cycle timing.
     */
    fun rankCreditCardsForSpend(
        cards: List<CreditCard>,
        spendAmount: Double = 0.0,
        utilizationThresholdPct: Int = 70,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
        today: LocalDate = LocalDate.now(),
        currencySymbol: String = "₹",
    ): List<CardSpendSuggestion> {
        if (cards.isEmpty()) return emptyList()
        val cleanSpend = spendAmount.coerceAtLeast(0.0)
        val clampedThreshold = utilizationThresholdPct.coerceIn(1, 99)

        data class DraftRank(
            val card: CreditCard,
            val tier: CardRecommendationTier,
            val available: Double,
            val blockedEmi: Double,
            val utilRatio: Double,
            val interestFreeDays: Int?,
            val daysUntilDue: Long?,
            val isDueSoon: Boolean,
            val excess: Double,
            val score: Double,
        )

        val evaluated = cards.map { card ->
            val blockedEmi = calculateBlockedEmiPrincipal(card.id, recurringTransactions)
            val effectiveUsed = card.currentBalance + blockedEmi
            val available = if (card.creditLimit > 0.0) (card.creditLimit - effectiveUsed).coerceAtLeast(0.0) else 0.0
            val resultingBalance = effectiveUsed + cleanSpend
            val utilRatio = if (card.creditLimit > 0.0) resultingBalance / card.creditLimit else 0.0
            val utilPct = utilRatio * 100.0
            val excess = if (card.creditLimit > 0.0 && resultingBalance > card.creditLimit) {
                resultingBalance - card.creditLimit
            } else {
                0.0
            }
            val daysUntilDue = card.dueDate?.let {
                runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(it.take(10))) }.getOrNull()
            }
            val isOverdue = daysUntilDue != null && daysUntilDue < 0L && !card.isPaid && card.totalDue > 0.0
            val isDueSoon = daysUntilDue != null && daysUntilDue in 0L..3L && !card.isPaid && card.totalDue > 0.0
            val interestFreeDays = calculateInterestFreeDaysRemaining(card.billingCycleDay, today)

            val (tier, score) = when {
                excess > 0.0 -> CardRecommendationTier.AVOID to (-1000.0 - excess)
                isOverdue -> CardRecommendationTier.AVOID to (-500.0 - utilPct)
                card.creditLimit > 0.0 && utilPct >= clampedThreshold ->
                    CardRecommendationTier.CAUTION to (-100.0 - utilPct)
                else -> {
                    val base = (100.0 - utilPct) +
                        ((interestFreeDays?.toDouble() ?: 20.0) * 0.6) -
                        (if (isDueSoon) 15.0 else 0.0) -
                        (if (card.creditLimit <= 0.0) 10.0 else 0.0)
                    CardRecommendationTier.GOOD to base
                }
            }
            DraftRank(
                card = card,
                tier = tier,
                available = available,
                blockedEmi = blockedEmi,
                utilRatio = utilRatio,
                interestFreeDays = interestFreeDays,
                daysUntilDue = daysUntilDue,
                isDueSoon = isDueSoon,
                excess = excess,
                score = score,
            )
        }.sortedByDescending { it.score }

        val bestHealthyId = evaluated.firstOrNull {
            it.tier == CardRecommendationTier.GOOD
        }?.card?.id

        return evaluated.map { row ->
            val finalTier = if (row.card.id == bestHealthyId) CardRecommendationTier.RECOMMENDED else row.tier
            val pctInt = (row.utilRatio * 100.0).toInt()
            val reasonUi = when (finalTier) {
                CardRecommendationTier.AVOID -> if (row.excess > 0.0) {
                    val excessStr = "%,.0f".format(Locale.US, row.excess)
                    UiText.Res(R.string.cc_suggest_reason_over_limit, currencySymbol, excessStr)
                } else {
                    UiText.Res(R.string.cc_suggest_reason_overdue)
                }
                CardRecommendationTier.CAUTION ->
                    UiText.Res(R.string.cc_suggest_reason_high_util, pctInt)
                CardRecommendationTier.RECOMMENDED -> when {
                    row.card.creditLimit <= 0.0 -> UiText.Res(R.string.cc_suggest_reason_ready)
                    row.interestFreeDays != null ->
                        UiText.Res(R.string.cc_suggest_reason_best_cycle, pctInt, row.interestFreeDays)
                    else -> UiText.Res(R.string.cc_suggest_reason_best_safe, pctInt)
                }
                CardRecommendationTier.GOOD -> when {
                    row.isDueSoon && row.daysUntilDue != null ->
                        UiText.Res(R.string.cc_suggest_reason_due_soon, pctInt, row.daysUntilDue.toInt())
                    row.card.creditLimit <= 0.0 -> UiText.Res(R.string.cc_suggest_reason_ready)
                    row.interestFreeDays != null ->
                        UiText.Res(R.string.cc_suggest_reason_cycle_safe, pctInt, row.interestFreeDays)
                    else -> UiText.Res(R.string.cc_suggest_reason_safe, pctInt)
                }
            }
            CardSpendSuggestion(
                card = row.card,
                tier = finalTier,
                availableLimit = row.available,
                blockedEmiLimit = row.blockedEmi,
                resultingUtilizationPct = row.utilRatio * 100.0,
                interestFreeDays = row.interestFreeDays,
                score = row.score,
                reasonUi = reasonUi,
            )
        }
    }

    fun checkPaymentVersusAccountBalance(
        account: Account,
        txns: List<TransactionRow>,
        paymentAmount: Double,
    ): AccountPaymentCheckResult {
        val balance = accountBalance(account, txns)
        val isSufficient = balance >= paymentAmount
        val deficit = if (!isSufficient) paymentAmount - balance else 0.0
        val (warning, warningUi) = if (!isSufficient) {
            val balStr = "%,.2f".format(Locale.US, balance)
            val payStr = "%,.2f".format(Locale.US, paymentAmount)
            val defStr = "%,.2f".format(Locale.US, deficit)
            "Account balance ($balStr) is lower than payment ($payStr). Short by $defStr." to
                UiText.Res(R.string.acc_check_shortfall, balStr, payStr, defStr)
        } else {
            null to null
        }

        return AccountPaymentCheckResult(
            isSufficient = isSufficient,
            availableBalance = balance,
            paymentAmount = paymentAmount,
            deficit = deficit,
            warningMessage = warning,
            warningUi = warningUi,
        )
    }

    fun evaluateCreditCardRisk(
        card: CreditCard,
        accounts: List<Account>,
        txns: List<TransactionRow>,
        utilizationThresholdPct: Int = 70,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
    ): CreditCardRiskSummary {
        val blockedEmi = calculateBlockedEmiPrincipal(card.id, recurringTransactions)
        val effectiveBalance = card.currentBalance + blockedEmi
        val available = getCreditCardAvailableLimit(card, recurringTransactions)
        val util = if (card.creditLimit > 0.0) effectiveBalance / card.creditLimit else 0.0
        val isOverLimit = card.creditLimit > 0.0 && effectiveBalance > card.creditLimit
        val overLimitAmt = if (isOverLimit) effectiveBalance - card.creditLimit else 0.0

        val daysUntil = card.dueDate?.let {
            runCatching {
                val target = LocalDate.parse(it)
                ChronoUnit.DAYS.between(LocalDate.now(), target)
            }.getOrNull()
        }
        val isOverdue = daysUntil != null && daysUntil < 0L && !card.isPaid
        val isDueSoon = daysUntil != null && daysUntil in 0L..3L && !card.isPaid

        val linkedAccount = card.linkedAccountId?.let { accId -> accounts.find { it.id == accId } }
        val linkedBalance = linkedAccount?.let { accountBalance(it, txns) }
        val isBankDeficit = linkedBalance != null && !card.isPaid && card.totalDue > 0.0 && linkedBalance < card.totalDue
        val deficitAmt = if (isBankDeficit && linkedBalance != null) card.totalDue - linkedBalance else 0.0

        return CreditCardRiskSummary(
            cardId = card.id,
            cardName = card.cardName,
            bankName = card.bankName,
            creditLimit = card.creditLimit,
            currentBalance = card.currentBalance,
            availableLimit = available,
            utilizationPct = util,
            isOverLimit = isOverLimit,
            overLimitAmount = overLimitAmt,
            isHighUtilization = util >= (utilizationThresholdPct.coerceIn(1, 99) / 100.0) && !isOverLimit,
            isCriticalUtilization = util >= 0.90 && !isOverLimit,
            daysUntilDue = daysUntil,
            isOverdue = isOverdue,
            isDueSoon = isDueSoon,
            linkedAccountId = linkedAccount?.id,
            linkedAccountName = linkedAccount?.name,
            linkedAccountBalance = linkedBalance,
            isBankDeficit = isBankDeficit,
            deficitAmount = deficitAmt,
            blockedEmiBalance = blockedEmi,
            effectiveBalance = effectiveBalance,
        )
    }

    data class CreditCardPaymentOutcome(
        val newCurrentBalance: Double,
        val newTotalDue: Double,
        val newIsPaid: Boolean,
    )

    /**
     * Computes net credit card balance deltas across add, edit, and delete operations.
     */
    fun creditCardBalanceDeltas(
        oldTxn: Transaction?,
        newType: String,
        newAmount: Double,
        newCreditCardId: Long?,
    ): Map<Long, Double> {
        val deltas = linkedMapOf<Long, Double>()
        if (oldTxn != null && oldTxn.creditCardId != null && oldTxn.type == "expense") {
            val prev = deltas[oldTxn.creditCardId] ?: 0.0
            deltas[oldTxn.creditCardId] = prev - kotlin.math.abs(oldTxn.amount)
        }
        if (newCreditCardId != null && newType == "expense") {
            val prev = deltas[newCreditCardId] ?: 0.0
            deltas[newCreditCardId] = prev + kotlin.math.abs(newAmount)
        }
        return deltas.filterValues { kotlin.math.abs(it) > 1e-6 }
    }

    /**
     * Computes updated card balance, remaining due, and paid flag after recording a card payment.
     */
    fun applyCreditCardBillPayment(
        card: CreditCard,
        paidAmount: Double,
    ): CreditCardPaymentOutcome {
        val cleanPaid = kotlin.math.abs(paidAmount)
        val nextBalance = (card.currentBalance - cleanPaid).coerceAtLeast(0.0)
        return if (card.totalDue > 0.0) {
            if (cleanPaid + 0.01 >= card.totalDue) {
                CreditCardPaymentOutcome(
                    newCurrentBalance = nextBalance,
                    newTotalDue = 0.0,
                    newIsPaid = true,
                )
            } else {
                CreditCardPaymentOutcome(
                    newCurrentBalance = nextBalance,
                    newTotalDue = (card.totalDue - cleanPaid).coerceAtLeast(0.0),
                    newIsPaid = false,
                )
            }
        } else {
            CreditCardPaymentOutcome(
                newCurrentBalance = nextBalance,
                newTotalDue = 0.0,
                newIsPaid = card.isPaid,
            )
        }
    }

    // --- Debt Payoff Simulation Delegates ---

    fun simulateDebtPayoff(
        debts: List<DebtSimulationInput>,
        monthlyBudget: Double,
        strategy: DebtPayoffStrategy,
        startDate: LocalDate = LocalDate.now(),
        maxMonths: Int = 360,
    ): DebtPayoffSimulationResult = DebtPayoffEngine.simulate(debts, monthlyBudget, strategy, startDate, maxMonths)

    fun compareDebtPayoffStrategies(
        debts: List<DebtSimulationInput>,
        monthlyBudget: Double,
        startDate: LocalDate = LocalDate.now(),
    ): StrategyComparison = DebtPayoffEngine.compare(debts, monthlyBudget, startDate)

    // --- Budgeting Frameworks & Safe-to-Spend Delegates ---

    fun resolveMonthlyIncomeBasis(
        txns: List<TransactionRow>,
        recurringTransactions: List<RecurringTransaction>,
        year: Int,
        month: Int,
        incomeOverride: Double = 0.0,
    ): IncomeBasisResult = FrameworkEngine.resolveMonthlyIncomeBasis(
        txns = txns,
        recurringTransactions = recurringTransactions,
        year = year,
        month = month,
        incomeOverride = incomeOverride,
    )

    fun evaluateFrameworkMonth(
        framework: BudgetFramework,
        buckets: List<FrameworkBucket>,
        mappings: List<CategoryBucketMapping>,
        categories: List<Category>,
        txns: List<TransactionRow>,
        recurringTransactions: List<RecurringTransaction> = emptyList(),
        creditCards: List<CreditCard> = emptyList(),
        accounts: List<Account> = emptyList(),
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue,
        referenceDate: LocalDate = LocalDate.now(),
        incomeOverride: Double = 0.0,
        includeUpcomingBills: Boolean = true,
        capByLiquidity: Boolean = true,
        countUnspentAsWealthBucket: Boolean = true,
    ): FrameworkMonthlySnapshot = FrameworkEngine.evaluateFrameworkMonth(
        framework = framework,
        buckets = buckets,
        mappings = mappings,
        categories = categories,
        txns = txns,
        recurringTransactions = recurringTransactions,
        creditCards = creditCards,
        accounts = accounts,
        year = year,
        month = month,
        referenceDate = referenceDate,
        incomeOverride = incomeOverride,
        includeUpcomingBills = includeUpcomingBills,
        capByLiquidity = capByLiquidity,
        countUnspentAsWealthBucket = countUnspentAsWealthBucket,
    )

    fun generateFrameworkInsights(
        snapshot: FrameworkMonthlySnapshot,
        currencySymbol: String = "₹",
    ): List<SmartInsight> = FrameworkEngine.generateFrameworkInsights(snapshot, currencySymbol)

    fun evaluateFrameworkPeriod(
        framework: BudgetFramework,
        buckets: List<FrameworkBucket>,
        mappings: List<CategoryBucketMapping>,
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
        countUnspentAsWealthBucket: Boolean = true,
    ): FrameworkPeriodMix = FrameworkEngine.evaluateFrameworkPeriod(
        framework = framework,
        buckets = buckets,
        mappings = mappings,
        txns = txns,
        startDate = startDate,
        endDate = endDate,
        countUnspentAsWealthBucket = countUnspentAsWealthBucket,
    )
}

enum class CreditLimitCheckStatus {
    SAFE,
    HIGH_UTILIZATION,
    EXCEEDS_AVAILABLE_LIMIT,
    NO_LIMIT_SET,
}

data class CreditDebitCheckResult(
    val status: CreditLimitCheckStatus,
    val availableLimit: Double,
    val resultingBalance: Double,
    val resultingUtilization: Double,
    val excessAmount: Double,
    val warningMessage: String?,
    val warningUi: UiText? = warningMessage?.let { UiText.Plain(it) },
)

data class AccountPaymentCheckResult(
    val isSufficient: Boolean,
    val availableBalance: Double,
    val paymentAmount: Double,
    val deficit: Double,
    val warningMessage: String?,
    val warningUi: UiText? = warningMessage?.let { UiText.Plain(it) },
)

data class CreditCardBillBreakdown(
    val regularSpendBalance: Double,
    val activeEmis: List<RecurringTransaction>,
    val monthlyEmiTotal: Double,
    val estimatedMonthlyBillTotal: Double,
    val blockedEmiPrincipal: Double,
    val availableLimit: Double,
)

data class CreditCardRiskSummary(
    val cardId: Long,
    val cardName: String,
    val bankName: String,
    val creditLimit: Double,
    val currentBalance: Double,
    val availableLimit: Double,
    val utilizationPct: Double,
    val isOverLimit: Boolean,
    val overLimitAmount: Double,
    val isHighUtilization: Boolean,
    val isCriticalUtilization: Boolean,
    val daysUntilDue: Long?,
    val isOverdue: Boolean,
    val isDueSoon: Boolean,
    val linkedAccountId: Long?,
    val linkedAccountName: String?,
    val linkedAccountBalance: Double?,
    val isBankDeficit: Boolean,
    val deficitAmount: Double,
    val blockedEmiBalance: Double = 0.0,
    val effectiveBalance: Double = currentBalance,
)

enum class CardRecommendationTier {
    RECOMMENDED,
    GOOD,
    CAUTION,
    AVOID,
}

data class CardSpendSuggestion(
    val card: CreditCard,
    val tier: CardRecommendationTier,
    val availableLimit: Double,
    val blockedEmiLimit: Double,
    val resultingUtilizationPct: Double,
    val interestFreeDays: Int?,
    val score: Double,
    val reasonUi: UiText,
)

data class StorageTypeMeta(val type: String, val displayName: String, val icon: String, val colorHex: String)

data class StorageTypeBreakdown(
    val type: String,
    val displayName: String,
    val icon: String,
    val amount: Double,
    val count: Int,
    val percentage: Double,
    val colorHex: String,
)

enum class EmergencyHealthStatus(val label: String, val description: String, val colorHex: String, val emoji: String) {
    SECURE("Fully Secured", "6+ months of living expenses safely reserved", "#10B981", "🛡️"),
    STRONG("Strong Foundation", "3 to 6 months of expenses covered", "#06B6D4", "⚡"),
    BUILDING("Building Safety Net", "Under 3 months covered — regular deposits recommended", "#F59E0B", "🌱"),
}

data class EmergencyFundAnalysis(
    val totalSaved: Double,
    val targetAmount: Double,
    val targetMonths: Int,
    val monthlyExpense: Double,
    val coverageMonths: Double,
    val progressPercent: Float,
    val healthStatus: EmergencyHealthStatus,
    val storageBreakdown: List<StorageTypeBreakdown>,
    val recommendation: String,
    val recommendationUi: UiText = UiText.Plain(recommendation),
)

// --- Debt Payoff Planner Models & Engine ---

enum class DebtPayoffStrategy(
    val label: String,
    val tagline: String,
    val whatItDoes: String,
    val whyUseful: String,
) {
    AVALANCHE(
        label = "Debt Avalanche",
        tagline = "Highest Interest Rate First (Maximizes Interest Saved)",
        whatItDoes = "Applies extra payments to your highest-APR debt first while paying minimums on the rest.",
        whyUseful = "Cuts compounding interest fastest so you save the most money overall.",
    ),
    SNOWBALL(
        label = "Debt Snowball",
        tagline = "Smallest Balance First (Quick Wins & Momentum)",
        whatItDoes = "Applies extra payments to your smallest balance first, then rolls each cleared payment into the next debt.",
        whyUseful = "Delivers quick wins by clearing smaller debts early, building momentum to stay consistent.",
    ),
}

data class DebtSimulationInput(
    val id: Long,
    val name: String,
    val debtType: String,
    val balance: Double,
    val interestRateApr: Double,
    val minPayment: Double,
    val colorHex: String = "#EF4444",
)

data class DebtPaymentDetail(
    val debtId: Long,
    val debtName: String,
    val amountPaid: Double,
    val principalPaid: Double,
    val interestCharged: Double,
    val remainingBalance: Double,
    val isPaidOffThisMonth: Boolean,
)

data class MonthlyPayoffStep(
    val monthNumber: Int,
    val dateLabel: String,
    val totalPaid: Double,
    val totalInterestCharged: Double,
    val totalRemainingBalance: Double,
    val payments: List<DebtPaymentDetail>,
)

data class DebtPayoffSimulationResult(
    val strategy: DebtPayoffStrategy,
    val totalMonths: Int,
    val debtFreeDate: String,
    val totalInterestPaid: Double,
    val totalPrincipalPaid: Double,
    val totalPaid: Double,
    val interestSavedVsMinimumOnly: Double,
    val monthlySchedule: List<MonthlyPayoffStep>,
    val firstMonthPayments: List<DebtPaymentDetail>,
)

data class StrategyComparison(
    val totalDebt: Double,
    val totalMinPaymentRequired: Double,
    val monthlyBudget: Double,
    val avalanche: DebtPayoffSimulationResult,
    val snowball: DebtPayoffSimulationResult,
    val interestSavingsDifference: Double, // Avalanche savings - Snowball savings
    val monthsDifference: Int,            // Snowball months - Avalanche months
    val recommendedStrategy: DebtPayoffStrategy,
)

object DebtPayoffEngine {

    fun simulate(
        debts: List<DebtSimulationInput>,
        monthlyBudget: Double,
        strategy: DebtPayoffStrategy,
        startDate: LocalDate = LocalDate.now(),
        maxMonths: Int = 360,
    ): DebtPayoffSimulationResult {
        val validDebts = debts.filter { it.balance > 0.0 }
        if (validDebts.isEmpty()) {
            return DebtPayoffSimulationResult(
                strategy = strategy,
                totalMonths = 0,
                debtFreeDate = "Debt Free!",
                totalInterestPaid = 0.0,
                totalPrincipalPaid = 0.0,
                totalPaid = 0.0,
                interestSavedVsMinimumOnly = 0.0,
                monthlySchedule = emptyList(),
                firstMonthPayments = emptyList(),
            )
        }

        class ActiveDebt(
            val id: Long,
            val name: String,
            val apr: Double,
            val minPayment: Double,
            var balance: Double,
        )

        val activeDebts = validDebts.map {
            ActiveDebt(it.id, it.name, it.interestRateApr, it.minPayment, it.balance)
        }.toMutableList()

        val totalPrincipal = validDebts.sumOf { it.balance }
        var totalInterestPaid = 0.0
        var totalAmountPaid = 0.0
        val schedule = mutableListOf<MonthlyPayoffStep>()

        var monthIndex = 0
        while (activeDebts.isNotEmpty() && monthIndex < maxMonths) {
            monthIndex++
            val monthDate = startDate.plusMonths(monthIndex.toLong())
            val dateLabel = monthDate.format(DateTimeFormatter.ofPattern("MMM yyyy", LocaleHelper.currentLocale()))

            var availableBudget = monthlyBudget
            val payments = mutableListOf<DebtPaymentDetail>()
            var monthInterest = 0.0
            var monthPaid = 0.0

            // 1. Accrue monthly interest for each active debt
            val interestMap = mutableMapOf<Long, Double>()
            for (debt in activeDebts) {
                val monthlyRate = (debt.apr / 100.0) / 12.0
                val interest = debt.balance * monthlyRate
                interestMap[debt.id] = interest
                debt.balance += interest
                monthInterest += interest
            }

            // 2. First pass: Pay minimums on all active debts
            val paidMap = mutableMapOf<Long, Double>()
            val principalMap = mutableMapOf<Long, Double>()

            for (debt in activeDebts) {
                val interest = interestMap[debt.id] ?: 0.0
                val minPay = debt.minPayment.coerceAtLeast(10.0)
                val payment = minPay.coerceAtMost(debt.balance).coerceAtMost(availableBudget)
                debt.balance -= payment
                availableBudget -= payment
                paidMap[debt.id] = payment
                val princ = (payment - interest).coerceAtLeast(0.0)
                principalMap[debt.id] = princ
            }

            // 3. Second pass: Allocate excess accelerator budget according to strategy
            if (availableBudget > 0.01) {
                val prioritizedDebts = when (strategy) {
                    DebtPayoffStrategy.AVALANCHE -> activeDebts.sortedWith(
                        compareByDescending<ActiveDebt> { it.apr }.thenBy { it.balance }
                    )
                    DebtPayoffStrategy.SNOWBALL -> activeDebts.sortedWith(
                        compareBy<ActiveDebt> { it.balance }.thenByDescending { it.apr }
                    )
                }

                for (targetDebt in prioritizedDebts) {
                    if (availableBudget <= 0.01) break
                    if (targetDebt.balance > 0.0) {
                        val extraPay = availableBudget.coerceAtMost(targetDebt.balance)
                        targetDebt.balance -= extraPay
                        availableBudget -= extraPay
                        paidMap[targetDebt.id] = (paidMap[targetDebt.id] ?: 0.0) + extraPay
                        principalMap[targetDebt.id] = (principalMap[targetDebt.id] ?: 0.0) + extraPay
                    }
                }
            }

            // Record step details
            val debtsFinishedThisMonth = mutableListOf<ActiveDebt>()
            for (debt in activeDebts) {
                val paid = paidMap[debt.id] ?: 0.0
                val interest = interestMap[debt.id] ?: 0.0
                val princ = principalMap[debt.id] ?: 0.0
                val isPaidOff = debt.balance <= 0.001
                if (isPaidOff) {
                    debtsFinishedThisMonth.add(debt)
                }
                payments.add(
                    DebtPaymentDetail(
                        debtId = debt.id,
                        debtName = debt.name,
                        amountPaid = paid,
                        principalPaid = princ,
                        interestCharged = interest,
                        remainingBalance = debt.balance.coerceAtLeast(0.0),
                        isPaidOffThisMonth = isPaidOff,
                    )
                )
                monthPaid += paid
            }

            activeDebts.removeAll(debtsFinishedThisMonth)
            totalInterestPaid += monthInterest
            totalAmountPaid += monthPaid

            val remainingBal = activeDebts.sumOf { it.balance }
            schedule.add(
                MonthlyPayoffStep(
                    monthNumber = monthIndex,
                    dateLabel = dateLabel,
                    totalPaid = monthPaid,
                    totalInterestCharged = monthInterest,
                    totalRemainingBalance = remainingBal,
                    payments = payments,
                )
            )
        }

        val debtFreeMonthDate = startDate.plusMonths(monthIndex.toLong())
        val debtFreeStr = debtFreeMonthDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", LocaleHelper.currentLocale()))

        return DebtPayoffSimulationResult(
            strategy = strategy,
            totalMonths = monthIndex,
            debtFreeDate = debtFreeStr,
            totalInterestPaid = totalInterestPaid,
            totalPrincipalPaid = totalPrincipal,
            totalPaid = totalAmountPaid,
            interestSavedVsMinimumOnly = 0.0,
            monthlySchedule = schedule,
            firstMonthPayments = schedule.firstOrNull()?.payments ?: emptyList(),
        )
    }

    fun compare(
        debts: List<DebtSimulationInput>,
        monthlyBudget: Double,
        startDate: LocalDate = LocalDate.now(),
    ): StrategyComparison {
        val totalDebt = debts.sumOf { it.balance }
        val totalMinPayment = debts.sumOf { it.minPayment }
        val budget = monthlyBudget.coerceAtLeast(totalMinPayment)

        val minOnly = simulate(debts, totalMinPayment, DebtPayoffStrategy.AVALANCHE, startDate)
        val avalancheRaw = simulate(debts, budget, DebtPayoffStrategy.AVALANCHE, startDate)
        val snowballRaw = simulate(debts, budget, DebtPayoffStrategy.SNOWBALL, startDate)

        val avalanche = avalancheRaw.copy(
            interestSavedVsMinimumOnly = (minOnly.totalInterestPaid - avalancheRaw.totalInterestPaid).coerceAtLeast(0.0)
        )
        val snowball = snowballRaw.copy(
            interestSavedVsMinimumOnly = (minOnly.totalInterestPaid - snowballRaw.totalInterestPaid).coerceAtLeast(0.0)
        )

        val savingsDiff = snowball.totalInterestPaid - avalanche.totalInterestPaid
        val monthsDiff = snowball.totalMonths - avalanche.totalMonths
        val recommended = if (savingsDiff > 500.0) DebtPayoffStrategy.AVALANCHE else DebtPayoffStrategy.SNOWBALL

        return StrategyComparison(
            totalDebt = totalDebt,
            totalMinPaymentRequired = totalMinPayment,
            monthlyBudget = budget,
            avalanche = avalanche,
            snowball = snowball,
            interestSavingsDifference = savingsDiff,
            monthsDifference = monthsDiff,
            recommendedStrategy = recommended,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Standalone EMI & Installment Calculation Helpers
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Computes monthly reducing-balance EMI for [principal] over [tenureMonths] at [annualInterestRatePct].
 * When [annualInterestRatePct] is <= 0%, returns a No-Cost equal principal installment.
 */
fun calculateMonthlyEmiAmount(
    principal: Double,
    annualInterestRatePct: Double,
    tenureMonths: Int,
): Double {
    if (principal <= 0.0 || tenureMonths <= 0) return 0.0
    if (annualInterestRatePct <= 0.0) {
        return kotlin.math.round((principal / tenureMonths) * 100.0) / 100.0
    }
    val monthlyRate = (annualInterestRatePct / 12.0) / 100.0
    val factor = java.lang.Math.pow(1.0 + monthlyRate, tenureMonths.toDouble())
    val denominator = factor - 1.0
    if (denominator <= 0.0) {
        return kotlin.math.round((principal / tenureMonths) * 100.0) / 100.0
    }
    val rawEmi = (principal * monthlyRate * factor) / denominator
    return kotlin.math.round(rawEmi * 100.0) / 100.0
}

fun calculateRemainingEmiAmount(item: RecurringTransaction): Double {
    if (!item.isEmi) return 0.0
    return item.remainingInstallments * kotlin.math.abs(item.amount)
}

fun calculateEmiProgressFraction(item: RecurringTransaction): Float {
    val total = item.totalInstallments ?: return 0f
    if (total <= 0) return 0f
    return (item.completedInstallments.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class EmiScheduleSummary(
    val monthlyEmi: Double,
    val totalPayable: Double,
    val totalInterest: Double,
    val remainingInstallments: Int,
    val estimatedEndDate: LocalDate,
)

fun calculateEmiScheduleSummary(
    principal: Double?,
    tenureMonths: Int,
    monthlyAmount: Double,
    firstDueDate: LocalDate = LocalDate.now(),
    completedInstallments: Int = 0,
): EmiScheduleSummary {
    val safeTenure = tenureMonths.coerceAtLeast(1)
    val safeCompleted = completedInstallments.coerceIn(0, safeTenure)
    val remaining = (safeTenure - safeCompleted).coerceAtLeast(0)
    val totalPayable = monthlyAmount * safeTenure
    val totalInterest = if (principal != null && principal > 0.0) {
        (totalPayable - principal).coerceAtLeast(0.0)
    } else {
        0.0
    }
    val monthsAhead = (remaining - 1).coerceAtLeast(0).toLong()
    val estimatedEndDate = firstDueDate.plusMonths(monthsAhead)
    return EmiScheduleSummary(
        monthlyEmi = monthlyAmount,
        totalPayable = totalPayable,
        totalInterest = totalInterest,
        remainingInstallments = remaining,
        estimatedEndDate = estimatedEndDate,
    )
}



