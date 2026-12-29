package com.tournaments.velorix.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.tournaments.velorix.ui.motion.VeloRixMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Curated 4-color palettes read from back of the wave to its front:
 * `[deep, vivid, light, pale]`.
 */
object SweepPalettes {
    val Kit = listOf(
        Color(0xFF35D6F2),
        Color(0xFF2F7DFF),
        Color(0xFF5A4BFF),
        Color(0xFF9A4DFF)
    )
    val Green = listOf(
        Color(0xFF009646),
        Color(0xFF35BA00),
        Color(0xFF8CEB5A),
        Color(0xFFC4FF78)
    )
    val Ocean = listOf(
        Color(0xFF18C8FF),
        Color(0xFF2F6BFF),
        Color(0xFF5B3DFF),
        Color(0xFF19E0C4)
    )
    val Sunset = listOf(
        Color(0xFFFFC233),
        Color(0xFFFF7A2F),
        Color(0xFFFF3D6E),
        Color(0xFFB45CFF)
    )
    val Candy = listOf(
        Color(0xFFFF5AC8),
        Color(0xFFFFC233),
        Color(0xFF30D5FF),
        Color(0xFF8A5CFF)
    )
    val Mono = listOf(
        Color(0xFFF0F0F5),
        Color(0xFFB9BCC8),
        Color(0xFFF0F0F5),
        Color(0xFF8F93A3)
    )
}

/**
 * Per-turn tuning parameters mirroring `SWEEP` in `glass-sweep.ts`.
 */
@Immutable
data class SweepTune(
    val gatherMs: Int = 260,
    val runMs: Int = 980,
    val releaseMs: Int = 260,
    val dusk: Float = 0.09f,
    val soft: Float = 0.34f,
    val curve: Float = 0.14f,
    val leanScale: Float = 0.032f,
    val leanShiftPx: Float = 26f,
    val particleCount: Int = 18
)

/** Global defaults read when a sweep begins. */
object SweepDefaults {
    var from: GlassSweepFrom = GlassSweepFrom.TOP
    var colors: List<Color> = SweepPalettes.Kit
    var tune: SweepTune = SweepTune()
}

internal data class SweepParticle(
    val u: Float,
    val speed: Float,
    val radiusDp: Float,
    val wobble: Float,
    val phase: Float
)

/**
 * Native Jetpack Compose controller for `sweepPage` / `pullPage`.
 *
 * Flow:
 * 1. Waits for `work` without moving the page. If `work` throws, releases cleanly.
 * 2. Gathers/leans the page slightly toward the wave origin (`from` / `originFraction`).
 * 3. Runs `change()` inside the turn as the curved 4-color wave (or radial ring from `CENTER`)
 *    sweeps across the screen with leading crest highlight, ahead-of-front particles,
 *    and subtle edge blur on Android 12+ (`API 31+`).
 * 4. Releases the page smoothly back to rest. Pressing/tapping ends the tail early.
 */
@Stable
class SweepController {
    val waveProgress = Animatable(0f)
    val leanProgress = Animatable(0f)
    val duskAlpha = Animatable(0f)
    val pullProgress = Animatable(0f)

    var isSweeping by mutableStateOf(false)
        private set
    var activeFrom by mutableStateOf(SweepDefaults.from)
        private set
    var activeColors by mutableStateOf(SweepDefaults.colors)
        private set
    var activeOrigin by mutableStateOf(Offset(0.5f, 0.5f))
        private set
    var activeTune by mutableStateOf(SweepDefaults.tune)
        private set
    var dismissRequested by mutableStateOf(false)
        private set

    internal val particles: List<SweepParticle> = List(24) { idx ->
        val seed = (idx * 73 + 19) % 97
        SweepParticle(
            u = (seed / 97f),
            speed = 0.85f + ((idx * 37) % 100) / 220f,
            radiusDp = 1.6f + ((idx * 29) % 10) * 0.24f,
            wobble = 0.015f + ((idx * 17) % 10) * 0.004f,
            phase = (idx * 1.37f)
        )
    }

    /** Continuous lean preview for Slide-to-Confirm gestures before committing [sweepPage]. */
    suspend fun pullPage(fraction: Float, from: GlassSweepFrom = SweepDefaults.from) {
        if (isSweeping) return
        activeFrom = from
        pullProgress.snapTo(fraction.coerceIn(0f, 1f))
    }

    /** End a running sweep tail early (e.g., on user tap/key press). */
    fun dismissTail() {
        if (isSweeping && waveProgress.value > 0.35f) {
            dismissRequested = true
        }
    }

