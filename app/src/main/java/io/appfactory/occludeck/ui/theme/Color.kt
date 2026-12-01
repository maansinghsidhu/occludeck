package io.appfactory.occludeck.ui.theme

import androidx.compose.ui.graphics.Color

// Tactile Index-Card Desk palette (see docs/DESIGN_IDENTITY.md)
val CardAlabaster = Color(0xFFFAF7F0)
val CardGraphite = Color(0xFF14161A)
val DeskBlotterLight = Color(0xFFEFE9DB)
val DeskBlotterDark = Color(0xFF0D0F12)
val ArchivalInk = Color(0xFF1E3A5F)
val ArchivalInkDark = Color(0xFF9DB9E0)
val CrimsonHighlight = Color(0xFFC81E3A)
val CrimsonHighlightDark = Color(0xFFFF6B81)
val AmberHard = Color(0xFF94580B)
val AmberHardDark = Color(0xFFE8A64A)
val SageEasy = Color(0xFF3F7D58)
val SageEasyDark = Color(0xFF7CC59B)
val InkText = Color(0xFF191C20)
val InkTextDark = Color(0xFFE6E8EC)

/** Extra semantic colours that Material 3 roles do not cover. */
data class DeckColors(
    val desk: Color,
    val card: Color,
    val rule: Color,
    val margin: Color,
    val again: Color,
    val hard: Color,
    val good: Color,
    val easy: Color,
    val onRating: Color,
    val highlight: Color,
)

val LightDeckColors =
    DeckColors(
        desk = DeskBlotterLight,
        card = CardAlabaster,
        rule = ArchivalInk.copy(alpha = 0.14f),
        margin = CrimsonHighlight.copy(alpha = 0.55f),
        again = CrimsonHighlight,
        hard = AmberHard,
        good = ArchivalInk,
        easy = SageEasy,
        onRating = Color.White,
        highlight = CrimsonHighlight.copy(alpha = 0.18f),
    )

val DarkDeckColors =
    DeckColors(
        desk = DeskBlotterDark,
        card = CardGraphite,
        rule = ArchivalInkDark.copy(alpha = 0.16f),
        margin = CrimsonHighlightDark.copy(alpha = 0.5f),
        again = CrimsonHighlightDark,
        hard = AmberHardDark,
        good = ArchivalInkDark,
        easy = SageEasyDark,
        onRating = CardGraphite,
        highlight = CrimsonHighlightDark.copy(alpha = 0.22f),
    )
