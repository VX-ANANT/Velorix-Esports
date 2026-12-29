package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dynamic, display-aware metrics derived from available container width, device aspect ratio,
 * and user fontScale so cards, headers, and gutters adapt cleanly across small phones (< 360.dp),
 * standard phones (360..430.dp), foldables, and tablets (>= 600.dp).
 */
@Immutable
data class VelorixDisplayMetrics(
    val availableWidth: Dp,
    val isCompactPhone: Boolean,
    val isWideScreen: Boolean,
    val fontScale: Float,
    val gutter: Dp,
    val sectionSpacing: Dp,
    val missionCardWidth: Dp,
    val secondaryCardWidth: Dp,
    val headerIconSize: Dp,
    val headerAvatarSize: Dp,
    val maxContentWidth: Dp
)

@Composable
fun rememberVelorixDisplayMetrics(availableWidth: Dp? = null): VelorixDisplayMetrics {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val width = availableWidth ?: configuration.screenWidthDp.dp
    val fontScale = density.fontScale.coerceIn(0.85f, 1.5f)
    return remember(width, fontScale) {
        val isCompact = width < 360.dp
        val isWide = width >= 600.dp
        val gutter = when {
            isCompact -> 12.dp
            isWide -> 20.dp
            else -> 14.dp
        }
        val contentBudget = (width - gutter * 2).coerceAtLeast(240.dp)
        val missionW = when {
            isWide -> 288.dp
            isCompact -> (contentBudget * 0.80f).coerceIn(216.dp, 250.dp)
            else -> (width * 0.71f).coerceIn(238.dp, 274.dp)
        }
        val secondaryW = when {
            isWide -> 268.dp
            isCompact -> (contentBudget * 0.76f).coerceIn(206.dp, 240.dp)
            else -> (width * 0.67f).coerceIn(222.dp, 258.dp)
        }
        VelorixDisplayMetrics(
            availableWidth = width,
            isCompactPhone = isCompact,
            isWideScreen = isWide,
            fontScale = fontScale,
            gutter = gutter,
            sectionSpacing = if (isCompact) 10.dp else 11.dp,
            missionCardWidth = missionW,
            secondaryCardWidth = secondaryW,
            headerIconSize = if (isCompact) 34.dp else 36.dp,
            headerAvatarSize = if (isCompact) 36.dp else 40.dp,
            maxContentWidth = if (isWide) 760.dp else Dp.Unspecified
        )
    }
}

/**
 * Current status bar top inset as Dp so scrolling LazyColumns can apply it inside
 * `contentPadding` instead of clipping items with `.statusBarsPadding()`.
 */
@Composable
fun velorixStatusBarTopPadding(): Dp {
    return WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
}

/**
 * Horizontal safe insets respecting display cutouts / curved edges on landscape or punch-hole devices.
 */
@Composable
fun velorixHorizontalCutoutInsets(): WindowInsets {
    return WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
}

/**
 * Soft multi-stop gradient fade under the translucent status bar so scrolled content dissolves
 * smoothly behind clock & system icons rather than getting sliced sharply at a hard horizontal edge.
 */
@Composable
fun VelorixTopFadeScrim(
    modifier: Modifier = Modifier,
    pageColor: Color = MaterialTheme.colorScheme.background,
    scrollFactor: Float = 1f
) {
    BitChordTopFadeBlur(
        modifier = modifier,
        chromeHeight = 80.dp,
        scrimColor = pageColor,
        backdrop = LocalAppBackdrop.current,
        hazeState = LocalVelorixHazeState.current,
        scrollFactor = scrollFactor
    )
}

/**
 * Smooth cinema-grade directional push-slide + optical crossfade transition.
 * Slides a refined ~18% fraction instead of slamming 100% full width so switching pages
 * feels effortless, weighted, and completely free of visual stuttering.
 */
fun <S> velorixPushSlideTransition(
    direction: Int,
    durationMs: Int = 180
): ContentTransform {
    val dir = if (direction >= 0) 1 else -1
    val smoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val exitDuration = (durationMs * 0.67f).toInt().coerceAtLeast(90)
    val enter = slideInHorizontally(
        animationSpec = tween(durationMillis = durationMs, easing = smoothEase),
        initialOffsetX = { fullWidth -> (dir * fullWidth * 0.06f).toInt() }
    ) + fadeIn(
        animationSpec = tween(durationMillis = durationMs, easing = smoothEase),
        initialAlpha = 0f
    )
    val exit = slideOutHorizontally(
        animationSpec = tween(durationMillis = exitDuration, easing = smoothEase),
        targetOffsetX = { fullWidth -> (-dir * fullWidth * 0.04f).toInt() }
    ) + fadeOut(
        animationSpec = tween(durationMillis = exitDuration, easing = smoothEase),
        targetAlpha = 0f
    )
    return enter togetherWith exit
}

/**
 * Lightweight GPU-only focus/unfocus modifier using draw-phase `graphicsLayer` reads.
 * Intentionally avoids per-frame `RenderEffect` blur allocation during dual-screen tab overlaps
 * so tab and subpage transitions stay locked at 120 Hz.
 */
@Composable
fun AnimatedVisibilityScope.velorixFocusBlurModifier(): Modifier {
    val reduceMotion = LocalVelorixReduceAnimation.current
    val smoothEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val focusProgressState = transition.animateFloat(
        transitionSpec = {
            if (reduceMotion) tween(durationMillis = 1)
            else tween(durationMillis = 180, easing = smoothEase)
        },
        label = "page_focus_progress"
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 1f
            EnterExitState.PreEnter, EnterExitState.PostExit -> 0f
        }
    }

    return Modifier.graphicsLayer {
        val p = focusProgressState.value.coerceIn(0f, 1f)
        val scale = if (reduceMotion) 1f else (0.985f + 0.015f * p)
        scaleX = scale
        scaleY = scale
        alpha = p
    }
}

/**
 * Minimal, tactile spring press-scale feedback reading animated state strictly in the
 * draw/layer phase so pressing cards & buttons triggers zero recompositions.
 */
fun Modifier.velorixPressSpringScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.972f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "velorix_press_scale"
    )
    graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}
