package com.ae.apps.randomcontact.preferences

import android.content.Context
import com.ae.apps.lib.preferences.LegacyPreferences
import com.ae.apps.lib.preferences.PreferenceKey
import com.ae.apps.lib.preferences.PreferenceStore
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * The user's choices, kept in a [PreferenceStore].
 *
 * Writes finish even if the screen that started them is closed meanwhile.
 */
class AppPreferences(private val store: PreferenceStore) {

    companion object {
        private const val STORE_NAME = "settings"

        // The name used by versions up to 5.2; changing it loses the saved value
        private val SELECTED_CONTACT_GROUP =
            PreferenceKey.stringKey("pref_key_selected_contact_group", DEFAULT_CONTACT_GROUP)

        // Use a new name to show a new message, also to those who closed the previous one
        private val UPDATE_MESSAGE_SHOWN = PreferenceKey.booleanKey("pref_key_version_6_msg_shown")
        private val TIP_PENDING = PreferenceKey.booleanKey("pref_key_tip_pending")

        @Volatile
        private var instance: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences =
            instance ?: synchronized(this) {
                instance ?: AppPreferences(createStore(context, STORE_NAME)).also { instance = it }
            }

        /** Opens a store that takes over the values versions up to 5.2 kept in SharedPreferences. */
        internal fun createStore(context: Context, name: String): PreferenceStore = PreferenceStore(
            context,
            name,
            importFrom = listOf(
                LegacyPreferences.defaultPreferences(SELECTED_CONTACT_GROUP)
            )
        )
    }

    /**
     * What to pick random contacts from: the id of a contact group, a label (see
     * [com.ae.apps.randomcontact.utils.labelSelection]), or [DEFAULT_CONTACT_GROUP] for all contacts.
     */
    suspend fun selectedContactGroup(): String = store.get(SELECTED_CONTACT_GROUP)

    /** Emits [selectedContactGroup] now and whenever it changes. */
    fun observeSelectedContactGroup(): Flow<String> = store.observe(SELECTED_CONTACT_GROUP)

    suspend fun setSelectedContactGroup(groupId: String) = withContext(NonCancellable) {
        store.set(SELECTED_CONTACT_GROUP, groupId)
    }

    /** Whether the user has closed the message about what is new. */
    suspend fun isUpdateMessageShown(): Boolean = store.get(UPDATE_MESSAGE_SHOWN)

    suspend fun setUpdateMessageShown(shown: Boolean) = withContext(NonCancellable) {
        store.set(UPDATE_MESSAGE_SHOWN, shown)
    }

    /** Whether a tip was waiting for payment when the app last heard of it. */
    suspend fun isTipPending(): Boolean = store.get(TIP_PENDING)

    suspend fun setTipPending(pending: Boolean) = withContext(NonCancellable) {
        store.set(TIP_PENDING, pending)
    }
}
