package com.tournaments.velorix.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.tournaments.velorix.ui.motion.VeloRixMotion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tournaments.velorix.R
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixEmerald
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.launch
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Root optical Haze state provider shared by the floating Liquid Glass dock
 * and all BitChord frosted glass popups.
 */
val LocalVelorixHazeState = compositionLocalOf<HazeState?> { null }

/** Global toggle for optical Liquid Glass rendering (default enabled on API 31+). */
val LocalVelorixLiquidGlassEnabled = compositionLocalOf { true }

/** Global toggle for frosted performance mode (wider blur, lower shader cost). */
val LocalVelorixGlassPerformance = compositionLocalOf { false }

/** Global accessibility toggle to replace live blur with crisp solid surfaces + glass hairline. */
val LocalVelorixReduceDynamicBlur = compositionLocalOf { false }

/** Normalized backdrop blur intensity (0.0f..1.0f, default 1f) driven by Liquid Glass settings. */
val LocalVelorixGlassBlurIntensity = compositionLocalOf { 1f }

/** Global toggle to freeze drifting ambient gradients and heavy motion across the app. */
val LocalVelorixReduceAnimation = compositionLocalOf { false }

/** Global toggle to disable artwork-tinted blend effects in favor of plain white icons/menus. */
val LocalVelorixDisableBlendEffects = compositionLocalOf { false }

/** Global toggle enabling BitChord's progressive TopFadeBlur chrome mask. */
val LocalVelorixProgressiveBlur = compositionLocalOf { true }

fun isVelorixGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

internal val VELORIX_GLASS_EDGE_WIDTH = 0.75.dp
internal val VELORIX_GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.14f)
private const val VELORIX_SURFACE_OPACITY = 0.42f
private const val VELORIX_DARK_INDICATOR_OPACITY = 0.16f

/** High-contrast adaptive foreground color for content sitting over optical glass. */
@Composable
fun velorixGlassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/** Adaptive lifted selection pill color over an optical glass bar. */
@Composable
fun velorixGlassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.54f)
    } else {
        Color.White.copy(alpha = VELORIX_DARK_INDICATOR_OPACITY)
    }

/**
 * Directional light-catching specular rim highlight for Liquid Glass controls and pills.
 */
fun Modifier.velorixLiquidGlassRim(
    shape: Shape,
    strokeWidth: Dp = 1.dp,
    topAlpha: Float = 0.42f,
    bottomAlpha: Float = 0.24f
): Modifier = composed {
    val isDark = LocalVelorixDarkTheme.current
    val rimBrush = remember(isDark, topAlpha, bottomAlpha) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topAlpha),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.04f),
                    Color.White.copy(alpha = bottomAlpha)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.35f),
                    Color(0xFF94A3B8).copy(alpha = 0.28f)
                )
            )
        }
    }
    this.border(strokeWidth, rimBrush, shape)
}

/**
 * Lightweight liquid-glass appearance over stable backgrounds without backdrop capture cost.
 */
@Composable
fun Modifier.velorixLightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color
): Modifier {
    val useGlass = LocalVelorixLiquidGlassEnabled.current &&
        isVelorixGlassSupported() &&
        !LocalVelorixReduceDynamicBlur.current
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val glassTint = if (isLight) Color(0xFFFAFAFA) else Color(0xFF12141C)

    return this
        .clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = VELORIX_SURFACE_OPACITY) else fallbackColor,
            shape = shape
        )
        .then(
            if (useGlass) {
                Modifier.velorixLiquidGlassRim(shape = shape, strokeWidth = VELORIX_GLASS_EDGE_WIDTH)
            } else {
                Modifier.border(VELORIX_GLASS_EDGE_WIDTH, VELORIX_GLASS_EDGE_COLOR, shape)
            }
        )
}

/**
 * Applies genuine real-time optical Liquid Glass via Apache-2.0 Chris Banes Haze GPU backdrop blur,
 * adaptive vibrancy tint, internal optical lens sheen, and directional specular rim highlight.
 */
