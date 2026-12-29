package com.ae.apps.randomcontact

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.hamcrest.Matchers.containsString
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class AboutTest {

    @Test
    fun showsTheInstalledVersion(): Unit = TestSetup.launchMainActivity().use {
        val context = TestSetup.context
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName

        onView(withId(R.id.action_about)).perform(click())

        onView(withId(R.id.appVersion)).check(matches(withText(containsString(version))))
    }

    @Test
    fun linksOpenTheirPages(): Unit = TestSetup.launchMainActivity().use {
        onView(withId(R.id.action_about)).perform(click())
        Intents.init()
        try {
            intending(hasAction(Intent.ACTION_VIEW)).respondWith(ActivityResult(Activity.RESULT_OK, null))
            mapOf(
                R.id.viewWhatsNew to R.string.blog_url,
                R.id.viewSourceCode to R.string.github_source_url,
                R.id.viewPrivacyPolicy to R.string.privacy_policy_url
            ).forEach { (link, url) ->
                onView(withId(link)).perform(scrollTo(), click())
                intended(hasData(TestSetup.context.getString(url)))
            }
        } finally {
            Intents.release()
        }
    }

    @Test
    fun licenseOpensInADialog(): Unit = TestSetup.launchMainActivity().use {
        onView(withId(R.id.action_about)).perform(click())
        onView(withId(R.id.viewLicense)).perform(scrollTo(), click())

        onView(withText(containsString("Apache License"))).check(matches(isDisplayed()))
    }
}