    /**
     * Executes [work], then turns the screen with [change] behind a directional wave or radial ring.
     * Returns `false` when reduced motion disables the animation (after running [work] and [change]).
     */
    suspend fun sweepPage(
        from: GlassSweepFrom = SweepDefaults.from,
        colors: List<Color>? = null,
        originFraction: Offset = when (from) {
            GlassSweepFrom.TOP -> Offset(0.5f, 0f)
            GlassSweepFrom.BOTTOM -> Offset(0.5f, 1f)
            GlassSweepFrom.LEFT -> Offset(0f, 0.5f)
            GlassSweepFrom.RIGHT -> Offset(1f, 0.5f)
            GlassSweepFrom.CENTER -> Offset(0.5f, 0.82f)
        },
        tune: SweepTune = SweepDefaults.tune,
        reduceMotion: Boolean = false,
        work: suspend () -> Unit = {},
        change: () -> Unit = {}
    ): Boolean {
        if (isSweeping) return false
        if (reduceMotion) {
            work()
            change()
            return false
        }

        isSweeping = true
        dismissRequested = false
        activeFrom = from
        activeColors = if (!colors.isNullOrEmpty() && colors.size >= 2) colors else SweepDefaults.colors
        activeOrigin = originFraction
        activeTune = tune

        try {
            // 1. Wait on async work before moving anything
            work()

            // 2. Gather / lean in toward origin
            val gatherEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            coroutineScope {
                launch { leanProgress.animateTo(1f, tween(tune.gatherMs, easing = gatherEase)) }
                launch { duskAlpha.animateTo(tune.dusk, tween(tune.gatherMs, easing = gatherEase)) }
            }

            // 3. Fire state/page change as wave leaves so the new page emerges behind it
            launchChangeSafely(change)

            // 4. Cross the screen with the wave (or ring from CENTER)
            waveProgress.snapTo(0f)
            coroutineScope {
                val waveJob = launch {
                    waveProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(tune.runMs, easing = LinearEasing)
                    )
                }
                launch {
                    delay((tune.runMs * 0.22f).toLong())
                    leanProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                }
                launch {
                    delay((tune.runMs * 0.35f).toLong())
                    duskAlpha.animateTo(0f, tween(tune.releaseMs, easing = LinearEasing))
                }
                while (waveJob.isActive) {
                    if (dismissRequested) {
                        waveJob.cancel()
                        break
                    }
                    delay(16L)
                }
            }
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Work rejected: release page cleanly without calling change()
            return false
        } finally {
            coroutineScope {
                launch { leanProgress.animateTo(0f, VeloRixMotion.fastSpatial(false)) }
                launch { duskAlpha.animateTo(0f, VeloRixMotion.fastEffects()) }
                launch { pullProgress.animateTo(0f, VeloRixMotion.fastSpatial(false)) }
            }
            waveProgress.snapTo(0f)
            isSweeping = false
            dismissRequested = false
        }
    }

    private fun launchChangeSafely(change: () -> Unit) {
        change()
    }
}

@Composable
fun rememberSweepController(): SweepController = remember { SweepController() }

/**
 * Wraps a screen or navigation host so [SweepController] can lean the content toward the wave
 * origin, dim it softly (`dusk`), apply optional API 31+ front-edge blur, and paint the curved
 * 4-color wave / expanding ring + particles over it without blocking touches after the front passes.
 */
