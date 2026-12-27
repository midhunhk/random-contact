---
title: Version 4.0
date: 2021-12-21 10:25:00
tags: release
codename: Nova
cover: /images/v4_banner.png
summary: A redesigned and rewritten app with a better contact picker and dark mode.
---
Version 4.0 codenamed 'nova' is complete and available for download.

The changelog for this release are below.

 - Redesign and rewrite the app
 - Improve Contact Picker flow
 - Include In-App Reviews
 - Include In-App Update

<img alt="The redesigned screens in the light theme" src="/random-contact/images/v4_mockup_light.png"/>

### Redesigned and Rewritten
The app has been completely redesigned and rewritten from scratch. Lot of best practices have been followed both in terms of UX as well as Android development. 

In-App Reviews and Update flows have been integrated as well.

### Improved Contact Picker
One of the main user requests have been to improve the contact picker as well as enable edit of a contact group. 
The problem was there was a change required in the underlying library `lib-AeApps` to enable this. And it was in the middle of a year long 
restructuring. Once that was taken care, it was easy to update the framework and apply these changes.

### Dark Mode
One of the advantage of upgrading to the latest kotlin and material design libraries is the improved support for Themes and Dark mode. 
It was seamless to implement and test.

<img alt="The same screens in the dark theme" src="/random-contact/images/v4_mockup_dark.png"/>

### Resources
1. [Redesign Casestudy](https://ae-app-labs.github.io/case-studies/random-contact)
2. Download from the <a href="https://play.google.com/store/apps/details?id=com.ae.apps.randomcontact">Play Store</a> now.
