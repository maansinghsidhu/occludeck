# OccluDeck — Button, Feature & Screen Audit Matrix

> **Package / App ID**: `io.appfactory.occludeck` (`foss`) · `com.occludeck` (`play`)  
> **Scope**: 100% of screens, navigation chrome, dialogs, bottom sheets/menus, Free vs Pro Preview controls, and native Android superpowers.  
> **Audit Rule**: Zero stubs, zero dead handlers, zero fake-green assertions.

---

## 1. Global Navigation & Native Android Superpowers

| # | Screen / Component | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 1 | `DeckBottomBar` / `DeckNavRail` | **Desk** tab | Switches to Desk (`Routes.DESK`) via `navigateSingleTop` | `AppRoot.kt` | Verified |
| 2 | `DeckBottomBar` / `DeckNavRail` | **Study** tab | Switches to Study (`Routes.STUDY`) preserving state | `AppRoot.kt` | Verified |
| 3 | `DeckBottomBar` / `DeckNavRail` | **Stats** tab | Switches to FSRS-5 Telemetry & Heatmap (`Routes.STATS`) | `AppRoot.kt` | Verified |
| 4 | `DeckBottomBar` / `DeckNavRail` | **Settings** tab | Switches to Settings (`Routes.SETTINGS`) | `AppRoot.kt` | Verified |
| 5 | `MainActivity` + `shortcuts.xml` | **App Shortcut: Study due** | Launches `ACTION_STUDY` directly into `StudyScreen` | `MainActivity.kt`, `shortcuts.xml` | Verified |
| 6 | `MainActivity` + `shortcuts.xml` | **App Shortcut: New diagram** | Launches `ACTION_NEW_DIAGRAM` directly into `OcclusionStudioScreen` | `MainActivity.kt`, `shortcuts.xml` | Verified |
| 7 | `MainActivity` Share Target | **`ACTION_SEND` (`image/*`)** | Imports shared bitmap via `ImageStore` & opens `OcclusionStudioScreen` | `MainActivity.kt`, `AndroidManifest.xml` | Verified |
| 8 | `ReviewWidget` (Glance) | **Show answer / Again / Hard / Good / Easy** | Flips & grades due card in Room DB with FSRS-5 | `ReviewWidget.kt` | Verified (localized fallback strings wired) |

---

## 2. Desk Screen (`DeskScreen.kt`) & Card Composer (`CardComposerDialog.kt`)

