package com.tournaments.velorix.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalVelorixDarkTheme = staticCompositionLocalOf { true }

private val VelorixDarkColorScheme = darkColorScheme(
    primary = VelorixIndigo,
    onPrimary = Color.White,
    primaryContainer = VelorixIndigoDeep,
    onPrimaryContainer = VelorixIndigoBright,
    secondary = VelorixCyan,
    onSecondary = VelorixObsidian,
    secondaryContainer = Color(0xFF082F49),
    onSecondaryContainer = VelorixCyan,
    tertiary = VelorixKyantGreen,
    onTertiary = VelorixObsidian,
    background = VelorixObsidian,
    onBackground = VelorixTextPrimary,
    surface = VelorixSurface,
    onSurface = VelorixTextPrimary,
    surfaceVariant = VelorixSurfaceElevated,
    onSurfaceVariant = VelorixTextSecondary,
    outline = VelorixCardBorder,
    outlineVariant = VelorixHighlightBorder,
    error = Color(0xFFFF453A),
    onError = Color.White
)

private val VelorixLightColorScheme = lightColorScheme(
    primary = VelorixSapphire,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF003A80),
    secondary = VelorixSapphire,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F2FF),
    onSecondaryContainer = VelorixSapphire,
    tertiary = Color(0xFF34C759),
    onTertiary = Color.White,
    background = VelorixLightBg,
    onBackground = VelorixLightTextPrimary,
    surface = VelorixLightSurface,
    onSurface = VelorixLightTextPrimary,
    surfaceVariant = VelorixLightSurfaceElevated,
    onSurfaceVariant = VelorixLightTextSecondary,
    outline = VelorixLightBorder,
    outlineVariant = Color(0xFFD1D1D6),
    error = Color(0xFFFF3B30),
    onError = Color.White
)

val VelorixShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VelorixTheme(
    themeMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "SYSTEM" -> systemDark
        else -> true
    }

    CompositionLocalProvider(LocalVelorixDarkTheme provides useDark) {
        MaterialExpressiveTheme(
            colorScheme = if (useDark) VelorixDarkColorScheme else VelorixLightColorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = VelorixTypography,
            shapes = VelorixShapes,
            content = content
        )
    }
}
