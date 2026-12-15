package com.moneymanagement.app.ui.pro

import com.moneymanagement.app.R
import com.moneymanagement.app.billing.ProPlanOption
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.notifications.TrialReminderWorker
import com.moneymanagement.app.ui.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaywallUsageHelperTest {

    @Test
    fun buildPersonalizedUsageHighlightsSkipsEmptyAndFreeCapValues() {
        val empty = buildPersonalizedUsageHighlights(
            ProUsageSummary(
                detectedSmsCount = 0,
                accountsCount = 2,
                goalsCount = 1,
                activeRecurringCount = 0,
                creditCardsCount = 0,
                transactionCount = 12,
            )
        )
        assertTrue(empty.isEmpty())
    }

    @Test
    fun buildPersonalizedUsageHighlightsFormatsSingularPluralAndCapsAtFour() {
        val highlights = buildPersonalizedUsageHighlights(
            ProUsageSummary(
                detectedSmsCount = 1,
                accountsCount = 3,
                goalsCount = 2,
                activeRecurringCount = 4,
                creditCardsCount = 1,
                transactionCount = 25,
            )
        )

        assertEquals(4, highlights.size)
        assertEquals(UiText.Plural(R.plurals.paywall_usage_sms, 1, 1), highlights[0])
        assertEquals(UiText.Plural(R.plurals.paywall_usage_cards, 1, 1), highlights[1])
        assertEquals(UiText.Plural(R.plurals.paywall_usage_recurring, 4, 4), highlights[2])
        assertEquals(UiText.Res(R.string.paywall_usage_accounts, 3), highlights[3])

        val plannerHighlights = buildPersonalizedUsageHighlights(
            ProUsageSummary(
                activeReminderCount = 2,
                debtsCount = 1,
                emergencyLocationsCount = 3,
            )
        )
        assertEquals(
            listOf(
                UiText.Plural(R.plurals.paywall_usage_reminders, 2, 2),
                UiText.Plural(R.plurals.paywall_usage_debts, 1, 1),
                UiText.Plural(R.plurals.paywall_usage_ef, 3, 3),
            ),
            plannerHighlights,
        )
    }

    @Test
    fun orderedPerksForFeatureBringsTriggeredFeatureFirstWithoutDroppingPerks() {
        val defaultPerks = orderedPerksForFeature(ProFeatureHighlight.GENERAL)
        val debtPerks = orderedPerksForFeature(ProFeatureHighlight.DEBT_PAYOFF)
        val frameworkPerks = orderedPerksForFeature(ProFeatureHighlight.FRAMEWORK)
        val reportsPerks = orderedPerksForFeature(ProFeatureHighlight.REPORTS)

        assertEquals(7, debtPerks.size)
        assertEquals(defaultPerks.toSet(), debtPerks.toSet())
        assertEquals(UiText.Res(R.string.paywall_perk_debt), debtPerks.first())
        assertEquals(UiText.Res(R.string.paywall_perk_frameworks), frameworkPerks.first())
        assertEquals(UiText.Res(R.string.paywall_perk_reports), reportsPerks.first())
    }

    @Test
    fun buildTrialCountdownSubtitlePrioritizesDetectedSmsAndBothPlans() {
        val smsSubtitle = buildTrialCountdownSubtitle(
            annualPrice = "₹199",
            lifetimePrice = "₹399",
            usageSummary = ProUsageSummary(detectedSmsCount = 18, creditCardsCount = 2),
        )
        assertEquals(
            UiText.Joined(
                " · ",
                listOf(
                    UiText.Res(R.string.paywall_trial_keep_sms, 18),
                    UiText.Res(R.string.paywall_price_both, "₹199", "₹399"),
                ),
            ),
            smsSubtitle,
        )

        val cardSubtitle = buildTrialCountdownSubtitle(
            annualPrice = null,
            lifetimePrice = null,
            usageSummary = ProUsageSummary(creditCardsCount = 1),
        )
        assertEquals(UiText.Plural(R.plurals.paywall_trial_keep_cards, 1, 1), cardSubtitle)

        val bothPlans = buildTrialCountdownSubtitle(
            annualPrice = "$9.99",
            lifetimePrice = "$24.99",
            usageSummary = ProUsageSummary(),
        )
        assertEquals(UiText.Res(R.string.paywall_trial_choose_both, "$9.99", "$24.99"), bothPlans)

        val fallback = buildTrialCountdownSubtitle(
            annualPrice = null,
            lifetimePrice = null,
            usageSummary = ProUsageSummary(),
        )
        assertEquals(UiText.Res(R.string.paywall_trial_default_sub), fallback)
    }

    @Test
    fun buildCheckoutReassuranceTextAdaptsToCurrencyAndPlan() {
        val inrLifetime = buildCheckoutReassuranceText("₹", ProPlanOption.LIFETIME, "₹199")
        assertEquals(UiText.Res(R.string.paywall_checkout_lifetime_upi), inrLifetime)

        val usdLifetime = buildCheckoutReassuranceText("$", ProPlanOption.LIFETIME, "$9.99")
        assertEquals(UiText.Res(R.string.paywall_checkout_lifetime_play), usdLifetime)

        val usdAnnual = buildCheckoutReassuranceText("$", ProPlanOption.ANNUAL, "$9.99")
        assertEquals(UiText.Res(R.string.paywall_checkout_annual_price, "$9.99"), usdAnnual)
    }

    @Test
    fun buildTrialEndingNotificationCopyPersonalizesUsageAndFallback() {
        val (titleLastDay, msgWithUsage) = TrialReminderWorker.buildTrialEndingNotificationCopy(
            daysLeft = 1,
            summary = ProUsageSummary(detectedSmsCount = 24, creditCardsCount = 2),
        )
        assertEquals(UiText.Res(R.string.notif_trial_last_day), titleLastDay)
        assertEquals(
            UiText.Res(
                R.string.notif_trial_body_highlights,
                UiText.Joined(
                    " & ",
                    listOf(
                        UiText.Plural(R.plurals.notif_trial_hl_sms, 24, 24),
                        UiText.Plural(R.plurals.notif_trial_hl_cards, 2, 2),
                    ),
                ),
            ),
            msgWithUsage,
        )

        val (titleTwoDays, msgEmpty) = TrialReminderWorker.buildTrialEndingNotificationCopy(
            daysLeft = 2,
            summary = ProUsageSummary(),
        )
        assertEquals(UiText.Plural(R.plurals.notif_trial_days_left, 2, 2), titleTwoDays)
        assertEquals(UiText.Res(R.string.notif_trial_body_default), msgEmpty)
    }
}
