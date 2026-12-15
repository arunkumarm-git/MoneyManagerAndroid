package com.moneymanagement.app.ui.dashboard

enum class DashboardBannerKind {
    CARD_ALERT,
    PENDING_SMS,
    PAYMENT_REMINDERS,
    TRIAL_ENDING,
    MONTHLY_WRAPPED,
    SCAN_SMS_QUICK,
}

enum class DashboardFocalTarget {
    URGENT_CARD_ALERT,
    PENDING_SMS,
    SAFE_TO_SPEND,
}

data class DashboardBannerPlan(
    val visibleBanners: List<DashboardBannerKind>,
    val collapsedBanners: List<DashboardBannerKind>,
    val focalTarget: DashboardFocalTarget,
)

/**
 * Consolidates competing contextual dashboard banners to prevent Choice Overload
 * and isolates a single focal card via the Von Restorff Effect.
 */
object DashboardPriorityRanker {

    fun planDashboardBanners(
        hasCardAlerts: Boolean,
        hasPendingSms: Boolean,
        hasUpcomingReminders: Boolean,
        hasEndingTrial: Boolean,
        hasMonthlyWrapped: Boolean,
        hasScanSmsQuick: Boolean,
        maxVisible: Int = 2,
    ): DashboardBannerPlan {
        val active = buildList {
            if (hasCardAlerts) add(DashboardBannerKind.CARD_ALERT)
            if (hasPendingSms) add(DashboardBannerKind.PENDING_SMS)
            if (hasUpcomingReminders) add(DashboardBannerKind.PAYMENT_REMINDERS)
            if (hasEndingTrial) add(DashboardBannerKind.TRIAL_ENDING)
            if (hasMonthlyWrapped) add(DashboardBannerKind.MONTHLY_WRAPPED)
            if (hasScanSmsQuick) add(DashboardBannerKind.SCAN_SMS_QUICK)
        }
        val limit = maxVisible.coerceAtLeast(1)
        val focalTarget = when {
            hasCardAlerts -> DashboardFocalTarget.URGENT_CARD_ALERT
            hasPendingSms -> DashboardFocalTarget.PENDING_SMS
            else -> DashboardFocalTarget.SAFE_TO_SPEND
        }
        return DashboardBannerPlan(
            visibleBanners = active.take(limit),
            collapsedBanners = active.drop(limit),
            focalTarget = focalTarget,
        )
    }
}
