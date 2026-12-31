package com.ae.apps.randomcontact.preferences

import com.ae.apps.lib.testing.FakePreferenceStore
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {

    @Test
    fun nothingStored_selectsAllContactsAndShowsTheMessage() = runTest {
        val preferences = AppPreferences(FakePreferenceStore())

        assertEquals(DEFAULT_CONTACT_GROUP, preferences.selectedContactGroup())
        assertFalse(preferences.isUpdateMessageShown())
        assertFalse(preferences.isTipPending())
    }

    @Test
    fun updateMessage_isShownOnlyUntilItIsClosed() = runTest {
        val preferences = AppPreferences(FakePreferenceStore())

        preferences.setUpdateMessageShown(true)

        assertTrue(preferences.isUpdateMessageShown())
    }

    @Test
    fun pendingTip_isRememberedUntilItCompletes() = runTest {
        val preferences = AppPreferences(FakePreferenceStore())

        preferences.setTipPending(true)
        assertTrue(preferences.isTipPending())

        preferences.setTipPending(false)
        assertFalse(preferences.isTipPending())
    }

    /** The key name of versions up to 5.2; renaming it would lose the user's choice on update. */
    @Test
    fun readsValuesUnderTheNameUsedByEarlierVersions() = runTest {
        val preferences = AppPreferences(
            FakePreferenceStore(mapOf("pref_key_selected_contact_group" to "42"))
        )

        assertEquals("42", preferences.selectedContactGroup())
    }
}
