# OccluDeck — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.occludeck` (Google Play) · `io.appfactory.occludeck` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Study & OCR First
FSRS-5 spaced repetition scheduling, Image Occlusion mask editing, diagram auto-occlusion, Snap-Notes extraction, and offline voice-recall grading run **100% on your device**. Your textbook diagrams, lecture photos, occlusion masks, and study logs never leave your phone unless you explicitly enable optional cloud sync.

## 2. Zero Ads & Zero Trackers
OccluDeck contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission** and uses Apache-2.0 **Tesseract4Android** OCR. Decks, card media, occlusion masks, and review history remain exclusively in local Room and DataStore storage.

## 4. Optional Cloud Sync & Firebase Scope (`play` Flavor)
Account sign-in is strictly optional. The Google Play build uses bundled on-device **Google ML Kit Text Recognition v2** and defaults to offline local storage. If you choose to sign in with Google (Credential Manager) or Email/Password in **Settings → Account & Cloud Sync**, authentication uses the isolated `occludeck-4ss37` Firebase Auth tenant and only your backed-up deck snapshots and preferences (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) sync to your isolated `occludeck` named Cloud Firestore database. The `play` flavor uses Firebase Authentication and Cloud Firestore only — it does **not** bundle Firebase Crashlytics, Firebase Analytics, or Firebase Remote Config. You can sign out in one tap or permanently delete your cloud account and synced data anytime from **Settings** (with two-step re-authentication) or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#occludeck). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#occludeck).

## 5. Data Ownership & Portability
You retain full ownership of your study materials at all times:
- Export and import standard **Anki `.apkg`** decks bidirectionally with zero lock-in.
- Export or restore complete local **JSON** backups directly from **Settings**.
- Clear local data or permanently delete your cloud account directly inside the app.
