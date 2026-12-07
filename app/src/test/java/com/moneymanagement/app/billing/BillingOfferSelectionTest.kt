package com.moneymanagement.app.billing

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.UnfetchedProduct
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.common.UiText
import com.moneymanagement.app.ui.pro.buildSelectedPlanCtaLabel
import com.moneymanagement.app.ui.pro.computeLifetimeMultiplierNote
import com.moneymanagement.app.ui.pro.formatOfferPriceLabel
import com.moneymanagement.app.ui.pro.formatUnlockCtaLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingOfferSelectionTest {

    @Test
    fun selectPreferredOfferReturnsSingleLocalizedPrice() {
        val chosen = BillingManager.selectPreferredOffer(
            listOf(
                BillingManager.OneTimeOfferCandidate(
                    formattedPrice = "$24.99",
                    priceAmountMicros = 24_990_000L,
                    offerToken = "us-ppp-token",
                )
            )
        )

        assertEquals("$24.99", chosen?.formattedPrice)
        assertEquals("us-ppp-token", chosen?.offerToken)
    }

    @Test
    fun selectPreferredOfferPicksLowestPricedValidOffer() {
        val chosen = BillingManager.selectPreferredOffer(
            listOf(
                BillingManager.OneTimeOfferCandidate(
                    formattedPrice = "₹399.00",
                    priceAmountMicros = 399_000_000L,
                    offerToken = "base-token",
                ),
                BillingManager.OneTimeOfferCandidate(
                    formattedPrice = "₹299.00",
                    priceAmountMicros = 299_000_000L,
                    offerToken = "promo-token",
                ),
                BillingManager.OneTimeOfferCandidate(
                    formattedPrice = "   ",
                    priceAmountMicros = 0L,
                    offerToken = "invalid-blank",
                ),
            )
        )

        assertEquals("₹299.00", chosen?.formattedPrice)
        assertEquals("promo-token", chosen?.offerToken)
    }

    @Test
    fun selectPreferredOfferReturnsNullWhenEmptyOrBlank() {
        assertNull(BillingManager.selectPreferredOffer(emptyList()))
        assertNull(
            BillingManager.selectPreferredOffer(
                listOf(
                    BillingManager.OneTimeOfferCandidate(
                        formattedPrice = "",
                        priceAmountMicros = 99_000_000L,
                        offerToken = "token",
                    )
                )
            )
        )
    }

    @Test
    fun selectPreferredSubscriptionOfferPrefersMatchingBasePlanAndLowestPrice() {
        val chosen = BillingManager.selectPreferredSubscriptionOffer(
            listOf(
                BillingManager.SubscriptionOfferCandidate(
                    basePlanId = "other-plan",
                    offerId = null,
                    formattedPrice = "₹99.00",
                    priceAmountMicros = 99_000_000L,
                    billingPeriod = "P1Y",
                    offerToken = "other-token",
                ),
                BillingManager.SubscriptionOfferCandidate(
                    basePlanId = BillingManager.ANNUAL_BASE_PLAN_ID,
                    offerId = null,
                    formattedPrice = "₹199.00",
                    priceAmountMicros = 199_000_000L,
                    billingPeriod = "P1Y",
                    offerToken = "annual-base-token",
                ),
                BillingManager.SubscriptionOfferCandidate(
                    basePlanId = BillingManager.ANNUAL_BASE_PLAN_ID,
                    offerId = "intro-discount",
                    formattedPrice = "₹149.00",
                    priceAmountMicros = 149_000_000L,
                    billingPeriod = "P1Y",
                    offerToken = "annual-promo-token",
                ),
            )
        )

        assertEquals("₹149.00", chosen?.formattedPrice)
        assertEquals("annual-promo-token", chosen?.offerToken)
    }

    @Test
    fun selectPreferredSubscriptionOfferIgnoresBlankTokens() {
        val chosen = BillingManager.selectPreferredSubscriptionOffer(
            listOf(
                BillingManager.SubscriptionOfferCandidate(
                    basePlanId = BillingManager.ANNUAL_BASE_PLAN_ID,
                    offerId = null,
                    formattedPrice = "$9.99",
                    priceAmountMicros = 9_990_000L,
                    billingPeriod = "P1Y",
                    offerToken = "",
                )
            )
        )
        assertNull(chosen)
    }

    @Test
    fun buildSelectedPlanCtaLabelAndBreakEvenNoteFormatCleanly() {
        val annual = PlanOfferUi(ProPlanOption.ANNUAL, "₹199", 199_000_000L)
        val lifetime = PlanOfferUi(ProPlanOption.LIFETIME, "₹399", 399_000_000L)

        assertEquals(
            UiText.Res(R.string.paywall_cta_annual_price, "₹199"),
            buildSelectedPlanCtaLabel(ProPlanOption.ANNUAL, annual, lifetime, isAnnualSubscriber = false),
        )
        assertEquals(
            UiText.Res(R.string.paywall_cta_unlock_forever_price, "₹399"),
            buildSelectedPlanCtaLabel(ProPlanOption.LIFETIME, annual, lifetime, isAnnualSubscriber = false),
        )
        assertEquals(
            UiText.Res(R.string.paywall_cta_upgrade_lifetime_price, "₹399"),
            buildSelectedPlanCtaLabel(ProPlanOption.LIFETIME, annual, lifetime, isAnnualSubscriber = true),
        )
        assertEquals(UiText.Res(R.string.paywall_pays_off_yrs, "2"), computeLifetimeMultiplierNote(annual, lifetime))
        assertNull(computeLifetimeMultiplierNote(annual, null))
    }

    @Test
    fun formatUnlockCtaLabelOmitsNullPrice() {
        assertEquals("Unlock Forever", formatUnlockCtaLabel("Unlock Forever", null))
        assertEquals("Unlock Forever — $24.99", formatUnlockCtaLabel("Unlock Forever", "$24.99"))
        assertEquals("Unlock Pro — ₹399", formatUnlockCtaLabel("Unlock Pro", "₹399"))
    }

    @Test
    fun classifyBillingFailureAndUnfetchedProductMapReasonsAndRetryability() {
        val transient = BillingManager.classifyBillingFailure(
            responseCode = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            debugMessage = "Service unavailable",
            planLabel = "Lifetime Pro",
        )
        assertEquals(OfferUnavailableReason.PLAY_UNAVAILABLE, transient.reason)
        assertTrue(transient.isRetryable)
        assertEquals(
            UiText.Res(R.string.billing_unavail_network, UiText.Plain("Lifetime Pro")),
            transient.uiText,
        )
        assertTrue(BillingManager.isRetryableResponseCode(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE))
        assertTrue(BillingManager.isRetryableResponseCode(BillingClient.BillingResponseCode.NETWORK_ERROR))

        val unsupported = BillingManager.classifyBillingFailure(
            responseCode = BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            debugMessage = null,
            planLabel = "Lifetime Pro",
        )
        assertEquals(OfferUnavailableReason.PLAY_UNAVAILABLE, unsupported.reason)
        assertFalse(unsupported.isRetryable)

        val notFound = BillingManager.classifyUnfetchedProduct(
            statusCode = UnfetchedProduct.StatusCode.PRODUCT_NOT_FOUND,
            planLabel = "Lifetime Pro",
        )
        assertEquals(OfferUnavailableReason.NOT_FOUND, notFound.reason)
        assertTrue(notFound.isRetryable)

        val noOffer = BillingManager.classifyUnfetchedProduct(
            statusCode = UnfetchedProduct.StatusCode.NO_ELIGIBLE_OFFER,
            planLabel = "Lifetime Pro",
        )
        assertEquals(OfferUnavailableReason.NO_ELIGIBLE_OFFER, noOffer.reason)

        val invalidId = BillingManager.classifyUnfetchedProduct(
            statusCode = UnfetchedProduct.StatusCode.INVALID_PRODUCT_ID_FORMAT,
            planLabel = "Lifetime Pro",
        )
        assertEquals(OfferUnavailableReason.ERROR, invalidId.reason)
        assertFalse(invalidId.isRetryable)
    }

    @Test
    fun formatOfferPriceLabelReflectsLoadingLoadedAndUnavailableStates() {
        assertEquals(UiText.Res(R.string.paywall_price_loading), formatOfferPriceLabel(OfferLoadState.Loading))
        assertEquals(
            UiText.Plain("₹499.00"),
            formatOfferPriceLabel(OfferLoadState.Loaded(PlanOfferUi(ProPlanOption.LIFETIME, "₹499.00", 499_000_000L))),
        )
        assertEquals(
            UiText.Res(R.string.paywall_price_loaded_annual, "₹200.00"),
            formatOfferPriceLabel(
                OfferLoadState.Loaded(PlanOfferUi(ProPlanOption.ANNUAL, "₹200.00", 200_000_000L)),
                isAnnual = true,
            ),
        )
        assertEquals(
            UiText.Res(R.string.paywall_price_unavailable),
            formatOfferPriceLabel(
                OfferLoadState.Unavailable(OfferUnavailableReason.NO_ELIGIBLE_OFFER, "Not eligible", isRetryable = true)
            ),
        )
    }
}
