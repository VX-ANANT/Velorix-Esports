package com.tournaments.velorix.ui.components

import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.tournaments.velorix.ui.motion.VeloRixMotion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Motion tokens ported directly from transitions.dev ("Card resize" & "Number pop-in").
 */
object VelorixTransitionTokens {
    // Card resize tokens (--resize-dur: 300ms, --resize-ease: cubic-bezier(0.22, 1, 0.36, 1))
    const val RESIZE_DURATION_MS = 300
    val ResizeEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Number pop-in tokens
    const val DIGIT_DUR_MS = 600
    const val DIGIT_EXIT_DUR_MS = 155
    const val DIGIT_ENTER_DELAY_MS = 50
    const val DIGIT_STAGGER_MS = 40
    const val DIGIT_DISTANCE_EM = 0.52f
    const val DIGIT_EXIT_DISTANCE_EM = 0.52f
    const val DIGIT_LIFT_EM = 0.125f
    const val DIGIT_START_SCALE = 0.7f
    const val DIGIT_PEAK_SCALE = 1.03f

    // Notification badge tokens
    const val BADGE_SLIDE_DUR_MS = 260
    const val BADGE_POP_DUR_MS = 500
    const val BADGE_POP_CLOSE_DUR_MS = 180
    const val BADGE_FADE_DUR_MS = 400
    const val BADGE_FADE_CLOSE_DUR_MS = 180
    val BadgeBlurDp = 2.dp
    val BadgeOffsetXDp = (-8.2).dp
    val BadgeOffsetYDp = 12.4.dp
    val BadgeSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val BadgePopEasing = CubicBezierEasing(0.34f, 1.36f, 0.64f, 1f)
    val BadgeCloseEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    // Text states swap tokens
    const val TEXT_SWAP_DUR_MS = 150
    val TextSwapTranslateYDp = 4.dp
    val TextSwapBlurDp = 2.dp
    val TextSwapEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    // Menu dropdown tokens
    const val DROPDOWN_OPEN_DUR_MS = 250
    const val DROPDOWN_CLOSE_DUR_MS = 150
    const val DROPDOWN_PRE_SCALE = 0.97f
    const val DROPDOWN_CLOSING_SCALE = 0.99f
    val DropdownEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Modal open / close tokens
    const val MODAL_OPEN_DUR_MS = 250
    const val MODAL_CLOSE_DUR_MS = 150
    const val MODAL_SCALE = 0.96f
    const val MODAL_SCALE_CLOSE = 0.96f
    val ModalEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Panel reveal tokens
    const val PANEL_OPEN_DUR_MS = 400
    const val PANEL_CLOSE_DUR_MS = 350
    val PanelTranslateYDp = 93.5.dp
    val PanelBlurDp = 2.dp
    val PanelEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Page side-by-side tokens
    const val PAGE_SLIDE_DUR_MS = 250
    const val PAGE_FADE_DUR_MS = 250
    val PageSlideDistanceDp = 8.dp
    val PageBlurDp = 3.dp
    const val PAGE_STAGGER_MS = 0L
    val PageSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val PageFadeEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Icon swap tokens
    const val ICON_SWAP_DUR_MS = 250
    val IconSwapBlurDp = 2.dp
    const val ICON_SWAP_START_SCALE = 0.25f
    val IconSwapEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    // Success check tokens
    const val CHECK_OPACITY_DUR_MS = 500
    const val CHECK_ROTATE_DUR_MS = 500
    const val CHECK_ROTATE_FROM_DEG = 80f
    const val CHECK_BOB_DUR_MS = 500
    val CheckYAmountDp = 40.dp
    const val CHECK_BLUR_DUR_MS = 500
    val CheckBlurFromDp = 10.dp
    const val CHECK_PATH_DUR_MS = 500
    const val CHECK_PATH_DELAY_MS = 80L
    val CheckEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val CheckEaseBob = CubicBezierEasing(0.34f, 1.35f, 0.64f, 1f)

    // Error state shake tokens
    val ShakeDistanceDp = 6.dp
    val ShakeOvershootDp = 4.dp
    const val SHAKE_DUR_A_MS = 80
    const val SHAKE_DUR_B_MS = 60
    val ShakeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val ERROR_REVERT_HOLD_MS = 3000L
    const val ERROR_REVERT_DUR_MS = 280

    // Skeleton loader and reveal tokens
    const val SKEL_PULSE_DUR_MS = 1000
    const val SKEL_PULSE_COUNT = 1
    const val SKEL_PULSE_MIN = 0.5f
    const val SKEL_REVEAL_DUR_MS = 400
    val SkelRevealBlurDp = 2.dp
    val SkelRevealEase = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    // Texts reveal tokens
    const val STAGGER_DUR_MS = 500
    val StaggerDistanceDp = 12.dp
    const val STAGGER_STEP_MS = 40L
    val StaggerBlurDp = 3.dp
    val StaggerEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val STAGGER_EXIT_DUR_MS = 200

    // Tabs sliding tokens
    const val TABS_DUR_MS = 250
    val TabsEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val TabsTextMuted = Color(0x99EBEBF5)
    val TabsTextActive = Color.White
    val TabsBarBg = Color(0xFF1C1C1E)
    val TabsPillBg = Color(0xFF48484A)