fun Modifier.velorixKyantLiquidGlass(
    shape: Shape,
    blurRadius: Dp = 12.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 26.dp,
    surfaceTint: Color = Color(0x780B0D14),
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val hazeState = LocalVelorixHazeState.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current
    val glassPerformance = LocalVelorixGlassPerformance.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f

    if (reduceBlur || !glassEnabled) {
        return@composed this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), shape)
            .border(VELORIX_GLASS_EDGE_WIDTH, VELORIX_GLASS_EDGE_COLOR, shape)
    }

    val scaledBlur = blurRadius * (0.35f + 1.15f * blurIntensity)
    val effectiveBlur = (if (glassPerformance) (scaledBlur * 1.45f).coerceAtLeast(14.dp) else scaledBlur)
        .value.roundToInt().coerceAtLeast(2).dp
    val effectiveBorder = borderBrush ?: remember(isLight) {
        Brush.linearGradient(
            colors = if (isLight) {
                listOf(Color.White.copy(alpha = 0.92f), Color(0xFFCBD5E1).copy(alpha = 0.45f), Color.White.copy(alpha = 0.72f))
            } else {
                listOf(
                    Color.White.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.24f)
                )
            }
        )
    }
    val lensSheen = remember(isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.28f else 0.13f),
                Color.Transparent,
                Color.White.copy(alpha = if (isLight) 0.14f else 0.05f)
            )
        )
    }
    val backdropBase = if (isLight) Color(0xFFF6F7FB) else Color(0xFF06070B)

    if (hazeState != null) {
        val noise = if (glassPerformance) 0.025f else 0.05f
        val glassStyle = remember(backdropBase, effectiveBlur, surfaceTint, noise) {
            HazeBlurStyle {
                backgroundColor(backdropBase)
                blurRadius(effectiveBlur)
                colorEffects(listOf(HazeColorEffect.tint(surfaceTint)))
                noiseFactor(noise)
            }
        }
        this
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .background(lensSheen)
            .border(borderWidth, effectiveBorder, shape)
    } else {
        this
            .clip(shape)
            .background(surfaceTint.copy(alpha = 0.90f))
            .background(lensSheen)
            .border(borderWidth, effectiveBorder, shape)
    }
}

/**
 * Applies genuine Chris Banes Haze frosted blur over the live screen content behind it.
 */
fun Modifier.velorixHazeFrostedSurface(
    shape: Shape = ContinuousCornerShape(
        androidx.compose.foundation.shape.CornerSize(28.dp),
        androidx.compose.foundation.shape.CornerSize(28.dp),
        androidx.compose.foundation.shape.CornerSize(28.dp),
        androidx.compose.foundation.shape.CornerSize(28.dp)
    ),
    blurRadius: Dp = 26.dp,
    tintColor: Color = Color(0xC814161D),
    borderColor: Color = Color.White.copy(alpha = 0.14f)
): Modifier = composed {
    val hazeState = LocalVelorixHazeState.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val topAlpha = if (reduceBlur) 0.96f else tintColor.alpha.coerceIn(0.72f, 0.92f)
    val bottomAlpha = if (reduceBlur) 0.96f else (topAlpha * 0.90f).coerceAtLeast(0.68f)
    val sheen = remember(isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.24f else 0.10f),
                Color.Transparent,
                Color.White.copy(alpha = if (isLight) 0.10f else 0.04f)
            )
        )
    }
    if (!reduceBlur && hazeState != null) {
        val bg = if (isLight) Color(0xFFF6F7FB) else Color(0xFF0A0C12)
        val effRadius = (blurRadius * (0.5f + 0.7f * blurIntensity))
            .value.roundToInt().coerceAtLeast(2).dp
        val effTint = tintColor.copy(alpha = topAlpha)
        val frostedStyle = remember(bg, effRadius, effTint) {
            HazeBlurStyle {
                backgroundColor(bg)
                blurRadius(effRadius)
                colorEffects(listOf(HazeColorEffect.tint(effTint)))
                noiseFactor(0.04f)
            }
        }
        this
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = frostedStyle
            )
            .background(sheen)
            .border(1.dp, borderColor, shape)
    } else {
        val fallbackFill = remember(tintColor, topAlpha, bottomAlpha) {
            Brush.verticalGradient(
                colors = listOf(
                    tintColor.copy(alpha = topAlpha),
                    tintColor.copy(alpha = bottomAlpha)
                )
            )
        }
        this
            .clip(shape)
            .background(fallbackFill)
            .background(sheen)
            .border(1.dp, borderColor, shape)
    }
}

