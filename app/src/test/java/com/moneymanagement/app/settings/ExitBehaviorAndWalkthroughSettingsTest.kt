package com.moneymanagement.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ExitBehaviorAndWalkthroughSettingsTest {

    @Before
    fun setUp() {
        AppSettings.resetForTest()
    }

    @Test
    fun exitBehavior_fromKeyResolvesKnownAndDefaultsToConfirmDialog() {
        assertEquals(ExitBehavior.CONFIRM_DIALOG, ExitBehavior.fromKey(null))
        assertEquals(ExitBehavior.CONFIRM_DIALOG, ExitBehavior.fromKey("unknown_mode"))
        assertEquals(ExitBehavior.CONFIRM_DIALOG, ExitBehavior.fromKey("confirm_dialog"))
        assertEquals(ExitBehavior.DOUBLE_BACK, ExitBehavior.fromKey("double_back"))
        assertEquals(ExitBehavior.INSTANT_EXIT, ExitBehavior.fromKey("instant_exit"))
    }

    @Test
    fun exitBehavior_updatesStateFlowCleanly() {
        assertEquals(ExitBehavior.CONFIRM_DIALOG, AppSettings.exitBehavior.value)
        AppSettings.setExitBehavior(ExitBehavior.DOUBLE_BACK)
        assertEquals(ExitBehavior.DOUBLE_BACK, AppSettings.exitBehavior.value)
        AppSettings.setExitBehavior(ExitBehavior.INSTANT_EXIT)
        assertEquals(ExitBehavior.INSTANT_EXIT, AppSettings.exitBehavior.value)
    }

    @Test
    fun walkthroughLifecycle_tracksStartCompleteSkipAndReplay() {
        AppSettings.startInteractiveWalkthrough()
        assertTrue(AppSettings.walkthroughPending.value)
        assertFalse(AppSettings.walkthroughSkippedAll.value)

        AppSettings.completeDashboardWalkthrough()
        assertFalse(AppSettings.walkthroughPending.value)
        assertFalse(AppSettings.walkthroughSkippedAll.value)

        AppSettings.markFeatureTipSeen(WalkthroughFeature.TRANSACTIONS)
        assertTrue(AppSettings.seenTransactionsTip.value)
        assertFalse(AppSettings.seenFrameworkTip.value)

        AppSettings.skipAllWalkthrough()
        assertFalse(AppSettings.walkthroughPending.value)
        assertTrue(AppSettings.walkthroughSkippedAll.value)
        assertTrue(AppSettings.seenTransactionsTip.value)
        assertTrue(AppSettings.seenFrameworkTip.value)
        assertTrue(AppSettings.seenGoalsTip.value)
        assertTrue(AppSettings.seenReportsTip.value)

        AppSettings.resetWalkthroughForReplay()
        assertTrue(AppSettings.walkthroughPending.value)
        assertFalse(AppSettings.walkthroughSkippedAll.value)
        assertFalse(AppSettings.seenTransactionsTip.value)
        assertFalse(AppSettings.seenFrameworkTip.value)
        assertFalse(AppSettings.seenGoalsTip.value)
        assertFalse(AppSettings.seenReportsTip.value)
    }

    @Test
    fun whatsNewEvaluator_showsOnlyForReturningUpgrades() {
        assertFalse(
            WhatsNewEvaluator.shouldShowOnStartup(
                hasCompletedOnboarding = false,
                storedVersionCode = null,
                currentVersionCode = 22,
            )
        )
        assertTrue(
            WhatsNewEvaluator.shouldShowOnStartup(
                hasCompletedOnboarding = true,
                storedVersionCode = null,
                currentVersionCode = 22,
            )
        )
        assertTrue(
            WhatsNewEvaluator.shouldShowOnStartup(
                hasCompletedOnboarding = true,
                storedVersionCode = 21,
                currentVersionCode = 22,
            )
        )
        assertFalse(
            WhatsNewEvaluator.shouldShowOnStartup(
                hasCompletedOnboarding = true,
                storedVersionCode = 22,
                currentVersionCode = 22,
            )
        )
    }

    @Test
    fun themeMode_defaultsToSystemAndSupportsLightSystemDark() {
        assertEquals("system", AppSettings.themeMode.value)
        AppSettings.setThemeMode("light")
        assertEquals("light", AppSettings.themeMode.value)
        AppSettings.setThemeMode("dark")
        assertEquals("dark", AppSettings.themeMode.value)
        AppSettings.setThemeMode("system")
        assertEquals("system", AppSettings.themeMode.value)
    }

    @Test
    fun noSpendCheckIn_recordsAndRemovesDateCleanly() {
        val today = java.time.LocalDate.of(2026, 12, 13)
        val yesterday = today.minusDays(1)
        AppSettings.recordNoSpendCheckIn(yesterday)
        AppSettings.recordNoSpendCheckIn(today)
        assertEquals(setOf("2026-12-12", "2026-12-13"), AppSettings.noSpendCheckInDates.value)

        AppSettings.removeNoSpendCheckIn(today)
        assertEquals(setOf("2026-12-12"), AppSettings.noSpendCheckInDates.value)
    }
}
