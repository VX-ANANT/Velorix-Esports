package com.tournaments.velorix.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.ColorUtils
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.tournaments.velorix.R
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * YouTube-inspired tonal palette extracted dynamically from the player's active profile picture.
 * Drives the soft ambient background wash behind the Profile hero and harmoniously tints nearby
 * pills, buttons, rings, and progress accents in both Dark and Light mode.
 */
@Immutable
data class ProfileEssencePalette(
    val seed: Color,
    val ambientGlow: Color,
    val ambientMid: Color,
    val primaryPillBg: Color,
    val primaryPillContent: Color,
    val secondaryPillBg: Color,
    val secondaryPillBorder: Color,
    val avatarRing: Color,
    val accentBright: Color,
    val cardTint: Color
)

private val PRESET_AVATAR_SEEDS: Map<String, Color> = mapOf(
    "preset:0" to Color(0xFF4F6BFF),
    "preset:1" to Color(0xFF3B82F6),
    "preset:2" to Color(0xFF0EA5E9),
    "preset:3" to Color(0xFF10B981),
    "preset:4" to Color(0xFFA855F7),
    "preset:5" to Color(0xFFF43F5E),
    "preset:6" to Color(0xFFF59E0B),
    "preset:7" to Color(0xFF64748B)
)

private object ProfileSeedCache {
    private const val MAX_ENTRIES = 32
    private val cache = object : LinkedHashMap<String, Color>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color>?): Boolean =
            size > MAX_ENTRIES
    }

    fun get(key: String): Color? = synchronized(cache) { cache[key] }

    fun put(key: String, color: Color) {
        synchronized(cache) { cache[key] = color }
    }
}

private fun avatarCacheKey(avatarSelection: String?, fallbackPhotoUrl: String?): String = when {
    avatarSelection == "preset:0" -> "res_developer_pfp"
    avatarSelection == "preset:1" -> "res_velorix_logo"
    !avatarSelection.isNullOrBlank() && avatarSelection != "default" -> "sel_$avatarSelection"
    !fallbackPhotoUrl.isNullOrBlank() -> "url_$fallbackPhotoUrl"
    else -> "res_developer_pfp"
}

/**
 * Builds a balanced, accessible tonal palette from a dominant [seed] color.
 */
fun buildProfileEssencePalette(seed: Color, isDark: Boolean): ProfileEssencePalette {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.28f, 0.88f)
    val scratch = FloatArray(3)

    fun hslColor(s: Float, l: Float, a: Float = 1f): Color {
        scratch[0] = hue
        scratch[1] = s.coerceIn(0f, 1f)
        scratch[2] = l.coerceIn(0f, 1f)
        return Color(ColorUtils.HSLToColor(scratch)).copy(alpha = a)
    }

    return if (isDark) {
        val primaryBg = hslColor(s = (sat * 0.82f).coerceAtMost(0.76f), l = 0.84f)
        val primaryContent = if (primaryBg.luminance() > 0.35f) hslColor(sat * 0.6f, 0.10f) else Color.White
        ProfileEssencePalette(
            seed = seed,
            ambientGlow = hslColor(s = sat * 0.72f, l = 0.24f, a = 0.72f),
            ambientMid = hslColor(s = sat * 0.62f, l = 0.14f, a = 0.42f),
            primaryPillBg = primaryBg,
            primaryPillContent = primaryContent,
            secondaryPillBg = hslColor(s = sat * 0.55f, l = 0.20f, a = 0.62f),
            secondaryPillBorder = hslColor(s = sat * 0.65f, l = 0.68f, a = 0.28f),
            avatarRing = hslColor(s = sat, l = 0.68f, a = 0.85f),
            accentBright = hslColor(s = sat * 0.92f, l = 0.74f),
            cardTint = hslColor(s = sat * 0.42f, l = 0.13f, a = 0.94f)
        )
    } else {
        val primaryBg = hslColor(s = (sat * 0.80f).coerceAtMost(0.72f), l = 0.28f)
        ProfileEssencePalette(
            seed = seed,
            ambientGlow = hslColor(s = sat * 0.68f, l = 0.80f, a = 0.55f),
            ambientMid = hslColor(s = sat * 0.48f, l = 0.88f, a = 0.28f),
            primaryPillBg = primaryBg,
            primaryPillContent = Color.White,
            secondaryPillBg = hslColor(s = sat * 0.58f, l = 0.92f, a = 0.92f),
            secondaryPillBorder = hslColor(s = sat * 0.62f, l = 0.56f, a = 0.26f),
            avatarRing = hslColor(s = sat * 0.85f, l = 0.48f, a = 0.82f),
            accentBright = hslColor(s = sat * 0.85f, l = 0.36f),
            cardTint = Color.White
        )
    }
}

