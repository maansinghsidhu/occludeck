# OccluDeck — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID du paquet :** `io.appfactory.occludeck`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Étude et OCR sur l'Appareil Avant Tout
La planification FSRS-5, l'édition des masques d'occlusion, l'auto-occlusion de schémas, l'extraction Snap-Notes et l'évaluation vocale hors ligne s'exécutent **100 % sur votre appareil**. Vos schémas, photos, masques et historiques ne quittent jamais votre téléphone sans synchronisation volontaire.

## 2. Zéro Publicité et Zéro Traqueur
OccluDeck ne contient **aucun SDK publicitaire**, **aucune analytique comportementale** ni **aucune bibliothèque de suivi tierce**.

## 3. Mode Hors Ligne Open Source (Variante `foss`)
La version open source `foss` (F-Droid, IzzyOnDroid et GitHub Releases) ne déclare **aucune permission `INTERNET`** et utilise **Tesseract4Android** (Apache-2.0). Paquets, médias et journaux restent exclusivement en stockage local Room et DataStore.

## 4. Synchronisation Cloud Facultative (Variante `play`)
La connexion est strictement facultative. La version Google Play embarque **ML Kit Text Recognition v2** sur l'appareil. Si vous vous connectez via Google ou E-mail dans **Paramètres → Compte et Synchronisation Cloud**, seules vos sauvegardes de paquets sont synchronisées avec votre espace isolé (`occludeck-4ss37` / Firestore `occludeck`). Déconnexion et suppression définitive du compte restent accessibles dans **Paramètres**.

## 5. Propriété et Portabilité des Données
Vous gardez la maîtrise totale de vos données :
- Importez et exportez des paquets **Anki `.apkg`** standard de manière bidirectionnelle.
- Exportez ou restaurez vos sauvegardes **JSON** complètes depuis **Paramètres**.
- Supprimez définitivement votre compte local ou cloud directement dans l'application.
