package com.ae.apps.randomcontact.contacts

import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.testing.FakeContactsRepository
import com.ae.apps.lib.testing.FakePreferenceStore
import com.ae.apps.lib.testing.testContact
import com.ae.apps.lib.testing.testLabel
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.entities.ContactGroup
import com.ae.apps.randomcontact.room.repositories.ContactGroupRepository
import com.ae.apps.randomcontact.utils.DEFAULT_CONTACT_GROUP
import com.ae.apps.randomcontact.utils.labelSelection
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/**
 * Covers how [RandomContactProvider] goes through all contacts, and how it picks from a custom
 * contact group, in particular when the group refers to contacts or a group that no longer exist.
 */
class RandomContactProviderTest {

    private companion object {
        const val GROUP_ID = "7"
        const val REPEATS = 50
    }

    private val contacts = FakeContactsRepository(
        contacts = listOf(testContact("1"), testContact("2"), testContact("3"))
    )
    private lateinit var groups: ContactGroupRepository
    private lateinit var appPreferences: AppPreferences
    private lateinit var provider: RandomContactProvider

    @Before
    fun setUp() {
        groups = mock(ContactGroupRepository::class.java)
        appPreferences = AppPreferences(FakePreferenceStore())
        provider = RandomContactProvider(contacts, groups, appPreferences)
    }

    @Test
    fun allContacts_nobodyComesUpTwiceBeforeEverybodyHasComeUp() = runTest {
        repeat(REPEATS) {
            assertEquals(setOf("1", "2", "3"), List(3) { nextId() }.toSet())
        }
    }

    @Test
    fun allContacts_neverShowsTheSameContactTwiceInARow() = runTest {
        var previous = nextId()
        repeat(REPEATS) {
            val next = nextId()
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun allContacts_skipsContactsDeletedMeanwhile() = runTest {
        nextId()
        contacts.contacts = listOf(testContact("2"))

        repeat(REPEATS) { assertEquals("2", nextId()) }
    }

    @Test
    fun allContacts_leavesOutContactsWithoutPhoneNumbers() = runTest {
        contacts.contacts = listOf(testContact("1"), testContact("2", phoneNumbers = emptyList()))

        repeat(REPEATS) { assertEquals("1", nextId()) }
    }

    @Test
    fun emptyAddressBook_reportsNoContacts() = runTest {
        contacts.contacts = emptyList()

        assertEquals(RandomContactResult.NoContacts, provider.nextContact())
    }

    @Test
    fun contactsAddedToAnEmptyAddressBook_areFound() = runTest {
        contacts.contacts = emptyList()
        provider.nextContact()
        contacts.contacts = listOf(testContact("5"))

        assertEquals("5", nextId())
    }

    @Test
    fun allContactsSelected_doesNotQueryGroups() = runTest {
        nextId()

        verify(groups, never()).findContactGroupById(anyString())
    }

    @Test
    fun groupWithDeletedMember_onlyReturnsMembersThatStillExist() = runTest {
        // "99" was deleted from the address book after the group was saved
        selectGroup("99,2")

        repeat(REPEATS) { assertEquals("2", nextId()) }
    }

    @Test
    fun groupWhoseMembersWereAllDeleted_isReported() = runTest {
        selectGroup("98,99")

        assertEquals(RandomContactResult.GroupMembersNotFound, provider.nextContact())
    }

    @Test
    fun selectedGroupThatNoLongerExists_fallsBackToAllContacts() = runTest {
        appPreferences.setSelectedContactGroup(GROUP_ID)
        `when`(groups.findContactGroupById(GROUP_ID)).thenReturn(null)

        assertEquals(setOf("1", "2", "3"), List(3) { nextId() }.toSet())
        assertEquals(DEFAULT_CONTACT_GROUP, appPreferences.selectedContactGroup())
    }

    @Test
    fun label_goesThroughItsContactsOnly() = runTest {
        selectLabel(testContact("1", labelIds = listOf("5")), testContact("2"), testContact("3", labelIds = listOf("5")))

        repeat(REPEATS) {
            assertEquals(setOf("1", "3"), List(2) { nextId() }.toSet())
        }
        verify(groups, never()).findContactGroupById(anyString())
    }

    @Test
    fun label_skipsContactsThatLostItMeanwhile() = runTest {
        selectLabel(testContact("1", labelIds = listOf("5")), testContact("2", labelIds = listOf("5")))
        val first = nextId()
        val other = if (first == "1") "2" else "1"
        contacts.contacts = listOf(testContact(first, labelIds = listOf("5")), testContact(other))

        repeat(REPEATS) { assertEquals(first, nextId()) }
    }

    @Test
    fun labelWithoutPhoneNumbers_isReported() = runTest {
        selectLabel(testContact("1"), testContact("2", phoneNumbers = emptyList(), labelIds = listOf("5")))

        assertEquals(RandomContactResult.NobodyInLabel, provider.nextContact())
        assertEquals(labelSelection("5"), appPreferences.selectedContactGroup())
    }

    @Test
    fun deletedLabel_fallsBackToAllContacts() = runTest {
        appPreferences.setSelectedContactGroup(labelSelection("5"))

        assertEquals(setOf("1", "2", "3"), List(3) { nextId() }.toSet())
        assertEquals(DEFAULT_CONTACT_GROUP, appPreferences.selectedContactGroup())
    }

    @Test
    fun switchingFromAllContactsToALabel_startsOver() = runTest {
        nextId()
        selectLabel(testContact("1"), testContact("2", labelIds = listOf("5")), testContact("3"))

        assertEquals("2", nextId())
    }

    @Test
    fun missingPermission_isPassedOn() {
        contacts.error = SecurityException()

        assertThrows(SecurityException::class.java) { runTest { provider.nextContact() } }
    }

    private suspend fun nextId() = (provider.nextContact() as RandomContactResult.Found).contact.id

    private suspend fun selectLabel(vararg addressBook: ContactInfo) {
        contacts.labels = listOf(testLabel(id = "5"))
        contacts.contacts = addressBook.toList()
        appPreferences.setSelectedContactGroup(labelSelection("5"))
    }

    private suspend fun selectGroup(memberIds: String) {
        appPreferences.setSelectedContactGroup(GROUP_ID)
        `when`(groups.findContactGroupById(GROUP_ID)).thenReturn(
            ContactGroup(id = GROUP_ID.toInt(), name = "Friends", selectedContacts = memberIds)
        )
    }
}
