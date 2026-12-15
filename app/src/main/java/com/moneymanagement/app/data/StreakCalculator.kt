package com.moneymanagement.app.data

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class DayMomentumStatus(
    val date: LocalDate,
    val dayLabel: String,
    val isActive: Boolean,
    val isNoSpendCheckIn: Boolean,
    val isToday: Boolean,
)

data class MomentumSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val weeklyTrackedDays: Int,
    val weeklyDays: List<DayMomentumStatus>,
    val checkedInToday: Boolean,
    val hasTransactionToday: Boolean,
    val hasExpenseToday: Boolean = false,
    val canCheckInNoSpendToday: Boolean,
)

data class GoalMilestoneProgress(
    val percentage: Int,
    val nextMilestonePct: Int?,
    val amountToNextMilestone: Double,
    val amountToFinish: Double,
    val isNearFinish: Boolean,
    val isComplete: Boolean,
)

data class EmergencyMilestoneProgress(
    val nextMonthMilestone: Int?,
    val amountToNextMonth: Double,
    val monthlyBaseline: Double,
    val milestoneMonths: List<Int>,
)

/**
 * Pure Kotlin calculator for Goal Gradient motivation signals:
 * - Active daily tracking / no-spend check-in streaks & 7-day rolling momentum
 * - Savings goal milestone proximity
 * - Emergency fund runway checkpoints
 */
object StreakCalculator {

    private val GOAL_MILESTONE_PCTS = listOf(25, 50, 75, 100)
    private val EMERGENCY_STANDARD_MONTHS = listOf(1, 3, 6, 9, 12)

    fun computeMomentum(
        transactions: List<TransactionRow>,
        noSpendCheckInDates: Set<String>,
        today: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault(),
    ): MomentumSummary {
        val nonTransferTxns = transactions.filter {
            !it.txn.type.equals(Transaction.TYPE_TRANSFER, ignoreCase = true)
        }
        val txnDates = nonTransferTxns
            .mapNotNull { parseIsoDatePrefix(it.txn.txnDate) }
            .toSet()
        val expenseDates = nonTransferTxns
            .filter { it.txn.type.equals(Transaction.TYPE_EXPENSE, ignoreCase = true) }
            .mapNotNull { parseIsoDatePrefix(it.txn.txnDate) }
            .toSet()
        val checkInDates = noSpendCheckInDates
            .mapNotNull { parseIsoDatePrefix(it) }
            .toSet()
        val effectiveCheckInDates = checkInDates - expenseDates

        val activeDates = txnDates + effectiveCheckInDates
        val hasTransactionToday = today in txnDates
        val hasExpenseToday = today in expenseDates
        val checkedInToday = today in effectiveCheckInDates
        val canCheckInNoSpendToday = !hasExpenseToday && !checkedInToday

        // Preserve yesterday's active streak during today until the user misses the whole day.
        var cursor = when {
            today in activeDates -> today
            today.minusDays(1) in activeDates -> today.minusDays(1)
            else -> null
        }
        var currentStreak = 0
        while (cursor != null && cursor in activeDates) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        val sortedUnique = activeDates.sorted()
        var longestStreak = 0
        var run = 0
        var prevDate: LocalDate? = null
        for (date in sortedUnique) {
            if (prevDate != null && prevDate.plusDays(1) == date) {
                run++
            } else {
                run = 1
            }
            if (run > longestStreak) longestStreak = run
            prevDate = date
        }

        val weeklyDays = (6L downTo 0L).map { offset ->
            val day = today.minusDays(offset)
            val label = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)
            DayMomentumStatus(
                date = day,
                dayLabel = label,
                isActive = day in activeDates,
                isNoSpendCheckIn = day in effectiveCheckInDates && day !in txnDates,
                isToday = day == today,
            )
        }

        return MomentumSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak.coerceAtLeast(currentStreak),
            weeklyTrackedDays = weeklyDays.count { it.isActive },
            weeklyDays = weeklyDays,
            checkedInToday = checkedInToday,
            hasTransactionToday = hasTransactionToday,
            hasExpenseToday = hasExpenseToday,
            canCheckInNoSpendToday = canCheckInNoSpendToday,
        )
    }

    fun computeGoalMilestones(currentAmount: Double, targetAmount: Double): GoalMilestoneProgress {
        if (targetAmount <= 0.0) {
            return GoalMilestoneProgress(
                percentage = 0,
                nextMilestonePct = 25,
                amountToNextMilestone = 0.0,
                amountToFinish = 0.0,
                isNearFinish = false,
                isComplete = false,
            )
        }
        val ratio = (currentAmount / targetAmount).coerceIn(0.0, 1.0)
        val percentage = (ratio * 100.0).toInt()
        val isComplete = currentAmount >= targetAmount
        val nextMilestonePct = if (isComplete) {
            null
        } else {
            GOAL_MILESTONE_PCTS.firstOrNull { it > percentage } ?: 100
        }
        val amountToNext = if (nextMilestonePct != null) {
            ((nextMilestonePct / 100.0) * targetAmount - currentAmount).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val amountToFinish = (targetAmount - currentAmount).coerceAtLeast(0.0)
        return GoalMilestoneProgress(
            percentage = percentage,
            nextMilestonePct = nextMilestonePct,
            amountToNextMilestone = amountToNext,
            amountToFinish = amountToFinish,
            isNearFinish = !isComplete && ratio >= 0.75,
            isComplete = isComplete,
        )
    }

    fun computeEmergencyMilestones(
        totalSaved: Double,
        monthlyBaseline: Double,
        targetMonths: Int,
    ): EmergencyMilestoneProgress {
        val safeTargetMonths = targetMonths.coerceAtLeast(1)
        val checkpoints = (EMERGENCY_STANDARD_MONTHS.filter { it <= safeTargetMonths } + safeTargetMonths)
            .distinct()
            .sorted()
        if (monthlyBaseline <= 0.0) {
            return EmergencyMilestoneProgress(
                nextMonthMilestone = checkpoints.firstOrNull(),
                amountToNextMonth = 0.0,
                monthlyBaseline = 0.0,
                milestoneMonths = checkpoints,
            )
        }
        val nextMonth = checkpoints.firstOrNull { totalSaved + 0.01 < it * monthlyBaseline }
        val gap = if (nextMonth != null) {
            (nextMonth * monthlyBaseline - totalSaved).coerceAtLeast(0.0)
        } else {
            0.0
        }
        return EmergencyMilestoneProgress(
            nextMonthMilestone = nextMonth,
            amountToNextMonth = gap,
            monthlyBaseline = monthlyBaseline,
            milestoneMonths = checkpoints,
        )
    }

    private fun parseIsoDatePrefix(raw: String?): LocalDate? {
        val prefix = raw?.trim()?.take(10) ?: return null
        if (prefix.length < 10) return null
        return runCatching { LocalDate.parse(prefix) }.getOrNull()
    }
}