    // Card hover tilt (3D tilt) tokens
    const val TILT_CAMERA_DISTANCE = 14f
    const val TILT_RETURN_DUR_MS = 1000
    const val TILT_FOLLOW_DUR_MS = 400
    const val TILT_GLARE_OPACITY = 0.32f
    const val TILT_GLARE_FADE_MS = 300
    val TiltEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

/**
 * Checks whether system animations are disabled (Android equivalent of prefers-reduced-motion).
 */
fun isVelorixReducedMotionEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

/**
 * Jetpack Compose port of transitions.dev "Card resize" (`.t-resize`).
 * Smoothly tweens width & height changes with `300ms cubic-bezier(0.22, 1, 0.36, 1)`
 * and automatically snaps when reduced motion is enabled.
 */
fun Modifier.velorixCardResize(
    durationMs: Int = VelorixTransitionTokens.RESIZE_DURATION_MS,
    alignment: Alignment = Alignment.TopStart
): Modifier = composed {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val spec: FiniteAnimationSpec<IntSize> = if (reducedMotion) {
        snap()
    } else {
        tween(
            durationMillis = durationMs,
            easing = VelorixTransitionTokens.ResizeEasing
        )
    }
    animateContentSize(
        animationSpec = spec,
        alignment = alignment
    )
}

// Keyframe tables faithfully mirroring transitions.dev `t-digit-in` (21 stops, 0%..100% step 5%)
private val DIGIT_IN_DIST = floatArrayOf(
    1.000f, 0.941f, 0.755f, 0.475f, 0.206f, 0.041f, 0.000f,
    0.000f, 0.000f, 0.000f, 0.000f, 0.000f, 0.000f, 0.000f,
    0.000f, 0.000f, 0.000f, 0.000f, 0.000f, 0.000f, 0.000f
)
private val DIGIT_IN_LIFT = floatArrayOf(
    0.000f, 0.216f, 0.648f, 0.972f, 0.792f, 0.392f, 0.033f,
    -0.194f, -0.272f, -0.238f, -0.146f, -0.050f, 0.019f, 0.050f,
    0.051f, 0.035f, 0.016f, 0.002f, -0.004f, -0.003f, 0.000f
)
private val DIGIT_IN_SCALE = floatArrayOf(
    0.700f, 0.700f, 0.700f, 0.700f,
    1f + (0.7f - 1f) * 0.792f,
    1f + (0.7f - 1f) * 0.392f,
    1f + (0.7f - 1f) * 0.033f,
    1f + (1.03f - 1f) * 0.711f,
    1f + (1.03f - 1f) * 0.997f,
    1f + (1.03f - 1f) * 0.870f,
    1f + (1.03f - 1f) * 0.535f,
    1f + (1.03f - 1f) * 0.183f,
    1f + (1.03f - 1f) * -0.069f,
    1f + (1.03f - 1f) * -0.185f,
    1f + (1.03f - 1f) * -0.187f,
    1f + (1.03f - 1f) * -0.128f,
    1f + (1.03f - 1f) * -0.057f,
    1f + (1.03f - 1f) * -0.007f,
    1f + (1.03f - 1f) * 0.013f,
    1f + (1.03f - 1f) * 0.011f,
    1.000f
)
private val DIGIT_IN_ALPHA = floatArrayOf(
    0.000f, 0.059f, 0.245f, 0.525f, 0.794f, 0.959f, 1.000f,
    1.000f, 1.000f, 1.000f, 1.000f, 1.000f, 1.000f, 1.000f,
    1.000f, 1.000f, 1.000f, 1.000f, 1.000f, 1.000f, 1.000f
)
private val DIGIT_IN_BLUR = floatArrayOf(
    1.00f, 1.00f, 1.00f, 1.00f, 0.90f, 0.75f, 0.60f,
    0.45f, 0.30f, 0.15f, 0.00f, 0.00f, 0.00f, 0.00f,
    0.00f, 0.00f, 0.00f, 0.00f, 0.00f, 0.00f, 0.00f
)

// Keyframe tables faithfully mirroring transitions.dev `t-digit-out` (11 stops, 0%..100% step 10%)
private val DIGIT_OUT_DIST = floatArrayOf(
    0.000f, -0.009f, -0.042f, -0.112f, -0.252f, -0.500f,
    -0.748f, -0.888f, -0.958f, -0.991f, -1.000f
)
private val DIGIT_OUT_PROGRESS = floatArrayOf(
    0.000f, 0.009f, 0.042f, 0.112f, 0.252f, 0.500f,
    0.748f, 0.888f, 0.958f, 0.991f, 1.000f
)
private val DIGIT_OUT_ALPHA = floatArrayOf(
    1.000f, 1.000f, 1.000f, 1.000f, 1.000f, 0.833f,
    0.420f, 0.187f, 0.069f, 0.015f, 0.000f
)

private fun sampleCurve(table: FloatArray, progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val scaled = p * (table.size - 1)
    val idx = scaled.toInt().coerceIn(0, table.lastIndex)
    val nextIdx = (idx + 1).coerceAtMost(table.lastIndex)
    val frac = scaled - idx
    return table[idx] + (table[nextIdx] - table[idx]) * frac
}

/**
 * Jetpack Compose port of transitions.dev "Number pop-in" (`.t-digit-group`).
 *
 * - Keeps the shared leading prefix static (`data-same`).
 * - Each changed digit slot animates its old character upward out (`155ms`) while the new
 *   character enters after `50ms` delay (`600ms`), rising with anticipation lift, `0.7 -> 1.03 -> 1.0`
 *   overshoot spring, and font-proportional optical blur (`max(0.067em, 0.171em - 2.1px)`).
 * - Changed slots stagger left-to-right by `40ms` per slot.
 * - Automatically disables motion when Android system animator scale is 0.
 */
@Composable
fun VelorixNumberPopIn(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    var prevText by remember { mutableStateOf(text) }
    var currentText by remember { mutableStateOf(text) }
    var animKey by remember { mutableStateOf(0) }

    LaunchedEffect(text) {
        if (text != currentText) {
            prevText = currentText
            currentText = text
            animKey++
        }
    }

    if (reducedMotion || animKey == 0 || prevText == currentText) {
        Text(
            text = currentText,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            style = style,
            maxLines = 1,
            modifier = modifier
        )
        return
    }

    val emPx = with(density) { fontSize.toPx() }
    val distPx = emPx * VelorixTransitionTokens.DIGIT_DISTANCE_EM
    val exitDistPx = emPx * VelorixTransitionTokens.DIGIT_EXIT_DISTANCE_EM
    val liftPx = emPx * VelorixTransitionTokens.DIGIT_LIFT_EM
    val maxBlurDp = with(density) {
        max(emPx * 0.067f, emPx * 0.171f - 2.1f).coerceAtLeast(0f).toDp()
    }

    val sharedPrefixLen = remember(prevText, currentText) {
        val maxCommon = minOf(prevText.length, currentText.length)
        var i = 0
        while (i < maxCommon && prevText[i] == currentText[i]) i++
        i
    }

    val prefix = currentText.substring(0, sharedPrefixLen)
    val newTail = currentText.substring(sharedPrefixLen)
    val oldTail = prevText.substring(sharedPrefixLen.coerceAtMost(prevText.length))

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                style = style,
                maxLines = 1
            )
        }

        val slotCount = maxOf(newTail.length, oldTail.length)
        for (slotIdx in 0 until slotCount) {
            val newChar = newTail.getOrNull(slotIdx)?.toString().orEmpty()
            val oldChar = oldTail.getOrNull(slotIdx)?.toString().orEmpty()
            val staggerMs = slotIdx * VelorixTransitionTokens.DIGIT_STAGGER_MS

            DigitPopSlot(
                slotKey = "${animKey}_$slotIdx",
                oldChar = oldChar,
                newChar = newChar,
                staggerMs = staggerMs,
                distPx = distPx,
                exitDistPx = exitDistPx,
                liftPx = liftPx,
                maxBlurDp = maxBlurDp,
                allowBlur = allowBlur,
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                style = style
            )
        }
    }
}

@Composable
private fun DigitPopSlot(
    slotKey: String,
    oldChar: String,
    newChar: String,
    staggerMs: Int,
    distPx: Float,
    exitDistPx: Float,
    liftPx: Float,
    maxBlurDp: androidx.compose.ui.unit.Dp,
    allowBlur: Boolean,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight?,
    letterSpacing: TextUnit,
    style: TextStyle
) {
    val outProgress = remember(slotKey) { Animatable(0f) }
    val inProgress = remember(slotKey) { Animatable(0f) }

    LaunchedEffect(slotKey) {
        if (staggerMs > 0) delay(staggerMs.toLong())
        outProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VelorixTransitionTokens.DIGIT_EXIT_DUR_MS,
                easing = LinearEasing
            )
        )
    }

    LaunchedEffect(slotKey) {
        delay((staggerMs + VelorixTransitionTokens.DIGIT_ENTER_DELAY_MS).toLong())
        inProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VelorixTransitionTokens.DIGIT_DUR_MS,
                easing = LinearEasing
            )
        )
    }

    Box(contentAlignment = Alignment.Center) {
        if (oldChar.isNotEmpty() && outProgress.value < 0.999f) {
            val op = outProgress.value
            val outY = exitDistPx * sampleCurve(DIGIT_OUT_DIST, op)
            val outProg = sampleCurve(DIGIT_OUT_PROGRESS, op)
            val outScale = 1f + (VelorixTransitionTokens.DIGIT_START_SCALE - 1f) * outProg
            val outAlpha = sampleCurve(DIGIT_OUT_ALPHA, op)
            val outBlur = if (allowBlur) maxBlurDp * outProg else 0.dp

            Text(
                text = oldChar,
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                style = style,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        translationY = outY
                        scaleX = outScale
                        scaleY = outScale
                        alpha = outAlpha
                    }
                    .then(if (outBlur > 0.2.dp) Modifier.blur(outBlur) else Modifier)
            )
        }

        if (newChar.isNotEmpty()) {
            val ip = inProgress.value
            val inY = distPx * sampleCurve(DIGIT_IN_DIST, ip) +
                liftPx * sampleCurve(DIGIT_IN_LIFT, ip)
            val inScale = sampleCurve(DIGIT_IN_SCALE, ip)
            val inAlpha = sampleCurve(DIGIT_IN_ALPHA, ip)
            val inBlur = if (allowBlur) maxBlurDp * sampleCurve(DIGIT_IN_BLUR, ip) else 0.dp

            Text(
                text = newChar,
                color = color,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                style = style,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        translationY = inY
                        scaleX = inScale
                        scaleY = inScale
                        alpha = inAlpha
                    }
                    .then(if (inBlur > 0.2.dp) Modifier.blur(inBlur) else Modifier)
            )
        }
    }
}