/**
 * BitChord-style Pure AMOLED Black Frosted Glass Modal Overlay:
 * - Hosted inside its own Dialog window so it ALWAYS floats cleanly above the
 *   floating Liquid Glass bottom dock, LiveMatchMiniPlayerBar, and Wallet cards.
 * - Uses native Android 12+ (`FLAG_BLUR_BEHIND`) backdrop blur with a lighter dim scrim
 *   so the blurred underlying screen subtly glows through the 91%-opaque pure AMOLED black
 *   popup card (9% transparency), paired with BitChord spring scale + lift + unblur motion.
 */
@Composable
fun velorixModalInk(): Color = if (LocalVelorixDarkTheme.current) Color.White else Color(0xFF0F172A)

@Composable
fun velorixModalMuted(): Color = if (LocalVelorixDarkTheme.current) Color(0xFF94A3B8) else Color(0xFF64748B)

@Composable
fun velorixModalTile(): Color = if (LocalVelorixDarkTheme.current) Color(0xFF141720) else Color(0xFFF2F2F7)

@Composable
fun velorixModalBorder(): Color =
    if (LocalVelorixDarkTheme.current) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.09f)

@Composable
fun velorixModalCtaBg(): Color = if (LocalVelorixDarkTheme.current) Color.White else Color(0xFF0F172A)

@Composable
fun velorixModalCtaInk(): Color = if (LocalVelorixDarkTheme.current) Color(0xFF09090B) else Color.White

@Composable
fun velorixModalHairline(): Color =
    if (LocalVelorixDarkTheme.current) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

val VelorixModalContentPadding = 18.dp
val VelorixModalContainer = ConcentricContainer(outerRadius = 28.dp, borderWidth = 1.dp)

