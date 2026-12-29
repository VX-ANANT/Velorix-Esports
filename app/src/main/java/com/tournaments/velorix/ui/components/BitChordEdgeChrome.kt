package com.tournaments.velorix.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.backdrop.Backdrop
import com.tournaments.velorix.ui.components.backdrop.drawBackdrop
import com.tournaments.velorix.ui.components.backdrop.effects.blur
import com.tournaments.velorix.ui.components.backdrop.effects.colorControls
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import kotlin.math.roundToInt
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawBehind
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Exact 1:1 BitChord `IosSwitch.kt` replica:
 * - Active track: `#22C55E` (iOS green)
 * - Inactive track: `#3F3F46` (dark gray) / `#CBD5E1` (light mode)
 * - White circular thumb with smooth spring slide + subtle drop shadow
 * - Enforces a minimum `48.dp` touch target for accessibility.
 */
@Composable
fun BitChordIosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val activeTrack = Color(0xFF22C55E)
    val inactiveTrack = if (isDark) Color(0xFF3F3F46) else Color(0xFFCBD5E1)

    val trackColorState = animateColorAsState(
        targetValue = when {
            !enabled && checked -> activeTrack.copy(alpha = 0.45f)
            !enabled -> inactiveTrack.copy(alpha = 0.45f)
            checked -> activeTrack
            else -> inactiveTrack
        },
        animationSpec = spring(dampingRatio = 0.85f, stiffness = if (reduceMotion) 1800f else 620f),
        label = "bitchord_ios_switch_track"
    )
    val travelStartPx = remember(density) { with(density) { 2.dp.toPx() } }
    val travelEndPx = remember(density) { with(density) { 22.dp.toPx() } }
    val thumbPxState = animateFloatAsState(
        targetValue = if (checked) travelEndPx else travelStartPx,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = if (reduceMotion) 1800f else 720f),
        label = "bitchord_ios_switch_thumb"
    )

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                VelorixUtils.performTactileTick(view)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(RoundedCornerShape(50))
                .drawBehind { drawRect(trackColorState.value) },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = thumbPxState.value }
                    .size(26.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.28f)
                    )
                    .clip(CircleShape)
                    .background(if (enabled) Color.White else Color.White.copy(alpha = 0.75f))
            )
        }
    }
}

/**
 * Exact 1:1 BitChord floating circular glass back button (`FrostedTopBar.kt`):
 * - `44.dp x 44.dp` visual circle with `minimumInteractiveComponentSize()` (`48.dp` target)
 * - Live frosted/liquid glass tint over blurred backdrop
 * - `1.dp` `Color.White.copy(0.18f)` specular rim highlight
 * - Crisp centered `<` chevron (`20.dp`).
 */
