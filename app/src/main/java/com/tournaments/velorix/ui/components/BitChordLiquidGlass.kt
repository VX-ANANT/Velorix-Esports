/*
 * The glass rendering itself is Kyant0/backdrop (Apache-2.0), vendored at
 * [com.tournaments.velorix.ui.components.backdrop] — see that package for the
 * upstream attribution. This file is the integration glue, adapted from
 * EchoMusicApp/Echo-Music's GlassEffectConfig/Modifier.liquidGlass
 * (GPL-3.0), cut down from Echo's full per-component/vibrancy-slider config
 * to the single on/off switch BitChord exposes in Settings. It is used by the
 * floating nav bar and, while enabled, the app-wide floating top controls.
 */
package com.tournaments.velorix.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp
import com.tournaments.velorix.ui.components.backdrop.Backdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.LayerBackdrop
import com.tournaments.velorix.ui.components.backdrop.drawBackdrop
import com.tournaments.velorix.ui.components.backdrop.effects.blur
import com.tournaments.velorix.ui.components.backdrop.effects.colorControls
import com.tournaments.velorix.ui.components.backdrop.effects.lens
import com.tournaments.velorix.ui.components.backdrop.highlight.Highlight
import com.tournaments.velorix.ui.components.backdrop.highlight.HighlightElement
import com.tournaments.velorix.ui.components.backdrop.internal.ShapeProvider
import com.tournaments.velorix.ui.components.backdrop.shadow.Shadow

import kotlin.math.roundToInt

/**
 * Exact spring used across BitChord's floating tab bar & liquid glass pill.
 */
internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/** Whether the liquid glass nav bar is turned on — aliases VeloRix's global setting. */
val LocalLiquidGlassEnabled = LocalVelorixLiquidGlassEnabled

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 * The tab bar's travelling selection pill is the one reader; see
 * [com.tournaments.velorix.ui.components.floatingtabbar.GlassSelectionPill].
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/** Apple-matched defaults (Echo's GlassEffectConfig()), fixed rather than user sliders. */
private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.4f

/**
 * Resolution fraction the glass surface records and processes its backdrop at.
 *
 * A third, which is what Echo's `glassResolutionScale` comes to at this blur
 * radius. It was briefly raised to a half while the sharp-text bug was being
 * chased — wrongly, as it turned out: the cause was a transparent backdrop, not
 * the resample (see MainActivity's `paintBackdrop`). A third is nine times fewer
 * pixels than full resolution through the colour matrix, the blur and the lens
 * shader, on as many as six surfaces at once in the middle of a fold, and the
 * blur is what hides the upscale.
 */
private const val GLASS_RESOLUTION_SCALE = 0.33f

/**
 * The blur and resolution under [AppSettings.glassPerformance]. With no lens to
 * bend what is behind it, the frost alone has to break up a page's text, so it
 * is twice the radius — and that wider blur hides a smaller recording, which
 * takes the surface from about 11% of its pixels to about 6%.
 */
private const val FROST_BLUR_RADIUS_DP = 16f
private const val FROST_RESOLUTION_SCALE = 0.5f

/**
 * The hairline along a bar's edge, and what stands in for the glass rim
 * wherever the glass itself is not drawn.
 *
 * A surface filled with the theme's own `surface` colour has no edge of its own
 * against a dark page — it is the same near-black the page is. The glass gets
 * its edge from [Highlight], and this is that edge for everything that does not.
 */
internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

/**
 * Icon and label colour for content sitting on a glass surface.
 *
 * Glass shows whatever is behind it rather than the theme's surface colour, so
 * the usual onSurface greys have nothing dependable to sit against. Pure black
 * or white off the theme's luminance is the only tint that holds against
 * arbitrary artwork, and it is what Echo's own glass nav bar uses.
 */
@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/**
 * Selected-tab indicator colour for a glass surface: white in both themes.
 *
 * In light theme that is the inverse of [glassContentColor], a bright lift
 * behind a dark glyph. In dark theme it is a faint white lift over the bar's
 * dark glass rather than a black scrim pressed into it — the selected tab is
 * raised out of the bar, as on iOS, not sunk.
 */
