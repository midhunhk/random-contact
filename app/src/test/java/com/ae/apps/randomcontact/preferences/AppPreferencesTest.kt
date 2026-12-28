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
        assertFalse(preferences.isRedesignMessageShown())
        assertFalse(preferences.isTipPending())
    }

    @Test
    fun pendingTip_isRememberedUntilItCompletes() = runTest {
        val preferences = AppPreferences(FakePreferenceStore())

        preferences.setTipPending(true)
        assertTrue(preferences.isTipPending())

        preferences.setTipPending(false)
        assertFalse(preferences.isTipPending())
    }

    /** The key names of versions up to 5.2; renaming one would lose the user's choice on update. */
    @Test
    fun readsValuesUnderTheNamesUsedByEarlierVersions() = runTest {
        val preferences = AppPreferences(
            FakePreferenceStore(
                mapOf(
                    "pref_key_selected_contact_group" to "42",
                    "pref_key_version_4_redesign_msg_shown" to true
                )
            )
        )

        assertEquals("42", preferences.selectedContactGroup())
        assertTrue(preferences.isRedesignMessageShown())
    }
}
