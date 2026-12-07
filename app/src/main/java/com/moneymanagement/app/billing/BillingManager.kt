package com.moneymanagement.app.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.UnfetchedProduct
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.common.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class ProPlanOption {
    ANNUAL,
    LIFETIME,
}

data class PlanOfferUi(
    val option: ProPlanOption,
    val formattedPrice: String,
    val priceAmountMicros: Long,
)

enum class OfferUnavailableReason {
    NOT_FOUND,
    NO_ELIGIBLE_OFFER,
    PLAY_UNAVAILABLE,
    ERROR,
}

sealed interface OfferLoadState {
    data object Loading : OfferLoadState
    data class Loaded(val offer: PlanOfferUi) : OfferLoadState
    data class Unavailable(
        val reason: OfferUnavailableReason,
        val message: String,
        val isRetryable: Boolean = true,
        val uiText: UiText = UiText.Plain(message),
    ) : OfferLoadState
}

data class BillingNotice(
    val message: String,
    val id: Long,
    val uiText: UiText = UiText.Plain(message),
)

data class VerifiedPurchaseState(
    val hasLifetime: Boolean = false,
    val hasAnnual: Boolean = false,
    val isAnnualAutoRenewing: Boolean = false,
) {
    val hasAnyPro: Boolean get() = hasLifetime || hasAnnual
}

/**
 * Handles Google Play Billing for Aura Pro across both the Annual Subscription
 * (`ProductType.SUBS`) and One-Time Lifetime Unlock (`ProductType.INAPP`).
 * Communicates with Google Play Store via Binder IPC (no INTERNET permission required).
 */
