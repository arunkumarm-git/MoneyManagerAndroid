package com.moneymanagement.app.data

import com.moneymanagement.app.R
import com.moneymanagement.app.ui.common.DisplayNameMapper
import com.moneymanagement.app.ui.common.UiText
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BucketRole(
    val wireValue: String,
    val displayLabel: String,
    val isProtected: Boolean,
) {
    ESSENTIAL("ESSENTIAL", "Essential Living", isProtected = false),
    DISCRETIONARY("DISCRETIONARY", "Lifestyle & Growth", isProtected = false),
    WEALTH_SAVINGS("WEALTH_SAVINGS", "Wealth & Savings", isProtected = true),
    GIVING("GIVING", "Giving & Charity", isProtected = true);

    companion object {
        fun fromWire(value: String): BucketRole =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: DISCRETIONARY
    }
}

data class PresetFrameworkDefinition(
    val framework: BudgetFramework,
    val buckets: List<FrameworkBucket>,
)

data class FrameworkValidationResult(
    val isValid: Boolean,
    val totalPercent: Double,
    val errorMessage: String? = null,
    val errorUi: UiText? = errorMessage?.let { UiText.Plain(it) },
)

enum class IncomeBasisSource(val label: String) {
    CUSTOM_OVERRIDE("Custom monthly income"),
    ACTUAL_MONTH_INCOME("This month's income"),
    RECURRING_INCOME("Scheduled recurring income"),
    RECENT_AVERAGE("3-month income average"),
    NONE("No income recorded yet"),
}

data class IncomeBasisResult(
    val amount: Double,
    val source: IncomeBasisSource,
    val actualMonthIncome: Double,
    val expectedRecurringIncome: Double,
    val trailingThreeMonthAverage: Double,
)

enum class BucketHealthStatus {
    ON_TRACK,
    NEAR_LIMIT,
    EXCEEDED,
    UNDER_ALLOCATED,
    FULFILLED,
}

data class BucketStatus(
    val bucket: FrameworkBucket,
    val role: BucketRole,
    val targetAmount: Double,
    val trackedSpendAmount: Double,
    val retainedSurplusAmount: Double,
    val actualAmount: Double,
    val upcomingCommittedAmount: Double,
    val remainingAmount: Double,
    val actualPercentOfIncome: Double,
    val utilizationRatio: Double,
    val mappedCategories: List<Category>,
    val health: BucketHealthStatus,
)

enum class SafeToSpendStatus {
    COMFORTABLE,
    TIGHT,
    OVER_BUDGET,
    CASH_CONSTRAINED,
    NO_INCOME_BASELINE,
}

data class SafeToSpendSummary(
    val effectiveMonthlyIncome: Double,
    val incomeBasisSource: IncomeBasisSource,
    val spendableMonthlyPool: Double,
    val protectedTargetAmount: Double,
    val spentFromSpendable: Double,
    val unmappedExpenseAmount: Double,
    val upcomingRecurringBills: Double,
    val unpaidCreditCardBillsDue: Double,
    val frameworkRemaining: Double,
    val liquidAccountsBalance: Double,
    val liquidityAvailableAfterBills: Double,
    val effectiveMonthlySafeToSpend: Double,
    val dailySafeToSpend: Double,
    val discretionaryRemaining: Double,
    val discretionaryDailySafeToSpend: Double,
    val daysRemainingInMonth: Int,
    val isLiquidityConstrained: Boolean,
    val status: SafeToSpendStatus,
)

data class FrameworkMonthlySnapshot(
    val framework: BudgetFramework,
    val year: Int,
    val month: Int,
    val incomeBasis: IncomeBasisResult,
    val bucketStatuses: List<BucketStatus>,
    val unmappedCategories: List<Category>,
    val unmappedExpenseAmount: Double,
    val safeToSpend: SafeToSpendSummary,
)

data class FrameworkPeriodBucketRow(
    val bucket: FrameworkBucket,
    val role: BucketRole,
    val targetPercent: Double,
    val actualPercent: Double,
    val trackedAmount: Double,
    val retainedSurplusAmount: Double,
    val actualAmount: Double,
)

data class FrameworkPeriodMix(
    val framework: BudgetFramework,
    val totalIncome: Double,
    val totalExpense: Double,
    val unmappedExpense: Double,
    val usesExpenseDenominator: Boolean,
    val rows: List<FrameworkPeriodBucketRow>,
)

object FrameworkEngine {
    const val FRAMEWORK_VEDIC_ID = "vedic"
    const val FRAMEWORK_50_30_20_ID = "modern_50_30_20"
    const val CUSTOM_FRAMEWORK_PREFIX = "custom_"

    private val WEALTH_KEYWORDS = listOf(
        "invest", "sip", "mutual", "stock", "equity", "ppf", "nps", "fd", "rd",
        "saving", "wealth", "emergency", "gold", "debt", "loan", "emi", "repay",
        "mortgage", "zerodha", "groww", "kuvera", "coin", "upstox", "broker",
    )

    private val GIVING_KEYWORDS = listOf(
        "donat", "charity", "dana", "daan", "temple", "church", "mosque",
        "gurudwara", "ngo", "zakat", "tithe", "offering", "relief", "alms", "seva",
    )

    private val GROWTH_DIGNITY_KEYWORDS = listOf(
        "learn", "course", "book", "educat", "tuition", "upskill", "seminar",
        "workshop", "gift", "hospitality", "guest", "host", "celebrat", "festival",
        "grooming", "salon", "fitness", "gym", "career", "skill", "mentor", "udemy", "coursera",
    )