@Composable
fun VelorixBitChordModalOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    dismissOnScrimClick: Boolean = true,
    fillVerticalSheet: Boolean = false,
    showHandle: Boolean = false,
    accentBorderColor: Color? = null,
    windowAlpha: Float = 0.91f,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val allowMotionBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    var keepMounted by remember { mutableStateOf(visible) }
    val modalScale = remember { Animatable(if (visible) 1f else 0.90f) }
    val modalAlpha = remember { Animatable(if (visible) 1f else 0f) }
    val modalOffsetY = remember { Animatable(if (visible) 0f else 18f) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            keepMounted = visible
            modalScale.snapTo(if (visible) 1f else 0.90f)
            modalAlpha.snapTo(if (visible) 1f else 0f)
            modalOffsetY.snapTo(if (visible) 0f else 18f)
            return@LaunchedEffect
        }
        val spatialSpring = VeloRixMotion.defaultSpatial<Float>(reduceMotion = false)
        val fastSpatialSpring = VeloRixMotion.fastSpatial<Float>(reduceMotion = false)
        val effectsSpring = VeloRixMotion.fastEffects<Float>()
        if (visible) {
            keepMounted = true
            modalScale.snapTo(0.90f)
            modalAlpha.snapTo(0f)
            modalOffsetY.snapTo(18f)
            launch {
                modalScale.animateTo(1f, spatialSpring)
            }
            launch {
                modalOffsetY.animateTo(0f, spatialSpring)
            }
            modalAlpha.animateTo(1f, effectsSpring)
        } else if (keepMounted) {
            launch {
                modalScale.animateTo(0.94f, fastSpatialSpring)
            }
            launch {
                modalOffsetY.animateTo(12f, fastSpatialSpring)
            }
            modalAlpha.animateTo(0f, effectsSpring)
            keepMounted = false
        }
    }

    if (!keepMounted) return

    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur, blurIntensity) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (36 + (38 * blurIntensity)).toInt()
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = radiusPx
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }

        val isDark = LocalVelorixDarkTheme.current
        // Lighter dim scrim so the blurred screen visibly breathes around and softly through the frosted popup card
        val scrimBaseAlpha = when {
            isDark && reduceBlur -> 0.74f
            isDark -> 0.36f
            reduceBlur -> 0.42f
            else -> 0.22f
        }
        val effectiveWindowAlpha = if (reduceBlur) 0.96f else windowAlpha.coerceIn(0.88f, 0.95f)
        val cardBaseColor = if (isDark) Color.Black else Color(0xFFFDFDFF)
        val blurEffects = remember(allowMotionBlur, density) {
            if (allowMotionBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val maxR = (8f * density).roundToInt().coerceIn(1, 20)
                Array(maxR + 1) { r ->
                    if (r <= 0) null
                    else AndroidRenderEffect.createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            } else {
                emptyArray()
            }
        }
        val sheenBrush = remember(isDark, reduceBlur) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (!isDark) 0.28f else if (reduceBlur) 0.02f else 0.045f),
                    Color.Transparent,
                    Color.Transparent
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = scrimBaseAlpha * modalAlpha.value.coerceIn(0f, 1f)))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (dismissOnScrimClick) onDismiss()
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = if (fillVerticalSheet) 14.dp else 18.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = remember {
                ContinuousCornerShape(
                    androidx.compose.foundation.shape.CornerSize(28.dp),
                    androidx.compose.foundation.shape.CornerSize(28.dp),
                    androidx.compose.foundation.shape.CornerSize(28.dp),
                    androidx.compose.foundation.shape.CornerSize(28.dp)
                )
            }
            val borderBrush = remember(accentBorderColor, isDark) {
                if (accentBorderColor != null) {
                    Brush.verticalGradient(
                        listOf(
                            accentBorderColor.copy(alpha = if (isDark) 0.50f else 0.42f),
                            accentBorderColor.copy(alpha = if (isDark) 0.18f else 0.14f),
                            accentBorderColor.copy(alpha = if (isDark) 0.34f else 0.28f)
                        )
                    )
                } else if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.10f)
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .then(if (fillVerticalSheet) Modifier.fillMaxHeight(0.94f) else Modifier)
                    .graphicsLayer {
                        val p = modalAlpha.value.coerceIn(0f, 1f)
                        val inv = 1f - p
                        transformOrigin = TransformOrigin.Center
                        scaleX = modalScale.value
                        scaleY = modalScale.value
                        translationY = modalOffsetY.value * density
                        alpha = p
                        if (allowMotionBlur && blurEffects.isNotEmpty()) {
                            val idx = (inv * (blurEffects.size - 1)).roundToInt().coerceIn(0, blurEffects.lastIndex)
                            renderEffect = blurEffects[idx]
                        } else {
                            renderEffect = null
                        }
                    }
                    .shadow(
                        elevation = if (isDark) 28.dp else 22.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.22f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.22f)
                    )
                    .clip(shape)
                    .background(cardBaseColor.copy(alpha = effectiveWindowAlpha))
                    .background(sheenBrush)
                    .border(
                        width = 1.dp,
                        brush = borderBrush,
                        shape = shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click inside card */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (showHandle) 12.dp else 18.dp,
                            bottom = 18.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showHandle) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.22f)
                                    else Color.Black.copy(alpha = 0.16f)
                                )
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    CompositionLocalProvider(
                        LocalContentColor provides if (isDark) Color.White else Color(0xFF0F172A)
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * Dialog-hosted BitChord Pure AMOLED Black Frosted Glass Card for global dialogs invoked from MainActivity.
 */
@Composable
fun VelorixBitChordDialog(
    onDismiss: () -> Unit,
    dismissOnBackAndClick: Boolean = true,
    fillHeightFraction: Float? = null,
    accentBorderColor: Color? = null,
    windowAlpha: Float = 0.91f,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val allowMotionBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val enterProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val enterScale = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            enterProgress.snapTo(1f)
            enterScale.snapTo(1f)
        } else {
            launch { enterScale.animateTo(1f, VeloRixMotion.defaultSpatial(reduceMotion = false)) }
            enterProgress.animateTo(1f, VeloRixMotion.fastEffects())
        }
    }

    Dialog(
        onDismissRequest = { if (dismissOnBackAndClick) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackAndClick,
            dismissOnClickOutside = dismissOnBackAndClick,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur, blurIntensity) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (36 + (38 * blurIntensity)).toInt()
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = radiusPx
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }

        val scrimBaseAlpha = if (isDark) {
            if (reduceBlur) 0.74f else 0.36f
        } else {
            if (reduceBlur) 0.42f else 0.24f
        }
        val effectiveWindowAlpha = if (isDark) {
            if (reduceBlur) 0.96f else windowAlpha.coerceIn(0.88f, 0.95f)
        } else {
            if (reduceBlur) 0.98f else windowAlpha.coerceIn(0.92f, 0.97f)
        }
        val cardBaseColor = if (isDark) {
            Color.Black.copy(alpha = effectiveWindowAlpha)
        } else {
            Color(0xFFFDFDFF).copy(alpha = effectiveWindowAlpha)
        }
        val dialogSheenBrush = remember(isDark, reduceBlur) {
            Brush.verticalGradient(
                colors = listOf(
                    if (isDark) {
                        Color.White.copy(alpha = if (reduceBlur) 0.02f else 0.045f)
                    } else {
                        Color.White.copy(alpha = if (reduceBlur) 0.35f else 0.65f)
                    },
                    Color.Transparent,
                    Color.Transparent
                )
            )
        }
        val blurEffects = remember(allowMotionBlur, density) {
            if (allowMotionBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val maxR = (8f * density).roundToInt().coerceIn(1, 20)
                Array(maxR + 1) { r ->
                    if (r <= 0) null
                    else AndroidRenderEffect.createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            } else {
                emptyArray()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = scrimBaseAlpha * enterProgress.value.coerceIn(0f, 1f)))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (dismissOnBackAndClick) onDismiss() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = remember { ContinuousCornerShape(28.dp) }
            val borderBrush = remember(accentBorderColor, isDark) {
                if (accentBorderColor != null) {
                    Brush.verticalGradient(
                        listOf(
                            accentBorderColor.copy(alpha = 0.50f),
                            accentBorderColor.copy(alpha = 0.18f),
                            accentBorderColor.copy(alpha = 0.34f)
                        )
                    )
                } else if (isDark) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.08f)
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .then(if (fillHeightFraction != null) Modifier.fillMaxHeight(fillHeightFraction) else Modifier)
                    .graphicsLayer {
                        val p = enterProgress.value.coerceIn(0f, 1f)
                        val inv = 1f - p
                        transformOrigin = TransformOrigin.Center
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                        translationY = inv * 16f * density
                        alpha = p
                        if (allowMotionBlur && blurEffects.isNotEmpty()) {
                            val idx = (inv * (blurEffects.size - 1)).roundToInt().coerceIn(0, blurEffects.lastIndex)
                            renderEffect = blurEffects[idx]
                        } else {
                            renderEffect = null
                        }
                    }
                    .shadow(
                        elevation = 28.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.72f else 0.22f)
                    )
                    .clip(shape)
                    .background(cardBaseColor)
                    .background(dialogSheenBrush)
                    .border(
                        width = 1.dp,
                        brush = borderBrush,
                        shape = shape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* absorb */ }
            ) {
                CompositionLocalProvider(LocalContentColor provides velorixModalInk()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f)
                                )
                        )
                        Spacer(Modifier.height(14.dp))
                        content()
                    }
                }
            }
        }
    }
}

