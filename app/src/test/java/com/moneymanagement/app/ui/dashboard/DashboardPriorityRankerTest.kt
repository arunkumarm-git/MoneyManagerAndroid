package com.moneymanagement.app.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardPriorityRankerTest {

    @Test
    fun planDashboardBanners_capsVisibleAtTwoAndRanksUrgentItemsFirst() {
        val plan = DashboardPriorityRanker.planDashboardBanners(
            hasCardAlerts = true,
            hasPendingSms = true,
            hasUpcomingReminders = true,
            hasEndingTrial = true,
            hasMonthlyWrapped = true,
            hasScanSmsQuick = false,
            maxVisible = 2,
        )

        assertEquals(
            listOf(DashboardBannerKind.CARD_ALERT, DashboardBannerKind.PENDING_SMS),
            plan.visibleBanners,
        )
        assertEquals(
            listOf(
                DashboardBannerKind.PAYMENT_REMINDERS,
                DashboardBannerKind.TRIAL_ENDING,
                DashboardBannerKind.MONTHLY_WRAPPED,
            ),
            plan.collapsedBanners,
        )
        assertEquals(DashboardFocalTarget.URGENT_CARD_ALERT, plan.focalTarget)
    }

    @Test
    fun planDashboardBanners_focusesPendingSmsWhenNoCardAlert() {
        val plan = DashboardPriorityRanker.planDashboardBanners(
            hasCardAlerts = false,
            hasPendingSms = true,
            hasUpcomingReminders = false,
            hasEndingTrial = false,
            hasMonthlyWrapped = true,
            hasScanSmsQuick = false,
        )

        assertEquals(
            listOf(DashboardBannerKind.PENDING_SMS, DashboardBannerKind.MONTHLY_WRAPPED),
            plan.visibleBanners,
        )
        assertTrue(plan.collapsedBanners.isEmpty())
        assertEquals(DashboardFocalTarget.PENDING_SMS, plan.focalTarget)
    }

    @Test
    fun planDashboardBanners_focusesSafeToSpendWhenCalmDay() {
        val plan = DashboardPriorityRanker.planDashboardBanners(
            hasCardAlerts = false,
            hasPendingSms = false,
            hasUpcomingReminders = false,
            hasEndingTrial = false,
            hasMonthlyWrapped = false,
            hasScanSmsQuick = true,
        )

        assertEquals(listOf(DashboardBannerKind.SCAN_SMS_QUICK), plan.visibleBanners)
        assertEquals(DashboardFocalTarget.SAFE_TO_SPEND, plan.focalTarget)
    }
}
