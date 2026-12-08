package com.reelguard.billing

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
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.reelguard.data.datastore.SettingsRepository
import com.reelguard.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class BillingState(
    val plans: List<Plan> = emptyList(),
    val loading: Boolean = true,
    val pending: Boolean = false,
)

/**
 * The only place that talks to Google Play Billing. Whether the user is subscribed is saved in settings, so blocking keeps
 * working offline and the accessibility service never has to wait for Google Play. A failed check leaves the saved value alone.
 */
@Singleton
class BillingRepository
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val settings: SettingsRepository,
        @ApplicationScope private val scope: CoroutineScope,
    ) {
        private val _state = MutableStateFlow(BillingState())
        val state: StateFlow<BillingState> = _state.asStateFlow()

        private var details: ProductDetails? = null
        private var connecting = false

        /** Callbacks waiting for the next purchase check: true or false for subscribed, null if Google Play was unreachable. */
        private val waiting = mutableListOf<(Boolean?) -> Unit>()

        private val client =
            BillingClient.newBuilder(context)
                .setListener { result, purchases -> onPurchasesUpdated(result, purchases.orEmpty()) }
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build()

        /** Re-reads the plans and the subscription from Google Play. Safe to call often. */
        @Synchronized
        fun refresh(onChecked: ((Boolean?) -> Unit)? = null) {
            onChecked?.let { waiting += it }
            if (client.isReady) {
                query()
                return
            }
            if (connecting) return
            connecting = true
            client.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        connecting = false
                        if (result.ok) {
                            query()
                        } else {
                            _state.update { it.copy(loading = false) }
                            answer(null)
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        connecting = false
                    }
                },
            )
        }

        /** Opens Google Play's purchase sheet. Returns false if the plan cannot be bought right now. */
        fun buy(
            activity: Activity,
            plan: Plan,
        ): Boolean {
            val product = details ?: return false
            val params =
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(product)
                    .setOfferToken(plan.offerToken)
                    .build()
            val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params)).build()
            return client.launchBillingFlow(activity, flow).ok
        }

        private fun query() {
            queryPlans()
            queryPurchases()
        }

        private fun queryPlans() {
            val product =
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(ProProduct.ID)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
            client.queryProductDetailsAsync(params) { result, response ->
                val found = if (result.ok) response.productDetailsList.firstOrNull() else null
                details = found
                _state.update { it.copy(plans = plansFrom(found.offers()), loading = false) }
            }
        }

        private fun queryPurchases() {
            val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            client.queryPurchasesAsync(params) { result, purchases ->
                if (!result.ok) {
                    answer(null)
                    return@queryPurchasesAsync
                }
                save(purchases)
            }
        }

        private fun onPurchasesUpdated(
            result: BillingResult,
            purchases: List<Purchase>,
        ) {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> save(purchases)
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
                // Cancelled or failed: Google Play has already told the user, and nothing changed.
                else -> Unit
            }
        }

        private fun save(purchases: List<Purchase>) {
            val entitlement = entitlementOf(purchases.map { it.owned() })
            _state.update { it.copy(pending = entitlement.pending) }
            purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }.forEach(::acknowledge)
            scope.launch {
                settings.setProSubscribed(entitlement.subscribed)
                answer(entitlement.subscribed)
            }
        }

        /** Google refunds a purchase that is not acknowledged within three days. A failure is retried by the next check. */
        private fun acknowledge(purchase: Purchase) {
            val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
            client.acknowledgePurchase(params) { }
        }

        private fun answer(subscribed: Boolean?) {
            val callbacks = synchronized(this) { waiting.toList().also { waiting.clear() } }
            callbacks.forEach { it(subscribed) }
        }
    }

private val BillingResult.ok get() = responseCode == BillingClient.BillingResponseCode.OK

private fun ProductDetails?.offers(): List<Offer> =
    this?.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
        // The last phase is the price that repeats.
        val price = offer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice ?: return@mapNotNull null
        Offer(offer.basePlanId, offer.offerId, offer.offerToken, price)
    }

private fun Purchase.owned() =
    OwnedPurchase(
        products = products,
        purchased = purchaseState == Purchase.PurchaseState.PURCHASED,
        pending = purchaseState == Purchase.PurchaseState.PENDING,
    )
