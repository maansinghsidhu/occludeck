# OccluDeck — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-03 · **Paket-ID:** `io.appfactory.occludeck`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Lernen & OCR zuerst auf dem Gerät
FSRS-5-Zeitplanung, Verdeckungsmasken-Bearbeitung, automatische Diagramm-Verdeckung, Snap-Notes und Offline-Sprachbewertung laufen **zu 100 % auf deinem Gerät**. Deine Diagramme, Lernfotos, Masken und Verläufe verlassen dein Telefon nicht, sofern du keine optionale Cloud-Synchronisierung aktivierst.

## 2. Keine Werbung & Keine Tracker
OccluDeck enthält **keine Werbe-SDKs**, **keine Nutzungsanalysen** und **keine Tracking-Bibliotheken Dritter**.

## 3. Open-Source-Offline-Modus (`foss`-Variante)
Der Open-Source-Build `foss` (F-Droid, IzzyOnDroid, GitHub Releases) fordert **keinerlei `INTERNET`-Berechtigung** an und verwendet **Tesseract4Android** (Apache-2.0). Stapel, Medien und Lernverläufe bleiben ausschließlich lokal in Room und DataStore.

## 4. Optionale Cloud-Synchronisierung (`play`-Variante)
Eine Anmeldung ist rein freiwillig. Der Google-Play-Build nutzt lokales **ML Kit Text Recognition v2** auf dem Gerät. Wenn du dich unter **Einstellungen → Konto & Cloud-Sync** mit Google oder E-Mail anmeldest, werden nur deine Stapel-Snapshots mit deinem isolierten Bereich (`occludeck-4ss37` / Firestore `occludeck`) synchronisiert. Abmeldung und vollständige Kontolöschung sind jederzeit in den **Einstellungen** möglich.

## 5. Dateneigentum & Portabilität
Du behältst jederzeit die volle Kontrolle über deine Daten:
- Exportiere und importiere Standard-**Anki-`.apkg`**-Stapel bidirektional ohne Bindung.
- Erstelle oder lade vollständige **JSON**-Sicherungen direkt in den **Einstellungen**.
- Lösche lokale Daten oder dein Cloud-Konto dauerhaft direkt in der App.