/**
 * Jetpack Compose port of transitions.dev "Notification badge" (`.t-badge` / `.t-badge-dot`).
 *
 * When [visible] becomes `true`, the wrapper slides in from `(-8.2dp, 12.4dp)` (`260ms`)
 * while the dot pops from `scale 0 -> 1` (`500ms`, overshoot cubic), fades in (`400ms`),
 * and unblurs from `2dp -> 0dp` (`500ms`). On close, it scales/fades/blurs out over `180ms`.
 */
@Composable
fun VelorixNotificationBadge(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val slideX = remember { Animatable(if (visible) 0f else 1f) }
    val slideY = remember { Animatable(if (visible) 0f else 1f) }
    val popScale = remember { Animatable(if (visible) 1f else 0f) }
    val dotAlpha = remember { Animatable(if (visible) 1f else 0f) }
    val blurFrac = remember { Animatable(if (visible) 0f else 1f) }
    var keepMounted by remember { mutableStateOf(visible) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            keepMounted = visible
            slideX.snapTo(0f)
            slideY.snapTo(0f)
            popScale.snapTo(if (visible) 1f else 0f)
            dotAlpha.snapTo(if (visible) 1f else 0f)
            blurFrac.snapTo(if (visible) 0f else 1f)
            return@LaunchedEffect
        }

        if (visible) {
            keepMounted = true
            slideX.snapTo(1f)
            slideY.snapTo(1f)
            launch {
                slideX.animateTo(
                    0f,
                    tween(VelorixTransitionTokens.BADGE_SLIDE_DUR_MS, easing = VelorixTransitionTokens.BadgeSlideEasing)
                )
            }
            launch {
                slideY.animateTo(
                    0f,
                    tween(VelorixTransitionTokens.BADGE_SLIDE_DUR_MS, easing = VelorixTransitionTokens.BadgeSlideEasing)
                )
            }
            launch {
                popScale.animateTo(
                    1f,
                    tween(VelorixTransitionTokens.BADGE_POP_DUR_MS, easing = VelorixTransitionTokens.BadgePopEasing)
                )
            }
            launch {
                dotAlpha.animateTo(
                    1f,
                    tween(VelorixTransitionTokens.BADGE_FADE_DUR_MS, easing = VelorixTransitionTokens.BadgePopEasing)
                )
            }
            launch {
                blurFrac.animateTo(
                    0f,
                    tween(VelorixTransitionTokens.BADGE_POP_DUR_MS, easing = VelorixTransitionTokens.BadgePopEasing)
                )
            }
        } else if (keepMounted) {
            launch {
                popScale.animateTo(
                    0f,
                    tween(VelorixTransitionTokens.BADGE_POP_CLOSE_DUR_MS, easing = VelorixTransitionTokens.BadgeCloseEasing)
                )
            }
            launch {
                blurFrac.animateTo(
                    1f,
                    tween(VelorixTransitionTokens.BADGE_POP_CLOSE_DUR_MS, easing = VelorixTransitionTokens.BadgeCloseEasing)
                )
            }
            dotAlpha.animateTo(
                0f,
                tween(VelorixTransitionTokens.BADGE_FADE_CLOSE_DUR_MS, easing = VelorixTransitionTokens.BadgeCloseEasing)
            )
            keepMounted = false
        }
    }

    if (!keepMounted) return

    val offsetXPx = with(density) { VelorixTransitionTokens.BadgeOffsetXDp.toPx() }
    val offsetYPx = with(density) { VelorixTransitionTokens.BadgeOffsetYDp.toPx() }
    val blurDp = if (allowBlur) VelorixTransitionTokens.BadgeBlurDp * blurFrac.value.coerceIn(0f, 1f) else 0.dp

    Box(
        modifier = modifier.graphicsLayer {
            translationX = offsetXPx * slideX.value
            translationY = offsetYPx * slideY.value
        }
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = popScale.value.coerceAtLeast(0f)
                    scaleY = popScale.value.coerceAtLeast(0f)
                    alpha = dotAlpha.value.coerceIn(0f, 1f)
                }
                .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
            content = content
        )
    }
}

/**
 * Jetpack Compose port of transitions.dev "Text states swap" (`.t-text-swap`).
 *
 * Three-phase sequence on text changes:
 * 1. Old text slides up (`-4dp`), blurs (`2dp`), and fades out over `150ms` (`ease-in-out`).
 * 2. Content swaps and snaps to `+4dp`, `2dp` blur, `0` alpha.
 * 3. New text slides back to `0`, clears blur, and fades in over `150ms` (`ease-in-out`).
 */
@Composable
fun VelorixTextStateSwap(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    var displayedText by remember { mutableStateOf(text) }
    val translateFrac = remember { Animatable(0f) } // -1f = up (exit), +1f = down (enter-start)
    val textAlpha = remember { Animatable(1f) }
    val blurFrac = remember { Animatable(0f) }

    LaunchedEffect(text, reducedMotion) {
        if (text == displayedText) return@LaunchedEffect
        if (reducedMotion) {
            displayedText = text
            translateFrac.snapTo(0f)
            textAlpha.snapTo(1f)
            blurFrac.snapTo(0f)
            return@LaunchedEffect
        }

        val dur = VelorixTransitionTokens.TEXT_SWAP_DUR_MS
        val ease = VelorixTransitionTokens.TextSwapEasing

        // Phase 1: Exit old text upward + blur + fade
        launch { translateFrac.animateTo(-1f, tween(dur, easing = ease)) }
        launch { blurFrac.animateTo(1f, tween(dur, easing = ease)) }
        textAlpha.animateTo(0f, tween(dur, easing = ease))

        // Phase 2: Swap text and jump to enter-start below
        displayedText = text
        translateFrac.snapTo(1f)
        blurFrac.snapTo(1f)
        textAlpha.snapTo(0f)

        // Phase 3: Enter new text smoothly to rest
        launch { translateFrac.animateTo(0f, tween(dur, easing = ease)) }
        launch { blurFrac.animateTo(0f, tween(dur, easing = ease)) }
        textAlpha.animateTo(1f, tween(dur, easing = ease))
    }

    val translateYPx = with(density) { VelorixTransitionTokens.TextSwapTranslateYDp.toPx() }
    val blurDp = if (allowBlur) VelorixTransitionTokens.TextSwapBlurDp * blurFrac.value.coerceIn(0f, 1f) else 0.dp

    Text(
        text = displayedText,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        style = style,
        modifier = modifier
            .graphicsLayer {
                translationY = translateYPx * translateFrac.value
                alpha = textAlpha.value.coerceIn(0f, 1f)
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier)
    )
}

