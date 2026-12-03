# OccluDeck — Privacy Policy

**Last Updated:** 2026-12-03 · **Package ID:** `io.appfactory.occludeck`

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Study & OCR First
FSRS-5 spaced repetition scheduling, Image Occlusion mask editing, diagram auto-occlusion, Snap-Notes extraction, and offline voice-recall grading run **100% on your device**. Your textbook diagrams, lecture photos, occlusion masks, and study logs never leave your phone unless you explicitly enable optional cloud sync.

## 2. Zero Ads & Zero Trackers
OccluDeck contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission** and uses Apache-2.0 **Tesseract4Android** OCR. Decks, card media, occlusion masks, and review history remain exclusively in local Room and DataStore storage.

## 4. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. The Google Play build uses bundled on-device **Google ML Kit Text Recognition v2** and defaults to offline local storage. If you choose to sign in with Google or Email in **Settings → Account & Cloud Sync**, only your backed-up deck snapshots are synced to your isolated OccluDeck cloud workspace (Identity Platform tenant `occludeck-4ss37` and named Cloud Firestore database `occludeck`). You can sign out in one tap or permanently delete your cloud account and synced data anytime from **Settings**.

## 5. Data Ownership & Portability
You retain full ownership of your study materials at all times:
- Export and import standard **Anki `.apkg`** decks bidirectionally with zero lock-in.
- Export or restore complete local **JSON** backups directly from **Settings**.
- Clear local data or permanently delete your cloud account directly inside the app.