private val LIQUID_SWITCH_TRACK_W = 62.dp
private val LIQUID_SWITCH_TRACK_H = 28.dp
private val LIQUID_SWITCH_REST_W = 38.dp
private val LIQUID_SWITCH_REST_H = 24.dp
private val LIQUID_SWITCH_GLASS_W = 50.dp
private val LIQUID_SWITCH_GLASS_H = 34.dp
private val LIQUID_SWITCH_REST_PAD = 2.dp
private val LIQUID_SWITCH_REST_TRAVEL = 20.dp // 62 - 38 - 4

/**
 * Optical Liquid Glass Toggle Switch (exact 62x28dp track, 38x24dp resting white pill that
 * expands into an overhanging 50x34dp clear glass lens with green caustic refraction while
 * held, dragged, or during a 300ms spring toggle pulse).
 */
@Composable
fun VelorixLiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = Color(0xFF32D74B)
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val hazeState = LocalVelorixHazeState.current

    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val currentEnabled by rememberUpdatedState(enabled)

    var holding by remember { mutableStateOf(false) }
    var pulsing by remember { mutableStateOf(false) }
    var pulseToken by remember { mutableIntStateOf(0) }
    var dragRatio by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(pulseToken) {
        if (pulseToken > 0) {
            pulsing = true
            delay(300L)
            pulsing = false
        }
    }

    val targetRatio = dragRatio ?: if (checked) 1f else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = if (dragRatio != null) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1800f)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 380f)
        },
        label = "liquid_switch_ratio"
    )

    val visualOn = dragRatio?.let { it >= 0.5f } ?: checked
    val glassActive = holding || pulsing

    val trackColor by animateColorAsState(
        targetValue = when {
            visualOn -> activeColor
            isDark -> Color(0xFF2B2E38)
            else -> Color(0xFFD4D8E2)
        },
        animationSpec = tween(durationMillis = 250),
        label = "liquid_switch_track"
    )
    val thumbW by animateDpAsState(
        targetValue = if (glassActive) LIQUID_SWITCH_GLASS_W else LIQUID_SWITCH_REST_W,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 420f),
        label = "liquid_switch_thumb_w"
    )
    val thumbH by animateDpAsState(
        targetValue = if (glassActive) LIQUID_SWITCH_GLASS_H else LIQUID_SWITCH_REST_H,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 420f),
        label = "liquid_switch_thumb_h"
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (glassActive) 0.08f else 1f,
        animationSpec = tween(durationMillis = if (glassActive) 180 else 220),
        label = "liquid_switch_glass_alpha"
    )

    val restTravelPx = with(density) { LIQUID_SWITCH_REST_TRAVEL.toPx() }
    val dragThresholdPx = with(density) { 3.dp.toPx() }

    val restLeft = LIQUID_SWITCH_REST_PAD + (LIQUID_SWITCH_REST_TRAVEL * animatedRatio)
    val thumbLeft = restLeft - (thumbW - LIQUID_SWITCH_REST_W) / 2f
    val thumbTop = (LIQUID_SWITCH_TRACK_H - thumbH) / 2f

    // Outer container intentionally leaves vertical clearance so the 34.dp glass lens overhangs cleanly.
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(LIQUID_SWITCH_TRACK_W)
            .height(LIQUID_SWITCH_GLASS_H)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .pointerInput(restTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture
                    holding = true
                    val startRatio = if (currentChecked) 1f else 0f
                    var totalDx = 0f
                    var moved = false
                    var latestRatio = startRatio

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        val deltaX = change.positionChange().x
                        totalDx += deltaX
                        if (!moved && abs(totalDx) >= dragThresholdPx) {
                            moved = true
                        }
                        if (moved) {
                            change.consume()
                            latestRatio = (startRatio + totalDx / restTravelPx).coerceIn(0f, 1f)
                            dragRatio = latestRatio
                        }
                    }

                    holding = false
                    if (moved) {
                        val next = latestRatio >= 0.5f
                        dragRatio = null
                        if (next != currentChecked) {
                            VelorixUtils.performTactileTick(view)
                            currentOnChange(next)
                        }
                        pulseToken++
                    } else {
                        dragRatio = null
                        VelorixUtils.performTactileTick(view)
                        pulseToken++
                        currentOnChange(!currentChecked)
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // 62.dp x 28.dp Pill Track with subtle inner depth shadow
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(LIQUID_SWITCH_TRACK_W)
                .height(LIQUID_SWITCH_TRACK_H)
                .clip(CircleShape)
                .background(trackColor)
                .drawWithContent {
                    drawContent()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = if (visualOn) 0.14f else 0.20f),
                                Color.Transparent,
                                Color.White.copy(alpha = if (visualOn) 0.12f else 0.06f)
                            )
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
                .border(
                    width = 0.75.dp,
                    color = if (visualOn) Color.White.copy(alpha = 0.22f)
                    else Color.White.copy(alpha = if (isDark) 0.10f else 0.35f),
                    shape = CircleShape
                )
        )

        // Resting 38x24dp solid white pill -> morphs into 50x34dp clear overhanging glass lens
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(
                    x = thumbLeft,
                    y = ((LIQUID_SWITCH_GLASS_H - LIQUID_SWITCH_TRACK_H) / 2f) + thumbTop
                )
                .size(width = thumbW, height = thumbH)
                .shadow(
                    elevation = if (glassActive) 8.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.32f),
                    spotColor = Color.Black.copy(alpha = 0.32f),
                    clip = false
                )
                .clip(CircleShape)
                .background(
                    if (glassActive) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (fillAlpha + 0.14f).coerceAtMost(0.95f)),
                                Color.White.copy(alpha = fillAlpha)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = fillAlpha),
                                Color.White.copy(alpha = fillAlpha)
                            )
                        )
                    },
                    CircleShape
                )
                .drawWithContent {
                    drawContent()
                    val r = size.height / 2f
                    val radius = CornerRadius(r, r)
                    if (glassActive) {
                        // Top specular lens reflection
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (visualOn) 0.34f else 0.28f),
                                    Color.Transparent,
                                    Color.Transparent
                                )
                            ),
                            cornerRadius = radius
                        )
                        // Optical green caustic inner rim when active, cool dark rim when inactive
                        if (visualOn) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        activeColor.copy(alpha = 0.52f),
                                        Color.Transparent,
                                        activeColor.copy(alpha = 0.58f)
                                    )
                                ),
                                cornerRadius = radius,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        activeColor.copy(alpha = 0.45f)
                                    )
                                ),
                                cornerRadius = radius,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        } else {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.26f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.22f)
                                    )
                                ),
                                cornerRadius = radius,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                        // Crisp 0.85.dp outer glass edge
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (visualOn) 0.36f else 0.26f),
                            cornerRadius = radius,
                            style = Stroke(width = 0.85.dp.toPx())
                        )
                    } else {
                        // Subtle resting white pill bevel
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White,
                                    Color(0xFFF3F6FA)
                                )
                            ),
                            cornerRadius = radius
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.08f),
                            cornerRadius = radius,
                            style = Stroke(width = 0.6.dp.toPx())
                        )
                    }
                }
        )
    }
}