@Composable
fun BitChordGlassBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Back",
    testTag: String = "glass_back_button",
    useLightInk: Boolean? = null,
    hazeState: HazeState? = LocalVelorixHazeState.current,
    backdrop: Backdrop? = null
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current

    val lightGlyph = useLightInk ?: isDark
    val glyphTint = if (lightGlyph) Color.White else Color(0xFF0F172A)
    val rimColor = if (lightGlyph) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f)
    val baseFill = if (lightGlyph) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.68f)
    val solidFill = if (lightGlyph) Color(0xFF1A1B20) else Color(0xFFF1F5F9)

    val surfaceModifier = when {
        reduceBlur || disableBlend || !glassEnabled -> Modifier
            .clip(CircleShape)
            .background(solidFill)
            .bitChordSpecularRim(CircleShape, width = 1.dp)
        backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val scale = 0.5f
            val blurPx = (with(density) { 14.dp.toPx() } * scale).roundToInt().toFloat().coerceAtLeast(1f)
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    highlight = null,
                    shadow = null,
                    innerShadow = null,
                    backdropScale = scale,
                    effects = { blur(blurPx) },
                    onDrawSurface = { drawRect(color = baseFill, size = size) }
                )
                .clip(CircleShape)
                .bitChordInnerBevel(topAlpha = 0.12f, bottomAlpha = 0.24f)
                .bitChordSpecularRim(CircleShape, width = 1.dp, topLeftAlpha = 0.28f, midAlpha = 0.08f, bottomRightAlpha = 0.18f)
        }
        hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val backBg = if (lightGlyph) Color(0xFF0A0C12) else Color(0xFFF8FAFC)
            val backStyle = remember(backBg, baseFill) {
                HazeBlurStyle {
                    backgroundColor(backBg)
                    blurRadius(18.dp)
                    colorEffects(listOf(HazeColorEffect.tint(baseFill)))
                    noiseFactor(0.03f)
                }
            }
            val backHighlight = remember(lightGlyph) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (lightGlyph) 0.14f else 0.30f),
                        Color.Transparent
                    )
                )
            }
            Modifier
                .clip(CircleShape)
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = backStyle
                )
                .background(backHighlight)
                .bitChordSpecularRim(CircleShape, width = 1.dp)
        }
        else -> Modifier
            .clip(CircleShape)
            .background(baseFill)
            .border(1.dp, rimColor, CircleShape)
    }

    val pressSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .velorixPressSpringScale(pressSource, 0.92f)
            .then(surfaceModifier)
            .clickable(interactionSource = pressSource, indication = null) {
                VelorixUtils.performTactileTick(view)
                onClick()
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = contentDescription,
            tint = glyphTint,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Builds a silky 16-stop vertical fade mask:
 * - Solid `1f` alpha across `0.00f..0.35f`
 * - Smooth `EaseInOut` fade from `1f` down to `0f` across `0.35f..1.00f`
 */
private fun buildSmoothTopFadeMaskBrush(): Brush {
    val stops = Array(16) { index ->
        val fraction = index / 15f
        val alpha = if (fraction <= 0.35f) {
            1f
        } else {
            val t = ((fraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
            1f - EaseInOut.transform(t)
        }
        fraction to Color.Black.copy(alpha = alpha)
    }
    return Brush.verticalGradient(colorStops = stops)
}

/**
 * Exact BitChord `TopFadeBlur.kt` using Chris Banes Haze 2.3.0 progressive vertical gradient blur.
 *
 * Uses `HazePerformanceMode.Quality`, `expandLayerBounds = true`, `blurRadius(32.dp)`,
 * zero noise/tints, `HazeProgressive.verticalGradient(EaseInOut, 1f -> 0f)`, and a
 * 16-stop `EaseInOut` mask so scrolled text melts smoothly into glow with zero abrupt seam.
 *
 * Must ALWAYS be mounted as a DIRECT SIBLING *after* the `.hazeSource(hazeState)` container
 * inside the same parent `Box` — never nested inside the `hazeSource` container.
 */
@Composable
fun TopFadeBlur(
    hazeState: HazeState,
    pageColor: Color,
    blurRadius: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val smooth16StopMaskBrush = remember { buildSmoothTopFadeMaskBrush() }

    val blurStyle = remember(pageColor, blurRadius, smooth16StopMaskBrush) {
        HazeBlurStyle {
            backgroundColor(pageColor)
            blurRadius(blurRadius)
            noiseFactor(0f)
            colorEffects(emptyList())
            progressive(
                HazeProgressive.verticalGradient(
                    easing = EaseInOut,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            )
            mask(smooth16StopMaskBrush)
        }
    }

    Box(
        modifier = modifier
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = blurStyle,
                expandLayerBounds = true,
                performanceMode = HazePerformanceMode.Quality,
            )
    )
}

/**
 * Global wrapper driving real BitChord progressive optical top blur across all screens.
 * - Height: `statusBarTop + chromeHeight` (default `80.dp`).
 * - Slider formula: `val factor = (if (raw > 1f) raw / 100f else raw).coerceIn(0.1f, 1f)`,
 *   `blurRadius = (32f * factor).dp`.
 * - Uses shared [hazeState] (or `LocalVelorixHazeState.current`) via [TopFadeBlur] on API 31+
 *   whenever `progressiveBlur == true && !reduceDynamicBlur && enabled`.
 * - Falls back to a soft top scrim ONLY on API < 31, when Progressive Blur is OFF,
 *   or when Reduce Dynamic Blur is ON.
 */
@Composable
fun BitChordTopFadeBlur(
    modifier: Modifier = Modifier,
    chromeHeight: Dp = 80.dp,
    scrimColor: Color = MaterialTheme.colorScheme.background,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    scrollFactor: Float = 1f,
    enabled: Boolean = true
) {
    val safeScroll = scrollFactor.coerceIn(0f, 1f)
    if (!enabled || safeScroll <= 0.005f) return

    val topInset = velorixStatusBarTopPadding()
    val totalHeight = topInset + chromeHeight
    val progressiveBlurEnabled = LocalVelorixProgressiveBlur.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val rawIntensity = LocalVelorixGlassBlurIntensity.current
    val intensityFactor = (if (rawIntensity > 1f) rawIntensity / 100f else rawIntensity)
        .coerceIn(0.1f, 1f)
    val computedBlurRadius = (((32f * intensityFactor) / 4f).roundToInt() * 4)
        .coerceIn(4, 32)
        .dp

    val effectiveHazeState = hazeState ?: LocalVelorixHazeState.current
    val hazeBlurActive = progressiveBlurEnabled &&
        !reduceBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    if (hazeBlurActive && effectiveHazeState != null) {
        TopFadeBlur(
            hazeState = effectiveHazeState,
            pageColor = scrimColor,
            blurRadius = computedBlurRadius,
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
                .graphicsLayer { alpha = safeScroll }
        )
    } else if (hazeBlurActive && backdrop != null) {
        val density = LocalDensity.current
        val footFadeBrush = remember { buildSmoothTopFadeMaskBrush() }
        val scale = 0.5f
        val blurPx = (with(density) { computedBlurRadius.toPx() } * scale)
            .roundToInt().toFloat().coerceAtLeast(1f)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
                .graphicsLayer {
                    alpha = safeScroll
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(brush = footFadeBrush, blendMode = BlendMode.DstIn)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        highlight = null,
                        shadow = null,
                        innerShadow = null,
                        backdropScale = scale,
                        effects = {
                            colorControls(saturation = 1.2f)
                            blur(blurPx)
                        }
                    )
            )
        }
    } else {
        // Fallback ONLY when API < 31, Progressive Blur OFF, enabled == false, or Reduce dynamic blur ON
        val fallbackBrush = remember(scrimColor) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to scrimColor.copy(alpha = 0.72f),
                    0.50f to scrimColor.copy(alpha = 0.38f),
                    0.82f to scrimColor.copy(alpha = 0.12f),
                    1.00f to Color.Transparent
                )
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
                .graphicsLayer { alpha = safeScroll }
                .background(fallbackBrush)
        )
    }
}
