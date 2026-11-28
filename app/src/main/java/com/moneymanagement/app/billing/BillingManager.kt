package com.moneymanagement.app.billing

import android.app.Activity
import android.content.Context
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Handles Google Play Billing for the one-time Aura Pro lifetime unlock.
 * Communicates with Google Play Store via Binder IPC (no INTERNET permission required).
 */
class BillingManager(
    context: Context,
    private val onProStatusVerified: (isOwned: Boolean) -> Unit,
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _formattedPrice = MutableStateFlow(DEFAULT_DISPLAY_PRICE)
    val formattedPrice: StateFlow<String> = _formattedPrice.asStateFlow()

    private val _isPurchasePending = MutableStateFlow(false)
    val isPurchasePending: StateFlow<Boolean> = _isPurchasePending.asStateFlow()

    private val _billingNotice = MutableStateFlow<String?>(null)
    val billingNotice: StateFlow<String?> = _billingNotice.asStateFlow()

    @Volatile
    private var proProductDetails: ProductDetails? = null
    private var reconnectAttempt = 0
    private var isConnecting = false

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun connectAndQuery() {
        if (billingClient.isReady) {
            queryProductDetails()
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
                    queryProductDetails()
                    queryExistingPurchases(userInitiatedRestore = false)
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnecting = false
                scheduleReconnect()
            }
        })
    }

    fun launchPurchaseFlow(activity: Activity) {
        if (!billingClient.isReady) {
            _billingNotice.value = "Connecting to Google Play Store. Please try again in a moment."
            connectAndQuery()
            return
        }

        val details = proProductDetails
        if (details == null) {
            _billingNotice.value = "Loading price from Google Play. Please tap Unlock again."
            queryProductDetails()
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            _billingNotice.value = "Could not start Play Store checkout (${result.debugMessage.ifBlank { "Error ${result.responseCode}" }})."
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _billingNotice.value = "Connecting to Google Play to check purchases..."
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
                    handlePurchases(purchases, userInitiatedRestore = false)
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(userInitiatedRestore = false)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // No intrusive message needed on cancel
            }
            else -> {
                _billingNotice.value = "Purchase did not complete (${result.debugMessage.ifBlank { "Code ${result.responseCode}" }})."
            }
        }
    }

    private fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRO_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val match = productDetailsList.firstOrNull { it.productId == PRO_PRODUCT_ID }
                if (match != null) {
                    proProductDetails = match
                    match.oneTimePurchaseOfferDetails?.formattedPrice?.let { price ->
                        _formattedPrice.value = price
                    }
                }
            }
        }
    }

    private fun queryExistingPurchases(userInitiatedRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, userInitiatedRestore)
            } else if (userInitiatedRestore) {
                _billingNotice.value = "Could not verify purchases with Google Play right now."
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>, userInitiatedRestore: Boolean) {
        val matchingPurchases = purchases.filter { it.products.contains(PRO_PRODUCT_ID) }
        val purchased = matchingPurchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        val pending = matchingPurchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }

        _isPurchasePending.value = pending && purchased == null

        if (purchased != null) {
            if (!purchased.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchased.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { ackResult ->
                    if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        onProStatusVerified(true)
                        _billingNotice.value = "Aura Pro unlocked! Thank you for supporting an offline app."
                    }
                }
            } else {
                onProStatusVerified(true)
                if (userInitiatedRestore) {
                    _billingNotice.value = "Aura Pro purchase restored!"
                }
            }
        } else {
            onProStatusVerified(false)
            if (pending) {
                _billingNotice.value = "Payment is pending confirmation (UPI/Bank). Aura Pro will unlock automatically once Google Play confirms it."
            } else if (userInitiatedRestore) {
                _billingNotice.value = "No prior Aura Pro purchase found on this Google account."
            }
        }
    }

    private fun scheduleReconnect() {
        if (reconnectAttempt >= 3) return
        val delayMs = 1500L * (1 shl reconnectAttempt)
        reconnectAttempt++
        scope.launch {
            delay(delayMs)
            connectAndQuery()
        }
    }

    companion object {
        const val PRO_PRODUCT_ID = "aura_pro_lifetime"
        const val DEFAULT_DISPLAY_PRICE = "₹99"
    }
}
