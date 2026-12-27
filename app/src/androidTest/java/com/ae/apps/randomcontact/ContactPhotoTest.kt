package com.ae.apps.randomcontact

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ae.apps.randomcontact.preferences.AppPreferences
import com.ae.apps.randomcontact.room.AppDatabase
import com.ae.apps.randomcontact.room.entities.ContactGroup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/** The photo of a contact is loaded from the address book when the contact is shown. */
@RunWith(AndroidJUnit4::class)
class ContactPhotoTest {

    private companion object {
        const val NAME = "Photo Test Contact"
        const val TIMEOUT_MILLIS = 5000L
    }

    private val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
    private val resolver = TestSetup.context.contentResolver
    private var rawContactUri: Uri? = null

    @Before
    fun setUp() {
        TestSetup.prepareApp()
        val contactId = withWriteAccess { insertContactWithRedPhoto() }
        runBlocking {
            AppDatabase.getInstance(TestSetup.context).contactGroupDao()
                .insert(ContactGroup(id = 1, name = "Photo", selectedContacts = contactId))
            AppPreferences.getInstance(TestSetup.context).setSelectedContactGroup("1")
        }
    }

    @After
    fun tearDown() {
        withWriteAccess { rawContactUri?.let { resolver.delete(it, null, null) } }
        TestSetup.prepareApp()
    }

    @Test
    fun contactWithPhoto_showsThePhoto() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var name = ""
            var color = 0
            val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS
            while (name != NAME && System.currentTimeMillis() < deadline) {
                Thread.sleep(100)
                scenario.onActivity { activity ->
                    name = activity.findViewById<TextView>(R.id.contactName)?.text.toString()
                    val photo = activity.findViewById<ImageView>(R.id.contactImage)?.drawable
                    color = (photo as? BitmapDrawable)?.bitmap?.let { it.getPixel(it.width / 2, it.height / 2) } ?: 0
                }
            }

            assertEquals(NAME, name)
            // JPEG compression may shift the colour a little
            assertTrue("Not the red photo: ${Integer.toHexString(color)}", Color.red(color) > 200)
            assertTrue("Not the red photo: ${Integer.toHexString(color)}", Color.green(color) < 50)
        }
    }

    /** Returns the id of the new contact. */
    private fun insertContactWithRedPhoto(): String {
        val photo = ByteArrayOutputStream().also {
            Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        fun data(mimeType: String) = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
            .withValue(ContactsContract.Data.MIMETYPE, mimeType)

        val results = resolver.applyBatch(
            ContactsContract.AUTHORITY,
            arrayListOf(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build(),
                data(StructuredName.CONTENT_ITEM_TYPE).withValue(StructuredName.DISPLAY_NAME, NAME).build(),
                data(Phone.CONTENT_ITEM_TYPE).withValue(Phone.NUMBER, "+1 555 0199").build(),
                data(Photo.CONTENT_ITEM_TYPE).withValue(Photo.PHOTO, photo).build()
            )
        )
        val rawContact = checkNotNull(results[0].uri).also { rawContactUri = it }
        return resolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts.CONTACT_ID),
            "${ContactsContract.RawContacts._ID}=?",
            arrayOf(ContentUris.parseId(rawContact).toString()),
            null
        )!!.use { cursor ->
            check(cursor.moveToFirst()) { "The contact was not created" }
            cursor.getString(0)
        }
    }

    /** Runs [block] with the shell's right to edit contacts, which the app itself does not have. */
    private fun <T> withWriteAccess(block: () -> T): T {
        uiAutomation.adoptShellPermissionIdentity(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS
        )
        try {
            return block()
        } finally {
            uiAutomation.dropShellPermissionIdentity()
        }
    }
}
