package com.ae.apps.randomcontact

import android.graphics.Bitmap
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import com.ae.apps.lib.testing.FakeBillingClient
import com.ae.apps.lib.testing.testProduct
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.room.entities.ContactGroup
import com.ae.apps.randomcontact.support.SupportViewModel
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.Parameters
import com.google.android.apps.common.testing.accessibility.framework.checks.DuplicateSpeakableTextCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.ImageContrastCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.SpeakableTextPresentCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** Runs the contrast, touch target and description checks of Google's Accessibility Scanner on each screen, in light and dark mode. */
@RunWith(AndroidJUnit4::class)
@LargeTest
class AccessibilityTest {

    private val createRealClient = SupportViewModel.createBillingClient

    @Before
    fun setUp() {
        TestSetup.prepareApp()
        runBlocking {
            AppDatabase.getInstance(TestSetup.context).contactGroupDao()
                .insert(ContactGroup(id = 1, name = "Friends", selectedContacts = "1"))
        }
        SupportViewModel.createBillingClient = { FakeBillingClient(listOf(testProduct("tip_small", "Small tip"))) }
    }

    @After
    fun tearDown() {
        SupportViewModel.createBillingClient = createRealClient
        setNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        TestSetup.prepareApp()
    }

    @Test
    fun lightMode() = checkScreens(AppCompatDelegate.MODE_NIGHT_NO)

    @Test
    fun darkMode() = checkScreens(AppCompatDelegate.MODE_NIGHT_YES)

    @Test
    fun noGroupsYet() {
        AppDatabase.getInstance(TestSetup.context).clearAllTables()
        ActivityScenario.launch(MainActivity::class.java).use {
            TestSetup.openTab(R.id.action_manage_group)
            assertEquals("", problemsOn("Manage Groups without groups").joinToString("\n"))
        }
    }

    private fun checkScreens(nightMode: Int) {
        setNightMode(nightMode)
        val problems = mutableListOf<String>()
        runBlocking { AppPreferences.getInstance(TestSetup.context).setUpdateMessageShown(false) }
        ActivityScenario.launch(MainActivity::class.java).use {
            problems += problemsOn("Update message")
            onView(withId(R.id.btnMessageClose)).perform(click())
            problems += problemsOn("Random Contact")
            TestSetup.openTab(R.id.action_about)
            problems += problemsOn("About")
            TestSetup.openTab(R.id.action_manage_group)
            problems += problemsOn("Manage Groups")
            onView(withId(R.id.btnAddGroup)).perform(click())
            problems += problemsOn("Create Group")
            onView(withId(R.id.btnSave)).perform(click())
            onView(withId(com.google.android.material.R.id.snackbar_text)).check(matches(isDisplayed()))
            // The snackbar closes after 1.5 seconds
            problems += problemsOn("Create Group without a name", settleMillis = 400)
            onView(withId(R.id.btnSelectMembers)).perform(click())
            // The button to clear the search shows once there is text
            onView(withId(androidx.appcompat.R.id.search_src_text)).perform(replaceText("a"), closeSoftKeyboard())
            problems += problemsOn("Contact picker")
        }
        assertEquals("", problems.joinToString("\n"))
    }

    private fun problemsOn(screen: String, settleMillis: Long = 1000): List<String> {
        // Contacts, groups and tips are loaded asynchronously
        Thread.sleep(settleMillis)
        lateinit var hierarchy: AccessibilityHierarchyAndroid
        onView(isRoot()).check { root: View, _ -> hierarchy = AccessibilityHierarchyAndroid.newBuilder(root).build() }
        // Without a screenshot, the checks skip every text whose background they can't tell
        val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            .copy(Bitmap.Config.ARGB_8888, false)
        val parameters = Parameters().apply { putScreenCapture(BitmapImage(screenshot)) }

        return listOf(TextContrastCheck(), ImageContrastCheck(), TouchTargetSizeCheck(), SpeakableTextPresentCheck(), DuplicateSpeakableTextCheck())
            .flatMap { it.runCheckOnHierarchy(hierarchy, null, parameters) }
            .filter { it.type == AccessibilityCheckResultType.ERROR || it.type == AccessibilityCheckResultType.WARNING }
            // SearchView extends the touch area of its text field to its own height
            .filterNot {
                it.sourceCheckClass == TouchTargetSizeCheck::class.java &&
                    it.element?.resourceName?.endsWith("/search_src_text") == true
            }
            // Contacts can have the same name
            .filterNot {
                it.sourceCheckClass == DuplicateSpeakableTextCheck::class.java &&
                    it.element?.resourceName?.endsWith("/multiContactPickerCheckBox") == true
            }
            .map { "$screen, ${it.element?.resourceName} \"${it.element?.text}\": ${it.getMessage(Locale.ENGLISH)}" }
    }

    private fun setNightMode(mode: Int) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { AppCompatDelegate.setDefaultNightMode(mode) }
    }
}