/**
 * Optical Liquid Glass Slider with glowing fill and expanding clear-glass lens thumb on drag.
 */
@Composable
fun VelorixLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = VelorixRoyalBlue
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    val clamped = value.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "liquid_slider_fill"
    )
    val thumbW by animateDpAsState(
        targetValue = if (dragging) 38.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "liquid_slider_thumb_w"
    )
    val thumbH by animateDpAsState(
        targetValue = if (dragging) 28.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "liquid_slider_thumb_h"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(ratio)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E212B))
                .border(0.8.dp, Color.White.copy(alpha = 0.10f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(accentColor, accentColor.copy(alpha = 0.78f)))
                    )
            )
        }

        Box(
            modifier = Modifier
                .offset {
                    val thumbWPx = thumbW.toPx()
                    val xPos = ((widthPx - thumbWPx) * animatedFill).roundToInt().coerceAtLeast(0)
                    IntOffset(xPos, 0)
                }
                .size(width = thumbW, height = thumbH)
                .shadow(elevation = if (dragging) 8.dp else 3.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    if (dragging) Color.White.copy(alpha = 0.14f)
                    else Color.White
                )
                .border(
                    width = if (dragging) 1.2.dp else 0.8.dp,
                    color = if (dragging) Color.White.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.45f),
                    shape = CircleShape
                )
        )
    }
}