@Composable
fun GlassSweepHost(
    controller: SweepController,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val crestPath = remember { Path() }
    val blurEffects = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Array(7) { radius ->
                if (radius <= 0) null
                else AndroidRenderEffect.createBlurEffect(radius.toFloat(), radius.toFloat(), Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyArray()
        }
    }
    val showWaveCanvas by remember(controller) {
        androidx.compose.runtime.derivedStateOf {
            controller.isSweeping || controller.duskAlpha.value > 0.002f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(controller.isSweeping) {
                if (!controller.isSweeping) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    controller.dismissTail()
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val lean = maxOf(controller.leanProgress.value, controller.pullProgress.value)
                    val tune = controller.activeTune
                    val s = 1f - (tune.leanScale * lean)
                    scaleX = s
                    scaleY = s
                    when (controller.activeFrom) {
                        GlassSweepFrom.TOP -> translationY = -tune.leanShiftPx * lean
                        GlassSweepFrom.BOTTOM -> translationY = tune.leanShiftPx * lean
                        GlassSweepFrom.LEFT -> translationX = -tune.leanShiftPx * lean
                        GlassSweepFrom.RIGHT -> translationX = tune.leanShiftPx * lean
                        GlassSweepFrom.CENTER -> {
                            translationY = (controller.activeOrigin.y - 0.5f) * tune.leanShiftPx * 1.4f * lean
                            translationX = (controller.activeOrigin.x - 0.5f) * tune.leanShiftPx * 1.4f * lean
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && controller.isSweeping) {
                        val p = controller.waveProgress.value
                        val radiusInt = (sin(p * PI).toFloat() * 6f).toInt().coerceIn(0, 6)
                        renderEffect = if (radiusInt >= 1) blurEffects.getOrNull(radiusInt) else null
                    } else {
                        renderEffect = null
                    }
                }
        ) {
            content()
        }

        if (showWaveCanvas) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dusk = controller.duskAlpha.value
                val p = controller.waveProgress.value
                if (dusk > 0.002f) {
                    drawRect(Color.Black.copy(alpha = dusk.coerceIn(0f, 0.35f)))
                }
                if (!controller.isSweeping || p <= 0.001f) return@Canvas

                val colors = controller.activeColors
                val w = size.width
                val h = size.height
                val bandAlpha = (1f - ((p - 0.62f).coerceAtLeast(0f) / 0.38f)).coerceIn(0f, 1f) * 0.72f
                val bandThickness = maxOf(w, h) * controller.activeTune.soft
                val strokePx = 2.dp.toPx()

                if (controller.activeFrom == GlassSweepFrom.CENTER) {
                    val center = Offset(w * controller.activeOrigin.x, h * controller.activeOrigin.y)
                    val maxRadius = hypot(w.toDouble(), h.toDouble()).toFloat() * 1.15f
                    val radius = (maxRadius * p).coerceAtLeast(1f)
                    val inner = (radius - bandThickness).coerceAtLeast(0f)
                    val innerStop = (inner / radius).coerceIn(0f, 0.98f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.Transparent,
                            innerStop to Color.Transparent,
                            (innerStop + (1f - innerStop) * 0.25f) to colors[0].copy(alpha = bandAlpha),
                            (innerStop + (1f - innerStop) * 0.55f) to colors.getOrElse(1) { colors.last() }.copy(alpha = bandAlpha * 0.92f),
                            (innerStop + (1f - innerStop) * 0.80f) to colors.getOrElse(2) { colors.last() }.copy(alpha = bandAlpha * 0.78f),
                            0.97f to colors.last().copy(alpha = bandAlpha * 0.55f),
                            1f to Color.Transparent,
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = colors.last().copy(alpha = bandAlpha * 0.85f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val count = controller.activeTune.particleCount.coerceAtMost(controller.particles.size)
                    for (i in 0 until count) {
                        val pt = controller.particles[i]
                        val angle = pt.u * 2f * PI.toFloat() + sin(p * 6f + pt.phase) * pt.wobble * 6f
                        val dist = radius + (12.dp.toPx() + pt.speed * 42.dp.toPx()) * (1f - p * 0.35f)
                        val px = center.x + cos(angle) * dist
                        val py = center.y + sin(angle) * dist
                        drawCircle(
                            color = colors.last().copy(alpha = bandAlpha * 0.7f),
                            radius = pt.radiusDp.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                } else {
                    val isVertical = controller.activeFrom == GlassSweepFrom.TOP || controller.activeFrom == GlassSweepFrom.BOTTOM
                    val reverse = controller.activeFrom == GlassSweepFrom.BOTTOM || controller.activeFrom == GlassSweepFrom.RIGHT
                    val span = if (isVertical) h else w
                    val frontPos = if (reverse) span * (1f - p) else span * p
                    val bow = (if (isVertical) w else h) * controller.activeTune.curve * sin(p * PI).toFloat() * (if (reverse) -1f else 1f)

                    val startOff = if (isVertical) Offset(0f, frontPos - (if (reverse) -bandThickness else bandThickness)) else Offset(frontPos - (if (reverse) -bandThickness else bandThickness), 0f)
                    val endOff = if (isVertical) Offset(0f, frontPos) else Offset(frontPos, 0f)

                    val waveBrush = Brush.linearGradient(
                        0f to Color.Transparent,
                        0.22f to colors[0].copy(alpha = bandAlpha),
                        0.52f to colors.getOrElse(1) { colors.last() }.copy(alpha = bandAlpha * 0.92f),
                        0.78f to colors.getOrElse(2) { colors.last() }.copy(alpha = bandAlpha * 0.78f),
                        0.96f to colors.last().copy(alpha = bandAlpha * 0.52f),
                        1f to Color.Transparent,
                        start = startOff,
                        end = endOff
                    )
                    drawRect(brush = waveBrush)

                    crestPath.rewind()
                    if (isVertical) {
                        crestPath.moveTo(0f, frontPos)
                        crestPath.quadraticTo(w / 2f, frontPos + bow, w, frontPos)
                    } else {
                        crestPath.moveTo(frontPos, 0f)
                        crestPath.quadraticTo(frontPos + bow, h / 2f, frontPos, h)
                    }
                    drawPath(
                        path = crestPath,
                        color = colors.last().copy(alpha = bandAlpha * 0.82f),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    val count = controller.activeTune.particleCount.coerceAtMost(controller.particles.size)
                    val aheadDir = if (reverse) -1f else 1f
                    for (i in 0 until count) {
                        val pt = controller.particles[i]
                        val drift = aheadDir * (10.dp.toPx() + pt.speed * 38.dp.toPx())
                        val pos = if (isVertical) {
                            Offset(w * pt.u, frontPos + bow * sin(pt.u * PI).toFloat() + drift)
                        } else {
                            Offset(frontPos + bow * sin(pt.u * PI).toFloat() + drift, h * pt.u)
                        }
                        drawCircle(
                            color = colors.last().copy(alpha = bandAlpha * 0.65f),
                            radius = pt.radiusDp.dp.toPx(),
                            center = pos
                        )
                    }
                }
            }
        }
    }
}
