package io.appfactory.occludeck.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.appfactory.occludeck.R

/** Bundled, SIL-OFL fonts only. No runtime downloads. */
val DisplaySerif = FontFamily(Font(R.font.young_serif_regular, FontWeight.Normal))

val BodySans =
    FontFamily(
        Font(R.font.plex_sans_regular, FontWeight.Normal),
        Font(R.font.plex_sans_medium, FontWeight.Medium),
        Font(R.font.plex_sans_semibold, FontWeight.SemiBold),
    )

val TabularMono =
    FontFamily(
        Font(R.font.plex_mono_regular, FontWeight.Normal),
        Font(R.font.plex_mono_medium, FontWeight.Medium),
    )

val OccluTypography =
    Typography(
        displayLarge = TextStyle(fontFamily = DisplaySerif, fontSize = 44.sp, lineHeight = 52.sp),
        displayMedium = TextStyle(fontFamily = DisplaySerif, fontSize = 36.sp, lineHeight = 44.sp),
        headlineLarge = TextStyle(fontFamily = DisplaySerif, fontSize = 30.sp, lineHeight = 38.sp),
        headlineMedium = TextStyle(fontFamily = DisplaySerif, fontSize = 26.sp, lineHeight = 34.sp),
        headlineSmall = TextStyle(fontFamily = DisplaySerif, fontSize = 22.sp, lineHeight = 30.sp),
        titleLarge = TextStyle(fontFamily = DisplaySerif, fontSize = 20.sp, lineHeight = 28.sp),
        titleMedium =
        TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        titleSmall =
        TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(fontFamily = BodySans, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = BodySans, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = BodySans, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge =
        TextStyle(
            fontFamily = BodySans,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelMedium =
        TextStyle(
            fontFamily = TabularMono,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum",
        ),
        labelSmall =
        TextStyle(
            fontFamily = TabularMono,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum",
        ),
    )