/**
 * Extracts a vivid dominant brand/essence color from a downscaled bitmap using a
 * 36-bin saturation-weighted hue histogram so dark backgrounds never hide colorful logos.
 */
private suspend fun extractVibrantSeedFromBitmap(bitmap: Bitmap): Color = withContext(Dispatchers.Default) {
    val w = bitmap.width
    val h = bitmap.height
    val total = w * h
    if (total <= 0) return@withContext VelorixRoyalBlueBright

    val pixels = IntArray(total)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    val step = (total / 1024).coerceAtLeast(1)
    val binWeight = FloatArray(36)
    val binSumR = FloatArray(36)
    val binSumG = FloatArray(36)
    val binSumB = FloatArray(36)
    val hsl = FloatArray(3)

    var totalSatWeight = 0f
    var avgR = 0f
    var avgG = 0f
    var avgB = 0f
    var sampleCount = 0

    var idx = 0
    while (idx < total) {
        val px = pixels[idx]
        val alpha = (px ushr 24) and 0xFF
        if (alpha > 140) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            avgR += r; avgG += g; avgB += b; sampleCount++

            ColorUtils.RGBToHSL(r, g, b, hsl)
            val sat = hsl[1]
            val lum = hsl[2]
            // Prioritize saturated mid-tone pixels (logos, hair, neon, outfits) over black/white bg
            if (sat > 0.16f && lum in 0.12f..0.88f) {
                val lumBoost = 1f - kotlin.math.abs(lum - 0.52f) * 1.4f
                val weight = (sat * sat) * lumBoost.coerceAtLeast(0.25f)
                val bin = ((hsl[0] / 10f).toInt()).coerceIn(0, 35)
                binWeight[bin] += weight
                binSumR[bin] += r * weight
                binSumG[bin] += g * weight
                binSumB[bin] += b * weight
                totalSatWeight += weight
            }
        }
        idx += step
    }

    if (totalSatWeight > 0.6f) {
        var bestBin = 0
        var bestScore = -1f
        for (b in 0 until 36) {
            val prev = (b + 35) % 36
            val next = (b + 1) % 36
            val score = binWeight[b] + binWeight[prev] * 0.45f + binWeight[next] * 0.45f
            if (score > bestScore) {
                bestScore = score
                bestBin = b
            }
        }
        val wt = binWeight[bestBin]
        if (wt > 0f) {
            val r = (binSumR[bestBin] / wt).toInt().coerceIn(0, 255)
            val g = (binSumG[bestBin] / wt).toInt().coerceIn(0, 255)
            val b = (binSumB[bestBin] / wt).toInt().coerceIn(0, 255)
            return@withContext Color(r, g, b)
        }
    }

    if (sampleCount > 0) {
        val mr = (avgR / sampleCount).toInt().coerceIn(0, 255)
        val mg = (avgG / sampleCount).toInt().coerceIn(0, 255)
        val mb = (avgB / sampleCount).toInt().coerceIn(0, 255)
        ColorUtils.RGBToHSL(mr, mg, mb, hsl)
        if (hsl[1] < 0.14f) return@withContext VelorixRoyalBlueBright
        return@withContext Color(mr, mg, mb)
    }
    VelorixRoyalBlueBright
}

