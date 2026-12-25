@file:OptIn(ExperimentalTextApi::class)

package com.tournaments.velorix.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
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
 * Static Apple SF Pro Display weights bundled in res/font/ for guaranteed crisp weight rendering
 * across all Android OEMs (including HyperOS/Xiaomi, where variable font wght axes can fall back
 * to Regular).
 * NOTE: Apple's SF Pro license restricts public/commercial redistribution on non-Apple platforms;
 * swap back to FontFamily.SansSerif or an open-source font (e.g. Inter) before public Play Store launch.
 */
val IosDisplayFont: FontFamily = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.Light),
    Font(R.font.sf_pro_display_regular, FontWeight.Normal),
    Font(R.font.sf_pro_display_medium, FontWeight.Medium),
    Font(R.font.sf_pro_display_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_display_bold, FontWeight.Bold),
    Font(R.font.sf_pro_display_heavy, FontWeight.ExtraBold),
    Font(R.font.sf_pro_display_heavy, FontWeight.Black)
)

val IosSystemSansFont: FontFamily = IosDisplayFont

val OrbitronFont: FontFamily = IosDisplayFont
val PlusJakartaSansFont: FontFamily = IosSystemSansFont
val InterFont: FontFamily = IosSystemSansFont

// Apple HIG-matched typography ramp (San Francisco Display + Text sizing, weights & tracking).
val VelorixTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = IosDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = IosDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.41).sp
    ),
    displaySmall = TextStyle(
        fontFamily = IosDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.36).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = IosDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.30).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = IosDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.26).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = IosDisplayFont,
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