enum class VelorixDropdownOrigin(val transformOrigin: TransformOrigin) {
    TopLeft(TransformOrigin(0f, 0f)),
    TopCenter(TransformOrigin(0.5f, 0f)),
    TopRight(TransformOrigin(1f, 0f)),
    BottomLeft(TransformOrigin(0f, 1f)),
    BottomCenter(TransformOrigin(0.5f, 1f)),
    BottomRight(TransformOrigin(1f, 1f))
}

/**
 * Jetpack Compose port of transitions.dev "Menu dropdown" (`.t-dropdown`).
 *
 * Opens from `scale 0.97 -> 1.0` & `alpha 0 -> 1` over `250ms` (`cubic-bezier(0.22, 1, 0.36, 1)`)
 * anchored at [origin]. Closes to `scale 0.99` & `alpha 0` over `150ms` with the same ease.
 * Respects system reduced motion.
 */
@Composable
fun VelorixMenuDropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    origin: VelorixDropdownOrigin = VelorixDropdownOrigin.TopLeft,
    alignment: Alignment = Alignment.TopStart,
    offset: androidx.compose.ui.unit.IntOffset = androidx.compose.ui.unit.IntOffset.Zero,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }

    var keepMounted by remember { mutableStateOf(expanded) }
    val scale = remember { Animatable(if (expanded) 1f else VelorixTransitionTokens.DROPDOWN_PRE_SCALE) }
    val alpha = remember { Animatable(if (expanded) 1f else 0f) }

    LaunchedEffect(expanded, reducedMotion) {
        if (reducedMotion) {
            keepMounted = expanded
            scale.snapTo(if (expanded) 1f else VelorixTransitionTokens.DROPDOWN_PRE_SCALE)
            alpha.snapTo(if (expanded) 1f else 0f)
            return@LaunchedEffect
        }

        if (expanded) {
            keepMounted = true
            scale.snapTo(VelorixTransitionTokens.DROPDOWN_PRE_SCALE)
            alpha.snapTo(0f)
            launch {
                scale.animateTo(
                    1f,
                    tween(VelorixTransitionTokens.DROPDOWN_OPEN_DUR_MS, easing = VelorixTransitionTokens.DropdownEasing)
                )
            }
            alpha.animateTo(
                1f,
                tween(VelorixTransitionTokens.DROPDOWN_OPEN_DUR_MS, easing = VelorixTransitionTokens.DropdownEasing)
            )
        } else if (keepMounted) {
            launch {
                scale.animateTo(
                    VelorixTransitionTokens.DROPDOWN_CLOSING_SCALE,
                    tween(VelorixTransitionTokens.DROPDOWN_CLOSE_DUR_MS, easing = VelorixTransitionTokens.DropdownEasing)
                )
            }
            alpha.animateTo(
                0f,
                tween(VelorixTransitionTokens.DROPDOWN_CLOSE_DUR_MS, easing = VelorixTransitionTokens.DropdownEasing)
            )
            keepMounted = false
        }
    }

    if (!keepMounted) return

    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Box(
            modifier = modifier.graphicsLayer {
                transformOrigin = origin.transformOrigin
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value.coerceIn(0f, 1f)
            },
            content = content
        )
    }
}

/**
 * Jetpack Compose port of transitions.dev "Panel reveal" (`.t-panel-slide`).
 *
 * Slides vertically by [travelDistance], fades opacity `0 <-> 1`, and cross-blurs `2dp <-> 0dp`
 * using `400ms` open / `350ms` close (`cubic-bezier(0.22, 1, 0.36, 1)`).
 * Respects system reduced motion and optionally clips the closed travel with [clipToBounds].
 */
@Composable
fun VelorixPanelReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    travelDistance: Dp = VelorixTransitionTokens.PanelTranslateYDp,
    clipBounds: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    var keepMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            keepMounted = visible
            progress.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }

        if (visible) {
            keepMounted = true
            progress.animateTo(
                1f,
                tween(VelorixTransitionTokens.PANEL_OPEN_DUR_MS, easing = VelorixTransitionTokens.PanelEasing)
            )
        } else if (keepMounted) {
            progress.animateTo(
                0f,
                tween(VelorixTransitionTokens.PANEL_CLOSE_DUR_MS, easing = VelorixTransitionTokens.PanelEasing)
            )
            keepMounted = false
        }
    }

    if (!keepMounted) return

    val travelPx = with(density) { travelDistance.toPx() }
    val inv = (1f - progress.value).coerceIn(0f, 1f)
    val blurDp = if (allowBlur) VelorixTransitionTokens.PanelBlurDp * inv else 0.dp

    Box(
        modifier = modifier
            .then(if (clipBounds) Modifier.clipToBounds() else Modifier)
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationY = travelPx * inv
                    alpha = progress.value.coerceIn(0f, 1f)
                }
                .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
            content = content
        )
    }
}

/**
 * Jetpack Compose port of transitions.dev "Page side-by-side" (`.t-page-slide`).
 *
 * Swaps two pages side-by-side: page 0 exits left (`-8dp`), page 1 exits right (`+8dp`),
 * cross-fading opacity `0 <-> 1` and optical blur `3dp <-> 0dp` over `250ms`
 * (`cubic-bezier(0.22, 1, 0.36, 1)`). Set [exitEnabled] to `false` to disable outgoing slide/blur.
 */
