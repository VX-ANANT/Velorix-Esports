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
 * Bundled Apple SF Pro variable font (res/font/sf_pro.ttf, fvar axes: opsz 17..28, wght 1..1000).
 * NOTE: Apple's SF Pro license restricts public/commercial redistribution on non-Apple platforms;
 * swap these two families back to FontFamily.SansSerif or an open-source font (e.g. Inter)
 * before publishing publicly on Google Play.
 */
private fun sfProFont(weight: FontWeight, opticalSize: Float): Font = Font(
    resId = R.font.sf_pro,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize)
    )
)

val IosDisplayFont: FontFamily = FontFamily(
    sfProFont(FontWeight.Light, 28f),
    sfProFont(FontWeight.Normal, 28f),
    sfProFont(FontWeight.Medium, 28f),
    sfProFont(FontWeight.SemiBold, 28f),
    sfProFont(FontWeight.Bold, 28f),
    sfProFont(FontWeight.ExtraBold, 28f),
    sfProFont(FontWeight.Black, 28f)
)

val IosSystemSansFont: FontFamily = FontFamily(
    sfProFont(FontWeight.Light, 17f),
    sfProFont(FontWeight.Normal, 17f),
    sfProFont(FontWeight.Medium, 17f),
    sfProFont(FontWeight.SemiBold, 17f),
    sfProFont(FontWeight.Bold, 17f),
    sfProFont(FontWeight.ExtraBold, 17f),
    sfProFont(FontWeight.Black, 17f)
)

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