    private val ESSENTIAL_KEYWORDS = listOf(
        "food", "grocer", "milk", "veg", "fruit", "rent", "home", "house", "housing",
        "bill", "utilit", "electric", "water", "gas", "internet", "wifi", "broadband",
        "mobile", "recharge", "health", "medic", "doctor", "hospital", "pharmacy",
        "insurance", "family", "kid", "child", "parent", "school", "college",
        "transport", "fuel", "petrol", "diesel", "commute", "metro", "bus", "train",
        "cab", "auto", "uber", "ola", "rapido", "blinkit", "zepto", "bigbasket", "dmart",
    )

    private val DISCRETIONARY_KEYWORDS = listOf(
        "shop", "entertain", "dining", "restaurant", "cafe", "coffee", "movie",
        "cinema", "ott", "netflix", "spotify", "prime", "hotstar", "game", "travel",
        "vacation", "trip", "hotel", "leisure", "hobby", "fashion", "cloth", "luxury",
        "party", "weekend", "snack", "treat", "swiggy", "zomato", "amazon", "flipkart",
        "myntra", "other",
    )

    fun builtInFrameworks(createdAt: String = ""): List<PresetFrameworkDefinition> = listOf(
        PresetFrameworkDefinition(
            framework = BudgetFramework(
                id = FRAMEWORK_VEDIC_ID,
                name = "Ancient Vedic Way",
                description = "35% Swajana · 30% Artha · 20% Kama · 10% Yashas · 5% Donation",
                isBuiltIn = true,
                createdAt = createdAt,
            ),
            buckets = listOf(
                FrameworkBucket(
                    frameworkId = FRAMEWORK_VEDIC_ID,
                    bucketKey = "swajana",
                    name = "Swajana",
                    subtitle = "Family & Essentials",
                    targetPercent = 35.0,
                    role = BucketRole.ESSENTIAL.wireValue,
                    colorHex = "#3B82F6",
                    sortOrder = 0,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_VEDIC_ID,
                    bucketKey = "artha",
                    name = "Artha",
                    subtitle = "Wealth, Savings & Debt",
                    targetPercent = 30.0,
                    role = BucketRole.WEALTH_SAVINGS.wireValue,
                    colorHex = "#10B981",
                    sortOrder = 1,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_VEDIC_ID,
                    bucketKey = "kama",
                    name = "Kama",
                    subtitle = "Joy & Lifestyle",
                    targetPercent = 20.0,
                    role = BucketRole.DISCRETIONARY.wireValue,
                    colorHex = "#F59E0B",
                    sortOrder = 2,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_VEDIC_ID,
                    bucketKey = "yashas",
                    name = "Yashas",
                    subtitle = "Growth, Dignity & Gifts",
                    targetPercent = 10.0,
                    role = BucketRole.DISCRETIONARY.wireValue,
                    colorHex = "#8B5CF6",
                    sortOrder = 3,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_VEDIC_ID,
                    bucketKey = "donation",
                    name = "Donation",
                    subtitle = "Dāna & Charity",
                    targetPercent = 5.0,
                    role = BucketRole.GIVING.wireValue,
                    colorHex = "#EC4899",
                    sortOrder = 4,
                ),
            ),
        ),
        PresetFrameworkDefinition(
            framework = BudgetFramework(
                id = FRAMEWORK_50_30_20_ID,
                name = "50/30/20 Modern",
                description = "50% Needs · 30% Wants · 20% Savings & Debt",
                isBuiltIn = true,
                createdAt = createdAt,
            ),
            buckets = listOf(
                FrameworkBucket(
                    frameworkId = FRAMEWORK_50_30_20_ID,
                    bucketKey = "needs",
                    name = "Needs",
                    subtitle = "Essentials & Obligations",
                    targetPercent = 50.0,
                    role = BucketRole.ESSENTIAL.wireValue,
                    colorHex = "#3B82F6",
                    sortOrder = 0,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_50_30_20_ID,
                    bucketKey = "wants",
                    name = "Wants",
                    subtitle = "Lifestyle & Leisure",
                    targetPercent = 30.0,
                    role = BucketRole.DISCRETIONARY.wireValue,
                    colorHex = "#F59E0B",
                    sortOrder = 1,
                ),
                FrameworkBucket(
                    frameworkId = FRAMEWORK_50_30_20_ID,
                    bucketKey = "savings",
                    name = "Savings & Debt",
                    subtitle = "Goals, Investing & Payoff",
                    targetPercent = 20.0,
                    role = BucketRole.WEALTH_SAVINGS.wireValue,
                    colorHex = "#10B981",
                    sortOrder = 2,
                ),
            ),
        ),
    )

    /**
     * Complementary starter categories offered (1-tap opt-in) when adopting a framework
     * so users immediately have categories for wealth, growth, and giving pillars.
     */
    fun starterCategoriesForFramework(frameworkId: String): List<Pair<String, Double?>> = when (frameworkId) {
        FRAMEWORK_VEDIC_ID -> listOf(
            "Investments & SIP" to null,
            "Learning & Gifts" to null,
            "Charity / Dāna" to null,
        )
        FRAMEWORK_50_30_20_ID -> listOf(
            "Investments & SIP" to null,
        )
        else -> emptyList()
    }

