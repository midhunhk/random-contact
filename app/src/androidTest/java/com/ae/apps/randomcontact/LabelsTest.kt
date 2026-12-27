package com.ae.apps.randomcontact

import android.content.ContentProviderOperation
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Choosing a label of the address book in Manage Groups (#38). */
@RunWith(AndroidJUnit4::class)
@LargeTest
class LabelsTest {

    private companion object {
        const val LABEL = "Label Test Friends"
        const val NAME = "Label Test Contact"
        const val TIMEOUT_MILLIS = 5000L
    }

    private val resolver = TestSetup.context.contentResolver
    private val created = mutableListOf<Uri>()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun setUp() {
        TestSetup.prepareApp()
        TestSetup.withWriteAccess { insertLabelWithOneContact() }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
        deleteCreated()
        TestSetup.prepareApp()
    }

    @Test
    fun selectedLabel_isWhereRandomContactsComeFrom() {
        openManageGroups()
        eventually { onView(withText(LABEL)).perform(scrollTo()).check(matches(isDisplayed())) }
        onView(withText(LABEL)).perform(click())

        eventually { onView(withText(LABEL)).check(matches(isChecked())) }
        eventually { onView(withId(R.id.radioAllContacts)).check(matches(isNotChecked())) }

        onView(withId(R.id.action_random_contact)).perform(click())
        repeat(3) {
            eventually { assertEquals(NAME, shownName()) }
            onView(withId(R.id.btnRefresh)).perform(click())
        }

        // The choice is still shown when coming back
        openManageGroups()
        eventually { onView(withText(LABEL)).check(matches(isChecked())) }
    }

    @Test
    fun selectedLabelDeletedInTheContactsApp_goesBackToAllContacts() {
        openManageGroups()
        eventually { onView(withText(LABEL)).perform(scrollTo()).check(matches(isDisplayed())) }
        onView(withText(LABEL)).perform(click())
        eventually { onView(withId(R.id.radioAllContacts)).check(matches(isNotChecked())) }

        // Leave the app to delete it, and come back. While the screen stays open it follows changes too,
        // but Android can hold back news of a change for several seconds.
        scenario.moveToState(Lifecycle.State.CREATED)
        deleteCreated()
        scenario.moveToState(Lifecycle.State.RESUMED)

        // A hidden list keeps its old rows, so check what is on the screen and not what exists
        eventually { onView(withText(LABEL)).check { view, _ -> check(view?.isShown != true) { "Still shown" } } }
        eventually { onView(withId(R.id.radioAllContacts)).check(matches(isChecked())) }
    }

    private fun openManageGroups() {
        onView(withId(R.id.action_manage_group)).perform(click())
    }

    private fun shownName(): String {
        var name = ""
        scenario.onActivity { name = it.findViewById<TextView>(R.id.contactName)?.text.toString() }
        return name
    }

    /** Labels, contacts and preferences are read asynchronously */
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

    private fun insertLabelWithOneContact() {
        fun data(mimeType: String) = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 1)
            .withValue(ContactsContract.Data.MIMETYPE, mimeType)

        val results = resolver.applyBatch(
            ContactsContract.AUTHORITY,
            arrayListOf(
                ContentProviderOperation.newInsert(ContactsContract.Groups.CONTENT_URI)
                    .withValue(ContactsContract.Groups.TITLE, LABEL)
                    .build(),
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build(),
                data(StructuredName.CONTENT_ITEM_TYPE).withValue(StructuredName.DISPLAY_NAME, NAME).build(),
                data(Phone.CONTENT_ITEM_TYPE).withValue(Phone.NUMBER, "+1 555 0188").build(),
                data(GroupMembership.CONTENT_ITEM_TYPE)
                    .withValueBackReference(GroupMembership.GROUP_ROW_ID, 0)
                    .build()
            )
        )
        created += results.take(2).map { checkNotNull(it.uri) }
    }

    private fun deleteCreated() = TestSetup.withWriteAccess {
        // As a sync adapter, so that the rows are removed and not only marked as deleted
        created.forEach { uri ->
            resolver.delete(
                uri.buildUpon()
                    .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
                    .build(),
                null,
                null
            )
        }
        created.clear()
    }
}
