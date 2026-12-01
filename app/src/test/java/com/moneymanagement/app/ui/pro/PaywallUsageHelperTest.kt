package com.moneymanagement.app.ui.pro

import com.moneymanagement.app.billing.ProPlanOption
import com.moneymanagement.app.data.ProUsageSummary
import com.moneymanagement.app.notifications.TrialReminderWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals("1 bank & UPI alert auto-detected", highlights[0])
        assertEquals("1 credit card watched for bills & limits", highlights[1])
        assertEquals("4 recurring bills scheduled", highlights[2])
        assertEquals("3 accounts tracked (Free plan caps at 2)", highlights[3])
    }

    @Test
    fun orderedPerksForFeatureBringsTriggeredFeatureFirstWithoutDroppingPerks() {
        val defaultPerks = orderedPerksForFeature(ProFeatureHighlight.GENERAL)
        val debtPerks = orderedPerksForFeature(ProFeatureHighlight.DEBT_PAYOFF)
        val reportsPerks = orderedPerksForFeature(ProFeatureHighlight.REPORTS)

        assertEquals(6, debtPerks.size)
        assertEquals(defaultPerks.toSet(), debtPerks.toSet())
        assertTrue(debtPerks.first().contains("Debt Payoff", ignoreCase = true))
        assertTrue(reportsPerks.first().contains("6-month trends", ignoreCase = true))
    }

    @Test
    fun buildTrialCountdownSubtitlePrioritizesDetectedSmsAndBothPlans() {
        val smsSubtitle = buildTrialCountdownSubtitle(
            annualPrice = "₹199",
            lifetimePrice = "₹399",
            usageSummary = ProUsageSummary(detectedSmsCount = 18, creditCardsCount = 2),
        )
        assertTrue(smsSubtitle.contains("18 auto-detected SMS alerts"))
        assertTrue(smsSubtitle.contains("from ₹199/yr or ₹399 once"))

        val cardSubtitle = buildTrialCountdownSubtitle(
            annualPrice = null,
            lifetimePrice = null,
            usageSummary = ProUsageSummary(creditCardsCount = 1),
        )
        assertEquals("Keep bill alerts for 1 card", cardSubtitle)

        val bothPlans = buildTrialCountdownSubtitle(
            annualPrice = "$9.99",
            lifetimePrice = "$24.99",
            usageSummary = ProUsageSummary(),
        )
        assertEquals("Choose $9.99/yr or unlock forever for $24.99", bothPlans)

        val fallback = buildTrialCountdownSubtitle(
            annualPrice = null,
            lifetimePrice = null,
            usageSummary = ProUsageSummary(),
        )
        assertEquals("Choose Annual Pro or Lifetime unlock after your trial", fallback)
    }

    @Test
    fun buildCheckoutReassuranceTextAdaptsToCurrencyAndPlan() {
        val inrLifetime = buildCheckoutReassuranceText("₹", ProPlanOption.LIFETIME, "₹199")
        assertTrue(inrLifetime.contains("UPI, GPay, PhonePe"))

        val usdLifetime = buildCheckoutReassuranceText("$", ProPlanOption.LIFETIME, "$9.99")
        assertFalse(usdLifetime.contains("UPI"))
        assertTrue(usdLifetime.contains("Own forever"))

        val usdAnnual = buildCheckoutReassuranceText("$", ProPlanOption.ANNUAL, "$9.99")
        assertTrue(usdAnnual.contains("Auto-renews yearly at $9.99"))
        assertTrue(usdAnnual.contains("Cancel anytime"))
    }

    @Test
    fun buildTrialEndingNotificationCopyPersonalizesUsageAndFallback() {
        val (titleLastDay, msgWithUsage) = TrialReminderWorker.buildTrialEndingNotificationCopy(
            daysLeft = 1,
            summary = ProUsageSummary(detectedSmsCount = 24, creditCardsCount = 2),
        )
        assertEquals("Last day of your Aura Pro trial", titleLastDay)
        assertTrue(msgWithUsage.contains("24 auto-detected bank/UPI alerts"))
        assertTrue(msgWithUsage.contains("2 tracked cards"))
        assertTrue(msgWithUsage.contains("Annual or Lifetime Pro"))

        val (titleTwoDays, msgEmpty) = TrialReminderWorker.buildTrialEndingNotificationCopy(
            daysLeft = 2,
            summary = ProUsageSummary(),
        )
        assertEquals("2 days left in your Aura Pro trial", titleTwoDays)
        assertTrue(msgEmpty.contains("automatic bank/UPI SMS tracking"))
        assertTrue(msgEmpty.contains("Annual or Lifetime Pro"))
    }
}
