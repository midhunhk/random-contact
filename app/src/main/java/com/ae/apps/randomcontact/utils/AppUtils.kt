package com.ae.apps.randomcontact.utils

import android.content.Context
import android.widget.Toast
import com.ae.apps.lib.common.utils.ContactActionResult
import com.ae.apps.lib.common.utils.OpenWebPageResult
import com.ae.apps.lib.common.utils.openWebPage
import com.ae.apps.lib.common.utils.openWhatsAppChat
import com.ae.apps.randomcontact.R

const val DEFAULT_CONTACT_GROUP = "0"
private const val LABEL_PREFIX = "label:"
const val CONTACT_ID_SEPARATOR = ","
const val PACKAGE_NAME_WHATSAPP = "com.whatsapp"

/** The saved selection for a label; the prefix tells label ids from ids of contact groups. */
fun labelSelection(labelId: String) = LABEL_PREFIX + labelId

/** The label id in a saved selection, or null if it is not a label. */
fun labelIdOf(selection: String): String? =
    if (selection.startsWith(LABEL_PREFIX)) selection.removePrefix(LABEL_PREFIX) else null

/**
 * Opens the WhatsApp chat with this number, or tells the user why it can't be opened. WhatsApp
 * only finds numbers that were saved with their country code.
 */
fun Context.showWhatsAppChat(contactNo: String) {
    when (val result = openWhatsAppChat(contactNo)) {
        ContactActionResult.INVALID ->
            Toast.makeText(this, R.string.str_whatsapp_contact_not_found, Toast.LENGTH_LONG).show()
        else -> showIfFailed(result)
    }
}

/** Tells the user when no app could be opened for a contact action. */
fun Context.showIfFailed(result: ContactActionResult) {
    if (ContactActionResult.STARTED != result) {
        showShortToast(R.string.str_no_app_for_action)
    }
}

/** Opens a web page, or tells the user when there is no browser. */
fun Context.showWebPage(url: String) {
    if (OpenWebPageResult.OPENED != openWebPage(url)) {
        showShortToast(R.string.str_no_app_for_action)
    }
}