/**
 * Authentic VeloRix Floating Dark Toast Pill:
 * Rounded dark frosted card with VeloRix crest emblem on the left and clean centered message.
 */
@Composable
fun VelorixBrandToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    val pillShape = remember { ContinuousCornerShape(22.dp) }
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val lower = message?.lowercase().orEmpty()
    val isSuccess = lower.contains("copied") ||
        lower.contains("confirmed") ||
        lower.contains("saved") ||
        lower.contains("updated") ||
        lower.contains("enabled") ||
        lower.contains("armed")
    val tintAccent = if (disableBlend) Color.White else if (isSuccess) Color(0xFF10B981) else Color(0xFF38BDF8)

    val reduceMotion = LocalVelorixReduceAnimation.current
    val density = LocalDensity.current
    val slidePx = remember(density) { with(density) { 18.dp.roundToPx() } }

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(VeloRixMotion.fastEffects()) +
            scaleIn(
                initialScale = 0.88f,
                animationSpec = VeloRixMotion.fastSpatial(reduceMotion)
            ) +
            slideInVertically(
                animationSpec = VeloRixMotion.fastSpatial(reduceMotion),
                initialOffsetY = { slidePx }
            ),
        exit = fadeOut(VeloRixMotion.fastEffects()) +
            scaleOut(
                targetScale = 0.90f,
                animationSpec = VeloRixMotion.fastSpatial(reduceMotion)
            ) +
            slideOutVertically(
                animationSpec = VeloRixMotion.fastSpatial(reduceMotion),
                targetOffsetY = { slidePx }
            ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 180.dp, max = 340.dp)
                .animateContentSize(animationSpec = VeloRixMotion.fastSpatial(reduceMotion))
                .bitChordGlassSurface(
                    shape = pillShape,
                    surfaceTint = Color(0xE816181F),
                    withShadow = true,
                    shadowElevation = 20.dp
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSuccess) tintAccent.copy(alpha = 0.22f) else Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (isSuccess) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tintAccent)
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.velorix_logo_image),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(
                text = message.orEmpty(),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}
