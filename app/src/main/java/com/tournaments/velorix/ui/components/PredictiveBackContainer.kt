package com.tournaments.velorix.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlin.math.pow

/**
 * Reusable Material 3 Expressive / Antigravity-style predictive back gesture container.
 *
 * Uses [PredictiveBackHandler] and drives all transforms strictly inside [graphicsLayer]
 * so every frame stays GPU-accelerated with zero recomposition overhead:
 * - Scales the foreground screen down smoothly toward the opposite side of the swipe edge.
 * - Drifts horizontally away from the swipe edge and subtly tracks vertical finger movement.
 * - Morphs corner radius up to 28.dp with soft elevation shadow so the sheet lifts cleanly.
 * - Snaps back with an interruptible spring if the user cancels the back gesture.
 */
@Composable
fun PredictiveBackContainer(
    enabled: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) { isVelorixReducedMotionEnabled(context) }

    val progress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var startTouchY by remember { mutableFloatStateOf(0f) }
    var touchYOffsetPx by remember { mutableFloatStateOf(0f) }
    var hasStartedGesture by remember { mutableStateOf(false) }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        hasStartedGesture = false
        try {
            progressFlow.collect { backEvent ->
                if (reduceMotion) return@collect
                if (!hasStartedGesture) {
                    hasStartedGesture = true
                    swipeEdge = backEvent.swipeEdge
                    startTouchY = backEvent.touchY
                }
                touchYOffsetPx = backEvent.touchY - startTouchY
                progress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            progress.snapTo(0f)
            touchYOffsetPx = 0f
            hasStartedGesture = false
            onBack()
        } catch (_: CancellationException) {
            // Interruptible spring snap-back when the user cancels the back swipe.
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            touchYOffsetPx = 0f
            hasStartedGesture = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val raw = progress.value
                if (raw <= 0.001f) {
                    scaleX = 1f
                    scaleY = 1f
                    translationX = 0f
                    translationY = 0f
                    shadowElevation = 0f
                    clip = false
                    return@graphicsLayer
                }

                // Decelerated cubic curve mirrors Material 3 Expressive / Antigravity sheet feel.
                val eased = 1f - (1f - raw).pow(2.2f)
                val isLeftEdge = swipeEdge == BackEventCompat.EDGE_LEFT

                val scale = 1f - (0.10f * eased)
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (isLeftEdge) 0.92f else 0.08f,
                    pivotFractionY = 0.5f
                )

                val maxShiftX = 36.dp.toPx()
                translationX = (if (isLeftEdge) maxShiftX else -maxShiftX) * eased

                val maxShiftY = 16.dp.toPx()
                translationY = (touchYOffsetPx * 0.06f * eased).coerceIn(-maxShiftY, maxShiftY)

                val cornerPx = 28.dp.toPx() * eased
                clip = true
                shape = RoundedCornerShape(cornerPx)
                shadowElevation = 12.dp.toPx() * eased
            }
    ) {
        content()
    }
}
