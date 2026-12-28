package com.ae.apps.randomcontact

import android.content.pm.ActivityInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.PurchaseResult
import com.ae.apps.lib.testing.FakeBillingClient
import com.ae.apps.lib.testing.testProduct
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.support.SupportViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.ae.apps.lib.tipjar.R as TipJarR

/** The tip jar in the About tab, with a fake Google Play (#59). */
@RunWith(AndroidJUnit4::class)
@LargeTest
class TipJarTest {

    private companion object {
        const val SMALL = "Small tip · $0.99"
        const val TIMEOUT_MILLIS = 5000L
    }

    private val createRealClient = SupportViewModel.createBillingClient
    private val preferences = AppPreferences.getInstance(TestSetup.context)
    private val clients = mutableListOf<FakeBillingClient>()
    private var configure: FakeBillingClient.() -> Unit = {}

    @Before
    fun setUp() {
        TestSetup.prepareApp()
        runBlocking { preferences.setTipPending(false) }
        SupportViewModel.createBillingClient = {
            FakeBillingClient(
                listOf(
                    testProduct("tip_large", "Large tip", "$4.99"),
                    testProduct("tip_small", "Small tip"),
                    testProduct("tip_medium", "Medium tip", "$2.99")
                )
            ).apply(configure).also { clients += it }
        }
    }

    @After
    fun tearDown() {
        SupportViewModel.createBillingClient = createRealClient
        runBlocking { preferences.setTipPending(false) }
    }

    @Test
    fun tip_isThankedAndCanBeGivenAgain() = launch {
        openAbout()
        tapSmallTip()
        eventually { onView(withText(TipJarR.string.tipjar_thanks)).perform(scrollTo()).check(matches(isDisplayed())) }
        tapSmallTip()

        eventually { assertEquals(listOf("tip_small", "tip_small"), clients.single().launchedProductIds) }
    }

    @Test
    fun thanks_surviveARotationButNotATabChange() = launch { scenario ->
        openAbout()
        tapSmallTip()
        eventually { onView(withText(TipJarR.string.tipjar_thanks)).perform(scrollTo()).check(matches(isDisplayed())) }

        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        eventually { onView(withText(TipJarR.string.tipjar_thanks)).perform(scrollTo()).check(matches(isDisplayed())) }

        onView(withId(R.id.action_manage_group)).perform(click())
        openAbout()
        eventually { onView(withText(SMALL)).perform(scrollTo()).check(matches(isDisplayed())) }
        onView(withId(TipJarR.id.tipJarMessage)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun cancelledTip_saysNothing() {
        configure = { purchaseOutcome = { PurchaseResult.Cancelled } }
        launch {
            openAbout()
            tapSmallTip()
            eventually { assertEquals(1, clients.single().launchedProductIds.size) }
            onView(withId(TipJarR.id.tipJarMessage)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }

    @Test
    fun withoutProducts_theCardIsHidden() {
        configure = { products = emptyList() }
        launch {
            openAbout()
            assertCardStaysHidden()
        }
    }

    @Test
    fun withoutGooglePlay_theCardIsHidden() {
        configure = { error = BillingError.BILLING_UNAVAILABLE }
        launch {
            openAbout()
            assertCardStaysHidden()
        }
    }

    @Test
    fun pendingTip_isCompletedByTheNextStartWithoutOpeningAbout() {
        configure = { purchaseOutcome = { PurchaseResult.Pending(listOf(it), "token") } }
        launch {
            openAbout()
            tapSmallTip()
            eventually { onView(withText(TipJarR.string.tipjar_pending)).perform(scrollTo()).check(matches(isDisplayed())) }
            eventually { assertTrue(runBlocking { preferences.isTipPending() }) }
        }

        // Paid while the app was closed
        configure = {
            pendingCompletions += PurchaseResult.Completed(listOf("tip_small"), 1, "GPA.test", "token")
        }
        launch {
            eventually { assertFalse(runBlocking { preferences.isTipPending() }) }

            openAbout()
            eventually { onView(withText(TipJarR.string.tipjar_thanks)).perform(scrollTo()).check(matches(isDisplayed())) }
        }
    }

    @Test
    fun withoutAPendingTip_startingTheAppDoesNotConnectToGooglePlay() = launch {
        onView(withId(R.id.action_manage_group)).perform(click())
        Thread.sleep(500)
        assertEquals(0, clients.size)
    }

    private fun launch(block: (ActivityScenario<MainActivity>) -> Unit) =
        ActivityScenario.launch(MainActivity::class.java).use(block)

    private fun openAbout() {
        onView(withId(R.id.action_about)).perform(click())
    }

    private fun tapSmallTip() {
        eventually { onView(withText(SMALL)).perform(scrollTo()).check(matches(isDisplayed())) }
        onView(withText(SMALL)).perform(click())
    }

    private fun assertCardStaysHidden() {
        Thread.sleep(500)
        onView(withId(TipJarR.id.tipJarTitle)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    /** Tips and purchase results arrive asynchronously */
    private fun eventually(assertion: () -> Unit) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS
        while (true) {
            try {
                return assertion()
            } catch (e: Throwable) {
                if (System.currentTimeMillis() > deadline) throw e
                Thread.sleep(100)
            }
        }
    }
}