class BillingManager(
    context: Context,
    private val onPurchaseStateVerified: (VerifiedPurchaseState) -> Unit,
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val purchaseLock = Any()
    private val noticeCounter = AtomicLong(0L)

    private val _lifetimeOffer = MutableStateFlow<PlanOfferUi?>(null)
    val lifetimeOffer: StateFlow<PlanOfferUi?> = _lifetimeOffer.asStateFlow()

    private val _annualOffer = MutableStateFlow<PlanOfferUi?>(null)
    val annualOffer: StateFlow<PlanOfferUi?> = _annualOffer.asStateFlow()

    private val _lifetimeOfferState = MutableStateFlow<OfferLoadState>(OfferLoadState.Loading)
    val lifetimeOfferState: StateFlow<OfferLoadState> = _lifetimeOfferState.asStateFlow()

    private val _annualOfferState = MutableStateFlow<OfferLoadState>(OfferLoadState.Loading)
    val annualOfferState: StateFlow<OfferLoadState> = _annualOfferState.asStateFlow()

    private val _isPurchasePending = MutableStateFlow(false)
    val isPurchasePending: StateFlow<Boolean> = _isPurchasePending.asStateFlow()

    private val _billingNotice = MutableStateFlow<BillingNotice?>(null)
    val billingNotice: StateFlow<BillingNotice?> = _billingNotice.asStateFlow()

    @Volatile
    private var lifetimeDetails: ProductDetails? = null
    @Volatile
    private var lifetimeOfferToken: String? = null
    @Volatile
    private var annualDetails: ProductDetails? = null
    @Volatile
    private var annualOfferToken: String? = null

    @Volatile
    private var isQueryingLifetime = false
    @Volatile
    private var isQueryingAnnual = false
    private var lifetimeRetryCount = 0
    private var annualRetryCount = 0

    private var inAppQueried = false
    private var subsQueried = false
    private var inAppPurchasesCache: List<Purchase> = emptyList()
    private var subsPurchasesCache: List<Purchase> = emptyList()
    private var lastVerifiedState = VerifiedPurchaseState()

    private var reconnectAttempt = 0
    private var isConnecting = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enableAutoServiceReconnection()
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    private fun postNotice(uiText: UiText, message: String = "") {
        _billingNotice.value = BillingNotice(
            message = message,
            id = noticeCounter.incrementAndGet(),
            uiText = uiText,
        )
    }

    fun connectAndQuery() {
        if (billingClient.isReady) {
            queryMissingProductDetails(resetRetries = false)
            queryExistingPurchases(userInitiatedRestore = false)
            return
        }
        if (isConnecting) return
        isConnecting = true

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                isConnecting = false
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    reconnectAttempt = 0
                    queryMissingProductDetails(resetRetries = true)
                    queryExistingPurchases(userInitiatedRestore = false)
                } else {
                    Log.w(TAG, "Billing setup failed: code=${result.responseCode}, msg=${result.debugMessage}")
                    val retryable = isRetryableResponseCode(result.responseCode)
                    if (retryable && reconnectAttempt < MAX_RECONNECT_ATTEMPTS) {
                        scheduleReconnect()
                    } else {
                        val failure = classifyBillingFailure(
                            responseCode = result.responseCode,
                            debugMessage = result.debugMessage,
                            planLabel = "Aura Pro",
                            planLabelUi = UiText.Res(R.string.billing_plan_pro),
                        )
                        if (_lifetimeOffer.value == null) _lifetimeOfferState.value = failure
                        if (_annualOffer.value == null) _annualOfferState.value = failure
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnecting = false
                scheduleReconnect()
            }
        })
    }

    fun refreshProductDetailsIfNeeded() {
        if (_lifetimeOffer.value != null && lifetimeDetails != null &&
            _annualOffer.value != null && annualDetails != null
        ) {
            return
        }
        if (billingClient.isReady) {
            queryMissingProductDetails(resetRetries = true)
        } else {
            connectAndQuery()
        }
    }

    fun retryProductDetails() {
        if (_lifetimeOffer.value == null) {
            _lifetimeOfferState.value = OfferLoadState.Loading
        }
        if (_annualOffer.value == null) {
            _annualOfferState.value = OfferLoadState.Loading
        }
        reconnectAttempt = 0
        if (billingClient.isReady) {
            queryMissingProductDetails(resetRetries = true)
        } else {
            connectAndQuery()
        }
    }

    fun launchPurchaseFlow(activity: Activity, plan: ProPlanOption = ProPlanOption.LIFETIME) {
        if (!billingClient.isReady) {
            postNotice(
                UiText.Res(R.string.billing_notice_connecting),
                "Connecting to Google Play Store. Please try again in a moment.",
            )
            connectAndQuery()
            return
        }

        if (plan == ProPlanOption.ANNUAL && synchronized(purchaseLock) { lastVerifiedState.hasLifetime }) {
            postNotice(
                UiText.Res(R.string.billing_notice_already_lifetime),
                "You already own Aura Pro Lifetime.",
            )
            return
        }

        val (details, offerToken, offerUi, loadState) = when (plan) {
            ProPlanOption.LIFETIME -> Quad(lifetimeDetails, lifetimeOfferToken, _lifetimeOffer.value, _lifetimeOfferState.value)
            ProPlanOption.ANNUAL -> Quad(annualDetails, annualOfferToken, _annualOffer.value, _annualOfferState.value)
        }

        if (details == null || offerUi == null || (plan == ProPlanOption.ANNUAL && offerToken.isNullOrBlank())) {
            if (loadState is OfferLoadState.Unavailable) {
                postNotice(loadState.uiText, loadState.message)
            } else {
                postNotice(
                    UiText.Res(R.string.billing_notice_loading_price),
                    "Loading price from Google Play. Please tap again in a moment.",
                )
            }
            retryProductDetails()
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        offerToken?.takeIf { it.isNotBlank() }?.let { token ->
            productParamsBuilder.setOfferToken(token)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            val detailText = result.debugMessage.ifBlank { "Error ${result.responseCode}" }
            val detailUi: UiText = if (result.debugMessage.isNotBlank()) {
                UiText.Plain(result.debugMessage)
            } else {
                UiText.Res(R.string.billing_error_code, result.responseCode)
            }
            postNotice(
                UiText.Res(R.string.billing_notice_checkout_error, detailUi),
                "Could not start Play Store checkout ($detailText).",
            )
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            postNotice(
                UiText.Res(R.string.billing_notice_connecting_restore),
                "Connecting to Google Play to check purchases...",
            )
            connectAndQuery()
            return
        }
        queryExistingPurchases(userInitiatedRestore = true)
    }

    fun clearNotice() {
        _billingNotice.value = null
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    handleUpdatedPurchases(purchases)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(userInitiatedRestore = false)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // No intrusive message needed on cancel
            }
            else -> {
                val detailText = result.debugMessage.ifBlank { "Code ${result.responseCode}" }
                val detailUi: UiText = if (result.debugMessage.isNotBlank()) {
                    UiText.Plain(result.debugMessage)
                } else {
                    UiText.Res(R.string.billing_code_fallback, result.responseCode)
                }
                postNotice(
                    UiText.Res(R.string.billing_notice_incomplete, detailUi),
                    "Purchase did not complete ($detailText).",
                )
            }
        }
    }

    private fun queryMissingProductDetails(resetRetries: Boolean) {
        if (lifetimeDetails == null || _lifetimeOffer.value == null) {
            queryOneTimeProductDetails(resetRetries = resetRetries)
        }
        if (annualDetails == null || _annualOffer.value == null) {
            querySubscriptionProductDetails(resetRetries = resetRetries)
        }
    }

    private fun scheduleQueryRetry(
        isLifetime: Boolean,
        retryAction: () -> Unit,
    ): Boolean {
        val currentRetry = if (isLifetime) lifetimeRetryCount else annualRetryCount
        if (currentRetry >= MAX_QUERY_RETRIES) return false
        val delayMs = 1500L * (1 shl currentRetry)
        if (isLifetime) lifetimeRetryCount++ else annualRetryCount++
        scope.launch {
            delay(delayMs)
            if (billingClient.isReady) retryAction()
        }
        return true
    }

    private fun handleQueryError(
        isLifetime: Boolean,
        billingResult: BillingResult,
        planLabel: String,
        planLabelUi: UiText,
        cachedOffer: PlanOfferUi?,
        stateFlow: MutableStateFlow<OfferLoadState>,
        retryAction: () -> Unit,
    ) {
        Log.w(TAG, "$planLabel query failed: code=${billingResult.responseCode}, msg=${billingResult.debugMessage}")
        if (isRetryableResponseCode(billingResult.responseCode) && scheduleQueryRetry(isLifetime, retryAction)) {
            return
        }
        if (cachedOffer == null) {
            stateFlow.value = classifyBillingFailure(
                responseCode = billingResult.responseCode,
                debugMessage = billingResult.debugMessage,
                planLabel = planLabel,
                planLabelUi = planLabelUi,
            )
        }
    }

    private fun handleMissingProduct(
        isLifetime: Boolean,
        productId: String,
        planLabel: String,
        planLabelUi: UiText,
        unfetchedList: List<UnfetchedProduct>,
        offerFlow: MutableStateFlow<PlanOfferUi?>,
        stateFlow: MutableStateFlow<OfferLoadState>,
        clearCachedDetails: () -> Unit,
        retryAction: () -> Unit,
    ) {
        val unfetched = unfetchedList.firstOrNull { it.productId == productId }
        Log.w(TAG, "$planLabel missing; unfetchedStatus=${unfetched?.statusCode}, unfetched=$unfetched")
        if ((unfetched == null || unfetched.statusCode == UnfetchedProduct.StatusCode.UNKNOWN) &&
            scheduleQueryRetry(isLifetime, retryAction)
        ) {
            return
        }
        clearCachedDetails()
        offerFlow.value = null
        stateFlow.value = classifyUnfetchedProduct(
            statusCode = unfetched?.statusCode,
            planLabel = planLabel,
            planLabelUi = planLabelUi,
        )
    }

    private fun queryOneTimeProductDetails(resetRetries: Boolean = false) {
        if (resetRetries) lifetimeRetryCount = 0
        if (isQueryingLifetime) return
        isQueryingLifetime = true
        if (_lifetimeOffer.value == null) {
            _lifetimeOfferState.value = OfferLoadState.Loading
        }

        val params = buildQueryProductParams(LIFETIME_PRODUCT_ID, BillingClient.ProductType.INAPP)
        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            isQueryingLifetime = false
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                handleQueryError(
                    isLifetime = true,
                    billingResult = billingResult,
                    planLabel = "Lifetime Pro",
                    planLabelUi = UiText.Res(R.string.billing_plan_lifetime),
                    cachedOffer = _lifetimeOffer.value,
                    stateFlow = _lifetimeOfferState,
                    retryAction = { queryOneTimeProductDetails(resetRetries = false) },
                )
                return@queryProductDetailsAsync
            }

            val match = result.productDetailsList.firstOrNull { it.productId == LIFETIME_PRODUCT_ID }
            if (match == null) {
                handleMissingProduct(
                    isLifetime = true,
                    productId = LIFETIME_PRODUCT_ID,
                    planLabel = "Lifetime Pro",
                    planLabelUi = UiText.Res(R.string.billing_plan_lifetime),
                    unfetchedList = result.unfetchedProductList,
                    offerFlow = _lifetimeOffer,
                    stateFlow = _lifetimeOfferState,
                    clearCachedDetails = {
                        lifetimeDetails = null
                        lifetimeOfferToken = null
                    },
                    retryAction = { queryOneTimeProductDetails(resetRetries = false) },
                )
                return@queryProductDetailsAsync
            }

            val candidates = match.oneTimePurchaseOfferDetailsList
                ?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(match.oneTimePurchaseOfferDetails)
            val preferred = selectPreferredOffer(
                candidates.map { offer ->
                    OneTimeOfferCandidate(
                        formattedPrice = offer.formattedPrice,
                        priceAmountMicros = offer.priceAmountMicros,
                        offerToken = offer.offerToken,
                    )
                }
            )
            if (preferred == null) {
                Log.w(TAG, "Lifetime product returned without eligible offer details: $match")
                lifetimeDetails = null
                lifetimeOfferToken = null
                _lifetimeOffer.value = null
                _lifetimeOfferState.value = OfferLoadState.Unavailable(
                    reason = OfferUnavailableReason.NO_ELIGIBLE_OFFER,
                    message = "Lifetime offer is not available for this account or region right now.",
                    isRetryable = true,
                    uiText = UiText.Res(R.string.billing_offer_lifetime_unavailable),
                )
                return@queryProductDetailsAsync
            }

            lifetimeDetails = match
            lifetimeOfferToken = preferred.offerToken?.takeIf { it.isNotBlank() }
            val offerUi = PlanOfferUi(
                option = ProPlanOption.LIFETIME,
                formattedPrice = preferred.formattedPrice,
                priceAmountMicros = preferred.priceAmountMicros,
            )
            _lifetimeOffer.value = offerUi
            _lifetimeOfferState.value = OfferLoadState.Loaded(offerUi)
        }
    }

    private fun querySubscriptionProductDetails(resetRetries: Boolean = false) {
        if (resetRetries) annualRetryCount = 0
        if (isQueryingAnnual) return
        isQueryingAnnual = true
        if (_annualOffer.value == null) {
            _annualOfferState.value = OfferLoadState.Loading
        }

        val params = buildQueryProductParams(ANNUAL_PRODUCT_ID, BillingClient.ProductType.SUBS)
        billingClient.queryProductDetailsAsync(params) { billingResult, result ->
            isQueryingAnnual = false
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                handleQueryError(
                    isLifetime = false,
                    billingResult = billingResult,
                    planLabel = "Annual Pro",
                    planLabelUi = UiText.Res(R.string.billing_plan_annual),
                    cachedOffer = _annualOffer.value,
                    stateFlow = _annualOfferState,
                    retryAction = { querySubscriptionProductDetails(resetRetries = false) },
                )
                return@queryProductDetailsAsync
            }

            val match = result.productDetailsList.firstOrNull { it.productId == ANNUAL_PRODUCT_ID }
            if (match == null) {
                handleMissingProduct(
                    isLifetime = false,
                    productId = ANNUAL_PRODUCT_ID,
                    planLabel = "Annual Pro",
                    planLabelUi = UiText.Res(R.string.billing_plan_annual),
                    unfetchedList = result.unfetchedProductList,
                    offerFlow = _annualOffer,
                    stateFlow = _annualOfferState,
                    clearCachedDetails = {
                        annualDetails = null
                        annualOfferToken = null
                    },
                    retryAction = { querySubscriptionProductDetails(resetRetries = false) },
                )
                return@queryProductDetailsAsync
            }

            val candidates = match.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
                val phaseList = offer.pricingPhases.pricingPhaseList
                val displayPhase = phaseList.firstOrNull { it.priceAmountMicros > 0L && it.formattedPrice.isNotBlank() }
                    ?: phaseList.lastOrNull { it.formattedPrice.isNotBlank() }
                    ?: return@mapNotNull null
                SubscriptionOfferCandidate(
                    basePlanId = offer.basePlanId,
                    offerId = offer.offerId,
                    formattedPrice = displayPhase.formattedPrice,
                    priceAmountMicros = displayPhase.priceAmountMicros,
                    billingPeriod = displayPhase.billingPeriod,
                    offerToken = offer.offerToken,
                )
            }
            val preferred = selectPreferredSubscriptionOffer(candidates)
            if (preferred == null) {
                Log.w(TAG, "Annual product returned without eligible subscription offer: $match")
                annualDetails = null
                annualOfferToken = null
                _annualOffer.value = null
                _annualOfferState.value = OfferLoadState.Unavailable(
                    reason = OfferUnavailableReason.NO_ELIGIBLE_OFFER,
                    message = "Annual plan is not available for this account or region right now.",
                    isRetryable = true,
                    uiText = UiText.Res(R.string.billing_offer_annual_unavailable),
                )
                return@queryProductDetailsAsync
            }

            annualDetails = match
            annualOfferToken = preferred.offerToken.takeIf { it.isNotBlank() }
            val offerUi = PlanOfferUi(
                option = ProPlanOption.ANNUAL,
                formattedPrice = preferred.formattedPrice,
                priceAmountMicros = preferred.priceAmountMicros,
            )
            _annualOffer.value = offerUi
            _annualOfferState.value = OfferLoadState.Loaded(offerUi)
        }
    }

    private fun buildQueryProductParams(productId: String, productType: String): QueryProductDetailsParams =
        QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(productType)
                        .build()
                )
            )
            .build()

    private class RestoreBatch(val userInitiatedRestore: Boolean) {
        var completedCount = 0
        var anyError = false
    }

    private fun queryExistingPurchases(userInitiatedRestore: Boolean) {
        val batch = RestoreBatch(userInitiatedRestore)
        queryPurchasesForType(BillingClient.ProductType.INAPP, batch)
        queryPurchasesForType(BillingClient.ProductType.SUBS, batch)
    }

    private fun queryPurchasesForType(productType: String, batch: RestoreBatch) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            var finalizeNotice = false
            var anyError = false
            synchronized(purchaseLock) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    if (productType == BillingClient.ProductType.INAPP) {
                        inAppPurchasesCache = purchases.filter { it.products.contains(LIFETIME_PRODUCT_ID) }
                        inAppQueried = true
                    } else {
                        subsPurchasesCache = purchases.filter { it.products.contains(ANNUAL_PRODUCT_ID) }
                        subsQueried = true
                    }
                } else {
                    batch.anyError = true
                }
                batch.completedCount++
                finalizeNotice = batch.userInitiatedRestore && batch.completedCount >= 2
                anyError = batch.anyError
            }

            acknowledgePendingPurchases(purchases)
            val state = recomputeAndDispatchState(emitEvenIfPartial = false)

            if (finalizeNotice) {
                val hasPending = synchronized(purchaseLock) {
                    (inAppPurchasesCache + subsPurchasesCache).any { it.purchaseState == Purchase.PurchaseState.PENDING }
                }
                val (noticeUi, noticeFallback) = when {
                    state.hasAnyPro ->
                        UiText.Res(R.string.billing_notice_restored) to "Aura Pro purchase restored!"
                    hasPending ->
                        UiText.Res(R.string.billing_notice_pending) to
                            "Payment is pending confirmation (UPI/Bank). Aura Pro will unlock automatically once Google Play confirms it."
                    anyError ->
                        UiText.Res(R.string.billing_notice_verify_error) to
                            "Could not verify purchases with Google Play right now."
                    else ->
                        UiText.Res(R.string.billing_notice_none_found) to
                            "No prior Aura Pro purchase found on this Google account."
                }
                postNotice(noticeUi, noticeFallback)
            }
        }
    }

    private fun handleUpdatedPurchases(purchases: List<Purchase>) {
        val lifetimeList = purchases.filter { it.products.contains(LIFETIME_PRODUCT_ID) }
        val annualList = purchases.filter { it.products.contains(ANNUAL_PRODUCT_ID) }
        if (lifetimeList.isEmpty() && annualList.isEmpty()) return

        synchronized(purchaseLock) {
            if (lifetimeList.isNotEmpty()) {
                inAppPurchasesCache = lifetimeList
                inAppQueried = true
            }
            if (annualList.isNotEmpty()) {
                subsPurchasesCache = annualList
                subsQueried = true
            }
        }

        val justPurchasedLifetime = lifetimeList.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        val justPending = (lifetimeList + annualList).any { it.purchaseState == Purchase.PurchaseState.PENDING }

        acknowledgePendingPurchases(lifetimeList + annualList) { newlyUnlocked ->
            val state = recomputeAndDispatchState(emitEvenIfPartial = true)
            if (newlyUnlocked) {
                val (noticeUi, noticeFallback) = when {
                    justPurchasedLifetime && state.isAnnualAutoRenewing ->
                        UiText.Res(R.string.billing_notice_lifetime_cancel_annual) to
                            "Lifetime Pro unlocked! Remember to cancel your old Annual renewal in Google Play."
                    justPurchasedLifetime ->
                        UiText.Res(R.string.billing_notice_lifetime_unlocked) to
                            "Lifetime Pro unlocked! Thank you for supporting an offline app."
                    else ->
                        UiText.Res(R.string.billing_notice_annual_unlocked) to
                            "Annual Pro activated! All Aura Pro features are now unlocked."
                }
                postNotice(noticeUi, noticeFallback)
            }
        }

        val state = recomputeAndDispatchState(emitEvenIfPartial = true)
        if (justPending && !state.hasAnyPro) {
            postNotice(
                UiText.Res(R.string.billing_notice_pending),
                "Payment is pending confirmation (UPI/Bank). Aura Pro will unlock automatically once Google Play confirms it.",
            )
        }
    }

    private fun acknowledgePendingPurchases(
        purchases: List<Purchase>,
        onAckComplete: ((newlyUnlocked: Boolean) -> Unit)? = null,
    ) {
        val unacknowledged = purchases.filter {
            it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
        }
        if (unacknowledged.isEmpty()) {
            onAckComplete?.invoke(false)
            return
        }

        unacknowledged.forEach { purchase ->
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val isNewlyOwned = synchronized(purchaseLock) {
                        if (purchase.products.contains(LIFETIME_PRODUCT_ID)) {
                            inAppPurchasesCache = replaceWithAcknowledged(inAppPurchasesCache, purchase)
                        }
                        if (purchase.products.contains(ANNUAL_PRODUCT_ID)) {
                            subsPurchasesCache = replaceWithAcknowledged(subsPurchasesCache, purchase)
                        }
                        true
                    }
                    recomputeAndDispatchState(emitEvenIfPartial = true)
                    onAckComplete?.invoke(isNewlyOwned)
                }
            }
        }
    }

    private fun replaceWithAcknowledged(current: List<Purchase>, updated: Purchase): List<Purchase> =
        if (current.any { it.purchaseToken == updated.purchaseToken }) current else current + updated

    private fun recomputeAndDispatchState(emitEvenIfPartial: Boolean): VerifiedPurchaseState {
        var dispatchState: VerifiedPurchaseState? = null
        val computed: VerifiedPurchaseState
        val pending: Boolean

        synchronized(purchaseLock) {
            val activeLifetime = inAppPurchasesCache.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            val activeAnnualPurchase = subsPurchasesCache.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            val activeAnnual = activeAnnualPurchase != null
            val annualRenewing = activeAnnualPurchase?.isAutoRenewing == true
            pending = (inAppPurchasesCache + subsPurchasesCache).any { it.purchaseState == Purchase.PurchaseState.PENDING }

            computed = VerifiedPurchaseState(
                hasLifetime = activeLifetime,
                hasAnnual = activeAnnual,
                isAnnualAutoRenewing = annualRenewing,
            )
            lastVerifiedState = computed

            // Wait until both INAPP and SUBS have responded before revoking ownership so partial query doesn't lock users out.
            if (computed.hasAnyPro || emitEvenIfPartial || (inAppQueried && subsQueried)) {
                dispatchState = computed
            }
        }

        _isPurchasePending.value = pending && !computed.hasAnyPro
        dispatchState?.let(onPurchaseStateVerified)
        return computed
    }

    private fun scheduleReconnect() {
        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) return
        val delayMs = 1500L * (1 shl reconnectAttempt)
        reconnectAttempt++
        scope.launch {
            delay(delayMs)
            connectAndQuery()
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    internal data class OneTimeOfferCandidate(
        val formattedPrice: String,
        val priceAmountMicros: Long,
        val offerToken: String?,
    )

    internal data class SubscriptionOfferCandidate(
        val basePlanId: String,
        val offerId: String?,
        val formattedPrice: String,
        val priceAmountMicros: Long,
        val billingPeriod: String,
        val offerToken: String,
    )

    companion object {
        private const val TAG = "BillingManager"
        private const val MAX_RECONNECT_ATTEMPTS = 3
        private const val MAX_QUERY_RETRIES = 2

        const val LIFETIME_PRODUCT_ID = "aura_pro_lifetime"
        const val PRO_PRODUCT_ID = LIFETIME_PRODUCT_ID
        const val ANNUAL_PRODUCT_ID = "aura_pro_annual"
        const val ANNUAL_BASE_PLAN_ID = "annual-autorenewing"

        @Suppress("DEPRECATION")
        internal fun isRetryableResponseCode(responseCode: Int): Boolean =
            responseCode == BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE ||
                responseCode == BillingClient.BillingResponseCode.SERVICE_DISCONNECTED ||
                responseCode == BillingClient.BillingResponseCode.SERVICE_TIMEOUT ||
                responseCode == BillingClient.BillingResponseCode.NETWORK_ERROR ||
                responseCode == BillingClient.BillingResponseCode.ERROR

        @Suppress("DEPRECATION")
        internal fun classifyBillingFailure(
            responseCode: Int,
            debugMessage: String?,
            planLabel: String,
            planLabelUi: UiText = UiText.Plain(planLabel),
        ): OfferLoadState.Unavailable = when (responseCode) {
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.PLAY_UNAVAILABLE,
                message = "Google Play Billing is unavailable on this device or account.",
                isRetryable = false,
                uiText = UiText.Res(R.string.billing_unavail_device),
            )
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.SERVICE_TIMEOUT,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.PLAY_UNAVAILABLE,
                message = "Couldn't reach Google Play to load $planLabel price. Check your connection and retry.",
                isRetryable = true,
                uiText = UiText.Res(R.string.billing_unavail_network, planLabelUi),
            )
            else -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.ERROR,
                message = "Could not load $planLabel from Google Play${debugMessage?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}.",
                isRetryable = isRetryableResponseCode(responseCode),
                uiText = debugMessage?.takeIf { it.isNotBlank() }?.let { detail ->
                    UiText.Res(R.string.billing_unavail_load_error_detail, planLabelUi, detail)
                } ?: UiText.Res(R.string.billing_unavail_load_error, planLabelUi),
            )
        }

        internal fun classifyUnfetchedProduct(
            statusCode: Int?,
            planLabel: String,
            planLabelUi: UiText = UiText.Plain(planLabel),
        ): OfferLoadState.Unavailable = when (statusCode) {
            UnfetchedProduct.StatusCode.PRODUCT_NOT_FOUND -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.NOT_FOUND,
                message = "$planLabel is not yet published or active in Google Play for this build.",
                isRetryable = true,
                uiText = UiText.Res(R.string.billing_unavail_not_found, planLabelUi),
            )
            UnfetchedProduct.StatusCode.NO_ELIGIBLE_OFFER -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.NO_ELIGIBLE_OFFER,
                message = "$planLabel has no active purchase offer for your Google account or region.",
                isRetryable = true,
                uiText = UiText.Res(R.string.billing_unavail_no_offer, planLabelUi),
            )
            UnfetchedProduct.StatusCode.INVALID_PRODUCT_ID_FORMAT -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.ERROR,
                message = "Invalid Play Store product configuration for $planLabel.",
                isRetryable = false,
                uiText = UiText.Res(R.string.billing_unavail_invalid_id, planLabelUi),
            )
            else -> OfferLoadState.Unavailable(
                reason = OfferUnavailableReason.NOT_FOUND,
                message = "$planLabel could not be fetched from Google Play right now. Tap Retry.",
                isRetryable = true,
                uiText = UiText.Res(R.string.billing_unavail_fetch_retry, planLabelUi),
            )
        }

        /**
         * Selects the lowest-priced eligible one-time offer with a valid localized price string so
         * regional PPP prices, Play Console Price Experiments, and eligible discounts
         * resolve consistently across Play Billing 8+ multi-offer and legacy products.
         */
        internal fun selectPreferredOffer(
            candidates: List<OneTimeOfferCandidate>,
        ): OneTimeOfferCandidate? =
            candidates
                .filter { it.formattedPrice.isNotBlank() }
                .minByOrNull { it.priceAmountMicros }

        /**
         * Selects the lowest-priced eligible subscription offer, preferring [preferredBasePlanId]
         * when multiple base plans exist while adapting automatically to Play Console Price Experiments.
         */
        internal fun selectPreferredSubscriptionOffer(
            candidates: List<SubscriptionOfferCandidate>,
            preferredBasePlanId: String = ANNUAL_BASE_PLAN_ID,
        ): SubscriptionOfferCandidate? {
            val valid = candidates.filter { it.formattedPrice.isNotBlank() && it.offerToken.isNotBlank() }
            val matchingBase = valid.filter { it.basePlanId == preferredBasePlanId }
            val pool = matchingBase.ifEmpty { valid }
            return pool.minByOrNull { it.priceAmountMicros }
        }
    }
}