| # | Screen / Dialog | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 9 | `DeskScreen` | **Study Due Cards (N) / Browse Study Session** | Clears deck filter & navigates to `StudyScreen` | `DeskScreen.kt:349`, `AppRoot.kt:257` | Verified |
| 10 | `DeskScreen` | **Occlude Diagram** quick tool | Navigates to `OcclusionStudioScreen` for first deck | `DeskScreen.kt:370` | Verified |
| 11 | `DeskScreen` | **Snap Notes** quick tool | Navigates to `SnapNotesScreen` for first deck | `DeskScreen.kt:371` | Verified |
| 12 | `DeskScreen` | **New Card** quick tool | Opens `CardComposerDialog` -> creates Basic or Cloze card in Room | `DeskScreen.kt:372` | Verified |
| 13 | `DeskScreen` | **Import .apkg** quick tool | Opens `ActivityResultContracts.OpenDocument` -> imports Anki `.apkg` | `DeskScreen.kt:117,373` | Verified |
| 14 | `DeskScreen` | **New Deck** button | Opens `DeckNameDialog` -> inserts new deck in Room DB | `DeskScreen.kt:395` | Verified |
| 15 | `DeckNameDialog` | **Create / Save** & **Cancel** | Creates/renames deck when non-blank; dismisses on Cancel | `DeskScreen.kt:550` | Verified |
| 16 | `DeskScreen` | **Deck Stack Card** tap | Navigates to `DeckDetailScreen` for that deck | `DeskScreen.kt:428` | Verified |
| 17 | `DeskScreen` | **Play (`Study <Deck>`)** icon button | Navigates to `StudyScreen` scoped to that deck | `DeskScreen.kt:460` | Verified |
| 18 | `DeskScreen` | **Overflow (`MoreVert`)** menu button | Opens `DropdownMenu`: `Browse & Edit`, `Rename`, `Delete` | `DeskScreen.kt:490` | Verified |
| 19 | `DeskScreen` | **Overflow -> Browse & Edit** | Navigates to `DeckDetailScreen` | `DeskScreen.kt:497` | Verified |
| 20 | `DeskScreen` | **Overflow -> Rename** | Opens `DeckNameDialog` prefilled with deck name -> renames in Room | `DeskScreen.kt:501` | Verified |
| 21 | `DeskScreen` | **Overflow -> Delete** + confirm dialog | Opens delete confirmation `AlertDialog` -> deletes deck & cascades cards | `DeskScreen.kt:248,505` | Verified |
| 22 | `DeskScreen` (Empty) | **Create Deck** & **Occlude** | Opens `DeckNameDialog` or navigates to `OcclusionStudioScreen` | `DeskScreen.kt:539,542` | Verified |
| 23 | `CardComposerDialog` | **Basic Q&A / Cloze** segmented buttons | Switches card type, updates hint & enables `{{c1::}}` chip | `CardComposerDialog.kt:107` | Verified |
| 24 | `CardComposerDialog` | **`**bold**` / `==highlight==` / `$math$` / `{{c1::}}`** chips | Appends syntax snippet to Front field & updates Live Card Preview | `CardComposerDialog.kt:137` | Verified |
| 25 | `CardComposerDialog` | **Save Card / Update** & **Cancel** | Saves/updates Basic or Cloze card (validating Cloze syntax) | `CardComposerDialog.kt:76,83` | Verified |

---

## 3. Deck Detail Screen (`DeckDetailScreen.kt`)

| # | Screen | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 26 | `DeckDetailScreen` | **Back (`ArrowBack`)** | Pops back to `DeskScreen` | `DeckDetailScreen.kt:207` | Verified |
| 27 | `DeckDetailScreen` | **Export .apkg (`FileDownload`)** | Launches `CreateDocument` & exports deck to `.apkg` | `DeckDetailScreen.kt:92,226` | Verified |
| 28 | `DeckDetailScreen` | **Study This Deck** button | Navigates to `StudyScreen` scoped to `deckId` | `DeckDetailScreen.kt:230` | Verified |
| 29 | `DeckDetailScreen` | **Search cards or labels** field | Filters displayed cards live by front, back, or mask label | `DeckDetailScreen.kt:252` | Verified |
| 30 | `DeckDetailScreen` | **Filter chips (`All`, `Basic`, `Cloze`, `Occlusion`)** | Filters cards by `CardType` | `DeckDetailScreen.kt:261,268` | Verified |
| 31 | `DeckDetailScreen` | **Card** button | Opens `CardComposerDialog` targeting `deckId` | `DeckDetailScreen.kt:275` | Verified |
| 32 | `DeckDetailScreen` | **+ Occlude** button | Navigates to `OcclusionStudioScreen` targeting `deckId` | `DeckDetailScreen.kt:281` | Verified |
| 33 | `DeckDetailScreen` | **Toggle Hide-All** icon (Occlusion card) | Toggles `hideAll` across entire occlusion group in Room | `DeckDetailScreen.kt:322` | Verified |
| 34 | `DeckDetailScreen` | **Edit card** icon (Basic/Cloze card) | Opens `CardComposerDialog` in edit mode -> updates Room DB | `DeckDetailScreen.kt:329` | Verified |
| 35 | `DeckDetailScreen` | **Delete card** icon | Deletes card from Room DB & cascades review logs | `DeckDetailScreen.kt:336` | Verified |

---

## 4. Study Screen (`StudyScreen.kt`)

