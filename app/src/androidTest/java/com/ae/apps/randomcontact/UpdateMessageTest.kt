package com.ae.apps.randomcontact

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.ae.apps.randomcontact.preferences.AppPreferences
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class UpdateMessageTest {

    @After
    fun tearDown() = TestSetup.prepareApp()

    @Test
    fun messageIsShownUntilItIsClosed() {
        TestSetup.prepareApp()
        runBlocking { AppPreferences.getInstance(TestSetup.context).setUpdateMessageShown(false) }

        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(1000) // Shown once the preferences are read
            onView(withId(R.id.txtMessageBody)).check(matches(withText(containsString("6.0 (Comet)"))))
            onView(withId(R.id.btnMessageClose)).perform(click())
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            Thread.sleep(1000)
            onView(withId(R.id.txtMessageBody)).check(doesNotExist())
        }
    }
}