@Composable
fun VelorixPageSideBySide(
    activePage: Int,
    modifier: Modifier = Modifier,
    slideDistance: Dp = VelorixTransitionTokens.PageSlideDistanceDp,
    exitEnabled: Boolean = true,
    staggerMs: Long = VelorixTransitionTokens.PAGE_STAGGER_MS,
    pageOne: @Composable BoxScope.() -> Unit,
    pageTwo: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val distPx = with(density) { slideDistance.toPx() }
    val exitMult = if (exitEnabled) 1f else 0f

    val p1Alpha = remember { Animatable(if (activePage == 0) 1f else 0f) }
    val p1Offset = remember { Animatable(if (activePage == 0) 0f else -1f) }
    val p2Alpha = remember { Animatable(if (activePage == 1) 1f else 0f) }
    val p2Offset = remember { Animatable(if (activePage == 1) 0f else 1f) }

    LaunchedEffect(activePage, reducedMotion, exitEnabled, staggerMs) {
        val t1A = if (activePage == 0) 1f else 0f
        val t1X = if (activePage == 0) 0f else -1f * exitMult
        val t2A = if (activePage == 1) 1f else 0f
        val t2X = if (activePage == 1) 0f else 1f * exitMult

        if (reducedMotion) {
            p1Alpha.snapTo(t1A)
            p1Offset.snapTo(t1X)
            p2Alpha.snapTo(t2A)
            p2Offset.snapTo(t2X)
            return@LaunchedEffect
        }

        val slideSpec = tween<Float>(VelorixTransitionTokens.PAGE_SLIDE_DUR_MS, easing = VelorixTransitionTokens.PageSlideEasing)
        val fadeSpec = tween<Float>(VelorixTransitionTokens.PAGE_FADE_DUR_MS, easing = VelorixTransitionTokens.PageFadeEasing)

        if (activePage == 0) {
            launch { p2Offset.animateTo(t2X, slideSpec) }
            launch { p2Alpha.animateTo(t2A, fadeSpec) }
            if (staggerMs > 0L) delay(staggerMs)
            launch { p1Offset.animateTo(t1X, slideSpec) }
            launch { p1Alpha.animateTo(t1A, fadeSpec) }
        } else {
            launch { p1Offset.animateTo(t1X, slideSpec) }
            launch { p1Alpha.animateTo(t1A, fadeSpec) }
            if (staggerMs > 0L) delay(staggerMs)
            launch { p2Offset.animateTo(t2X, slideSpec) }
            launch { p2Alpha.animateTo(t2A, fadeSpec) }
        }
    }

    val p1Blur = if (allowBlur) VelorixTransitionTokens.PageBlurDp * (1f - p1Alpha.value).coerceIn(0f, 1f) * exitMult else 0.dp
    val p2Blur = if (allowBlur) VelorixTransitionTokens.PageBlurDp * (1f - p2Alpha.value).coerceIn(0f, 1f) * exitMult else 0.dp

    Box(modifier = modifier) {
        if (activePage == 0 || p1Alpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = distPx * p1Offset.value
                        alpha = p1Alpha.value.coerceIn(0f, 1f)
                    }
                    .then(if (p1Blur > 0.2.dp) Modifier.blur(p1Blur) else Modifier),
                content = pageOne
            )
        }
        if (activePage == 1 || p2Alpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = distPx * p2Offset.value
                        alpha = p2Alpha.value.coerceIn(0f, 1f)
                    }
                    .then(if (p2Blur > 0.2.dp) Modifier.blur(p2Blur) else Modifier),
                content = pageTwo
            )
        }
    }
}

/**
 * Jetpack Compose port of transitions.dev "Icon swap" (`.t-icon-swap`).
 *
 * Stacks two icons in a single slot; the active icon fades in (`0 -> 1`), clears blur (`2dp -> 0dp`),
 * and scales up (`0.25 -> 1.0`) over `250ms` (`ease-in-out`) while the inactive icon mirrors out.
 * Respects system reduced motion.
 */
@Composable
fun VelorixIconSwap(
    showSecond: Boolean,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    iconA: @Composable BoxScope.() -> Unit,
    iconB: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val progress = remember { Animatable(if (showSecond) 1f else 0f) }

    LaunchedEffect(showSecond, reducedMotion) {
        val target = if (showSecond) 1f else 0f
        if (reducedMotion) {
            progress.snapTo(target)
        } else {
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = VelorixTransitionTokens.ICON_SWAP_DUR_MS,
                    easing = VelorixTransitionTokens.IconSwapEasing
                )
            )
        }
    }

    val p = progress.value.coerceIn(0f, 1f)
    val aVis = 1f - p
    val bVis = p
    val startScale = VelorixTransitionTokens.ICON_SWAP_START_SCALE
    val aScale = startScale + (1f - startScale) * aVis
    val bScale = startScale + (1f - startScale) * bVis
    val aBlur = if (allowBlur) VelorixTransitionTokens.IconSwapBlurDp * (1f - aVis) else 0.dp
    val bBlur = if (allowBlur) VelorixTransitionTokens.IconSwapBlurDp * (1f - bVis) else 0.dp

    Box(modifier = modifier, contentAlignment = contentAlignment) {
        if (aVis > 0.01f) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = aVis
                        scaleX = aScale
                        scaleY = aScale
                    }
                    .then(if (aBlur > 0.2.dp) Modifier.blur(aBlur) else Modifier),
                content = iconA
            )
        }
        if (bVis > 0.01f) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = bVis
                        scaleX = bScale
                        scaleY = bScale
                    }
                    .then(if (bBlur > 0.2.dp) Modifier.blur(bBlur) else Modifier),
                content = iconB
            )
        }
    }
}

/**
 * Jetpack Compose port of transitions.dev "Success check" (`.t-success-check`).
 *
 * Plays fade + rotate (`80deg -> 0deg`) + blur (`10dp -> 0dp`) + Y-bob (`40dp -> 0dp` overshoot)
 * in parallel with an animated stroke-draw checkmark (`500ms`, `80ms` delay).
 * Respects system reduced motion.
 */
@Composable
fun VelorixSuccessCheck(
    visible: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    color: Color = Color(0xFF22C55E),
    strokeWidth: Dp = 2.2.dp,
    travelY: Dp = VelorixTransitionTokens.CheckYAmountDp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val alphaAnim = remember { Animatable(if (visible && reducedMotion) 1f else 0f) }
    val rotateAnim = remember { Animatable(if (visible && reducedMotion) 0f else VelorixTransitionTokens.CHECK_ROTATE_FROM_DEG) }
    val blurAnim = remember { Animatable(if (visible && reducedMotion) 0f else 1f) }
    val bobAnim = remember { Animatable(if (visible && reducedMotion) 0f else 1f) }
    val pathAnim = remember { Animatable(if (visible && reducedMotion) 1f else 0f) }

    LaunchedEffect(visible, reducedMotion) {
        if (!visible) {
            alphaAnim.snapTo(0f)
            rotateAnim.snapTo(VelorixTransitionTokens.CHECK_ROTATE_FROM_DEG)
            blurAnim.snapTo(1f)
            bobAnim.snapTo(1f)
            pathAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (reducedMotion) {
            alphaAnim.snapTo(1f)
            rotateAnim.snapTo(0f)
            blurAnim.snapTo(0f)
            bobAnim.snapTo(0f)
            pathAnim.snapTo(1f)
            return@LaunchedEffect
        }

        launch { alphaAnim.animateTo(1f, tween(VelorixTransitionTokens.CHECK_OPACITY_DUR_MS, easing = VelorixTransitionTokens.CheckEaseOut)) }
        launch { rotateAnim.animateTo(0f, tween(VelorixTransitionTokens.CHECK_ROTATE_DUR_MS, easing = VelorixTransitionTokens.CheckEaseOut)) }
        launch { blurAnim.animateTo(0f, tween(VelorixTransitionTokens.CHECK_BLUR_DUR_MS, easing = VelorixTransitionTokens.CheckEaseOut)) }
        launch { bobAnim.animateTo(0f, tween(VelorixTransitionTokens.CHECK_BOB_DUR_MS, easing = VelorixTransitionTokens.CheckEaseBob)) }
        launch {
            delay(VelorixTransitionTokens.CHECK_PATH_DELAY_MS)
            pathAnim.animateTo(1f, tween(VelorixTransitionTokens.CHECK_PATH_DUR_MS, easing = VelorixTransitionTokens.CheckEaseOut))
        }
    }

    val yPx = with(density) { travelY.toPx() }
    val blurDp = if (allowBlur) VelorixTransitionTokens.CheckBlurFromDp * blurAnim.value.coerceIn(0f, 1f) else 0.dp

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = alphaAnim.value.coerceIn(0f, 1f)
                rotationZ = rotateAnim.value
                translationY = yPx * bobAnim.value
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier)
    ) {
        val w = this.size.width
        val h = this.size.height
        val fullPath = Path().apply {
            moveTo(w * 0.20f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val drawPath = Path()
        measure.getSegment(0f, measure.length * pathAnim.value.coerceIn(0f, 1f), drawPath, true)
        drawPath(
            path = drawPath,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Jetpack Compose port of transitions.dev "Error state shake" (`.t-input.is-shaking`).
 *
 * Plays a 4-leg shake (`0 -> +6dp -> -6dp -> +4dp -> 0`) with per-segment durations
 * (`80ms / 60ms / 80ms / 60ms`) and `cubic-bezier(0.22, 1, 0.36, 1)` easing whenever
 * [errorKey] changes to a non-null/non-blank value. Respects system reduced motion.
 */
fun Modifier.velorixErrorShake(errorKey: Any?): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(errorKey, reducedMotion) {
        val hasError = when (errorKey) {
            null -> false
            is Boolean -> errorKey
            is String -> errorKey.isNotBlank()
            is Int -> errorKey > 0
            else -> true
        }
        if (!hasError || reducedMotion) {
            offsetX.snapTo(0f)
            return@LaunchedEffect
        }
        val d = with(density) { VelorixTransitionTokens.ShakeDistanceDp.toPx() }
        val over = with(density) { VelorixTransitionTokens.ShakeOvershootDp.toPx() }
        val ease = VelorixTransitionTokens.ShakeEase
        offsetX.snapTo(0f)
        offsetX.animateTo(d, tween(VelorixTransitionTokens.SHAKE_DUR_A_MS, easing = ease))
        offsetX.animateTo(-d, tween(VelorixTransitionTokens.SHAKE_DUR_B_MS, easing = ease))
        offsetX.animateTo(over, tween(VelorixTransitionTokens.SHAKE_DUR_A_MS, easing = ease))
        offsetX.animateTo(0f, tween(VelorixTransitionTokens.SHAKE_DUR_B_MS, easing = ease))
    }

    graphicsLayer { translationX = offsetX.value }
}

/**
 * Error message reveal companion for transitions.dev "Error state shake" (`.t-error-msg`).
 * Smoothly fades in/out over `280ms` ease-out and respects reduced motion.
 */
@Composable
fun VelorixErrorMessageReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val alpha = remember { Animatable(if (visible) 1f else 0f) }
    var keepMounted by remember { mutableStateOf(visible) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            keepMounted = visible
            alpha.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            keepMounted = true
            alpha.animateTo(1f, tween(VelorixTransitionTokens.ERROR_REVERT_DUR_MS))
        } else if (keepMounted) {
            alpha.animateTo(0f, tween(VelorixTransitionTokens.ERROR_REVERT_DUR_MS))
            keepMounted = false
        }
    }

    if (!keepMounted) return
    Box(
        modifier = modifier.graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) },
        content = content
    )
}