| # | Screen | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 36 | `StudyScreen` | **Deck Scope Chip + Dropdown** | Opens deck menu (`All Decks` + per-deck counts) -> switches queue | `StudyScreen.kt:229,240` | Verified |
| 37 | `StudyScreen` | **Hide One / Hide All** chip (Occlusion) | Toggles `hideAll` on active occlusion group & persists to DB | `StudyScreen.kt:258` | Verified |
| 38 | `StudyScreen` | **Voice / Voice Pro** chip | Free: opens `ProVoiceUpgradeDialog`; Pro: toggles `VoiceRecallBar` | `StudyScreen.kt:276` | Verified |
| 39 | `ProVoiceUpgradeDialog` | **View Pro Plans** / **Not now** | Navigates to `SubscriptionScreen` or dismisses dialog | `StudyScreen.kt:551,556` | Verified |
| 40 | `StudyScreen` | **Card Front Tap** & **Show Answer** button | Flips `FlipCard` with spring physics & reveals answer + 4 ratings | `StudyScreen.kt:317,445` | Verified |
| 41 | `StudyScreen` | **Again / Hard / Good / Easy** rating buttons | Runs FSRS-5 scheduling, logs review to Room, loads next card | `StudyScreen.kt:464` | Verified |
| 42 | `VoiceRecallBar` (Pro) | **Read question aloud** (`VolumeUp`) | Speaks card prompt via `VoiceIO.speak` | `StudyScreen.kt:379` | Verified |
| 43 | `VoiceRecallBar` (Pro) | **Speak answer** (`Mic`) | Checks/requests `RECORD_AUDIO` & starts `VoiceIO.listen` | `StudyScreen.kt:385` | Verified |
| 44 | `VoiceRecallBar` (Pro) | **Type spoken answer + Grade** (emulator fallback) | Evaluates transcript via `VoiceGrader` & highlights suggested rating | `StudyScreen.kt:409,416` | Verified |
| 45 | `StudyCompletePane` | **Back to Desk** & **Retention Stats** | Navigates to `DeskScreen` or `StatsScreen` | `StudyScreen.kt:525,528` | Verified |

---

## 5. Stats Screen (`StatsScreen.kt`)

| # | Screen | Component | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 46 | `StatsScreen` | **Memory Telemetry, 84-Day Heatmap, FSRS-5 Curve, Maturity, Ratings** | Live reactive analytics from Room review logs & FSRS-5 | `StatsScreen.kt` | Fixed hardcoded `"d"` in Avg Stability & RTL `0d`/`30d` curve axis alignment |

---

## 6. Image Occlusion Studio (`OcclusionStudioScreen.kt`) & Camera (`CameraCaptureDialog.kt`)

| # | Screen | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 47 | `OcclusionStudioScreen` | **Back (`ArrowBack`)** | Pops back to caller | `OcclusionStudioScreen.kt:294` | Verified |
| 48 | `OcclusionStudioScreen` | **Camera** button | Opens `CameraCaptureDialog` (permission rationale or CameraX capture) | `OcclusionStudioScreen.kt:312` | Verified |
| 49 | `OcclusionStudioScreen` | **Gallery** button | Launches `PickVisualMedia(ImageOnly)` & imports image | `OcclusionStudioScreen.kt:319` | Verified |
| 50 | `OcclusionStudioScreen` | **Demo: Heart anatomy / RLC circuit / Island map** | Renders procedural diagram & loads editor canvas | `OcclusionStudioScreen.kt:326` | Verified |
| 51 | `OcclusionStudioScreen` | **Draw Box** / **Pinch Zoom** chips | Toggles between mask draw/drag/resize mode & pan/zoom mode | `OcclusionStudioScreen.kt:349,355` | Verified |
| 52 | `OcclusionStudioScreen` | **1.0x** reset zoom button | Resets `zoomScale` to `1f` and `panOffset` to `Zero` when zoomed | `OcclusionStudioScreen.kt:362` | Verified |
| 53 | `OcclusionStudioScreen` | **Hide One / Hide All** chip | Toggles `state.hideAll` for created occlusion cards | `OcclusionStudioScreen.kt:368` | Verified |
| 54 | `OcclusionStudioScreen` | **Undo mask** icon button | Pops previous mask snapshot from `undoStack` | `OcclusionStudioScreen.kt:382` | Verified |
| 55 | `OcclusionStudioScreen` | **Auto-Occlude / Auto-Occlude (Pro)** | Free: opens `AutoOccludeProDialog`; Pro: runs FOSS Tesseract/BoxDetector or Play ML Kit OCR | `OcclusionStudioScreen.kt:385` | Verified |
| 56 | `AutoOccludeProDialog` | **View Pro Plans** / **Draw Manually** | Navigates to `SubscriptionScreen` or dismisses dialog | `OcclusionStudioScreen.kt:553,558` | Verified |
| 57 | `OcclusionStudioScreen` | **Mask Inspector** (`Clear All`, `#N` chips, label field, `Delete mask #N`) | Selects, labels, deletes individual masks, or clears all | `OcclusionStudioScreen.kt:418,431,445,452` | Verified |
| 58 | `OcclusionStudioScreen` | **Save Occlusion Set** (`Diagram title`, `Deck: ...`, `Save N Card(s)`) | Selects target deck & saves 1 occlusion card per mask to Room | `OcclusionStudioScreen.kt:479,493,509` | Verified |
| 59 | `CameraCaptureDialog` | **Grant Camera / Close / Capture FAB** | Requests camera permission, captures JPEG via CameraX, or closes | `CameraCaptureDialog.kt:128,131,191,206` | Verified |

