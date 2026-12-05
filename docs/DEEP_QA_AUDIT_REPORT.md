# OccluDeck — Deep QA Button, Feature & 13-Language Visual Audit Report

> **Repository**: `maansinghsidhu/occludeck` (`apps/occludeck`)  
> **Branch / PR**: `feat/deep-qa-button-i18n-audit` (PR #3)  
> **Application IDs**: `io.appfactory.occludeck` (`foss` · 36 MB R8 APK) · `com.occludeck` (`play` · 47 MB R8 APK)  
> **Baseline CI Verification Run**: GitHub Actions Run `47549280877` (commit `bfa1d2a`, `2-Stage Android KVM & Maestro CI`)  
> **Audit Matrix**: [docs/BUTTON_AUDIT_MATRIX.md](BUTTON_AUDIT_MATRIX.md) (90 mapped interactive controls)

---

## 1. Executive Summary

A full end-to-end Deep QA audit was executed across OccluDeck's navigation chrome, dialogs, overflow menus, Free vs. Pro Preview feature gates, FSRS-5 scheduling, local OCR / Snap Notes, Voice Recall, Backup/Restore, Legal documents, and all 13 supported UI localizations on a hardware-accelerated **Android API 33 (`google_apis`, Pixel 6) KVM emulator**.

- **Stage 1 (`compile-check`, Job `145764993219`)**: **PASSED** (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`).
- **Stage 2 (`release-and-maestro`, Job `145765940405`)**: **PASSED**
  - Dual-Flavor R8 release builds succeeded (`FOSS`: `36M`, `Play`: `47M`).
  - FOSS APK binary purity verified via `aapt2`: **zero GMS, zero Firebase, zero ML Kit, zero Play Billing, zero `INTERNET` permission** (single `classes.dex`).
  - All **4 Maestro E2E flows** passed (`tests="4" failures="0"`, total `414.142s`), capturing **38 full-resolution button/feature state screenshots** (`01`–`38` + `buttons_contact_sheet.png`) and full run video (`maestro-run.mp4`).
  - Automated **13-language visual sweep** captured **26 screenshots** (`13 × Home`, `13 × Settings` + `i18n_contact_sheet.png`). Visual inspection confirmed zero text clipping, zero overlapping controls, and accurate Arabic RTL mirroring & bidirectional punctuation isolation.

---

## 2. Maestro End-to-End Flow Results (`ci-review-artifacts-47549280877`)

| Flow File | Duration (`maestro-report.xml`) | Screenshots Captured | Key Verified Capabilities | Status |
|---|---|---|---|---|
| `.maestro/01_desk_and_deck_crud.yaml` | `203.882s` | `01`–`11` | App launch, Create Deck, Card Composer (`Basic Q&A`, markdown/highlight live preview, `Cloze {{c1::}}`), Deck Overflow (`Rename`, `Browse & Edit`, `Delete`), Deck Detail search/filter/add/edit/delete | **SUCCESS** |
| `.maestro/02_study_occlusion_and_stats.yaml` | `78.474s` | `12`–`18` | Study deck scoping, Free Voice-Recall Pro gate dialog, Card flip reveal & FSRS-5 `Good`/`Easy` grading, Deck cleared completion state, Stats (`FSRS-5 Retention & Streaks`, 84-day heatmap, retention curve) | **SUCCESS** |
| `.maestro/03_studio_and_snap_notes.yaml` | `69.755s` | `19`–`29` | Image Occlusion Studio empty state & demo heart diagram, Free Auto-Occlude Pro gate, activating `Pro Preview`, on-device FOSS auto-occlusion (`13` labels detected), toolbar Hide One/All & zoom toggles, saving occlusion cards to Desk, Snap Notes Demo Note -> `7` atomic cards generated & saved, Pro Voice-Recall text fallback grading | **SUCCESS** |
| `.maestro/04_settings_preferences_legal_language.yaml` | `61.994s` | `30`–`38` | Settings Theme (`System`/`Light`/`Dark`), Material You dynamic accent, Tactile haptics & Default Hide-All toggles, 13-language picker dialog, Clear Cache dialog, Privacy Policy, Terms of Service, Open-Source Licenses, Developer `Free ↔ Pro Preview` switcher | **SUCCESS** |
| **Total Suite** | **`414.142s`** | **`38` PNGs + Video** | Full 90-control interactive surface verified | **0 Failures** |

---

## 3. Root-Cause Fixes Shipped During This Audit

1. **IME Action Button Clipping (`CardComposerDialog.kt`)**:
   - **Root Cause**: Putting `Modifier.imePadding()` inside the alert body caused the soft keyboard to cover `Cancel` / `Save Card` / `Update` buttons on phone screens.
   - **Fix**: Enabled `DialogProperties(decorFitsSystemWindows = false)` with `Modifier.imePadding()` on the `AlertDialog` container itself, disabled keyboard autocorrect on `Front`/`Back` inputs so literal Markdown/Cloze/scientific terms are preserved, and added a one-tap `Clear` (`Icons.Outlined.Close`) trailing icon on `Back answer`.
2. **Voice-Recall Emulator & Accessibility Fallback (`StudyScreen.kt`)**:
   - **Root Cause**: The typed-answer grading fallback inside `VoiceRecallBar` was hidden whenever Android reported `SpeechRecognizer` availability (as on `google_apis` images without live mic audio) and sat below `StudyCardHost`.
   - **Fix**: Moved `VoiceRecallBar` above `StudyCardHost` and always expose `"Type spoken answer"` + `"Grade"` alongside TTS/Mic controls so hands-free recall grading works both by voice and keyboard.
3. **Snap Notes Action Wrapping & Batch Page Numbering (`SnapNotesScreen.kt`, `SnapNotesViewModel.kt`)**:
   - **Root Cause**: Horizontal `LazyRow` pushed `"Demo Note"` off-screen on Pixel 6 width, and captured pages showed an off-by-one label (`Page 2` instead of `Page 1`).
   - **Fix**: Replaced `LazyRow` with `FlowRow` in `BatchInputCard` so all batch input buttons wrap visibly, and fixed page numbering in `SnapNotesViewModel.kt`.
4. **German & Italian Bottom Navigation Label Truncation (`AppRoot.kt`)**:
   - **Root Cause**: Default `MaterialTheme.typography.labelSmall` truncated `"Einstellungen"` (`de`) and `"Impostazioni"` (`it`) in `DeckBottomBar`.
   - **Fix**: Styled bottom nav / rail labels with `fontSize = 10.5.sp`, `letterSpacing = (-0.3).sp`, `maxLines = 1`, `softWrap = false`, verified untruncated across `de_01_home.png`, `de_02_settings.png`, and `it_02_settings.png`.
5. **Arabic RTL Bidirectional `.apkg` Punctuation Reversal (`values-ar/strings.xml`, `StatsScreen.kt`)**:
   - **Root Cause**: Neutral leading `.` in `.apkg` flipped under RTL embedding (e.g., rendering as `apkg.` next to Arabic verbs), and `StatsScreen` had hardcoded `"d"` units + RTL `0d`/`30d` curve axis alignment issues.
   - **Fix**: Wrapped `.apkg` with Unicode LRI/PDI isolates (`&#x2066;.apkg&#x2069;`) across Arabic UI strings and localized/aligned `StatsScreen` stability units and retention curve axes.
6. **Stale Snackbar Queueing, Search/Rename Clear Controls & A11y (`AppRoot.kt`, `DeskScreen.kt`, `DeckDetailScreen.kt`, `SettingsScreen.kt`, `CardFaces.kt`, `ReviewWidget.kt`)**:
   - Dismissed active `SnackbarData` before displaying a new message (`AppRoot.kt`) to prevent queued stale toasts after fast CRUD operations.
   - Added one-tap `Clear` trailing icons on `DeckNameDialog` (`DeskScreen.kt`) and search `OutlinedTextField` (`DeckDetailScreen.kt`), disabled autocorrect on card search, and scoped deck overflow `contentDescription` by deck name (`"${cd} ($deckName)"`) for TalkBack clarity and deterministic UI targeting.
   - Fixed `SettingsScreen.kt` `Rate App` to use `context.packageName` dynamically (fixing dual-flavor play/foss ID resolution) and corrected Italian Privacy Policy + localized Glance `ReviewWidget` strings.
7. **CI Determinism & 13-Locale Capture (`ci.yml`, `.github/scripts/run-maestro.sh`)**:
   - Executed `.maestro/*.yaml` in strict sorted order, collected all 38 button screenshots, added compressed UI hierarchy dump retries with RTL/LTR Pixel 6 fallback coordinates so every locale captures both Home and Settings screens, and generated `buttons_contact_sheet.png` and `i18n_contact_sheet.png`.

---

## 4. 13-Language Visual Inspection Matrix (`26 / 26` Verified)

All 26 screenshots from `ci-review-artifacts-47549280877` (`13` locales × `01_home` & `02_settings`) were visually inspected:

| Locale Code | Language | Home Screen (`*_01_home.png`) | Settings Screen (`*_02_settings.png`) | Layout / BiDi Notes |
|---|---|---|---|---|
| `en` | English | PASS | PASS | Baseline LTR layout; crisp index card ruled lines & crimson margins |
| `es` | Español | PASS | PASS | All quick tools & bottom bar (`Escritorio`, `Estudiar`, `Estadísticas`, `Ajustes`) fit cleanly |
| `pt-BR` | Português (Brasil) | PASS | PASS | Segmented theme & toggle descriptions wrap cleanly without clipping |
| `fr` | Français | PASS | PASS | Accented serif headings & `"Paramètres"` nav tab render untruncated |
| `de` | Deutsch | PASS | PASS | Verified `"Einstellungen"` fits completely with zero ellipsis on both Home and Settings |
| `it` | Italiano | PASS | PASS | Verified `"Impostazioni"` fits cleanly; updated Privacy Policy copy verified |
| `ja` | 日本語 | PASS | PASS | Clean CJK glyph spacing across lined index cards and quick action pills |
| `ko` | 한국어 | PASS | PASS | Crisp Hangul weights across headings, mono metadata, and toggles |
| `zh-CN` | 简体中文 | PASS | PASS | Compact CJK pills and clean toggle alignment |
| `hi` | हिन्दी | PASS | PASS | Devanagari matras render cleanly with zero top/bottom line clipping |
| `id` | Bahasa Indonesia | PASS | PASS | Clean label wrapping across preferences and tier cards |
| `tr` | Türkçe | PASS | PASS | Turkish diacritics (`İ`, `Ş`, `Ü`, `Ö`) and tab labels clean |
| `ar` | العربية (RTL) | PASS | PASS | Full RTL mirroring (bottom nav right-to-left, margin line on right, toggles on left); `.apkg` isolated cleanly with LRI/PDI (`استيراد .apkg`) |