/**
 * Jetpack Compose port of transitions.dev "Skeleton loader and reveal" (`.t-skel`).
 *
 * Stacks the skeleton and loaded content in the same layout slot:
 * - While `!isRevealed`, skeleton children pulse (`1.0 -> 0.5 -> 1.0`, `1000ms`).
 * - When `isRevealed`, skeleton fades out + blurs (`2dp`) while content fades in + unblurs over `400ms`.
 */
@Composable
fun VelorixSkeletonReveal(
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    skeleton: @Composable BoxScope.(pulseAlpha: Float) -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val reveal = remember { Animatable(if (isRevealed) 1f else 0f) }
    val pulseAlpha = remember { Animatable(1f) }

    LaunchedEffect(isRevealed, reducedMotion) {
        if (!isRevealed && !reducedMotion) {
            while (true) {
                pulseAlpha.animateTo(
                    VelorixTransitionTokens.SKEL_PULSE_MIN,
                    tween(VelorixTransitionTokens.SKEL_PULSE_DUR_MS / 2, easing = VelorixTransitionTokens.SkelRevealEase)
                )
                pulseAlpha.animateTo(
                    1f,
                    tween(VelorixTransitionTokens.SKEL_PULSE_DUR_MS / 2, easing = VelorixTransitionTokens.SkelRevealEase)
                )
            }
        } else {
            pulseAlpha.snapTo(1f)
        }
    }

    LaunchedEffect(isRevealed, reducedMotion) {
        val target = if (isRevealed) 1f else 0f
        if (reducedMotion) {
            reveal.snapTo(target)
        } else {
            reveal.animateTo(
                target,
                tween(VelorixTransitionTokens.SKEL_REVEAL_DUR_MS, easing = VelorixTransitionTokens.ResizeEasing)
            )
        }
    }

    val blurEffects = remember(allowBlur, density) {
        if (allowBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val maxR = ((VelorixTransitionTokens.SkelRevealBlurDp.value + 1.5f) * density).roundToInt().coerceIn(1, 12)
            Array(maxR + 1) { r ->
                if (r <= 0) null
                else AndroidRenderEffect.createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyArray()
        }
    }
    val showSkeleton by remember { androidx.compose.runtime.derivedStateOf { reveal.value < 0.99f } }
    val showContent by remember { androidx.compose.runtime.derivedStateOf { reveal.value > 0.01f } }

    Box(modifier = modifier) {
        if (showSkeleton) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val r = reveal.value.coerceIn(0f, 1f)
                        alpha = (1f - r).coerceIn(0f, 1f)
                        val skelScale = 1f - 0.012f * r
                        scaleX = skelScale
                        scaleY = skelScale
                        if (allowBlur && blurEffects.isNotEmpty()) {
                            val idx = (r * (blurEffects.size - 1)).roundToInt().coerceIn(0, blurEffects.lastIndex)
                            renderEffect = blurEffects[idx]
                        } else {
                            renderEffect = null
                        }
                    },
                content = { skeleton(pulseAlpha.value) }
            )
        }
        if (showContent) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val r = reveal.value.coerceIn(0f, 1f)
                        alpha = r
                        val contentScale = 0.982f + 0.018f * r
                        scaleX = contentScale
                        scaleY = contentScale
                        if (allowBlur && blurEffects.isNotEmpty()) {
                            val idx = ((1f - r) * (blurEffects.size - 1)).roundToInt().coerceIn(0, blurEffects.lastIndex)
                            renderEffect = blurEffects[idx]
                        } else {
                            renderEffect = null
                        }
                    },
                content = content
            )
        }
    }
}

/**
 * Default subtle dark skeleton bar stack for loading rows inside `VelorixSkeletonReveal`.
 */
