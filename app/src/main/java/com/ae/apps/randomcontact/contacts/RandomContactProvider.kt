package com.ae.apps.randomcontact.contacts

import android.content.Context
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.room.entities.ContactGroup
import com.ae.apps.randomcontact.room.repositories.ContactGroupRepository
import com.ae.apps.randomcontact.room.repositories.ContactGroupRepositoryImpl
import com.ae.apps.randomcontact.utils.CONTACT_ID_SEPARATOR
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/** The outcome of asking for a random contact. */
sealed interface RandomContactResult {
    data class Found(val contact: ContactInfo) : RandomContactResult

    /** The address book has no contacts with a phone number. */
    data object NoContacts : RandomContactResult

    /** None of the members of the selected group are in the address book anymore. */
    data object GroupMembersNotFound : RandomContactResult
}

/**
 * Picks random contacts, from the contact group the user selected or else from all contacts.
 *
 * All contacts are gone through in a shuffled order, so nobody comes up twice before everybody has
 * come up once. That order is kept in memory, so the app shares one instance ([getInstance]).
 */
class RandomContactProvider(
    private val contacts: ContactsRepository,
    private val contactGroups: ContactGroupRepository,
    private val appPreferences: AppPreferences,
    private val random: Random = Random.Default
) {
    private val mutex = Mutex()

    /** Ids of the contacts still to come up when picking from all contacts */
    private val upcomingIds = ArrayDeque<String>()
    private var lastId: String? = null

    companion object {
        @Volatile
        private var instance: RandomContactProvider? = null

        fun getInstance(context: Context): RandomContactProvider =
            instance ?: synchronized(this) {
                instance ?: RandomContactProvider(
                    contacts = ContactsRepository(context),
                    contactGroups = ContactGroupRepositoryImpl.getInstance(
                        AppDatabase.getInstance(context).contactGroupDao()
                    ),
                    appPreferences = AppPreferences.getInstance(context)
                ).also { instance = it }
            }
    }

    /**
     * Returns the next random contact, with its phone numbers.
     *
     * @throws SecurityException without the permission to read contacts
     */
    suspend fun nextContact(): RandomContactResult = mutex.withLock {
        val contactGroup = selectedContactGroup()
        if (null == contactGroup) nextOfAllContacts() else randomMemberOf(contactGroup)
    }

    private suspend fun nextOfAllContacts(): RandomContactResult {
        val contact = nextUpcoming() ?: run {
            // Everybody has come up (or this is the first time): start over in a new order
            upcomingIds.addAll(contacts.getContacts(withPhoneNumbersOnly = true).map { it.id }.shuffled(random))
            if (upcomingIds.size > 1 && upcomingIds.first() == lastId) {
                upcomingIds.addLast(upcomingIds.removeFirst())
            }
            nextUpcoming()
        }
        return if (null == contact) {
            RandomContactResult.NoContacts
        } else {
            lastId = contact.id
            RandomContactResult.Found(contact)
        }
    }

    /** The next contact that still exists; contacts may be deleted after their ids were read. */
    private suspend fun nextUpcoming(): ContactInfo? {
        while (upcomingIds.isNotEmpty()) {
            findContact(upcomingIds.removeFirst())?.let { return it }
        }
        return null
    }

    private suspend fun randomMemberOf(contactGroup: ContactGroup): RandomContactResult {
        // Members of a group may have been deleted from the address book after the group was
        // saved. Try the members in random order and return the first one that still exists.
        val memberIds = contactGroup.selectedContacts
            .split(CONTACT_ID_SEPARATOR)
            .filter { it.isNotEmpty() }
            .shuffled(random)
        for (memberId in memberIds) {
            findContact(memberId)?.let { return RandomContactResult.Found(it) }
        }
        return RandomContactResult.GroupMembersNotFound
    }

    /** Null if the contact was deleted or can no longer be contacted by phone. */
    private suspend fun findContact(contactId: String): ContactInfo? =
        contacts.getContact(contactId)?.takeIf { it.hasPhoneNumber }

    /**
     * Returns the custom contact group the user selected, or null when random contacts should be
     * picked from all contacts. The database is the source of truth: if the selected group no
     * longer exists, the preference is reset so that Manage Groups shows All Contacts as selected.
     */
    private suspend fun selectedContactGroup(): ContactGroup? {
        val selectedGroupId = appPreferences.selectedContactGroup()
        if (DEFAULT_CONTACT_GROUP == selectedGroupId) {
            return null
        }
        val contactGroup = contactGroups.findContactGroupById(selectedGroupId)
        if (null == contactGroup) {
            appPreferences.setSelectedContactGroup(DEFAULT_CONTACT_GROUP)
        }
        return contactGroup
    }
}
