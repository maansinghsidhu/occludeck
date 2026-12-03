# OccluDeck — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.occludeck`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Studio e OCR sul Dispositivo Prima di Tutto
La pianificazione FSRS-5, la modifica delle maschere di occlusione, l'auto-occlusione di schemi, Snap-Notes e la valutazione vocale offline vengono eseguite **al 100% sul dispositivo**. Schemi, foto, maschere e cronologia non lasciano il telefono salvo attivazione esplicita della sincronizzazione opzionale.

## 2. Zero Pubblicità e Zero Tracciatori
OccluDeck non contiene **SDK pubblicitari**, **analitiche comportamentali** né **librerie di tracciamento di terze parti**.

## 3. Modalità Offline Open Source (Variante `foss`)
La build open source `foss` (F-Droid, IzzyOnDroid, GitHub Releases) dichiara **zero permessi `INTERNET`** e utilizza **Tesseract4Android** (Apache-2.0). Mazzi, file multimediali e registri restano esclusivamente in Room e DataStore locali.

## 4. Sincronizzazione Cloud Opzionale (Variante `play`)
L'accesso è strettamente facoltativo. La versione Google Play usa **ML Kit Text Recognition v2** integrato sul dispositivo. Se scegli di accedere con Google o Email in **Impostazioni → Account e Sincronizzazione Cloud**, solo i backup dei mazzi vengono sincronizzati nello spazio isolato (`occludeck-4ss37` / Firestore `occludeck`). Puoi disconnetterti o eliminare definitivamente l'account dalle **Impostazioni**.

## 5. Proprietà e Portabilità dei Dati
Mantieni sempre il pieno controllo dei tuoi materiali:
- Esporta e importa mazzi standard **Anki `.apkg`** in modo bidirezionale.
- Esporta o ripristina backup completi **JSON** direttamente da **Impostazioni**.
- Cancella i dati locali o elimina definitivamente l'account cloud direttamente dall'app.