    fun inferBucketRoleForCategoryName(name: String): BucketRole {
        val lower = name.trim().lowercase(Locale.getDefault())
        return when {
            WEALTH_KEYWORDS.any { lower.contains(it) } -> BucketRole.WEALTH_SAVINGS
            GIVING_KEYWORDS.any { lower.contains(it) } -> BucketRole.GIVING
            ESSENTIAL_KEYWORDS.any { lower.contains(it) } -> BucketRole.ESSENTIAL
            GROWTH_DIGNITY_KEYWORDS.any { lower.contains(it) } -> BucketRole.DISCRETIONARY
            DISCRETIONARY_KEYWORDS.any { lower.contains(it) } -> BucketRole.DISCRETIONARY
            else -> BucketRole.DISCRETIONARY
        }
    }

    fun suggestBucketKey(
        categoryName: String,
        categoryType: String,
        frameworkId: String,
        buckets: List<FrameworkBucket>,
    ): String? {
        if (!categoryType.equals("expense", ignoreCase = true) || buckets.isEmpty()) return null
        val lower = categoryName.trim().lowercase(Locale.getDefault())

        if (frameworkId == FRAMEWORK_VEDIC_ID) {
            val preferredKey = when {
                WEALTH_KEYWORDS.any { lower.contains(it) } -> "artha"
                GIVING_KEYWORDS.any { lower.contains(it) } -> "donation"
                GROWTH_DIGNITY_KEYWORDS.any { lower.contains(it) } -> "yashas"
                ESSENTIAL_KEYWORDS.any { lower.contains(it) } -> "swajana"
                else -> "kama"
            }
            buckets.firstOrNull { it.bucketKey == preferredKey }?.let { return it.bucketKey }
        } else if (frameworkId == FRAMEWORK_50_30_20_ID) {
            val preferredKey = when {
                WEALTH_KEYWORDS.any { lower.contains(it) } -> "savings"
                ESSENTIAL_KEYWORDS.any { lower.contains(it) } -> "needs"
                else -> "wants"
            }
            buckets.firstOrNull { it.bucketKey == preferredKey }?.let { return it.bucketKey }
        }

        val inferredRole = inferBucketRoleForCategoryName(categoryName)
        return buckets.firstOrNull { BucketRole.fromWire(it.role) == inferredRole }?.bucketKey
            ?: buckets.firstOrNull { BucketRole.fromWire(it.role) == BucketRole.DISCRETIONARY }?.bucketKey
            ?: buckets.firstOrNull { BucketRole.fromWire(it.role) == BucketRole.ESSENTIAL }?.bucketKey
            ?: buckets.firstOrNull()?.bucketKey
    }

    fun suggestBucket(
        category: Category,
        frameworkId: String,
        buckets: List<FrameworkBucket>,
    ): FrameworkBucket? {
        val key = suggestBucketKey(category.name, category.type, frameworkId, buckets) ?: return null
        return buckets.firstOrNull { it.bucketKey == key }
    }

    fun buildDefaultMappings(
        frameworkId: String,
        categories: List<Category>,
        buckets: List<FrameworkBucket>,
    ): List<CategoryBucketMapping> {
        if (buckets.isEmpty()) return emptyList()
        return categories.mapNotNull { category ->
            val bucket = suggestBucket(category, frameworkId, buckets) ?: return@mapNotNull null
            CategoryBucketMapping(
                frameworkId = frameworkId,
                categoryId = category.id,
                bucketId = bucket.id,
            )
        }
    }

    fun validateBuckets(buckets: List<FrameworkBucket>): FrameworkValidationResult {
        if (buckets.size !in 2..6) {
            return FrameworkValidationResult(
                isValid = false,
                totalPercent = buckets.sumOf { it.targetPercent },
                errorMessage = "A framework must have between 2 and 6 pillars.",
                errorUi = UiText.Res(R.string.fw_val_bucket_count),
            )
        }
        if (buckets.any { it.name.isBlank() }) {
            return FrameworkValidationResult(
                isValid = false,
                totalPercent = buckets.sumOf { it.targetPercent },
                errorMessage = "Every pillar needs a name.",
                errorUi = UiText.Res(R.string.fw_val_bucket_name),
            )
        }
        if (buckets.any { it.targetPercent < 0.0 || it.targetPercent > 100.0 }) {
            return FrameworkValidationResult(
                isValid = false,
                totalPercent = buckets.sumOf { it.targetPercent },
                errorMessage = "Percentages must be between 0% and 100%.",
                errorUi = UiText.Res(R.string.fw_val_percent_range),
            )
        }
        val total = buckets.sumOf { it.targetPercent }
        if (abs(total - 100.0) > 0.05) {
            return FrameworkValidationResult(
                isValid = false,
                totalPercent = total,
                errorMessage = "Allocations must add up to 100% (currently ${"%.1f".format(Locale.US, total)}%).",
                errorUi = UiText.Res(R.string.fw_val_percent_sum, total),
            )
        }
        return FrameworkValidationResult(isValid = true, totalPercent = total)
    }

    /**
     * Proportionally scales custom bucket percentages so they sum cleanly to 100.0.
     */
    fun normalizePercentagesTo100(buckets: List<FrameworkBucket>): List<FrameworkBucket> {
        if (buckets.isEmpty()) return buckets
        val sanitized = buckets.map { it.targetPercent.coerceAtLeast(0.0) }
        val sum = sanitized.sum()
        if (sum <= 0.0) {
            val equalShare = ((1000.0 / buckets.size).roundToInt()) / 10.0
            val result = buckets.map { it.copy(targetPercent = equalShare) }.toMutableList()
            val remainder = ((100.0 - result.sumOf { it.targetPercent }) * 10.0).roundToInt() / 10.0
            result[0] = result[0].copy(targetPercent = (result[0].targetPercent + remainder).coerceAtLeast(0.0))
            return result
        }
        val scaled = sanitized.map { ((it / sum) * 1000.0).roundToInt() / 10.0 }.toMutableList()
        val diff = ((100.0 - scaled.sum()) * 10.0).roundToInt() / 10.0
        val maxIdx = scaled.indices.maxByOrNull { scaled[it] } ?: 0
        scaled[maxIdx] = (scaled[maxIdx] + diff).coerceIn(0.0, 100.0)
        return buckets.mapIndexed { idx, bucket -> bucket.copy(targetPercent = scaled[idx]) }
    }