@Composable
fun VelorixSkeletonRows(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
    rowCount: Int = 2,
    barColor: Color = Color.White.copy(alpha = 0.08f)
) {
    Column(
        modifier = modifier.fillMaxWidth().graphicsLayer { alpha = pulseAlpha },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(rowCount) { idx ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (idx % 2 == 0) 0.92f else 0.68f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Jetpack Compose port of transitions.dev "Texts reveal" (`.t-stagger-line`).
 *
 * Staggers headline/body lines upward by `12dp`, clearing `3dp` blur over `500ms`
 * (`cubic-bezier(0.22, 1, 0.36, 1)`), with `40ms * lineIndex` delay. When hidden,
 * lines perform a quiet in-place `200ms` opacity fade without replaying stagger or blur.
 */
@Composable
fun VelorixTextsRevealLine(
    shown: Boolean = true,
    lineIndex: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val enterProgress = remember { Animatable(if (reducedMotion && shown) 1f else 0f) }
    val exitAlpha = remember { Animatable(if (shown) 1f else 0f) }

    LaunchedEffect(shown, reducedMotion, lineIndex) {
        if (reducedMotion) {
            enterProgress.snapTo(1f)
            exitAlpha.snapTo(if (shown) 1f else 0f)
            return@LaunchedEffect
        }
        if (shown) {
            exitAlpha.snapTo(1f)
            enterProgress.snapTo(0f)
            val staggerMs = lineIndex.coerceAtLeast(0) * VelorixTransitionTokens.STAGGER_STEP_MS
            if (staggerMs > 0L) delay(staggerMs)
            enterProgress.animateTo(
                1f,
                tween(VelorixTransitionTokens.STAGGER_DUR_MS, easing = VelorixTransitionTokens.StaggerEase)
            )
        } else {
            exitAlpha.animateTo(
                0f,
                tween(VelorixTransitionTokens.STAGGER_EXIT_DUR_MS, easing = VelorixTransitionTokens.SkelRevealEase)
            )
        }
    }

    val p = enterProgress.value.coerceIn(0f, 1f)
    val inv = 1f - p
    val distPx = with(density) { VelorixTransitionTokens.StaggerDistanceDp.toPx() }
    val blurDp = if (allowBlur && shown) VelorixTransitionTokens.StaggerBlurDp * inv else 0.dp
    val finalAlpha = if (shown) p else exitAlpha.value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = if (shown) distPx * inv else 0f
                alpha = finalAlpha
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
        content = content
    )
}

/**
 * Jetpack Compose port of transitions.dev "Tabs sliding" (`.t-tabs` / `.t-tabs-pill`).
 *
 * Measures each tab's actual offset & width, snaps on first paint/resize without animation,
 * and tweens the active pill's `translateX` and `width` over `250ms cubic-bezier(0.22, 1, 0.36, 1)`.
 * Respects system reduced motion.
 */
@Composable
fun VelorixSlidingTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    barColor: Color = VelorixTransitionTokens.TabsBarBg,
    pillColor: Color = VelorixTransitionTokens.TabsPillBg,
    activeTextColor: Color = VelorixTransitionTokens.TabsTextActive,
    mutedTextColor: Color = VelorixTransitionTokens.TabsTextMuted,
    tabHeight: Dp = 36.dp,
    fontSize: TextUnit = 12.sp,
    testTagPrefix: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val appReducedMotion = LocalVelorixReduceAnimation.current
    val reducedMotion = appReducedMotion || remember(context) { isVelorixReducedMotionEnabled(context) }

    val tabPositions = remember(labels.size) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val pillX = remember { Animatable(0f) }
    val pillW = remember { Animatable(0f) }
    var hasSnapped by remember { mutableStateOf(false) }

    val targetBounds = tabPositions[selectedIndex]
    LaunchedEffect(selectedIndex, targetBounds, reducedMotion) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val (tx, tw) = bounds
        if (!hasSnapped || reducedMotion) {
            pillX.snapTo(tx)
            pillW.snapTo(tw)
            hasSnapped = true
        } else {
            val spec = tween<Float>(VelorixTransitionTokens.TABS_DUR_MS, easing = VelorixTransitionTokens.TabsEase)
            launch { pillX.animateTo(tx, spec) }
            pillW.animateTo(tw, spec)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(48.dp))
            .background(barColor)
            .padding(3.dp)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || labels.isEmpty()) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        val next = (selectedIndex + 1).coerceAtMost(labels.lastIndex)
                        if (next != selectedIndex) onSelect(next)
                        true
                    }
                    Key.DirectionLeft -> {
                        val prev = (selectedIndex - 1).coerceAtLeast(0)
                        if (prev != selectedIndex) onSelect(prev)
                        true
                    }
                    Key.MoveHome -> {
                        if (selectedIndex != 0) onSelect(0)
                        true
                    }
                    Key.MoveEnd -> {
                        if (selectedIndex != labels.lastIndex) onSelect(labels.lastIndex)
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Sliding pill behind tab labels (z-index: 0)
        if (hasSnapped && pillW.value > 0f) {
            val pillWidthDp = with(density) { pillW.value.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillX.value.roundToInt(), 0) }
                    .width(pillWidthDp)
                    .height(tabHeight)
                    .clip(RoundedCornerShape(48.dp))
                    .background(pillColor)
            )
        }

        Row(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val textColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (isSelected) activeTextColor else mutedTextColor,
                    animationSpec = if (reducedMotion) snap() else tween(
                        VelorixTransitionTokens.TABS_DUR_MS,
                        easing = VelorixTransitionTokens.TabsEase
                    ),
                    label = "sliding_tab_text_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                        .height(tabHeight)
                        .onGloballyPositioned { coords ->
                            val x = coords.positionInParent().x
                            val w = coords.size.width.toFloat()
                            val prev = tabPositions[index]
                            if (prev == null || prev.first != x || prev.second != w) {
                                tabPositions[index] = x to w
                            }
                        }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clip(RoundedCornerShape(48.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                        .padding(horizontal = 14.dp)
                        .then(
                            if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_${index}") else Modifier
                        )
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = fontSize,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = (-0.08).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Jetpack Compose port of transitions.dev "Card hover tilt" (3D tilt, `.t-tilt` / `.t-tilt-card`).
 *
 * Uses `PointerEventPass.Initial` so it reacts smoothly to hover and touch-drag without blocking
 * parent paging or vertical scrolling. Tilts with `400ms` follow / `1000ms` return
 * (`cubic-bezier(0.22, 1, 0.36, 1)`) and overlays a soft 3-circle screen-blend glare fading to
 * `0.32f` opacity over `300ms`. Respects system reduced motion.
 */
@Composable
fun VelorixTiltCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    maxTiltDeg: Float = 8f,
    clipContent: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }

    var cardWidth by remember { mutableFloatStateOf(1f) }
    var cardHeight by remember { mutableFloatStateOf(1f) }
    var isTilting by remember { mutableStateOf(false) }
    var glareX by remember { mutableFloatStateOf(0.5f) }
    var glareY by remember { mutableFloatStateOf(0.5f) }

    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val glareAlpha = remember { Animatable(0f) }

    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isTilting, targetRotX, targetRotY, reducedMotion) {
        if (reducedMotion) {
            rotX.snapTo(0f)
            rotY.snapTo(0f)
            glareAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        val dur = if (isTilting) VelorixTransitionTokens.TILT_FOLLOW_DUR_MS else VelorixTransitionTokens.TILT_RETURN_DUR_MS
        val tiltSpec = tween<Float>(dur, easing = VelorixTransitionTokens.TiltEase)
        launch { rotX.animateTo(if (isTilting) targetRotX else 0f, tiltSpec) }
        launch { rotY.animateTo(if (isTilting) targetRotY else 0f, tiltSpec) }
        glareAlpha.animateTo(
            targetValue = if (isTilting) VelorixTransitionTokens.TILT_GLARE_OPACITY else 0f,
            animationSpec = tween(VelorixTransitionTokens.TILT_GLARE_FADE_MS, easing = VelorixTransitionTokens.TiltEase)
        )
    }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                cardWidth = size.width.toFloat().coerceAtLeast(1f)
                cardHeight = size.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(reducedMotion, maxTiltDeg) {
                if (reducedMotion) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val nx = (change.position.x / cardWidth).coerceIn(0f, 1f)
                            val ny = (change.position.y / cardHeight).coerceIn(0f, 1f)
                            glareX = nx
                            glareY = ny
                            targetRotY = (nx - 0.5f) * 2f * maxTiltDeg
                            targetRotX = (0.5f - ny) * 2f * maxTiltDeg
                            isTilting = true
                        } else if (isTilting) {
                            isTilting = false
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    cameraDistance = VelorixTransitionTokens.TILT_CAMERA_DISTANCE * density
                    rotationX = rotX.value
                    rotationY = rotY.value
                    clip = false
                }
                .then(if (clipContent) Modifier.clip(shape) else Modifier)
        ) {
            content()

            if (glareAlpha.value > 0.005f) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(shape)
                        .graphicsLayer { alpha = glareAlpha.value.coerceIn(0f, 1f) }
                ) {
                    val center = Offset(size.width * glareX, size.height * glareY)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color.White.copy(alpha = 0.48f),
                            0.52f to Color.White.copy(alpha = 0.06f),
                            0.84f to Color.Transparent,
                            center = center,
                            radius = 95.dp.toPx()
                        ),
                        radius = 95.dp.toPx(),
                        center = center,
                        blendMode = BlendMode.Screen
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color.White.copy(alpha = 0.22f),
                            0.58f to Color.White.copy(alpha = 0.04f),
                            0.78f to Color.Transparent,
                            center = center,
                            radius = 200.dp.toPx()
                        ),
                        radius = 200.dp.toPx(),
                        center = center,
                        blendMode = BlendMode.Screen
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color.White.copy(alpha = 0.10f),
                            0.88f to Color.Transparent,
                            center = center,
                            radius = 360.dp.toPx()
                        ),
                        radius = 360.dp.toPx(),
                        center = center,
                        blendMode = BlendMode.Screen
                    )
                }
            }
        }
    }
}