@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    }

/** The selected tab's pill in dark theme, a step whiter than the bar. */
private const val DARK_INDICATOR_OPACITY = 0.14f

/**
 * A lightweight visual match for liquid glass over a stable background.
 *
 * This keeps the same translucent tint, directional highlight and hairline as
 * [liquidGlass], but intentionally performs no backdrop capture, blur, lens
 * refraction or shadow rendering. When Liquid Glass is disabled or unsupported,
 * [fallbackColor] preserves the control's existing filled appearance.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val shapeProvider = remember(shape) { ShapeProvider { shape } }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = SURFACE_OPACITY) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Just the rim of liquid glass — the directional [Highlight] that catches the
 * light along a glass edge — for a control that keeps its own fill.
 *
 * Over a flat, stable page the blur and lens of [liquidGlass] would sample a
 * single colour and change nothing a reader could see; the rim is the part
 * that reads as glass. No backdrop capture, so it costs a stroke. Nothing at
 * all while Liquid Glass is off or unsupported.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Renders this composable as a liquid glass surface sampling [LocalAppBackdrop]:
 * vibrancy, blur and lens refraction, then a theme-adaptive surface tint (light
 * glass on light theme, dark on dark). Returns the receiver unchanged on devices
 * without RenderEffect support — callers should still gate on [isGlassSupported]
 * to fall back to the regular Haze treatment there.
 *
 * Under "reduce dynamic blur" the surface is filled solid instead, which is what
 * that setting promises everywhere else in the app. It is checked here rather
 * than at each call site so there is one answer to it: [MainActivity] also stops
 * recording the backdrop layer when it is on, and a surface that still tried to
 * sample would be sampling a layer nothing is drawing into.
 *
 * Under [AppSettings.glassPerformance] the lens goes and the blur frosts instead,
 * for phones that can't spare the refraction shader. The vibrancy, tint, rim and
 * shadow are the same either way.
 *
 * [shape] is restricted to [CornerBasedShape] because the backdrop's lens effect
 * throws for any other shape type.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    /** Drawn over the glass in place of the theme's default tint, when set. */
    surfaceTint: Color? = null,
): Modifier {
    if (!isGlassSupported()) return this
    val reduceDynamicBlur = LocalVelorixReduceDynamicBlur.current
    if (reduceDynamicBlur) {
        return background(MaterialTheme.colorScheme.surface, shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }
    val glassPerformance = LocalVelorixGlassPerformance.current
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val backdrop = LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = if (glassPerformance) FROST_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE
    val baseBlurRadiusDp = if (glassPerformance) FROST_BLUR_RADIUS_DP else BLUR_RADIUS_DP
    val blurRadiusDp = baseBlurRadiusDp * (0.5f + 0.7f * blurIntensity)
    val blurPx = (with(density) { blurRadiusDp.dp.toPx() } * resolutionScale).roundToInt().toFloat().coerceAtLeast(1f)
    val lensHeightPx = (with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale).roundToInt().toFloat().coerceAtLeast(1f)
    val lensAmountPx = (with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale).roundToInt().toFloat().coerceAtLeast(1f)
    val themeTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF111216)
    }
    val surfaceTintColor = if (disableBlend) {
        themeTint.copy(alpha = 0.78f)
    } else {
        surfaceTint ?: themeTint.copy(alpha = SURFACE_OPACITY)
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (!disableBlend) {
                colorControls(saturation = 1f + 0.25f * VIBRANCY)
            }
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = !disableBlend,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(color = surfaceTintColor, size = size)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}

/**
 * Exact same real Kyant0/backdrop refraction engine as [liquidGlass] (vibrancy, blur,
 * API 33+ AGSL lens refraction + chromatic aberration, directional [Highlight.Default] rim,
 * and optional [Shadow]), parameterized on an explicit [backdrop] so pills, buttons, and bars
 * inside tournament cards and the Tournament Details screen refract the live artwork behind
 * them with zero self-recording feedback loops.
 */
