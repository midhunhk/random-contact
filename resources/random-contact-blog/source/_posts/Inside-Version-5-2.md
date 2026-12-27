---
title: "Inside version 5.2: four bugs and what caused them"
date: 2026-12-27 12:00:00
tags: technical
summary: A look at the code behind the 5.2 fixes, covering package visibility, fragments that outlive their screen, recreated dialogs and nulls from Java.
---
[Version 5.2](/random-contact/2026/11/12/Version-5-2/) of Random Contact fixed a missing button and three crashes. None of them needed much code, but each came from an Android or Kotlin rule that's easy to miss. This article goes through what went wrong, how it was fixed and how each fix is tested.

### 1. The WhatsApp button that never appeared

Random Contact shows a WhatsApp button next to each phone number, but only if WhatsApp is installed. On Android 11 and later the button never appeared, even with WhatsApp on the phone.

The cause is [package visibility](https://developer.android.com/training/package-visibility). When an app targets Android 11 (API 30) or higher, the system hides most other installed apps from it. Asking whether WhatsApp is installed doesn't fail with an error. The answer is just "no". The check that opens a WhatsApp chat failed in the same way.

The fix is to declare the app you want to see in the manifest:

```xml
<queries>
    <package android:name="com.whatsapp" />
</queries>
```

Nothing crashed here, so no crash report ever pointed to it. To stop it coming back, a unit test parses `AndroidManifest.xml` and checks that the declaration is there. It runs without a device.

### 2. A result for a screen that's gone

Loading a random contact, photo included, happens on a background thread. If you tapped Refresh and quickly switched tabs, the result arrived at a fragment that was no longer attached to the activity. It then tried to read a string resource or show a toast, and crashed with `Fragment not attached to a context`.

The fragment now checks that it's still on screen before using the result:

```kotlin
uiThread {
    // The user may have switched to another tab while the contact was loading
    if (!isAdded || null == view) return@uiThread

    // ... show the contact
}
```

The same check guards the callback that runs when the contacts have been read.

A timing bug like this is hard to reproduce by hand, but the test makes it happen every time. It taps Refresh and switches tabs inside a single block on the main thread. The result can only be delivered on the main thread too, so it always arrives after the switch.

Coroutines tied to the view's lifecycle would avoid the problem altogether, because the work is cancelled along with the view. For a bug fix release, a guard was the smaller and safer change.

### 3. The dialog that couldn't be rebuilt

Rotating the phone with the Add Group or Edit Group dialog open crashed the app. The dialog took what it needed through its constructor:

```kotlin
class AddContactGroupDialogFragment(
    private val interactionListener: ContactGroupInteractionListener,
    private val contactGroupToUpdate: ContactGroup? = null
) : AppCompatDialogFragment()
```

This works the first time, because the app's own code creates the dialog. On rotation, Android destroys the activity and recreates its fragments by itself, using a constructor with no arguments. There wasn't one, so it threw a `Fragment$InstantiationException`.

The fix has three parts.

**Pass data through arguments.** Android saves a fragment's arguments and gives them back when it recreates the fragment:

```kotlin
fun newInstance(contactGroup: ContactGroup? = null) =
    AddContactGroupDialogFragment().apply {
        if (null != contactGroup) {
            arguments = Bundle().apply {
                contactGroup.id?.let { putInt(ARG_GROUP_ID, it) }
                putString(ARG_GROUP_NAME, contactGroup.name)
                putString(ARG_GROUP_CONTACTS, contactGroup.selectedContacts)
            }
        }
    }
```

**Look up the listener instead of storing it.** A listener can't be put in a bundle, and after a rotation the old one would belong to a destroyed screen. The dialog now asks for its current parent each time:

```kotlin
private val interactionListener: ContactGroupInteractionListener
    get() = (parentFragment ?: activity) as? ContactGroupInteractionListener
        ?: throw IllegalStateException("Parent must implement ContactGroupInteractionListener")
```

**Save what the user has done so far.** The members picked are stored in `onSaveInstanceState`. The typed name needs no code, because the text field restores its own text. The dialog only has to avoid overwriting it with the original name.

#### The wrong tab after rotating

There was a second problem behind the first. Every time the activity was recreated, it selected the Random Contact tab, replacing the screen Android had just restored. It now picks the default tab only if nothing has been restored, or if the user is coming from the permissions screen:

```kotlin
val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
if (null == currentFragment || currentFragment is NoAccessFragment) {
    bottomNavigationView.selectedItemId = R.id.action_random_contact
}
```

The same method also had a duplicate call. Selecting a tab already shows its fragment, but the next line showed it again, so the app created two fragments and read the contacts twice at startup.

The tests call `ActivityScenario.recreate()` with the dialog open, then check that it's still there with the same name and members.

### 4. The contact that no longer exists

A contact group stores the ids of its members. If you deleted one of those contacts from your phone, the group still had the old id. When Refresh happened to pick it, the app crashed.

The code said this couldn't happen:

```kotlin
override fun getContactInfo(contactId: String): ContactInfo =
    contactsApi.getContactInfo(contactId)
```

The contacts library, [lib-aeapps](https://github.com/midhunhk/lib-aeapps), is written in Java and returns `null` for an id it doesn't know. Kotlin can't tell that from an ordinary Java method, so it trusts the declared type, compiles without complaint and throws when the `null` arrives.

Changing the return type to `ContactInfo?` makes the compiler point out every place that has to handle a missing contact. The group code now tries its members in random order until it finds one that still exists:

```kotlin
val memberIds = contactGroup.selectedContacts
    .split(CONTACT_ID_SEPARATOR)
    .filter { it.isNotEmpty() }
    .shuffled()
for (memberId in memberIds) {
    val contactInfo = getContactInfo(memberId, options)
    if (null != contactInfo) {
        return contactInfo
    }
}
return null
```

If none of them exist, the app says so. Looking up the group itself had the same flaw, so if the selected group is gone, the app goes back to using all contacts.

This logic doesn't depend on a screen, so plain unit tests cover it, including groups with deleted members and a selected group that no longer exists.

### Under the hood

The build moved forward as well:

| | 5.1.3 | 5.2.0 |
| --- | --- | --- |
| Target Android version | 16 (API 36) | 17 (API 37) |
| Minimum Android version | 5.0 (API 21) | 6.0 (API 23) |
| Android Gradle Plugin | 8.12.1 | 9.4.0 |
| Gradle | 8.13 | 9.6.1 |
| Kotlin | 2.2.10 | 2.4.0 |

Most dependency versions now live in a Gradle version catalog, `libs.versions.toml`, instead of being spread through the build file.

### What to take away

- If your app checks for other apps, declare them in `<queries>`. Without it, the check quietly says no.
- When background work finishes, the screen that asked for it may be gone.
- Android must be able to create your fragments without you. Use arguments, not constructor parameters.
- Treat values from Java code as nullable unless you know they can't be.
- Test by recreating the activity. It finds problems that normal use rarely shows.

All the changes are in the [5.2.0 source on GitHub](https://github.com/midhunhk/random-contact/compare/v5.1.3...v5.2.0), along with the issues for [WhatsApp](https://github.com/midhunhk/random-contact/issues/51), [switching tabs](https://github.com/midhunhk/random-contact/issues/52), [rotation](https://github.com/midhunhk/random-contact/issues/53) and [deleted contacts](https://github.com/midhunhk/random-contact/issues/50).