---

## 7. Snap Notes & Batch Builder (`SnapNotesScreen.kt`)

| # | Screen | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 60 | `SnapNotesScreen` | **Back (`ArrowBack`)** | Pops back to `DeskScreen` | `SnapNotesScreen.kt:151` | Verified |
| 61 | `SnapNotesScreen` | **View Pro Plans** (Free banner) | Navigates to `SubscriptionScreen` | `SnapNotesScreen.kt:174` | Verified |
| 62 | `SnapNotesScreen` | **Snap Page** button | Opens `CameraCaptureDialog` & adds captured page | `SnapNotesScreen.kt:198` | Fixed page numbering off-by-one (`Page 1`, not `Page 2`) |
| 63 | `SnapNotesScreen` | **Pick 1–20** button | Launches `PickMultipleVisualMedia` (up to 20 pages) | `SnapNotesScreen.kt:205` | Verified |
| 64 | `SnapNotesScreen` | **Demo Note** button | Adds rendered demo lecture page & sample notes | `SnapNotesScreen.kt:212` | Verified |
| 65 | `SnapNotesScreen` | **Page `InputChip`** | Removes queued page from batch | `SnapNotesScreen.kt:239` | Verified |
| 66 | `SnapNotesScreen` | **Optional pasted notes** field | Updates `pastedNotes` for atomic card synthesis | `SnapNotesScreen.kt:222` | Verified |
| 67 | `SnapNotesScreen` | **Generate Atomic Cards** / **Cancel** | Pro-gated batch OCR + `AtomicCardGenerator` + `DuplicateDetector` | `SnapNotesScreen.kt:273,278` | Verified |
| 68 | `SnapNotesScreen` | **Draft checkbox**, **Deck picker**, **Add N Card(s)** | Selects/deselects drafts, picks deck, inserts cards into Room | `SnapNotesScreen.kt:305,321,334` | Verified |

---

## 8. Settings (`SettingsScreen.kt`), Plans (`SubscriptionScreen.kt`) & Auth (`AuthScreen.kt`)

