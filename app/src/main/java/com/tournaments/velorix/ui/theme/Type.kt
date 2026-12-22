package com.tournaments.velorix.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R

/**
 * Official Velorix Typography — powered exclusively by the authentic GFF Devanagari
 * font family (Regular, Medium, Bold) bundled in res/font/.
 */
val GffDevanagariFont = FontFamily(
    Font(R.font.gff_devanagari_regular, FontWeight.Light),
    Font(R.font.gff_devanagari_regular, FontWeight.Normal),
    Font(R.font.gff_devanagari_medium, FontWeight.Medium),
    Font(R.font.gff_devanagari_medium, FontWeight.SemiBold),
    Font(R.font.gff_devanagari_bold, FontWeight.Bold),
    Font(R.font.gff_devanagari_bold, FontWeight.ExtraBold),
    Font(R.font.gff_devanagari_bold, FontWeight.Black)
)

/**
 * iOS SF-style primary UI typography using Android's crisp geometric sans-serif
 * with full native script coverage across all 8 supported Indian locales.
 * GffDevanagariFont remains defined below so legacy brand styling can be restored anytime.
 */
val IosSystemSansFont: FontFamily = FontFamily.SansSerif

val OrbitronFont: FontFamily = IosSystemSansFont
val PlusJakartaSansFont: FontFamily = IosSystemSansFont
val InterFont: FontFamily = IosSystemSansFont

// Apple HIG-matched typography ramp (San Francisco sizing, weights & tight display tracking).
val VelorixTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.41).sp
    ),
    displaySmall = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.36).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.30).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.26).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.20).sp
    ),
    titleLarge = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.41).sp
    ),
    titleMedium = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.24).sp
    ),
    titleSmall = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.08).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.24).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 18.5.sp,
        letterSpacing = (-0.08).sp
    ),
    bodySmall = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.08).sp
    ),
    labelMedium = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = IosSystemSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.06.sp
    )
)
