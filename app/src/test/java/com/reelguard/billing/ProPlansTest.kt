package com.reelguard.billing

import com.reelguard.data.datastore.Settings
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ProPlansTest {
    private fun offer(
        basePlan: String,
        offerId: String? = null,
        price: String = "₹15.00",
    ) = Offer(basePlan, offerId, "token-$basePlan-$offerId", price)

    private fun purchase(
        product: String = ProProduct.ID,
        purchased: Boolean = false,
        pending: Boolean = false,
    ) = OwnedPurchase(listOf(product), purchased, pending)

    @Test
    fun `monthly comes before yearly whatever order Google Play uses`() {
        val plans = plansFrom(listOf(offer("yearly", price = "₹120.00"), offer("monthly")))

        plans.map { it.period } shouldBe listOf(PlanPeriod.MONTHLY, PlanPeriod.YEARLY)
        plans.map { it.price } shouldBe listOf("₹15.00", "₹120.00")
    }

    @Test
    fun `trials, discounts and unknown base plans are not sold`() {
        val plans = plansFrom(listOf(offer("monthly", offerId = "trial"), offer("weekly"), offer("yearly")))

        plans.map { it.offerToken } shouldBe listOf("token-yearly-null")
    }

    @Test
    fun `a completed purchase of the Pro product unlocks it`() {
        entitlementOf(listOf(purchase(purchased = true))) shouldBe Entitlement(subscribed = true, pending = false)
    }

    @Test
    fun `a pending payment does not unlock Pro`() {
        entitlementOf(listOf(purchase(pending = true))) shouldBe Entitlement(subscribed = false, pending = true)
    }

    @Test
    fun `no purchase or another product leaves Pro locked`() {
        entitlementOf(emptyList()) shouldBe Entitlement(subscribed = false, pending = false)
        entitlementOf(listOf(purchase(product = "other", purchased = true))) shouldBe Entitlement(subscribed = false, pending = false)
    }

    @Test
    fun `blocking needs the switch and either a subscription or an early install`() {
        Settings().blockingActive shouldBe false
        Settings(proSubscribed = true).blockingActive shouldBe true
        Settings(earlyUser = true).blockingActive shouldBe true
        Settings(proSubscribed = true, blockingEnabled = false).blockingActive shouldBe false
    }
}
