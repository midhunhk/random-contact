# Random Contact 
[![Release](https://img.shields.io/github/release/midhunhk/random-contact.svg)](https://github.com/midhunhk/random-contact/releases)
[![](https://img.shields.io/badge/codename-comet-ff3366.svg)](https://github.com/midhunhk/random-contact/wiki/Codenames)

<img alt="Random Contact" src="https://raw.githubusercontent.com/midhunhk/random-contact/nova/resources/v4/artwork/feature_graphic_v4.0.png" width="820"/>  

Random Contact is an Android app that shows the details of a random contact from your contacts list. 
This is an experimental, fun and personal project which has been made open source.

## Features
 - Designed based on material design principles
 - Create custom Contact Groups for Random Contact Generation
 - Pick random contacts from the labels in your contacts app
 - Open Source

## Play Store
The latest version of Random Contact is available in [Google Play Store](https://play.google.com/store/apps/details?id=com.ae.apps.randomcontact)

<img alt="screenshot" src="https://raw.githubusercontent.com/midhunhk/random-contact/nova/resources/v4/screenshots/device-2021-02-24-204443.png" width="250" /> <img alt="screenshot" src="https://raw.githubusercontent.com/midhunhk/random-contact/nova/resources/v4/screenshots/device-2021-02-24-205552.png" width="250" />

## Theme colors
The colors of the app since version 6.0 (Comet), for use in the design files. They are defined in
[colors.xml](app/src/main/res/values/colors.xml) and assigned in the [light](app/src/main/res/values/themes.xml) and
[dark](app/src/main/res/values-night/themes.xml) themes.

| Role | Used for | Theme attribute | Light | Dark |
|---|---|---|---|---|
| Primary | Buttons | `colorPrimary` | `#4573AE` | `#6EA8E0` |
| On primary | Text on primary buttons | `colorOnPrimary` | `#FFFFFF` | `#000000` |
| Secondary | Headings, logo, selected tab, add buttons | `colorSecondary` | `#D91243` | `#FF6C95` |
| Background | Screens | `android:colorBackground` | `#F9F9F9` | `#222222` |
| Surface | Cards, bottom bar, message sheet | `colorSurface` | `#FFFFFF` | `#333333` |
| On surface | Icons, tab labels, About links, snackbar background | `colorOnSurface` | `#535353` | `#F9F9F9` |

**Changed in 6.0**, so that text has a contrast of at least 4.5:1:

| Role | Theme | Before | Now |
|---|---|---|---|
| Secondary | Light | `#FF3366` | `#D91243` |
| Primary | Dark | `#5792CD` | `#6EA8E0` |
| On primary | Dark | `#FFFFFF` | `#000000` |
| Surface | Dark | `#535353` | `#333333` |

In dark mode, raised surfaces such as cards no longer get a lighter tint: they all use the surface color.

**Brand colors**, for the app icon and the pattern in the toolbar, are unchanged: pink `#FF3366` and blue `#3D639C`.
The pink is too light for text on a light background; use the secondary color there.

## Web Resources
Release announcements and articles are on the [Random Contact blog](https://www.midhunhk.com/random-contact/).

## Dependencies
Random Contact uses the below dependent libraries for functioning
- lib-AeApps (https://github.com/midhunhk/lib-aeapps)

# License
Copyright 2013-2018, 2023-2026 Midhun Harikumar

Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License. You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License.
