package com.tournaments.velorix.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.tournaments.velorix.R
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentArtworkResolver
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Stable
data class TournamentThemeTokens(
    val bgBase: Color,
    val bgDeep: Color,
    val panelSurface: Color,
    val accentTint: Color = VelorixArenaAccents.TealAccent,
    val panelBorder: Color = Color.White.copy(alpha = 0.12f),
    val isLoaded: Boolean = false,
    val isLight: Boolean = false,
    val textPrimary: Color = Color.White,
    val textSecondary: Color = Color.White.copy(alpha = 0.68f),
    val chipBg: Color = Color.White.copy(alpha = 0.08f),
    val dividerColor: Color = Color.White.copy(alpha = 0.08f)
)

object VelorixArenaAccents {
    val Gold = Color(0xFFF5B82E)
    val Emerald = Color(0xFF10B981)
    val Cyan = Color(0xFF00A8C6)
    val TealAccent = Color(0xFF4CC9D6)
    val SkyBlue = Color(0xFF38BDF8)
    val Indigo = Color(0xFF6366F1)
    val FallbackBase = Color(0xFF0E1214)
    val PanelBackdrop = Color(0xFF0A0D0E)
}

private data class ExtractedArenaColors(
    val bgBase: Color,
    val accentTint: Color
)

private object TournamentPaletteCache {
    private const val MAX_ENTRIES = 64
    private val cache = object : LinkedHashMap<String, ExtractedArenaColors>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ExtractedArenaColors>?): Boolean =
            size > MAX_ENTRIES
    }

    fun get(key: String): ExtractedArenaColors? = synchronized(cache) { cache[key] }

    fun put(key: String, colors: ExtractedArenaColors) {
        synchronized(cache) { cache[key] = colors }
    }
}

/**
 * Extracts a WCAG dark-clamped primary surface color and harmonious accent tint from a
 * tournament banner Bitmap on [Dispatchers.Default]:
 * - Surface priority: darkVibrantSwatch -> darkMutedSwatch -> dominantSwatch -> FallbackBase
 * - Accent priority: vibrantSwatch -> lightVibrantSwatch -> mutedSwatch -> TealAccent
 */
suspend fun extractClampedBgBaseFromBitmap(bitmap: Bitmap): Color =
    extractArenaColorsFromBitmap(bitmap).bgBase

private suspend fun extractArenaColorsFromBitmap(bitmap: Bitmap): ExtractedArenaColors =
    withContext(Dispatchers.Default) {
        val safeBitmap = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        } ?: return@withContext ExtractedArenaColors(
            bgBase = VelorixArenaAccents.FallbackBase,
            accentTint = VelorixArenaAccents.TealAccent
        )

        try {
            val palette = Palette.from(safeBitmap)
                .resizeBitmapArea(64 * 64)
                .maximumColorCount(16)
                .generate()
            val rawBgRgb = palette.darkVibrantSwatch?.rgb
                ?: palette.darkMutedSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: VelorixArenaAccents.FallbackBase.toArgb()

            val rawAccentRgb = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.mutedSwatch?.rgb
                ?: VelorixArenaAccents.TealAccent.toArgb()

            ExtractedArenaColors(
                bgBase = clampToArenaDarkSurface(rawBgRgb),
                accentTint = clampToArenaAccentTint(rawAccentRgb)
            )
        } finally {
            if (safeBitmap !== bitmap && !safeBitmap.isRecycled) {
                safeBitmap.recycle()
            }
        }
    }

internal fun clampToArenaDarkSurface(argb: Int): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[1] = hsl[1].coerceIn(0.22f, 0.52f)
    hsl[2] = hsl[2].coerceIn(0.09f, 0.17f)
    return Color(ColorUtils.HSLToColor(hsl))
}

