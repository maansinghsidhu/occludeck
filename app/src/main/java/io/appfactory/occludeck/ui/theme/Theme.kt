package io.appfactory.occludeck.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private fun rgb(value: Long) = Color(0xFF000000 or value)

private val LightColors =
    lightColorScheme(
        primary = ArchivalInk,
        onPrimary = CardAlabaster,
        primaryContainer = rgb(0xDCE4F1),
        onPrimaryContainer = ArchivalInk,
        secondary = CrimsonHighlight,
        onSecondary = CardAlabaster,
        secondaryContainer = rgb(0xF6D6DB),
        onSecondaryContainer = rgb(0x5C0B18),
        tertiary = SageEasy,
        background = DeskBlotterLight,
        onBackground = InkText,
        surface = CardAlabaster,
        onSurface = InkText,
        surfaceVariant = rgb(0xF1ECDF),
        onSurfaceVariant = rgb(0x4A4F57),
        surfaceContainer = rgb(0xF4F0E5),
        surfaceContainerHigh = rgb(0xEEE8DA),
        outline = rgb(0x8A8F98),
        outlineVariant = rgb(0xD9D3C4),
        error = CrimsonHighlight,
    )

private val DarkColors =
    darkColorScheme(
        primary = ArchivalInkDark,
        onPrimary = rgb(0x0F2238),
        primaryContainer = rgb(0x1E3A5F),
        onPrimaryContainer = rgb(0xDCE4F1),
        secondary = CrimsonHighlightDark,
        onSecondary = rgb(0x3B0610),
        secondaryContainer = rgb(0x7A1427),
        onSecondaryContainer = rgb(0xFFD9DE),
        tertiary = SageEasyDark,
        background = DeskBlotterDark,
        onBackground = InkTextDark,
        surface = CardGraphite,
        onSurface = InkTextDark,
        surfaceVariant = rgb(0x1C1F25),
        onSurfaceVariant = rgb(0xB4B9C2),
        surfaceContainer = rgb(0x181B20),
        surfaceContainerHigh = rgb(0x1F2329),
        outline = rgb(0x6B717B),
        outlineVariant = rgb(0x2B3038),
        error = CrimsonHighlightDark,
    )

private val CardShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(22.dp),
    )

val LocalDeckColors = staticCompositionLocalOf { LightDeckColors }

object DeckTheme {
    val colors: DeckColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDeckColors.current
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val scheme =
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            // Only accent roles come from the wallpaper; surfaces stay alabaster / graphite.
            base.copy(primary = dyn.primary, onPrimary = dyn.onPrimary, tertiary = dyn.tertiary)
        } else {
            base
        }
    CompositionLocalProvider(LocalDeckColors provides if (darkTheme) DarkDeckColors else LightDeckColors) {
        MaterialTheme(colorScheme = scheme, typography = OccluTypography, shapes = CardShapes, content = content)
    }
}