| # | Screen | Interactive Control | Expected Real Function | Code Location | Status |
|---|---|---|---|---|---|
| 69 | `SettingsScreen` | **Sign In / Create Account** (Play signed out) | Navigates to `AuthScreen` | `SettingsAccountSection.kt:113` | Verified |
| 70 | `SettingsScreen` | **Sync Now / Restore / Log Out / Delete Account** (Play signed in) | Syncs/restores Firestore backup; logs out or 2-step + reauth deletes cloud account | `SettingsAccountSection.kt:143-169` | Verified |
| 71 | `SettingsScreen` | **Manage Plan & Pro Features** | Navigates to `SubscriptionScreen` | `SettingsScreen.kt:301` | Verified |
| 72 | `SettingsScreen` | **Desk Theme (`System` / `Light` / `Dark`)** | Persists `ThemeMode` in DataStore & updates app theme live | `SettingsScreen.kt:326` | Verified |
| 73 | `SettingsScreen` | **Material You dynamic accent** switch | Persists `dynamicColor` in DataStore | `SettingsScreen.kt:336` | Verified |
| 74 | `SettingsScreen` | **Tactile flip & grading haptics** switch | Persists `haptics` in DataStore | `SettingsScreen.kt:342` | Verified |
| 75 | `SettingsScreen` | **Default to Hide-All occlusion** switch | Persists `defaultHideAll` in DataStore | `SettingsScreen.kt:348` | Verified |
| 76 | `SettingsScreen` | **Language** card + `LanguagePickerDialog` | Opens 13-language radio picker + System Default; sets `LocaleManager` | `SettingsScreen.kt:223,623` | Verified |
| 77 | `SettingsScreen` | **Export .apkg / Import .apkg / Export JSON** | Launches SAF `CreateDocument`/`OpenDocument` & reads/writes backup | `SettingsScreen.kt:403-417` | Verified |
| 78 | `SettingsScreen` | **Clear Cache** + confirm dialog | Clears `context.cacheDir` while preserving `filesDir/diagrams` | `SettingsScreen.kt:418,588` | Verified |
| 79 | `SettingsScreen` | **Privacy Policy / Terms of Service / Open-Source Licenses** | Opens `LegalDocumentDialog` with localized sections | `SettingsScreen.kt:426,429,476` | Verified (Italian Privacy Policy string fixed) |
| 80 | `SettingsScreen` | **Rate App** | Play: opens `market://details?id=<packageName>`; FOSS: opens GitHub repo | `SettingsScreen.kt:459,669` | Fixed hardcoded package ID (`context.packageName`) |
| 81 | `SettingsScreen` | **Share** | Launches Android `ACTION_SEND` share sheet | `SettingsScreen.kt:464,693` | Verified |
| 82 | `SettingsScreen` | **Feedback** | Opens `mailto:` or GitHub Issues fallback | `SettingsScreen.kt:469,707` | Verified |
| 83 | `SettingsScreen` | **Developer & Preview** expand + **Free / Pro Preview** | Debug-only collapsible card toggling `EntitlementRepository` tier | `SettingsScreen.kt:485` | Verified |
| 84 | `SubscriptionScreen` | **Back (`ArrowBack`)** | Pops back to `SettingsScreen` | `SubscriptionScreen.kt:181` | Verified |
| 85 | `SubscriptionScreen` | **Monthly / Annual / Lifetime** cards (Play) | Selects billing plan & updates CTA text | `SubscriptionScreen.kt:296` | Verified |
| 86 | `SubscriptionScreen` | **Preview Pro Features / Continue with Plan** + `ProPreviewOfferDialog` | Opens preview offer dialog -> **Try Pro Preview** unlocks `AppTier.PRO` | `SubscriptionScreen.kt:136,465,512` | Verified |
| 87 | `SubscriptionScreen` | **Restore Purchases / Manage Subscription** (Play) | Refreshes entitlements / opens Play subscriptions URL | `SubscriptionScreen.kt:434,443` | Verified |
| 88 | `SubscriptionScreen` | **Terms of Service / Privacy Policy** | Opens `LegalDocumentDialog` | `SubscriptionScreen.kt:390,393` | Verified |
| 89 | `AuthScreen` | **Back / Not Now / Back to Desk / Continue Offline** | Pops back cleanly without sign-in | `AuthScreen.kt:116,147,157,210` | Verified |
| 90 | `AuthScreen` | **Continue with Google / Sign In / Create Account / Eye Toggle / Forgot Password / Submit** (Play) | Credential Manager Google OAuth, Email/Password validation & auth, password reset dialog | `AuthScreen.kt:219,270,295,308,364` | Verified |