private suspend fun loadAvatarSeedColor(
    context: Context,
    avatarSelection: String?,
    fallbackPhotoUrl: String?
): Color {
    // 1. Check curated preset avatars first (instant match)
    val presetSeed = PRESET_AVATAR_SEEDS[avatarSelection]
    if (presetSeed != null && avatarSelection != "preset:0" && avatarSelection != "preset:1") {
        return presetSeed
    }

    val cacheKey = avatarCacheKey(avatarSelection, fallbackPhotoUrl)
    ProfileSeedCache.get(cacheKey)?.let { return it }

    val model: Any = when {
        avatarSelection == "preset:0" -> R.drawable.developer_pfp
        avatarSelection == "preset:1" -> R.drawable.velorix_logo_image
        !avatarSelection.isNullOrBlank() && avatarSelection != "default" -> avatarSelection
        !fallbackPhotoUrl.isNullOrBlank() -> fallbackPhotoUrl
        else -> R.drawable.developer_pfp
    }

    val resolved = try {
        if (model is Int) {
            val bmp = withContext(Dispatchers.IO) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeResource(context.resources, model, opts)
            }
            if (bmp != null) {
                try {
                    extractVibrantSeedFromBitmap(bmp)
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            } else {
                presetSeed ?: VelorixRoyalBlueBright
            }
        } else {
            val appCtx = context.applicationContext
            val result = withContext(Dispatchers.IO) {
                val req = ImageRequest.Builder(appCtx)
                    .data(model)
                    .size(64)
                    .allowHardware(false)
                    .build()
                appCtx.imageLoader.execute(req)
            }
            if (result is SuccessResult) {
                val rawBmp = result.image.toBitmap()
                val bmp = if (rawBmp.width > 64 || rawBmp.height > 64) {
                    Bitmap.createScaledBitmap(rawBmp, 64, 64, true)
                } else {
                    rawBmp
                }
                try {
                    extractVibrantSeedFromBitmap(bmp)
                } finally {
                    if (bmp !== rawBmp && !bmp.isRecycled) bmp.recycle()
                }
            } else {
                presetSeed ?: VelorixRoyalBlueBright
            }
        }
    } catch (_: Exception) {
        presetSeed ?: VelorixRoyalBlueBright
    }

    ProfileSeedCache.put(cacheKey, resolved)
    return resolved
}

/**
 * Remembers and smoothly animates the YouTube-style [ProfileEssencePalette] derived directly
 * from the active profile picture.
 */
@Composable
fun rememberProfileEssencePalette(
    avatarSelection: String?,
    fallbackPhotoUrl: String?,
    isDark: Boolean
): ProfileEssencePalette {
    val context = LocalContext.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val cacheKey = remember(avatarSelection, fallbackPhotoUrl) {
        avatarCacheKey(avatarSelection, fallbackPhotoUrl)
    }
    var rawSeed by remember(cacheKey) {
        mutableStateOf(
            PRESET_AVATAR_SEEDS[avatarSelection]?.takeIf { avatarSelection != "preset:0" && avatarSelection != "preset:1" }
                ?: ProfileSeedCache.get(cacheKey)
                ?: PRESET_AVATAR_SEEDS[avatarSelection]
                ?: VelorixRoyalBlueBright
        )
    }

    LaunchedEffect(cacheKey) {
        rawSeed = loadAvatarSeedColor(context, avatarSelection, fallbackPhotoUrl)
    }

    val animatedSeed by animateColorAsState(
        targetValue = rawSeed,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 240),
        label = "profile_essence_seed"
    )
    return remember(animatedSeed, isDark) {
        buildProfileEssencePalette(animatedSeed, isDark)
    }
}