@Composable
fun Modifier.surfaceLiquidGlass(
    backdrop: Backdrop?,
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    blurRadiusDp: Float = 7f,
    lensHeightDp: Float = 14f,
    lensAmountDp: Float = 16f,
    resolutionScale: Float = 0.5f,
    includeShadow: Boolean = false,
    accentRimColor: Color? = null,
): Modifier {
    val reduceDynamicBlur = LocalVelorixReduceDynamicBlur.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val themeTint = if (isDark) Color(0xFF111216) else Color(0xFFFAFAFA)
    val fallbackFill = surfaceTint ?: themeTint.copy(alpha = 0.52f)

    if (reduceDynamicBlur) {
        return background(if (isDark) Color(0xFF16181F) else themeTint, shape)
            .border(GLASS_EDGE_WIDTH, accentRimColor ?: GLASS_EDGE_COLOR, shape)
    }

    if (!isGlassSupported() || !glassEnabled || backdrop == null) {
        val shapeProvider = remember(shape) { ShapeProvider { shape } }
        return clip(shape)
            .background(fallbackFill, shape)
            .then(
                if (isGlassSupported()) {
                    HighlightElement(
                        shapeProvider = shapeProvider,
                        highlight = { Highlight.Default },
                    )
                } else {
                    Modifier
                }
            )
            .border(
                width = if (accentRimColor != null) 0.75.dp else GLASS_EDGE_WIDTH,
                color = accentRimColor ?: GLASS_EDGE_COLOR,
                shape = shape
            )
    }

    val glassPerformance = LocalVelorixGlassPerformance.current
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val density = LocalDensity.current
    val effectiveScale = if (glassPerformance) 0.5f else resolutionScale
    val baseBlur = if (glassPerformance) blurRadiusDp.coerceAtLeast(10f) else blurRadiusDp
    val finalBlurDp = baseBlur * (0.65f + 0.6f * blurIntensity)
    val blurPx = (with(density) { finalBlurDp.dp.toPx() } * effectiveScale).roundToInt().toFloat().coerceAtLeast(1f)
    val lensHeightPx = (with(density) { lensHeightDp.dp.toPx() } * effectiveScale).roundToInt().toFloat().coerceAtLeast(1f)
    val lensAmountPx = (with(density) { lensAmountDp.dp.toPx() } * effectiveScale).roundToInt().toFloat().coerceAtLeast(1f)
    val finalTint = if (disableBlend) {
        themeTint.copy(alpha = 0.78f)
    } else {
        surfaceTint ?: themeTint.copy(alpha = 0.34f)
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (!disableBlend) {
                colorControls(saturation = 1f + 0.25f * VIBRANCY)
            }
            blur(blurPx)
            if (!glassPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = !disableBlend,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = if (includeShadow) { { Shadow.Default } } else null,
        onDrawSurface = {
            drawRect(color = finalTint, size = size)
        },
        backdropScale = effectiveScale,
    ).then(
        if (accentRimColor != null) {
            Modifier.border(0.75.dp, accentRimColor, shape)
        } else {
            Modifier
        }
    )
}

/**
 * Lightweight directional-highlight glass surface for controls/tiles sitting over stable
 * dark panels (slot chips, secondary actions, section pills). Uses BitChord's real
 * [HighlightElement] specular rim with a translucent glass fill — zero flat AI-slop borders.
 */
@Composable
fun Modifier.glassControlSurface(
    shape: CornerBasedShape,
    tint: Color = Color.White.copy(alpha = 0.06f),
    accentBorder: Color? = null,
): Modifier {
    val reduceDynamicBlur = LocalVelorixReduceDynamicBlur.current
    val useRim = isGlassSupported() && LocalVelorixLiquidGlassEnabled.current && !reduceDynamicBlur
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return clip(shape)
        .background(if (reduceDynamicBlur) Color(0xFF1A1C24) else tint, shape)
        .then(
            if (useRim) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            }
        )
        .then(
            if (accentBorder != null) {
                Modifier.border(0.75.dp, accentBorder, shape)
            } else if (!useRim) {
                Modifier.border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
            } else {
                Modifier
            }
        )
}

