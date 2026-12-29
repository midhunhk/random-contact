package com.ae.apps.randomcontact

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.Espresso.closeSoftKeyboard as closeKb
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.room.entities.ContactGroup
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class ManageGroupsTest {

    @Test
    fun navigateToManageGroups(): Unit = TestSetup.launchMainActivity().use {
        onView( withId(R.id.action_manage_group) )
            .perform(click())

        onView( withId(R.id.txtManageGroups))
            .check( matches(withText("Manage Groups")))

        // Launch the Add Group Dialog
        onView( withId(R.id.btnAddGroup) )
            .perform( click() )

        onView( withId(R.id.textView))
            .check( matches(withText("Create Group")))

        val stringToType = "Test Group"
        onView( withId(R.id.txtGroupName))
            .perform(typeText(stringToType), closeSoftKeyboard())

        onView( withId(R.id.btnSave))
            .perform(click())

        onView( withId(R.id.txtGroupName) )
            .check( matches(withText(stringToType)))
    }

    @Test
    fun groupButtonsNameTheirGroup() {
        TestSetup.prepareApp()
        runBlocking {
            AppDatabase.getInstance(TestSetup.context).contactGroupDao()
                .insert(ContactGroup(name = "Friends", selectedContacts = "1"))
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            TestSetup.openTab(R.id.action_manage_group)
            Thread.sleep(1000) // The groups are loaded asynchronously
            onView(withContentDescription("Edit Friends")).check(matches(isDisplayed()))
            onView(withContentDescription("Delete Friends")).check(matches(isDisplayed()))
        }
    }
}
