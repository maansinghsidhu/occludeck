<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck Feature Graphic" />

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="occludeck screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="occludeck screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="occludeck screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="occludeck screenshot 4" /> |
<!-- SCREENSHOTS:END -->
</p>

# OccluDeck

> **One-tap vision diagram auto-occlusion & snap-notes FSRS-5 flashcard studio — 100% offline, zero ads, open source.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Website](https://img.shields.io/badge/Website-OccluDeck-1E3A5F?style=flat)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/occludeck.html)
[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](https://github.com/maansinghsidhu/occludeck/releases)

**Package ID:** `io.appfactory.occludeck` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

---

## Visual Identity & Surfaces

OccluDeck is crafted around a **Tactile Index-Card Desk** visual system ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md)) pairing **Young Serif**, **IBM Plex Sans**, and **IBM Plex Mono** (all bundled offline under SIL OFL):

| Light Mode — Warm Alabaster Desk | Dark Mode — Graphite-Ink Desk | Tactile Micro-Interactions |
| :--- | :--- | :--- |
| Warm alabaster index cards (`#FAF7F0`) over a subtle desk blotter (`#EFE9DB`), archival ink (`#1E3A5F`), and ruled lines with a crimson margin rule (`#C81E3A`). | Deep graphite-ink cards (`#14161A`) on matte chalkboard (`#0D0F12`) with luminous archival ink (`#9DB9E0`) and study-highlighter crimson (`#FF6B81`). | Spring-physics 3D card flips, crimson occlusion peel reveals, and crisp haptic feedback on FSRS grading buttons (`Again`, `Hard`, `Good`, `Easy`). |

### Native Android Superpowers
- **Interactive Glance Micro-Review Widget (`ReviewWidgetReceiver`)**: Check due counts, flip cards, and grade FSRS reviews directly from your home screen.
- **Android Share Target (`ACTION_SEND image/*`)**: Share any textbook photo, diagram, or screenshot from Gallery, browser, or messaging apps straight into the Image Occlusion Studio.
- **Static App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon to jump directly to *Study due* or *New diagram*.
- **CameraX Capture & Offline Speech Recall**: Snap perspective-corrected diagrams and practice hands-free spoken recall with local speech recognition.

---

## Free vs. Pro Features

Core FSRS-5 scheduling, manual Image Occlusion, Markdown/LaTeX, `.apkg` import/export, and the Glance home-screen widget are completely free. You can evaluate all Pro automation features locally anytime via **Subscription & Plan** or **Settings → Developer & Preview**.

| Capability | Free | Pro (100% On-Device) |
| :--- | :---: | :---: |
| FSRS-5 Spaced Repetition scheduler, retention curves & study streak heatmaps | Yes | Yes |
| CameraX diagram capture + manual Image Occlusion Studio (pinch-zoom, Hide-All / Hide-One) | Yes | Yes |
| Full Markdown + offline inline LaTeX math rendering | Yes | Yes |
| Bidirectional Anki `.apkg` import/export & local JSON backup (zero deck lock-in) | Yes | Yes |
| Glance home-screen review widget, Share Target (`image/*`) & App Shortcuts | Yes | Yes |
| System / Light / Dark desk theme + optional Material You dynamic accent | Yes | Yes |
| One-Tap Vision Diagram Auto-Occlusion (auto-detect diagram text labels & bounding boxes) | — | Yes |
| Snap-Notes-to-Atomic-Cards (convert notebook & whiteboard photos into atomic Q&A / Cloze cards) | — | Yes |
| Batch Multi-Page Deck Builder (process 1–20 snapped pages with duplicate-card detection) | — | Yes |
| Hands-Free Offline Voice-Recall Grading (local speech recognition & similarity scoring) | — | Yes |

---

## Privacy Guarantee (`foss` vs. `play`)

| Guarantee | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Network Access** | **Zero `INTERNET` permission** — strictly offline by manifest enforcement | **Offline-first** — core study, OCR, and scheduling run locally with no network required |
| **OCR & Vision Engine** | **100% open-source** Apache-2.0 **Tesseract4Android** (`4.9.0`) with bundled `eng.traineddata` | Bundled on-device **Google ML Kit Text Recognition v2** |
| **Account & Login Wall** | **Zero account / zero sign-in** (`PlatformAccountAuthRepository` offline-only) | **Zero mandatory sign-up** — optional Google Sign-In or Email/Password in Settings → Account & Cloud Sync |
| **Cloud Isolation** | None — zero Firebase / Google Play Services linked | Isolated Identity Platform tenant (`occludeck-4ss37`) & named Firestore DB (`occludeck`) with in-app **Delete Account** |
| **Ads & Trackers** | **Zero ads, zero ad SDKs, zero analytics, zero telemetry** | **Zero ads, zero ad SDKs, zero analytics, zero telemetry** |
| **Data Ownership** | Decks, occlusion masks, media, and FSRS review logs stay strictly in local Room & DataStore | Local-first Room & DataStore storage with `.apkg` / JSON export and optional cloud snapshot sync |

---

## Dual-Flavor Architecture (`foss` vs. `play`)

Distribution-specific dependencies are strictly isolated across Gradle product flavors on the `distribution` dimension in [`app/build.gradle.kts`](app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Reproducible Apache-2.0 open-source build for **F-Droid**, **IzzyOnDroid**, and **GitHub Releases**. Uses only Google Maven & Maven Central dependencies (`Tesseract4Android 4.9.0`), omits Play Services/Firebase, sets `android:allowBackup="false"`, and disables dependency metadata (`dependenciesInfo { includeInApk = false; includeInBundle = false }`).
- **`play` (`app/src/play/`)**: Google Play build adding bundled on-device **ML Kit Text Recognition v2**, **Android Credential Manager**, **Firebase Auth** (Identity Platform tenant `occludeck-4ss37`), and **Cloud Firestore** (named database `occludeck`) behind shared `src/main/` repository interfaces, with automatic Local Preview fallback when `app/src/play/google-services.json` is absent.

---

## Build From Source

Requires **JDK 17** and **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

To build the reproducible open-source release APK:

```bash
./gradlew assembleFossRelease
```
