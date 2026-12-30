package com.ae.apps.randomcontact

import android.Manifest
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.platform.app.InstrumentationRegistry
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matcher

/**
 * Shared setup for instrumented tests that drive [MainActivity].
 */
object TestSetup {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    val context get() = instrumentation.targetContext

    /**
     * Grants the contacts permission, starts from an empty database with All Contacts selected,
     * and suppresses the one-time bottom sheet so that it does not cover the screen under test.
     */
    fun prepareApp() {
        wakeUpDevice()
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.READ_CONTACTS
        )
        AppDatabase.getInstance(context).clearAllTables()
        runBlocking {
            AppPreferences.getInstance(context).apply {
                setSelectedContactGroup(DEFAULT_CONTACT_GROUP)
                setUpdateMessageShown(true)
            }
        }
    }

    /** Activities never reach RESUMED while the screen is off or locked */
    private fun wakeUpDevice() {
        listOf("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard").forEach { command ->
            instrumentation.uiAutomation.executeShellCommand(command).close()
        }
    }

    /** Clicks without a touch: on a slow device a tap can turn into a long press, which only shows a tooltip. */
    fun openTab(tabId: Int) {
        onView(withId(tabId)).perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isDisplayed()
            override fun getDescription() = "open the tab"
            override fun perform(uiController: UiController, view: View) {
                view.performClick()
                uiController.loopMainThreadUntilIdle()
            }
        })
    }

    fun launchMainActivity(): ActivityScenario<MainActivity> {
        prepareApp()
        return ActivityScenario.launch(MainActivity::class.java)
    }

    /** Runs [block] with the shell's right to edit contacts, which the app itself does not have. */
    fun <T> withWriteAccess(block: () -> T): T {
        instrumentation.uiAutomation.adoptShellPermissionIdentity(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS
        )
        try {
            return block()
        } finally {
            instrumentation.uiAutomation.dropShellPermissionIdentity()
        }
    }
}
