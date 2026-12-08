package com.reelguard

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.reelguard.billing.BillingState
import com.reelguard.billing.Plan
import com.reelguard.billing.PlanPeriod
import com.reelguard.data.datastore.ThemeMode
import com.reelguard.ui.pro.ProContent
import com.reelguard.ui.pro.ProState
import com.reelguard.ui.theme.ReelGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val plans =
        listOf(
            Plan(PlanPeriod.MONTHLY, "₹15.00", "m"),
            Plan(PlanPeriod.YEARLY, "₹120.00", "y"),
        )

    private var bought: Plan? = null
    private var closed = false

    private fun show(state: ProState) {
        rule.setContent {
            ReelGuardTheme(ThemeMode.LIGHT) {
                Surface {
                    ProContent(state, onBuy = { bought = it }, onRestore = {}, onRetry = {}, onManage = {}, onClose = { closed = true })
                }
            }
        }
    }

    private fun offer(loaded: List<Plan> = plans) = ProState(BillingState(loaded, loading = false), subscribed = false, earlyUser = false)

    @Test
    fun showsBothPlansAndBuysTheYearlyOneByDefault() {
        show(offer())
        rule.onNodeWithText("₹15.00 / month").assertIsDisplayed()
        rule.onNodeWithText("₹120.00 / year").assertIsDisplayed()
        rule.onNodeWithTag("pro_subscribe").performClick()
        assertEquals(PlanPeriod.YEARLY, bought?.period)
    }

    @Test
    fun buysTheMonthlyPlanWhenChosen() {
        show(offer())
        rule.onNodeWithText("Monthly").performClick()
        rule.onNodeWithTag("pro_subscribe").performClick()
        assertEquals(PlanPeriod.MONTHLY, bought?.period)
    }

    @Test
    fun canAlwaysBeClosed() {
        show(offer())
        rule.onNodeWithTag("pro_close").performClick()
        assertEquals(true, closed)
    }

    @Test
    fun saysSoWhenPlansCannotBeLoaded() {
        show(offer(emptyList()))
        rule.onNodeWithText("Plans are not available right now", substring = true).assertIsDisplayed()
        rule.onNodeWithTag("pro_subscribe").assertDoesNotExist()
    }

    @Test
    fun offersNothingToBuyOnceSubscribed() {
        show(ProState(BillingState(plans, loading = false), subscribed = true, earlyUser = false))
        rule.onNodeWithText("Manage subscription").assertIsDisplayed()
        rule.onNodeWithTag("pro_subscribe").assertDoesNotExist()
    }
}