    fun resolveMonthlyIncomeBasis(
        txns: List<TransactionRow>,
        recurringTransactions: List<RecurringTransaction>,
        year: Int,
        month: Int,
        incomeOverride: Double = 0.0,
    ): IncomeBasisResult {
        val actualMonthIncome = Calculations.monthSummary(txns, year, month).first
        val expectedRecurring = recurringTransactions
            .filter { it.isActive && it.type.equals("income", ignoreCase = true) }
            .sumOf { monthlyEquivalentAmount(it) }

        val targetYm = YearMonth.of(year, month)
        val trailingIncomes = (1L..3L).map { offset ->
            val ym = targetYm.minusMonths(offset)
            Calculations.monthSummary(txns, ym.year, ym.monthValue).first
        }.filter { it > 0.0 }
        val trailingAvg = if (trailingIncomes.isNotEmpty()) trailingIncomes.average() else 0.0

        val (resolvedAmount, source) = when {
            incomeOverride > 0.0 -> incomeOverride to IncomeBasisSource.CUSTOM_OVERRIDE
            expectedRecurring > 0.0 && expectedRecurring > actualMonthIncome ->
                expectedRecurring to IncomeBasisSource.RECURRING_INCOME
            actualMonthIncome > 0.0 && (trailingAvg <= 0.0 || actualMonthIncome >= trailingAvg * 0.6) ->
                actualMonthIncome to IncomeBasisSource.ACTUAL_MONTH_INCOME
            trailingAvg > actualMonthIncome ->
                trailingAvg to IncomeBasisSource.RECENT_AVERAGE
            actualMonthIncome > 0.0 ->
                actualMonthIncome to IncomeBasisSource.ACTUAL_MONTH_INCOME
            else -> 0.0 to IncomeBasisSource.NONE
        }

        return IncomeBasisResult(
            amount = resolvedAmount,
            source = source,
            actualMonthIncome = actualMonthIncome,
            expectedRecurringIncome = expectedRecurring,
            trailingThreeMonthAverage = trailingAvg,
        )
    }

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
    ): FrameworkMonthlySnapshot {
        val sortedBuckets = buckets.sortedWith(compareBy<FrameworkBucket> { it.sortOrder }.thenBy { it.id })
        val bucketById = sortedBuckets.associateBy { it.id }
        val expenseCategories = categories.filter { it.type.equals("expense", ignoreCase = true) }
        val explicitMappingByCategoryId = mappings
            .filter { it.frameworkId == framework.id && bucketById.containsKey(it.bucketId) }
            .associate { it.categoryId to it.bucketId }

        val unmappedCategories = expenseCategories.filter { !explicitMappingByCategoryId.containsKey(it.id) }
        val mappedCategoriesByBucketId = mutableMapOf<Long, MutableList<Category>>()
        for (cat in expenseCategories) {
            val bucketId = explicitMappingByCategoryId[cat.id] ?: continue
            mappedCategoriesByBucketId.getOrPut(bucketId) { mutableListOf() }.add(cat)
        }

        val incomeBasis = resolveMonthlyIncomeBasis(
            txns = txns,
            recurringTransactions = recurringTransactions,
            year = year,
            month = month,
            incomeOverride = incomeOverride,
        )
        val effectiveIncome = incomeBasis.amount

        // Sum month expenses by mapped bucket vs unmapped
        val (monthStart, monthEnd) = Calculations.monthRange(year, month)
        val trackedSpendByBucketId = mutableMapOf<Long, Double>()
        var unmappedExpenseAmount = 0.0

        for (row in txns) {
            val t = row.txn
            if (!t.type.equals("expense", ignoreCase = true)) continue
            val dateStr = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (dateStr < monthStart || dateStr > monthEnd) continue

            val amt = abs(t.amount)
            val bucketId = t.categoryId?.let { explicitMappingByCategoryId[it] }
            if (bucketId != null) {
                trackedSpendByBucketId[bucketId] = (trackedSpendByBucketId[bucketId] ?: 0.0) + amt
            } else {
                unmappedExpenseAmount += amt
            }
        }

        // Compute upcoming recurring expense bills remaining in the target month
        val upcomingByBucketId = mutableMapOf<Long, Double>()
        var unmappedUpcomingRecurring = 0.0
        if (includeUpcomingBills) {
            val ym = YearMonth.of(year, month)
            val monthStartDate = ym.atDay(1)
            val monthEndDate = ym.atEndOfMonth()
            val windowStart = when {
                referenceDate.year == year && referenceDate.monthValue == month -> referenceDate
                referenceDate.isBefore(monthStartDate) -> monthStartDate
                else -> monthEndDate.plusDays(1) // past month -> no remaining upcoming bills
            }

            if (!windowStart.isAfter(monthEndDate)) {
                for (rec in recurringTransactions) {
                    if (!rec.isActive || !rec.type.equals("expense", ignoreCase = true)) continue
                    val amount = countRecurringOccurrencesInWindow(rec, windowStart, monthEndDate) * abs(rec.amount)
                    if (amount <= 0.0) continue

                    val bucketId = rec.categoryId?.let { explicitMappingByCategoryId[it] }
                    if (bucketId != null) {
                        upcomingByBucketId[bucketId] = (upcomingByBucketId[bucketId] ?: 0.0) + amount
                    } else {
                        unmappedUpcomingRecurring += amount
                    }
                }
            }
        }

        // Separate spendable vs protected bucket totals
        val spendableRoles = setOf(BucketRole.ESSENTIAL, BucketRole.DISCRETIONARY)
        val targetByBucketId = sortedBuckets.associate { it.id to (effectiveIncome * (it.targetPercent / 100.0)) }

        val nonWealthCommittedTotal = run {
            val nonWealthBuckets = sortedBuckets.filter { BucketRole.fromWire(it.role) != BucketRole.WEALTH_SAVINGS }
            val perBucketCommitted = nonWealthBuckets.sumOf { b ->
                val actualPlusUpcoming = (trackedSpendByBucketId[b.id] ?: 0.0) + (upcomingByBucketId[b.id] ?: 0.0)
                val target = targetByBucketId[b.id] ?: 0.0
                maxOf(actualPlusUpcoming, target)
            }
            perBucketCommitted + unmappedExpenseAmount + unmappedUpcomingRecurring
        }

        val totalExplicitWealthSpent = sortedBuckets
            .filter { BucketRole.fromWire(it.role) == BucketRole.WEALTH_SAVINGS }
            .sumOf { trackedSpendByBucketId[it.id] ?: 0.0 }

        val primaryWealthBucketId = sortedBuckets
            .firstOrNull { BucketRole.fromWire(it.role) == BucketRole.WEALTH_SAVINGS }
            ?.id

        val retainedWealthSurplus = if (countUnspentAsWealthBucket && primaryWealthBucketId != null) {
            (incomeBasis.actualMonthIncome - nonWealthCommittedTotal - totalExplicitWealthSpent).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val bucketStatuses = sortedBuckets.map { bucket ->
            val role = BucketRole.fromWire(bucket.role)
            val targetAmount = targetByBucketId[bucket.id] ?: 0.0
            val trackedSpend = trackedSpendByBucketId[bucket.id] ?: 0.0
            val retainedSurplus = if (bucket.id == primaryWealthBucketId) retainedWealthSurplus else 0.0
            val actualAmount = trackedSpend + retainedSurplus
            val upcomingCommitted = upcomingByBucketId[bucket.id] ?: 0.0
            val remaining = targetAmount - actualAmount - upcomingCommitted
            val actualPct = if (effectiveIncome > 0.0) (actualAmount / effectiveIncome) * 100.0 else 0.0
            val utilization = if (targetAmount > 0.0) (actualAmount + upcomingCommitted) / targetAmount else 0.0

            val health = if (role.isProtected) {
                when {
                    targetAmount <= 0.0 -> BucketHealthStatus.ON_TRACK
                    actualAmount >= targetAmount -> BucketHealthStatus.FULFILLED
                    else -> BucketHealthStatus.UNDER_ALLOCATED
                }
            } else {
                when {
                    targetAmount <= 0.0 -> if (actualAmount > 0.0) BucketHealthStatus.EXCEEDED else BucketHealthStatus.ON_TRACK
                    utilization > 1.0 -> BucketHealthStatus.EXCEEDED
                    utilization >= 0.85 -> BucketHealthStatus.NEAR_LIMIT
                    else -> BucketHealthStatus.ON_TRACK
                }
            }

            BucketStatus(
                bucket = bucket,
                role = role,
                targetAmount = targetAmount,
                trackedSpendAmount = trackedSpend,
                retainedSurplusAmount = retainedSurplus,
                actualAmount = actualAmount,
                upcomingCommittedAmount = upcomingCommitted,
                remainingAmount = remaining,
                actualPercentOfIncome = actualPct,
                utilizationRatio = utilization,
                mappedCategories = mappedCategoriesByBucketId[bucket.id] ?: emptyList(),
                health = health,
            )
        }

        val spendableStatuses = bucketStatuses.filter { it.role in spendableRoles }
        val discretionaryStatuses = bucketStatuses.filter { it.role == BucketRole.DISCRETIONARY }

        val spendableMonthlyPool = spendableStatuses.sumOf { it.targetAmount }
        val protectedTargetAmount = bucketStatuses.filter { it.role.isProtected }.sumOf { it.targetAmount }
        val spentFromSpendable = spendableStatuses.sumOf { it.trackedSpendAmount }
        val upcomingFromSpendable = spendableStatuses.sumOf { it.upcomingCommittedAmount } + unmappedUpcomingRecurring

        val frameworkRemaining = spendableMonthlyPool - spentFromSpendable - unmappedExpenseAmount - upcomingFromSpendable

        // Liquid balance excludes credit-card-type accounts; unpaid card bills due on/before monthEnd are reserved from cash.
        val liquidAccounts = accounts.filter { !it.type.equals("card", ignoreCase = true) }
        val liquidBalance = Calculations.totalBalance(liquidAccounts, txns)

        val monthEndDate = YearMonth.of(year, month).atEndOfMonth()
        val unpaidCardBillsDue = if (includeUpcomingBills) {
            creditCards
                .filter { !it.isPaid && it.totalDue > 0.0 }
                .filter { card ->
                    val parsedDue = card.dueDate?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
                    parsedDue == null || !parsedDue.isAfter(monthEndDate)
                }
                .sumOf { it.totalDue }
        } else {
            0.0
        }

        val liquidityAvailableAfterBills = liquidBalance - upcomingFromSpendable - unpaidCardBillsDue
        val hasAccounts = liquidAccounts.isNotEmpty()
        val isLiquidityConstrained = capByLiquidity && hasAccounts && liquidityAvailableAfterBills < frameworkRemaining

        val effectiveMonthlySafeToSpend = if (capByLiquidity && hasAccounts) {
            minOf(frameworkRemaining, liquidityAvailableAfterBills)
        } else {
            frameworkRemaining
        }

        val ym = YearMonth.of(year, month)
        val daysRemainingInMonth = when {
            referenceDate.year == year && referenceDate.monthValue == month ->
                (ym.lengthOfMonth() - referenceDate.dayOfMonth + 1).coerceAtLeast(1)
            referenceDate.isBefore(ym.atDay(1)) -> ym.lengthOfMonth()
            else -> 1
        }

        val dailySafeToSpend = (effectiveMonthlySafeToSpend.coerceAtLeast(0.0)) / daysRemainingInMonth

        val discretionaryRawRemaining = discretionaryStatuses.sumOf { it.remainingAmount }
        val discretionaryRemaining = if (effectiveMonthlySafeToSpend < discretionaryRawRemaining) {
            effectiveMonthlySafeToSpend
        } else {
            discretionaryRawRemaining
        }
        val discretionaryDailySafeToSpend = (discretionaryRemaining.coerceAtLeast(0.0)) / daysRemainingInMonth

        val safeStatus = when {
            effectiveIncome <= 0.0 -> SafeToSpendStatus.NO_INCOME_BASELINE
            frameworkRemaining < 0.0 -> SafeToSpendStatus.OVER_BUDGET
            isLiquidityConstrained -> SafeToSpendStatus.CASH_CONSTRAINED
            spendableMonthlyPool > 0.0 && effectiveMonthlySafeToSpend <= spendableMonthlyPool * 0.15 -> SafeToSpendStatus.TIGHT
            else -> SafeToSpendStatus.COMFORTABLE
        }

        return FrameworkMonthlySnapshot(
            framework = framework,
            year = year,
            month = month,
            incomeBasis = incomeBasis,
            bucketStatuses = bucketStatuses,
            unmappedCategories = unmappedCategories,
            unmappedExpenseAmount = unmappedExpenseAmount,
            safeToSpend = SafeToSpendSummary(
                effectiveMonthlyIncome = effectiveIncome,
                incomeBasisSource = incomeBasis.source,
                spendableMonthlyPool = spendableMonthlyPool,
                protectedTargetAmount = protectedTargetAmount,
                spentFromSpendable = spentFromSpendable,
                unmappedExpenseAmount = unmappedExpenseAmount,
                upcomingRecurringBills = upcomingFromSpendable,
                unpaidCreditCardBillsDue = unpaidCardBillsDue,
                frameworkRemaining = frameworkRemaining,
                liquidAccountsBalance = liquidBalance,
                liquidityAvailableAfterBills = liquidityAvailableAfterBills,
                effectiveMonthlySafeToSpend = effectiveMonthlySafeToSpend,
                dailySafeToSpend = dailySafeToSpend,
                discretionaryRemaining = discretionaryRemaining,
                discretionaryDailySafeToSpend = discretionaryDailySafeToSpend,
                daysRemainingInMonth = daysRemainingInMonth,
                isLiquidityConstrained = isLiquidityConstrained,
                status = safeStatus,
            ),
        )
    }

    fun generateFrameworkInsights(
        snapshot: FrameworkMonthlySnapshot,
        currencySymbol: String = "₹",
    ): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()
        val sts = snapshot.safeToSpend

        if (sts.effectiveMonthlyIncome > 0.0) {
            val dailySafeInt = sts.dailySafeToSpend.toInt()
            val statusTitle = when (sts.status) {
                SafeToSpendStatus.OVER_BUDGET -> "Framework Living Pool Exceeded"
                SafeToSpendStatus.CASH_CONSTRAINED -> "Safe-to-Spend Limited by Cash Balance"
                SafeToSpendStatus.TIGHT -> "Safe-to-Spend Running Tight"
                SafeToSpendStatus.COMFORTABLE -> "Safe to Spend: $currencySymbol$dailySafeInt/day"
                SafeToSpendStatus.NO_INCOME_BASELINE -> "Set Monthly Income for Safe-to-Spend"
            }
            val statusTitleUi = when (sts.status) {
                SafeToSpendStatus.OVER_BUDGET -> UiText.Res(R.string.fw_insight_over_budget_title)
                SafeToSpendStatus.CASH_CONSTRAINED -> UiText.Res(R.string.fw_insight_cash_constrained_title)
                SafeToSpendStatus.TIGHT -> UiText.Res(R.string.fw_insight_tight_title)
                SafeToSpendStatus.COMFORTABLE -> UiText.Res(R.string.fw_insight_comfortable_title, currencySymbol, dailySafeInt)
                SafeToSpendStatus.NO_INCOME_BASELINE -> UiText.Res(R.string.fw_insight_no_income_title)
            }
            val desc = when (sts.status) {
                SafeToSpendStatus.OVER_BUDGET ->
                    "Living expenses exceed your ${snapshot.framework.name} spendable pool by $currencySymbol${abs(sts.frameworkRemaining).toInt()}."
                SafeToSpendStatus.CASH_CONSTRAINED ->
                    "Framework allows $currencySymbol${sts.frameworkRemaining.toInt()}, but liquid cash after bills limits you to $currencySymbol${sts.liquidityAvailableAfterBills.coerceAtLeast(0.0).toInt()}."
                else ->
                    "$currencySymbol${sts.effectiveMonthlySafeToSpend.coerceAtLeast(0.0).toInt()} left across ${sts.daysRemainingInMonth} days this month."
            }
            val descUi = when (sts.status) {
                SafeToSpendStatus.OVER_BUDGET -> UiText.Res(
                    R.string.fw_insight_over_budget_desc,
                    DisplayNameMapper.frameworkNameUiText(snapshot.framework),
                    currencySymbol,
                    abs(sts.frameworkRemaining).toInt(),
                )
                SafeToSpendStatus.CASH_CONSTRAINED -> UiText.Res(
                    R.string.fw_insight_cash_constrained_desc,
                    currencySymbol,
                    sts.frameworkRemaining.toInt(),
                    sts.liquidityAvailableAfterBills.coerceAtLeast(0.0).toInt(),
                )
                else -> UiText.Res(
                    R.string.fw_insight_days_left_desc,
                    currencySymbol,
                    sts.effectiveMonthlySafeToSpend.coerceAtLeast(0.0).toInt(),
                    sts.daysRemainingInMonth,
                )
            }
            insights.add(
                SmartInsight(
                    id = "safe_to_spend_status",
                    iconType = "savings",
                    title = statusTitle,
                    description = desc,
                    highlightText = "$currencySymbol$dailySafeInt/day",
                    isPositive = sts.status == SafeToSpendStatus.COMFORTABLE,
                    titleUi = statusTitleUi,
                    descriptionUi = descUi,
                    highlightUi = UiText.Res(R.string.fw_insight_daily_highlight, currencySymbol, dailySafeInt),
                )
            )
        }

        // Highlight the most over-budget spendable bucket or under-allocated protected bucket
        val exceededBucket = snapshot.bucketStatuses
            .filter { !it.role.isProtected && it.health == BucketHealthStatus.EXCEEDED }
            .maxByOrNull { it.utilizationRatio }
        if (exceededBucket != null) {
            val overAmt = abs(exceededBucket.remainingAmount).toInt()
            val bucketNameUi = DisplayNameMapper.bucketNameUiText(exceededBucket.bucket)
            insights.add(
                SmartInsight(
                    id = "framework_bucket_over_${exceededBucket.bucket.bucketKey}",
                    iconType = "trend_up",
                    title = "${exceededBucket.bucket.name} Above ${exceededBucket.bucket.targetPercent.toInt()}% Target",
                    description = "Spent ${exceededBucket.actualPercentOfIncome.toInt()}% of income ($currencySymbol$overAmt over target).",
                    highlightText = "+$currencySymbol$overAmt over",
                    isPositive = false,
                    titleUi = UiText.Res(
                        R.string.fw_insight_bucket_over_title,
                        bucketNameUi,
                        exceededBucket.bucket.targetPercent.toInt(),
                    ),
                    descriptionUi = UiText.Res(
                        R.string.fw_insight_bucket_over_desc,
                        exceededBucket.actualPercentOfIncome.toInt(),
                        currencySymbol,
                        overAmt,
                    ),
                    highlightUi = UiText.Res(R.string.fw_insight_bucket_over_highlight, currencySymbol, overAmt),
                )
            )
        }

        val wealthBucket = snapshot.bucketStatuses.firstOrNull { it.role == BucketRole.WEALTH_SAVINGS }
        if (wealthBucket != null && wealthBucket.targetAmount > 0.0) {
            val isFulfilled = wealthBucket.health == BucketHealthStatus.FULFILLED
            val gap = (wealthBucket.targetAmount - wealthBucket.actualAmount).coerceAtLeast(0.0).toInt()
            val bucketNameUi = DisplayNameMapper.bucketNameUiText(wealthBucket.bucket)
            val bucketSubUi = DisplayNameMapper.bucketSubtitleUiText(wealthBucket.bucket)
            val actualPctInt = wealthBucket.actualPercentOfIncome.toInt()
            val targetPctInt = wealthBucket.bucket.targetPercent.toInt()
            insights.add(
                SmartInsight(
                    id = "framework_wealth_${wealthBucket.bucket.bucketKey}",
                    iconType = "savings",
                    title = if (isFulfilled) {
                        "${wealthBucket.bucket.name} Goal Fulfilled"
                    } else {
                        "${wealthBucket.bucket.name} at $actualPctInt% vs $targetPctInt%"
                    },
                    description = if (isFulfilled) {
                        "Allocated $currencySymbol${wealthBucket.actualAmount.toInt()} toward ${wealthBucket.bucket.subtitle.lowercase(Locale.getDefault())}."
                    } else {
                        "$currencySymbol$gap left to allocate to reach your $targetPctInt% target."
                    },
                    highlightText = "$actualPctInt% / $targetPctInt%",
                    isPositive = isFulfilled,
                    titleUi = if (isFulfilled) {
                        UiText.Res(R.string.fw_insight_wealth_fulfilled_title, bucketNameUi)
                    } else {
                        UiText.Res(R.string.fw_insight_wealth_under_title, bucketNameUi, actualPctInt, targetPctInt)
                    },
                    descriptionUi = if (isFulfilled) {
                        UiText.Res(R.string.fw_insight_wealth_fulfilled_desc, currencySymbol, wealthBucket.actualAmount.toInt(), bucketSubUi)
                    } else {
                        UiText.Res(R.string.fw_insight_wealth_under_desc, currencySymbol, gap, targetPctInt)
                    },
                    highlightUi = UiText.Plain("$actualPctInt% / $targetPctInt%"),
                )
            )
        }

        return insights
    }

    fun evaluateFrameworkPeriod(
        framework: BudgetFramework,
        buckets: List<FrameworkBucket>,
        mappings: List<CategoryBucketMapping>,
        txns: List<TransactionRow>,
        startDate: String,
        endDate: String,
        countUnspentAsWealthBucket: Boolean = true,
    ): FrameworkPeriodMix {
        val sortedBuckets = buckets.sortedWith(compareBy<FrameworkBucket> { it.sortOrder }.thenBy { it.id })
        val bucketById = sortedBuckets.associateBy { it.id }
        val bucketIdByCategoryId = mappings
            .filter { it.frameworkId == framework.id && bucketById.containsKey(it.bucketId) }
            .associate { it.categoryId to it.bucketId }

        var totalIncome = 0.0
        var totalExpense = 0.0
        var unmappedExpense = 0.0
        val trackedByBucketId = mutableMapOf<Long, Double>()

        for (row in txns) {
            val t = row.txn
            val dateStr = if (t.txnDate.length >= 10) t.txnDate.substring(0, 10) else t.txnDate
            if (dateStr < startDate || dateStr > endDate) continue
            val amt = abs(t.amount)
            when {
                t.type.equals("income", ignoreCase = true) -> totalIncome += amt
                t.type.equals("expense", ignoreCase = true) -> {
                    totalExpense += amt
                    val bucketId = t.categoryId?.let { bucketIdByCategoryId[it] }
                    if (bucketId != null) {
                        trackedByBucketId[bucketId] = (trackedByBucketId[bucketId] ?: 0.0) + amt
                    } else {
                        unmappedExpense += amt
                    }
                }
            }
        }

        val primaryWealthBucketId = sortedBuckets
            .firstOrNull { BucketRole.fromWire(it.role) == BucketRole.WEALTH_SAVINGS }
            ?.id

        val retainedWealthSurplus = if (countUnspentAsWealthBucket && primaryWealthBucketId != null && totalIncome > 0.0) {
            val nonWealthCommitted = sortedBuckets
                .filter { BucketRole.fromWire(it.role) != BucketRole.WEALTH_SAVINGS }
                .sumOf { b ->
                    val actual = trackedByBucketId[b.id] ?: 0.0
                    val target = totalIncome * (b.targetPercent / 100.0)
                    maxOf(actual, target)
                } + unmappedExpense
            val totalExplicitWealth = sortedBuckets
                .filter { BucketRole.fromWire(it.role) == BucketRole.WEALTH_SAVINGS }
                .sumOf { trackedByBucketId[it.id] ?: 0.0 }
            (totalIncome - nonWealthCommitted - totalExplicitWealth).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val usesExpenseDenominator = totalIncome <= 0.0 && totalExpense > 0.0
        val denominator = when {
            totalIncome > 0.0 -> totalIncome
            totalExpense > 0.0 -> totalExpense
            else -> 0.0
        }

        val rows = sortedBuckets.map { bucket ->
            val role = BucketRole.fromWire(bucket.role)
            val tracked = trackedByBucketId[bucket.id] ?: 0.0
            val retained = if (bucket.id == primaryWealthBucketId && !usesExpenseDenominator) retainedWealthSurplus else 0.0
            val actual = tracked + retained
            val pct = if (denominator > 0.0) (actual / denominator) * 100.0 else 0.0
            FrameworkPeriodBucketRow(
                bucket = bucket,
                role = role,
                targetPercent = bucket.targetPercent,
                actualPercent = pct,
                trackedAmount = tracked,
                retainedSurplusAmount = retained,
                actualAmount = actual,
            )
        }

        return FrameworkPeriodMix(
            framework = framework,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            unmappedExpense = unmappedExpense,
            usesExpenseDenominator = usesExpenseDenominator,
            rows = rows,
        )
    }

    private fun monthlyEquivalentAmount(rec: RecurringTransaction): Double {
        val amt = abs(rec.amount)
        return when (rec.frequency.lowercase(Locale.getDefault())) {
            "daily" -> amt * 30.0
            "weekly" -> amt * 4.33
            "yearly" -> amt / 12.0
            else -> amt
        }
    }

    private fun countRecurringOccurrencesInWindow(
        rec: RecurringTransaction,
        windowStart: LocalDate,
        windowEnd: LocalDate,
    ): Int {
        val maxRemaining = if (rec.isEmi && rec.totalInstallments != null) {
            rec.remainingInstallments
        } else {
            Int.MAX_VALUE
        }
        if (maxRemaining <= 0) return 0
        var next = runCatching { LocalDate.parse(rec.nextDueDate.take(10)) }.getOrNull() ?: return 0
        val freq = rec.frequency.lowercase(Locale.getDefault())
        var count = 0
        var guard = 0
        while (!next.isAfter(windowEnd) && count < maxRemaining && guard < 400) {
            guard++
            if (!next.isBefore(windowStart)) {
                count++
            }
            val advanced = when (freq) {
                "daily" -> next.plusDays(1)
                "weekly" -> next.plusWeeks(1)
                "yearly" -> next.plusYears(1)
                else -> next.plusMonths(1)
            }
            if (!advanced.isAfter(next)) break
            next = advanced
        }
        return count
    }
}
