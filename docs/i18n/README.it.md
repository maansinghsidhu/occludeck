<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Icona OccluDeck" />
</p>

# OccluDeck

> **Studio di flashcard FSRS-5 con auto-occlusione di schemi in un tocco e Snap-Notes — 100% offline, zero pubblicità, open source.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**ID pacchetto:** `io.appfactory.occludeck` · **Versione:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Grafica OccluDeck" />
</p>

---

## Identità Visiva e Superfici

OccluDeck è progettato attorno a un sistema visivo **Scrivania Tattile a Schedario** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) che abbina **Young Serif**, **IBM Plex Sans** e **IBM Plex Mono** (incluse offline con licenza SIL OFL):

| Modalità Chiara — Scrivania Alabastro Caldo | Modalità Scura — Scrivania Inchiostro Grafite | Micro-interazioni Tattili |
| :--- | :--- | :--- |
| Schede alabastro caldo (`#FAF7F0`) su carta assorbente (`#EFE9DB`), inchiostro archivistico (`#1E3A5F`) e righe con margine cremisi (`#C81E3A`). | Schede grafite profondo (`#14161A`) su lavagna opaca (`#0D0F12`) con inchiostro luminoso (`#9DB9E0`) ed evidenziatore cremisi (`#FF6B81`). | Rotazioni 3D fisiche a molla, apertura maschere cremisi e feedback aptico nitido sui tasti FSRS (`Ancora`, `Difficile`, `Buono`, `Facile`). |

### Superpoteri Nativi Android
- **Widget Interattivo Glance (`ReviewWidgetReceiver`)**: Controlla le schede in scadenza, girale e valutale direttamente dalla schermata Home.
- **Destinazione Condivisione Android (`ACTION_SEND image/*`)**: Condividi qualsiasi foto, schema o screenshot direttamente nello Studio di Occlusione.
- **Scorciatoie App Statiche (`shortcuts.xml`)**: Tieni premuta l'icona per aprire subito *Studia in scadenza* o *Nuovo schema*.
- **Acquisizione CameraX e Richiamo Vocale Offline**: Scatta diagrammi con correzione prospettica e ripassa a voce con riconoscimento locale.

---

## Funzioni Gratuite vs. Pro

Pianificazione FSRS-5, occlusione manuale, Markdown/LaTeX, import/export `.apkg` e widget Glance sono completamente gratuiti. Puoi provare tutte le funzioni Pro localmente in **Abbonamento e Piano** o **Impostazioni → Sviluppatore e Anteprima**.

| Funzionalità | Gratis | Pro (100% sul Dispositivo) |
| :--- | :---: | :---: |
| Scheduler FSRS-5, curve di ritenzione e mappe di calore | Sì | Sì |
| Acquisizione CameraX + Studio manuale (pinch-zoom, Nascondi Tutto / Uno) | Sì | Sì |
| Markdown completo + rendering LaTeX offline | Sì | Sì |
| Import/export bidirezionale Anki `.apkg` e backup JSON locale | Sì | Sì |
| Widget Glance, destinazione condivisione (`image/*`) e scorciatoie | Sì | Sì |
| Tema Sistema / Chiaro / Scuro + accento dinamico Material You | Sì | Sì |
| Auto-occlusione schemi in un tocco (rilevamento etichette) | — | Sì |
| Snap-Notes in Schede Atomiche (appunti/lavagne in D&R e Cloze) | — | Sì |
| Creatore batch multi-pagina (1–20 pagine con rilevamento duplicati) | — | Sì |
| Valutazione vocale offline a mani libere (voce locale e similarità) | — | Sì |

---

## Garanzia di Privacy (`foss` vs. `play`)

| Garanzia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso di Rete** | **Zero permessi `INTERNET`** — rigorosamente offline da manifesto | **Offline-first** — studio, OCR e FSRS locali senza rete |
| **Motore OCR e Visione** | **100% open source** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** integrato sul dispositivo |
| **Account e Accesso** | **Zero account / zero registrazione** (`PlatformAccountAuthRepository`) | **Nessun obbligo di accesso** — Google o Email opzionale in Impostazioni |
| **Isolamento Cloud** | Nessuno — senza Firebase né Google Play Services | Tenant isolato (`occludeck-4ss37`) & Firestore (`occludeck`) con **Elimina account** |
| **Pubblicità e Tracciamento** | **Zero pubblicità, zero SDK, zero analitiche** | **Zero pubblicità, zero SDK, zero analitiche** |
| **Proprietà dei Dati** | Mazzi, maschere e registri in Room e DataStore locali | Archiviazione locale prima con export `.apkg`/JSON e sync opzionale |

---

## Architettura Doppia (`foss` vs. `play`)

Le dipendenze specifiche di distribuzione sono isolate nei flavor Gradle in [`app/build.gradle.kts`](../../app/build.gradle.kts):

- **`foss` (`app/src/foss/`)**: Build riproducibile Apache-2.0 per **F-Droid**, **IzzyOnDroid** e **GitHub Releases** (`Tesseract4Android 4.9.0`, senza Firebase/Play Services, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)**: Aggiunge **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** e **Cloud Firestore** dietro interfacce `src/main/`, con fallback Anteprima Locale senza `google-services.json`.

---

## Compilazione da Sorgente

Richiede **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