/**
 * Natural spring-driven staggered entrance for cards, header badges, and feed items.
 * Glides gently upward with a subtle scale settle (`startScale -> 1f`), opacity fade, and
 * optional optical unblur on API 31+. Automatically bypassed when reduced motion is enabled
 * or `LocalVelorixReduceAnimation` is true. Capped at index 6 so deep scrolling stays instant.
 */
fun Modifier.velorixStaggeredEntrance(
    index: Int,
    visible: Boolean = true,
    staggerStepMs: Long = 32L,
    slideDp: Dp = 14.dp,
    startScale: Float = 0.972f,
    enableBlur: Boolean = false
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceAnim = LocalVelorixReduceAnimation.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val shouldSkip = reducedMotion || reduceAnim
    val allowBlur = enableBlur && !reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var hasEntered by remember { mutableStateOf(shouldSkip) }
    val progress = remember { Animatable(if (shouldSkip && visible) 1f else 0f) }

    LaunchedEffect(visible, shouldSkip) {
        if (!visible) return@LaunchedEffect
        if (shouldSkip || hasEntered) {
            progress.snapTo(1f)
            hasEntered = true
            return@LaunchedEffect
        }
        val delayMs = (index.coerceIn(0, 5)) * staggerStepMs
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = VeloRixMotion.defaultSpatial(reduceMotion = false)
        )
        hasEntered = true
    }

    val slidePx = remember(density, slideDp) { with(density) { slideDp.toPx() } }
    val blurEffects = remember(allowBlur, density) {
        if (allowBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val maxR = (4.5f * density.density).roundToInt().coerceIn(1, 12)
            Array(maxR + 1) { r ->
                if (r <= 0) null
                else AndroidRenderEffect.createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyArray()
        }
    }

    graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.04f)
        val inv = (1f - p).coerceIn(0f, 1f)
        val scale = startScale + (1f - startScale) * p
        translationY = slidePx * inv
        scaleX = scale
        scaleY = scale
        alpha = p.coerceIn(0f, 1f)
        if (allowBlur && blurEffects.isNotEmpty()) {
            val idx = (inv * (blurEffects.size - 1)).roundToInt().coerceIn(0, blurEffects.lastIndex)
            renderEffect = blurEffects[idx]
        } else {
            renderEffect = null
        }
    }
}

/**
 * Living, organic breathing pulse for LIVE status dots, active streak flames,
 * and claimable reward indicators. Reads animated state strictly in the Draw/layer phase.
 */
fun Modifier.velorixAmbientPulse(
    enabled: Boolean = true,
    minAlpha: Float = 0.58f,
    maxAlpha: Float = 1f,
    minScale: Float = 1f,
    maxScale: Float = 1.08f,
    durationMs: Int = 1450
): Modifier = composed {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceAnim = LocalVelorixReduceAnimation.current
    if (!enabled || reducedMotion || reduceAnim) return@composed this

    val infinite = rememberInfiniteTransition(label = "velorix_ambient_pulse")
    val pulseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_t"
    )
    graphicsLayer {
        val pulse = pulseState.value
        val sc = minScale + (maxScale - minScale) * pulse
        scaleX = sc
        scaleY = sc
        alpha = minAlpha + (maxAlpha - minAlpha) * pulse
    }
}

/**
 * Subtle diagonal specular sheen sweep across claimable reward cards and primary CTAs.
 * Reads animated state strictly in the Draw phase so zero recompositions occur per frame.
 */
fun Modifier.velorixShimmerSweep(
    enabled: Boolean = true,
    sweepColor: Color = Color.White.copy(alpha = 0.24f),
    durationMs: Int = 2600,
    pauseMs: Int = 1100
): Modifier = composed {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceAnim = LocalVelorixReduceAnimation.current
    if (!enabled || reducedMotion || reduceAnim) return@composed this

    val infinite = rememberInfiniteTransition(label = "velorix_shimmer_sweep")
    val progressState = infinite.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = durationMs,
                delayMillis = pauseMs,
                easing = CubicBezierEasing(0.28f, 0.0f, 0.22f, 1.0f)
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )
    val sweepColors = remember(sweepColor) { listOf(Color.Transparent, sweepColor, Color.Transparent) }

    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawWithContent
        val progress = progressState.value
        if (progress < -0.3f || progress > 1.3f) return@drawWithContent
        val bandWidth = (w * 0.34f).coerceAtLeast(36f)
        val centerX = w * progress
        val brush = Brush.linearGradient(
            colors = sweepColors,
            start = Offset(centerX - bandWidth, 0f),
            end = Offset(centerX + bandWidth * 0.6f, h)
        )
        drawRect(brush = brush)
    }
}

/**
 * Crisp hardware-accelerated slide + fade transition when opening or dismissing a Tournament
 * Detail view from the feed (zero blur/scale overlap lag).
 */
fun velorixTournamentMorphTransition(
    isOpening: Boolean,
    reduceMotion: Boolean = false
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(tween(110)) togetherWith fadeOut(tween(90))
    }
    val enterFade = fadeIn(tween(durationMillis = 150, easing = FastOutSlowInEasing))
    val exitFade = fadeOut(tween(durationMillis = 110, easing = FastOutSlowInEasing))
    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = 180,
        easing = VelorixTransitionTokens.ResizeEasing
    )
    return if (isOpening) {
        (slideInHorizontally(animationSpec = slideSpec, initialOffsetX = { (it * 0.10f).roundToInt() }) + enterFade) togetherWith
            (slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = { -(it * 0.06f).roundToInt() }) + exitFade)
    } else {
        (slideInHorizontally(animationSpec = slideSpec, initialOffsetX = { -(it * 0.06f).roundToInt() }) + enterFade) togetherWith
            (slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = { (it * 0.10f).roundToInt() }) + exitFade)
    }
}
