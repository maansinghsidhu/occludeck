<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="OccluDeck-Symbol" />
</p>

# OccluDeck

> **FSRS-5-Lernkartenstudio mit Ein-Tipp-Diagramm-Auto-Verdeckung & Snap-Notes — 100 % offline, werbefrei, Open Source.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**Paket-ID:** `io.appfactory.occludeck` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="OccluDeck-Funktionsgrafik" />
</p>

---

## Visuelle Identität & Oberflächen

OccluDeck basiert auf dem Designsystem **Taktiler Karteikarten-Schreibtisch** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) mit **Young Serif**, **IBM Plex Sans** und **IBM Plex Mono** (komplett offline unter SIL OFL enthalten):

| Hellmodus — Warmer Alabaster-Schreibtisch | Dunkelmodus — Graphit-Tinten-Pult | Taktile Mikro-Interaktionen |
| :--- | :--- | :--- |
| Warme Alabaster-Karten (`#FAF7F0`) auf dezenter Schreibunterlage (`#EFE9DB`), Archivtinte (`#1E3A5F`) und Linien mit Karmesin-Rand (`#C81E3A`). | Tiefe Graphit-Karten (`#14161A`) auf matter Tafel (`#0D0F12`) mit leuchtender Tinte (`#9DB9E0`) und Karmesin-Highlighter (`#FF6B81`). | Feder-Physik beim 3D-Wenden, Karmesin-Maskenaufdeckung und präzises haptisches Feedback bei FSRS-Tasten (`Nochmal`, `Schwer`, `Gut`, `Einfach`). |

### Native Android-Funktionen
- **Interaktives Glance-Widget (`ReviewWidgetReceiver`)**: Fällige Karten prüfen, umdrehen und direkt auf dem Startbildschirm bewerten.
- **Android-Teilen-Ziel (`ACTION_SEND image/*`)**: Teile jedes Buchfoto, Diagramm oder jeden Screenshot direkt ins Verdeckungsstudio.
- **Statische App-Shortcuts (`shortcuts.xml`)**: Langes Drücken auf das App-Symbol öffnet direkt *Fällige lernen* oder *Neues Diagramm*.
- **CameraX-Erfassung & Offline-Sprachabfrage**: Perspektivkorrigierte Aufnahmen und freihändiges Sprechen per lokaler Spracherkennung.

---

## Kostenlos vs. Pro-Funktionen

FSRS-5-Planung, manuelle Verdeckung, Markdown/LaTeX, `.apkg`-Import/-Export und das Glance-Widget sind komplett kostenlos. Alle Pro-Funktionen lassen sich jederzeit lokal über **Abo & Plan** oder **Einstellungen → Entwickler & Vorschau** testen.

| Funktion | Kostenlos | Pro (100 % auf dem Gerät) |
| :--- | :---: | :---: |
| FSRS-5 Spaced-Repetition, Behaltenskurven & Lernheatmaps | Ja | Ja |
| CameraX-Erfassung + manuelles Studio (Pinch-Zoom, Alle / Eine verdecken) | Ja | Ja |
| Volles Markdown + Offline-Inline-LaTeX-Darstellung | Ja | Ja |
| Bidirektionaler Anki-`.apkg`-Import/-Export & lokales JSON-Backup | Ja | Ja |
| Glance-Widget, Share-Ziel (`image/*`) & App-Shortcuts | Ja | Ja |
| System-/Hell-/Dunkel-Design + optionaler dynamischer Material-You-Akzent | Ja | Ja |
| Ein-Tipp-Auto-Verdeckung für Diagramme (Textetikett-Erkennung) | — | Ja |
| Snap-Notes zu Atom-Karten (Notizen & Tafeln zu Q&A / Cloze) | — | Ja |
| Mehrseiten-Stapel-Builder (1–20 Seiten mit Duplikaterkennung) | — | Ja |
| Freihändige Offline-Sprachabfrage (lokale Erkennung & Ähnlichkeitswertung) | — | Ja |

---

## Datenschutzgarantie (`foss` vs. `play`)

| Garantie | `foss`-Variante (F-Droid / IzzyOnDroid / GitHub) | `play`-Variante (Google Play) |
| :--- | :--- | :--- |
| **Netzwerkzugriff** | **Keine `INTERNET`-Berechtigung** — strikt offline per Manifest | **Offline-First** — Lernen, OCR und FSRS ohne Netzwerk |
| **OCR- & Vision-Engine** | **100 % Open Source** Apache-2.0 **Tesseract4Android** (`4.9.0`) | Integriertes On-Device **Google ML Kit Text Recognition v2** |
| **Konto & Login** | **Kein Konto / keine Anmeldung** (`PlatformAccountAuthRepository`) | **Kein Login-Zwang** — Google oder E-Mail optional in Einstellungen |
| **Cloud-Isolation** | Keine — ohne Firebase oder Google Play Services | Isolierter Mandant (`occludeck-4ss37`) & Firestore (`occludeck`) mit **Konto löschen** |
| **Werbung & Tracker** | **Keine Werbung, keine SDKs, keine Analysen** | **Keine Werbung, keine SDKs, keine Analysen** |
| **Dateneigentum** | Stapel, Masken & Verläufe lokal in Room & DataStore | Lokal-zuerst mit `.apkg`/JSON-Export & optionaler Synchronisierung |

---

## Dual-Flavor-Architektur (`foss` vs. `play`)

Distributionsspezifische Abhängigkeiten sind in [`app/build.gradle.kts`](../../app/build.gradle.kts) strikt getrennt:

- **`foss` (`app/src/foss/`)**: Reproduzierbarer Apache-2.0-Build für **F-Droid**, **IzzyOnDroid** und **GitHub Releases** (`Tesseract4Android 4.9.0`, ohne Firebase/Play Services, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: Ergänzt **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** und **Cloud Firestore** hinter `src/main/`-Interfaces, mit automatischem Lokal-Vorschau-Fallback ohne `google-services.json`.

---

## Aus dem Quellcode kompilieren

Benötigt **JDK 17** und **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
