<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Icône OccluDeck" />
</p>

# OccluDeck

> **Studio de fiches FSRS-5 avec auto-occlusion de schémas en un geste et Snap-Notes — 100 % hors ligne, sans pub, open source.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-OccluDeck_(Play_Flavor)-1E3A5F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.occludeck)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.occludeck/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-C81E3A?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.occludeck)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-14161A?logo=github&logoColor=white)](../../../../releases)

**ID du paquet :** `io.appfactory.occludeck` · **Version :** `1.0.0` (`10000`) · **SDK :** `minSdk 26` / `targetSdk 35` · **Stack :** Kotlin, Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, Tesseract4Android / ML Kit

<p align="center">
  <img src="../../fastlane/metadata/android/en-US/images/featureGraphic.png" width="760" alt="Bannière OccluDeck" />
</p>

---

## Identité Visuelle & Surfaces

OccluDeck repose sur un univers de **Bureau Tactile de Fiches** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) associant **Young Serif**, **IBM Plex Sans** et **IBM Plex Mono** (intégrées hors ligne sous licence SIL OFL) :

| Mode Clair — Bureau Albâtre Chaud | Mode Sombre — Bureau Encre Graphite | Micro-interactions Tactiles |
| :--- | :--- | :--- |
| Fiches albâtre chaud (`#FAF7F0`) sur sous-main (`#EFE9DB`), encre d'archive (`#1E3A5F`) et réglure à marge carmin (`#C81E3A`). | Cartes encre graphite profond (`#14161A`) sur ardoise mate (`#0D0F12`) avec encre lumineuse (`#9DB9E0`) et carmin fluo (`#FF6B81`). | Retournements 3D à ressort, révélation de masques carmin et retour haptique net sur les notes FSRS (`À revoir`, `Difficile`, `Bien`, `Facile`). |

### Super-pouvoirs Android Natifs
- **Widget Interactif Glance (`ReviewWidgetReceiver`)** : Consultez vos cartes dues, retournez-les et notez vos révisions FSRS depuis l'écran d'accueil.
- **Partage Cible Android (`ACTION_SEND image/*`)** : Partagez toute photo de manuel, schéma ou capture directement vers le Studio d'Occlusion.
- **Raccourcis Statiques (`shortcuts.xml`)** : Appui long sur l'icône pour ouvrir *Réviser les dues* ou *Nouveau schéma*.
- **Capture CameraX & Rappel Vocal Hors Ligne** : Capturez avec correction de perspective et récitez à voix haute hors ligne.

---

## Fonctions Gratuites vs Pro

Planification FSRS-5, occlusion manuelle, Markdown/LaTeX, import/export `.apkg` et widget Glance sont gratuits. Testez les fonctions Pro localement via **Abonnement & Offre** ou **Paramètres → Développeur & Aperçu**.

| Capacité | Gratuit | Pro (100 % sur l'Appareil) |
| :--- | :---: | :---: |
| Planificateur FSRS-5, courbes de rétention et cartes d'assiduité | Oui | Oui |
| Capture CameraX + Studio manuel (zoom fluide, Tout / Un Masquer) | Oui | Oui |
| Markdown complet + rendu LaTeX hors ligne | Oui | Oui |
| Import/export bidirectionnel Anki `.apkg` et sauvegarde JSON locale | Oui | Oui |
| Widget Glance, partage cible (`image/*`) et raccourcis d'application | Oui | Oui |
| Thème Système / Clair / Sombre + accent Material You optionnel | Oui | Oui |
| Auto-occlusion de schémas en un geste (détection des étiquettes) | — | Oui |
| Snap-Notes vers Fiches Atomiques (cahiers/tableaux en Q&R et Cloze) | — | Oui |
| Générateur par lot multi-pages (1–20 pages avec détection de doublons) | — | Oui |
| Évaluation vocale hors ligne mains libres (voix locale et similarité) | — | Oui |

---

## Garantie de Confidentialité (`foss` vs `play`)

| Garantie | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Réseau** | **Zéro permission `INTERNET`** — strictement hors ligne | **Hors ligne d'abord** — étude, OCR et FSRS locaux sans réseau |
| **Moteur OCR & Vision** | **100 % open source** Apache-2.0 **Tesseract4Android** (`4.9.0`) | **Google ML Kit Text Recognition v2** embarqué |
| **Compte & Connexion** | **Zéro compte / zéro inscription** (`PlatformAccountAuthRepository`) | **Sans inscription obligatoire** — Google ou E-mail facultatif |
| **Isolation Cloud** | Aucune — sans Firebase ni Google Play Services | Locataire isolé (`occludeck-4ss37`) & Firestore (`occludeck`) avec **Supprimer le compte** |
| **Pub & Traqueurs** | **Zéro pub, zéro SDK, zéro analytique** | **Zéro pub, zéro SDK, zéro analytique** |
| **Propriété des Données** | Paquets, masques et journaux en Room & DataStore locaux | Stockage local d'abord avec export `.apkg`/JSON et synchro optionnelle |

---

## Double Architecture (`foss` vs `play`)

Les dépendances propres à chaque distribution sont isolées par variantes Gradle dans [`app/build.gradle.kts`](../../app/build.gradle.kts) :

- **`foss` (`app/src/foss/`)** : Build reproductible Apache-2.0 pour **F-Droid**, **IzzyOnDroid** et **GitHub Releases** (`Tesseract4Android 4.9.0`, sans Firebase/Play Services, `android:allowBackup="false"`).
- **`play` (`app/src/play/`)** : Ajoute **ML Kit Text Recognition v2**, **Credential Manager**, **Firebase Auth** et **Cloud Firestore** derrière des interfaces `src/main/`, avec repli Aperçu Local si `google-services.json` est absent.

---

## Compiler depuis les Sources

Nécessite **JDK 17** et **Android SDK 35** (`compileSdk = 35`, `minSdk = 26`).

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
./gradlew assembleFossRelease
```
