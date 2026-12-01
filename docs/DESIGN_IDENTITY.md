# Design Identity — OccluDeck

- **Archetype**: **Tactile Index-Card Desk** — a physical study desk: alabaster index cards with ruled
  lines and a crimson margin rule, laid on a slightly darker "desk blotter" surface. Every screen is a
  card, a stack of cards, or a tabbed card divider. Cards flip like paper, never like glass.
- **Brand Mood**: calm, archival, library-quiet, studious. The crimson study-highlighter is the only loud
  thing on screen, so the learner's eye lands on *what to recall*.
- **Primary & Accent Palette (Light / Dark)**
  | Role | Light | Dark |
  | --- | --- | --- |
  | Card surface | `#FAF7F0` alabaster | `#14161A` graphite-ink |
  | Desk blotter (background) | `#EFE9DB` | `#0D0F12` |
  | Primary (archival ink blue) | `#1E3A5F` | `#9DB9E0` |
  | Accent (crimson highlighter) | `#C81E3A` | `#FF6B81` |
  | Ruled-line divider | `#1E3A5F` @ 14% | `#9DB9E0` @ 16% |
  | Rating colours | Again crimson · Hard amber `#B8741A` · Good ink-blue · Easy sage `#3F7D58` | tonal lifts |
  Material You dynamic colour is **opt-in** in Settings (off by default) so the card identity stays
  intact; when on, only primary/secondary are taken from the wallpaper and surfaces stay alabaster/ink.
- **Typography Pairing** (all bundled, SIL OFL, in `res/font/`, zero runtime downloads)
  - Display / card faces: **Young Serif** — warm, bookish headlines and card fronts.
  - Body / UI: **IBM Plex Sans** (Regular / Medium / SemiBold) — crisp, neutral.
  - Numerals / intervals / LaTeX / code: **IBM Plex Mono** — tabular figures for due counts and intervals.
- **Signature Micro-Interactions & Haptics**
  - **Spring card flip**: `Animatable` rotationY with `spring(dampingRatio = 0.62, stiffness = 260)` and a
    camera-distance tilt; a soft `CONTEXT_CLICK` tick at the 90° mid-point, `CONFIRM` on settle.
  - **Occlusion reveal**: the crimson mask peels away with a spring-scaled alpha wipe + `GESTURE_END` haptic.
  - **Grading**: rating buttons give `CONFIRM` (Good/Easy) or `REJECT` (Again) haptics.
  - Ruled index-card lines are painted on the card surface with Canvas (no bitmaps) and a crimson left margin.
- **Layout Rules**: edge-to-edge with `WindowInsets` padding everywhere, ≥ 48 dp touch targets, adaptive
  Bottom-bar (compact) ↔ Navigation-rail (medium/expanded) with a centred 640 dp card column.
- **Native Android Superpowers**
  1. **Interactive Glance Micro-Review Widget** — flip and grade due cards from the home screen.
  2. **Share Target** — `ACTION_SEND image/*` from any gallery/screenshot → instant occlusion editor.
  3. Camera diagram capture (CameraX) and offline speech-recall grading.
- **Zero-login-wall**: first launch drops straight onto the Desk with a seeded starter deck; Google
  sign-in (`play` only) is optional in Settings → Sync and never gates any feature.
