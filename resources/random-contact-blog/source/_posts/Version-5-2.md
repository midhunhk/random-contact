---
title: Version 5.2
date: 2026-11-12 17:01:01
tags: release
codename: Pulsar
summary: Brings back the WhatsApp button on Android 11 and later, and fixes three crashes.
---
Version 5.2, codenamed 'pulsar', is available for download. It's a stability release, and it brings back a feature that had quietly gone missing.

### The WhatsApp button is back
Android 11 started hiding installed apps from each other, so Random Contact could no longer tell that WhatsApp was there and never showed its button. It now asks Android about WhatsApp in the way newer versions expect, and the button is back next to each phone number ([#51](https://github.com/midhunhk/random-contact/issues/51)).

### Crashes fixed
- Tapping Refresh when a contact in the selected group had been deleted from the phone ([#50](https://github.com/midhunhk/random-contact/issues/50))
- Switching tabs while a random contact was still loading ([#52](https://github.com/midhunhk/random-contact/issues/52))
- Rotating the phone with the Add Group or Edit Group dialog open ([#53](https://github.com/midhunhk/random-contact/issues/53))

The build tools and dependencies have been updated too.
