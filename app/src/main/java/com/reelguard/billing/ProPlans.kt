package com.reelguard.billing

/**
 * The one subscription ReelGuard sells and its two base plans. The same ids must be created in Play Console (docs/BILLING.md).
 * Prices are never written in the app: Google Play returns them in the buyer's currency.
 */
object ProProduct {
    const val ID = "reelguard_pro"
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"
}

enum class PlanPeriod(val basePlanId: String) {
    MONTHLY(ProProduct.MONTHLY),
    YEARLY(ProProduct.YEARLY),
}

/** A plan that can be bought now. [price] is already formatted by Google Play, [offerToken] starts the purchase. */
data class Plan(
    val period: PlanPeriod,
    val price: String,
    val offerToken: String,
)

/** One offer as Google Play describes it, reduced to what choosing a plan needs. */
data class Offer(
    val basePlanId: String,
    val offerId: String?,
    val offerToken: String,
    val price: String,
)

/** One purchase as Google Play describes it. */
data class OwnedPurchase(
    val products: List<String>,
    val purchased: Boolean,
    val pending: Boolean,
)

data class Entitlement(
    val subscribed: Boolean,
    /** A payment was started but has not completed yet (for example a slow bank or cash payment). Pro stays locked. */
    val pending: Boolean,
)

/**
 * Monthly then yearly, taking only each base plan itself (no offer id), so a trial or discount added in Play Console later is
 * never sold by a screen that does not describe it.
 */
fun plansFrom(offers: List<Offer>): List<Plan> =
    PlanPeriod.entries.mapNotNull { period ->
        offers.firstOrNull { it.basePlanId == period.basePlanId && it.offerId == null }
            ?.let { Plan(period, it.price, it.offerToken) }
    }

fun entitlementOf(purchases: List<OwnedPurchase>): Entitlement {
    val ours = purchases.filter { ProProduct.ID in it.products }
    val subscribed = ours.any { it.purchased }
    return Entitlement(subscribed = subscribed, pending = !subscribed && ours.any { it.pending })
}
