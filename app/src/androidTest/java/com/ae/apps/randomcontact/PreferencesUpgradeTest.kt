package com.ae.apps.randomcontact

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ae.apps.randomcontact.preferences.AppPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** Choices saved by versions up to 5.2, in the default SharedPreferences, survive the update. */
@RunWith(AndroidJUnit4::class)
class PreferencesUpgradeTest {

    @Test
    fun valuesFromEarlierVersionsAreTakenOver() = runBlocking {
        val context = TestSetup.context
        val oldPreferences =
            context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
        oldPreferences.edit()
            .putString("pref_key_selected_contact_group", "42")
            .putBoolean("pref_key_version_4_redesign_msg_shown", true)
            .commit()

        // A store of its own: the app's store has already done its import in this process
        val storeName = "upgrade-test-${System.nanoTime()}"
        val preferences = AppPreferences(AppPreferences.createStore(context, storeName))

        assertEquals("42", preferences.selectedContactGroup())
        // Closing the message of an earlier version does not hide the one for this version
        assertFalse(preferences.isUpdateMessageShown())
        assertFalse(oldPreferences.contains("pref_key_selected_contact_group"))

        context.filesDir.resolve("datastore/$storeName.preferences_pb").delete()
        Unit
    }
}