internal fun clampToArenaAccentTint(argb: Int): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[1] = hsl[1].coerceIn(0.45f, 0.78f)
    hsl[2] = hsl[2].coerceIn(0.52f, 0.68f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun paletteCacheKeyFor(url: String, game: String): String = when {
    url.isEmpty() -> "fallback_res_${R.drawable.img_mobile_hero_community}_$game"
    url.startsWith("data:image/", ignoreCase = true) -> "data_${url.length}_${url.hashCode()}"
    else -> url
}

private suspend fun resolveTournamentColors(
    context: Context,
    tournament: Tournament
): ExtractedArenaColors {
    val url = TournamentArtworkResolver.normalizeArtworkUrl(tournament.bannerUrl)
    val cacheKey = paletteCacheKeyFor(url, tournament.game)
    TournamentPaletteCache.get(cacheKey)?.let { return it }

    val extracted = withContext(Dispatchers.IO) {
        val model = TournamentArtworkResolver.toCoilImageModel(url)
        if (model != null) {
            val request = ImageRequest.Builder(context.applicationContext)
                .data(model)
                .allowHardware(false)
                .size(128)
                .scale(Scale.FIT)
                .build()
            val result = context.applicationContext.imageLoader.execute(request)
            val bmp = (result as? SuccessResult)?.image?.toBitmap()
            if (bmp != null) {
                return@withContext extractArenaColorsFromBitmap(bmp)
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        val localBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_mobile_hero_community, opts)
        if (localBmp != null) {
            try {
                extractArenaColorsFromBitmap(localBmp)
            } finally {
                if (!localBmp.isRecycled) localBmp.recycle()
            }
        } else {
            ExtractedArenaColors(
                bgBase = VelorixArenaAccents.FallbackBase,
                accentTint = VelorixArenaAccents.TealAccent
            )
        }
    }

    TournamentPaletteCache.put(cacheKey, extracted)
    return extracted
}

/**
 * Provides smooth animated dynamic color tokens derived from the tournament thumbnail Bitmap.
 */
@Composable
fun rememberTournamentThemeTokens(tournament: Tournament): TournamentThemeTokens {
    val context = LocalContext.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val cacheKey = remember(tournament.bannerUrl, tournament.game) {
        paletteCacheKeyFor(TournamentArtworkResolver.normalizeArtworkUrl(tournament.bannerUrl), tournament.game)
    }

    var targetColors by remember(cacheKey) {
        mutableStateOf(
            TournamentPaletteCache.get(cacheKey) ?: ExtractedArenaColors(
                bgBase = VelorixArenaAccents.FallbackBase,
                accentTint = VelorixArenaAccents.TealAccent
            )
        )
    }
    var isLoaded by remember(cacheKey) {
        mutableStateOf(TournamentPaletteCache.get(cacheKey) != null)
    }

    LaunchedEffect(cacheKey) {
        if (!isLoaded) {
            targetColors = resolveTournamentColors(context, tournament)
            isLoaded = true
        }
    }

    val rawBg = remember(targetColors.bgBase, isDark) {
        if (isDark) {
            targetColors.bgBase
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(targetColors.bgBase.toArgb(), hsl)
            hsl[1] = hsl[1].coerceIn(0.14f, 0.36f)
            hsl[2] = 0.96f
            Color(ColorUtils.HSLToColor(hsl))
        }
    }
    val rawAccent = remember(targetColors.accentTint, isDark) {
        if (isDark) {
            targetColors.accentTint
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(targetColors.accentTint.toArgb(), hsl)
            hsl[1] = hsl[1].coerceIn(0.50f, 0.85f)
            hsl[2] = hsl[2].coerceIn(0.32f, 0.44f)
            Color(ColorUtils.HSLToColor(hsl))
        }
    }
    val rawDeep = remember(rawBg, isDark) {
        if (isDark) {
            Color(
                red = rawBg.red * 0.56f,
                green = rawBg.green * 0.56f,
                blue = rawBg.blue * 0.56f,
                alpha = 1f
            )
        } else {
            Color(
                red = (rawBg.red * 0.96f).coerceIn(0f, 1f),
                green = (rawBg.green * 0.96f).coerceIn(0f, 1f),
                blue = (rawBg.blue * 0.97f).coerceIn(0f, 1f),
                alpha = 1f
            )
        }
    }
    val rawPanel = remember(rawBg, isDark) {
        if (isDark) {
            rawBg.copy(alpha = 0.72f).compositeOver(VelorixArenaAccents.PanelBackdrop)
        } else {
            Color.White.copy(alpha = 0.94f)
        }
    }

    val colorSpec = remember(reduceMotion) { tween<Color>(durationMillis = if (reduceMotion) 0 else 220) }
    val animatedBgBase by animateColorAsState(
        targetValue = rawBg,
        animationSpec = colorSpec,
        label = "arena_bg_base"
    )
    val animatedAccent by animateColorAsState(
        targetValue = rawAccent,
        animationSpec = colorSpec,
        label = "arena_accent_tint"
    )
    val animatedBgDeep by animateColorAsState(
        targetValue = rawDeep,
        animationSpec = colorSpec,
        label = "arena_bg_deep"
    )
    val animatedPanel by animateColorAsState(
        targetValue = rawPanel,
        animationSpec = colorSpec,
        label = "arena_panel_surface"
    )

    return TournamentThemeTokens(
        bgBase = animatedBgBase,
        bgDeep = animatedBgDeep,
        panelSurface = animatedPanel,
        accentTint = animatedAccent,
        panelBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
        isLoaded = isLoaded,
        isLight = !isDark,
        textPrimary = if (isDark) Color.White else Color(0xFF0F172A),
        textSecondary = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF475569),
        chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.055f),
        dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    )
}

/**
 * Multi-stop Cover / Uncover Gradient Divider:
 * - 0.00f -> Black(0.35f)
 * - 0.35f -> Transparent
 * - 0.70f -> bgBase(0.75f)
 * - 1.00f -> bgBase
 */
fun coverUncoverGradientBrush(bgBase: Color): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color.Black.copy(alpha = 0.35f),
        0.35f to Color.Transparent,
        0.70f to bgBase.copy(alpha = 0.75f),
        1.00f to bgBase
    )
)
