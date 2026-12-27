package com.tournaments.velorix.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.concentricShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Semantic AI & data-loading orb states inspired by `Jakubantalik/thinking-orbs`
 * and `yogesharc/thinking-orbs`. Pure 2D Jetpack Compose Canvas engine — zero external deps,
 * automatic dark/light ink, purpose-tuned inline vs hero dot densities, and reduced-motion support.
 */
enum class ThinkingOrbState(val semanticLabel: String) {
    /** Particles moving along tilted 3D orbits (general processing / joining / confirming). */
    WORKING("Working"),
    /** Scan meridian sweeping across a dotted Fibonacci globe (searching / syncing lobbies). */
    SEARCHING("Searching"),
    /** Latitude bands scrambling and locking cleanly into place (AI reasoning / ledger calculation). */
    SOLVING("Solving"),
    /** Acoustic waveform rolling through latitude rings (voice / audio / live listening). */
    LISTENING("Listening"),
    /** Constellation nodes wiring themselves together with moving packets (signing in / connecting). */
    CONNECTING("Connecting"),
    /** Three strands plaiting smoothly around a 3D sphere (onboarding / assembling profile). */
    WEAVING("Weaving"),
    /** Undulating multi-band sash (composing / drafting messages). */
    COMPOSING("Composing"),
    /** Calm harmonic ring slowly breathing (idle / ambient waiting). */
    BREATHING("Waiting"),
    /** Dotted outline morphing Circle -> Triangle -> Square -> Circle (shaping UI / transforming). */
    SHAPING("Shaping");

    companion object {
        // Convenience aliases aligned with yogesharc/thinking-orbs
        val Reasoning: ThinkingOrbState get() = SOLVING
        val Compacting: ThinkingOrbState get() = WEAVING
        val Retrying: ThinkingOrbState get() = CONNECTING
        val Idle: ThinkingOrbState get() = BREATHING
    }
}

private const val TWO_PI = (PI * 2.0).toFloat()

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun rotX(p: Vec3, a: Float): Vec3 {
    val c = cos(a)
    val s = sin(a)
    return Vec3(p.x, p.y * c - p.z * s, p.y * s + p.z * c)
}

private fun rotY(p: Vec3, a: Float): Vec3 {
    val c = cos(a)
    val s = sin(a)
    return Vec3(p.x * c + p.z * s, p.y, -p.x * s + p.z * c)
}

private fun rotZ(p: Vec3, a: Float): Vec3 {
    val c = cos(a)
    val s = sin(a)
    return Vec3(p.x * c - p.y * s, p.x * s + p.y * c, p.z)
}

private fun project(
    p: Vec3,
    cx: Float,
    cy: Float,
    radius: Float
): Triple<Float, Float, Float> {
    val persp = 1f / (2.7f - p.z * 0.72f)
    val scale = persp * 2.35f
    val depth01 = ((p.z + 1f) * 0.5f).coerceIn(0f, 1f)
    return Triple(cx + p.x * radius * scale, cy + p.y * radius * scale, depth01)
}

private fun fibonacciSphere(count: Int): List<Vec3> {
    val golden = (PI * (3.0 - sqrt(5.0))).toFloat()
    return List(count) { i ->
        val y = 1f - (i / max(1, count - 1).toFloat()) * 2f
        val r = sqrt(max(0f, 1f - y * y))
        val theta = golden * i
        Vec3(cos(theta) * r, y, sin(theta) * r)
    }
}

/**
 * Pure Compose 2D Canvas Thinking Orb.
 * Automatically picks sparse, crisp dot counts for inline sizes (`<= 28.dp`) and rich
 * spherical dot counts for hero/loading-card sizes (`> 28.dp`).
 */
@Composable
fun VelorixThinkingOrb(
    state: ThinkingOrbState = ThinkingOrbState.WORKING,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    color: Color = Color.Unspecified,
    accentColor: Color = Color.Unspecified,
    speedMultiplier: Float = 1f,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val isDark = LocalVelorixDarkTheme.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }

    val baseInk = when {
        color != Color.Unspecified -> color
        LocalContentColor.current != Color.Unspecified -> LocalContentColor.current
        isDark -> Color.White
        else -> Color(0xFF0F172A)
    }
    val resolvedColor by animateColorAsState(
        targetValue = baseInk,
        animationSpec = tween(240),
        label = "thinking_orb_ink"
    )
    val resolvedAccent = if (accentColor != Color.Unspecified) accentColor else resolvedColor

    val isInline = size <= 28.dp
    val durationMs = (5600f / speedMultiplier.coerceIn(0.4f, 2.5f)).toInt()

    val phase = if (reducedMotion) {
        0.22f
    } else {
        val infinite = rememberInfiniteTransition(label = "velorix_thinking_orb")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "velorix_thinking_orb_phase"
        )
        value
    }

    val spherePoints = remember(isInline) {
        fibonacciSphere(if (isInline) 28 else 72)
    }

    val a11yLabel = contentDescription ?: "${state.semanticLabel} indicator"

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = a11yLabel }
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = min(cx, cy) * 0.80f
        val baseDot = (min(this.size.width, this.size.height) * (if (isInline) 0.088f else 0.038f))
            .coerceAtLeast(1.1f)
        val t = phase * TWO_PI

        when (state) {
            ThinkingOrbState.WORKING -> drawWorkingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.SEARCHING -> drawSearchingOrb(cx, cy, r, baseDot, t, spherePoints, resolvedColor, resolvedAccent)
            ThinkingOrbState.SOLVING -> drawSolvingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.LISTENING -> drawListeningOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.CONNECTING -> drawConnectingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.WEAVING -> drawWeavingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.COMPOSING -> drawComposingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.BREATHING -> drawBreathingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
            ThinkingOrbState.SHAPING -> drawShapingOrb(cx, cy, r, baseDot, t, isInline, resolvedColor, resolvedAccent)
        }
    }
}

private fun DrawScope.drawWorkingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    // 3 tilted orbits with bright leading particles and fading trailing dots
    val orbitCount = if (isInline) 3 else 4
    val trailDots = if (isInline) 5 else 9
    for (o in 0 until orbitCount) {
        val tiltX = 0.55f + o * 0.62f
        val tiltZ = o * (PI.toFloat() / orbitCount) + 0.25f
        val speed = if (o % 2 == 0) 2f else -2f
        val headAngle = t * speed + o * 2.1f
        for (i in 0 until trailDots) {
            val a = headAngle - i * 0.28f
            val trailFade = 1f - (i.toFloat() / trailDots)
            var p = Vec3(cos(a), sin(a), 0f)
            p = rotX(p, tiltX)
            p = rotZ(p, tiltZ + t * 0.3f)
            val (px, py, d) = project(p, cx, cy, r)
            val dotColor = if (i == 0) accent else ink
            drawCircle(
                color = dotColor.copy(alpha = (0.16f + 0.84f * trailFade * (0.45f + 0.55f * d)).coerceIn(0f, 1f)),
                radius = baseDot * (0.55f + 0.72f * trailFade * (0.55f + 0.45f * d)),
                center = Offset(px, py)
            )
        }
    }
    // Subtle center nucleus
    drawCircle(
        color = accent.copy(alpha = 0.30f + 0.16f * sin(t * 2f)),
        radius = baseDot * 1.15f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawSearchingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    spherePoints: List<Vec3>,
    ink: Color,
    accent: Color
) {
    val scanAngle = t * 2f
    val rotSpeed = t
    spherePoints.forEach { raw ->
        val p = rotX(rotY(raw, rotSpeed), 0.32f)
        val (px, py, d) = project(p, cx, cy, r)
        val pointAngle = kotlin.math.atan2(p.x, p.z)
        val rawDiff = abs(((pointAngle - scanAngle + PI.toFloat() * 3f) % TWO_PI) - PI.toFloat())
        val scanGlow = (1f - (rawDiff / 0.62f)).coerceIn(0f, 1f)
        val alpha = (0.14f + 0.38f * d + 0.52f * scanGlow * (0.4f + 0.6f * d)).coerceIn(0f, 1f)
        val radius = baseDot * (0.52f + 0.38f * d + 0.58f * scanGlow)
        val col = if (scanGlow > 0.35f) accent else ink
        drawCircle(color = col.copy(alpha = alpha), radius = radius, center = Offset(px, py))
    }
}

private fun DrawScope.drawSolvingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    // Latitude bands scramble and click cleanly back into alignment
    val cycle = (t / TWO_PI)
    val scrambleAmount = sin(cycle * PI.toFloat()).let { s ->
        // Brief pause in solved state near 0 and 1
        ((s - 0.16f) / 0.84f).coerceIn(0f, 1f)
    }
    val smoothScramble = scrambleAmount * scrambleAmount * (3f - 2f * scrambleAmount)
    val rings = if (isInline) 4 else 6
    val dotsPerRing = if (isInline) 8 else 14

    for (band in 0 until rings) {
        val v = (band + 0.5f) / rings
        val lat = (v - 0.5f) * PI.toFloat() * 0.84f
        val ringR = cos(lat)
        val y = sin(lat)
        val bandShift = (if (band % 2 == 0) 1f else -1f) * smoothScramble * 1.45f * sin(t * 2f + band)
        val lockFlash = (1f - smoothScramble).coerceIn(0f, 1f)
        for (i in 0 until dotsPerRing) {
            val theta = (i.toFloat() / dotsPerRing) * TWO_PI + bandShift + t * 0.5f
            var p = Vec3(cos(theta) * ringR, y, sin(theta) * ringR)
            p = rotX(p, 0.36f)
            val (px, py, d) = project(p, cx, cy, r)
            val col = if (lockFlash > 0.65f && i % 2 == 0) accent else ink
            drawCircle(
                color = col.copy(alpha = (0.18f + 0.68f * d + 0.14f * lockFlash).coerceIn(0f, 1f)),
                radius = baseDot * (0.58f + 0.52f * d),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawListeningOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    val rings = if (isInline) 3 else 5
    val dots = if (isInline) 10 else 18
    for (ring in 0 until rings) {
        val latFrac = if (rings == 1) 0f else (ring.toFloat() / (rings - 1) - 0.5f) * 1.32f
        val baseRingR = sqrt(max(0.12f, 1f - latFrac * latFrac * 0.72f))
        val wave = sin(t * 3f - ring * 0.9f)
        val dynR = baseRingR * (0.86f + 0.18f * wave)
        for (i in 0 until dots) {
            val a = (i.toFloat() / dots) * TWO_PI + t * 0.4f
            val yOffset = latFrac * 0.78f + 0.09f * sin(a * 3f + t * 4f)
            var p = Vec3(cos(a) * dynR, yOffset, sin(a) * dynR)
            p = rotX(p, 0.42f)
            val (px, py, d) = project(p, cx, cy, r)
            val emphasis = (0.5f + 0.5f * wave).coerceIn(0f, 1f)
            val col = if (emphasis > 0.72f) accent else ink
            drawCircle(
                color = col.copy(alpha = (0.18f + 0.62f * d * (0.55f + 0.45f * emphasis)).coerceIn(0f, 1f)),
                radius = baseDot * (0.55f + 0.45f * d + 0.30f * emphasis),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawConnectingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    val nodeCount = if (isInline) 7 else 12
    val projected = ArrayList<Triple<Float, Float, Float>>(nodeCount)
    val golden = (PI * (3.0 - sqrt(5.0))).toFloat()
    for (i in 0 until nodeCount) {
        val y = 1f - (i / max(1, nodeCount - 1).toFloat()) * 2f
        val rad = sqrt(max(0f, 1f - y * y))
        val theta = golden * i
        var p = Vec3(cos(theta) * rad, y, sin(theta) * rad)
        p = rotX(rotY(p, t), 0.35f + 0.16f * sin(t))
        projected.add(project(p, cx, cy, r * 0.94f))
    }

    val linkDist = r * (if (isInline) 1.32f else 1.12f)
    val lineStroke = (baseDot * 0.42f).coerceAtLeast(0.8f)

    var edgeIdx = 0
    for (i in 0 until nodeCount) {
        for (j in i + 1 until nodeCount) {
            val a = projected[i]
            val b = projected[j]
            val dx = b.first - a.first
            val dy = b.second - a.second
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < linkDist) {
                val closeness = (1f - dist / linkDist).coerceIn(0f, 1f)
                val edgeAlpha = (closeness * (0.14f + 0.28f * ((a.third + b.third) * 0.5f))).coerceIn(0f, 0.5f)
                drawLine(
                    color = ink.copy(alpha = edgeAlpha),
                    start = Offset(a.first, a.second),
                    end = Offset(b.first, b.second),
                    strokeWidth = lineStroke,
                    cap = StrokeCap.Round
                )
                // Moving packet pulse along active edges
                if (edgeIdx % 3 == 0 && closeness > 0.22f) {
                    val u = ((t * 0.65f + edgeIdx * 0.29f) % 1f).let { if (it < 0f) it + 1f else it }
                    val px = a.first + dx * u
                    val py = a.second + dy * u
                    drawCircle(
                        color = accent.copy(alpha = (0.35f + 0.55f * closeness).coerceIn(0f, 1f)),
                        radius = baseDot * 0.58f,
                        center = Offset(px, py)
                    )
                }
                edgeIdx++
            }
        }
    }

    projected.forEach { (px, py, d) ->
        drawCircle(
            color = (if (d > 0.68f) accent else ink).copy(alpha = (0.30f + 0.70f * d).coerceIn(0f, 1f)),
            radius = baseDot * (0.68f + 0.58f * d),
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawWeavingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    val strands = 3
    val dotsPerStrand = if (isInline) 10 else 20
    for (s in 0 until strands) {
        val phaseOffset = s * (TWO_PI / strands)
        for (i in 0 until dotsPerStrand) {
            val u = i.toFloat() / dotsPerStrand
            val a = u * TWO_PI + t
            val braid = sin(a * 3f + phaseOffset + t * 2f) * 0.28f
            val rad = 0.86f + cos(a * 3f + phaseOffset) * 0.14f
            var p = Vec3(cos(a) * rad, braid, sin(a) * rad)
            p = rotX(p, 0.62f + s * 0.18f)
            p = rotZ(p, phaseOffset * 0.35f + t * 0.25f)
            val (px, py, d) = project(p, cx, cy, r)
            val col = if (s == 0) accent else ink
            drawCircle(
                color = col.copy(alpha = (0.20f + 0.74f * d).coerceIn(0f, 1f)),
                radius = baseDot * (0.55f + 0.52f * d),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawComposingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    val rows = if (isInline) 3 else 4
    val cols = if (isInline) 9 else 16
    for (row in 0 until rows) {
        val rowFrac = (row.toFloat() / max(1, rows - 1)) - 0.5f
        for (col in 0 until cols) {
            val u = col.toFloat() / (cols - 1)
            val x = (u - 0.5f) * 1.88f
            val y = rowFrac * 0.78f + sin(u * PI.toFloat() * 2.2f - t * 2f + row * 0.7f) * 0.24f
            val z = cos(u * PI.toFloat() * 2.2f - t * 2f + row * 0.7f) * 0.55f
            val (px, py, d) = project(Vec3(x, y, z), cx, cy, r * 0.92f)
            val envelope = sin(u * PI.toFloat()).coerceIn(0.2f, 1f)
            val colInk = if (row == 1 && u > 0.3f && u < 0.7f) accent else ink
            drawCircle(
                color = colInk.copy(alpha = (0.16f + 0.74f * d * envelope).coerceIn(0f, 1f)),
                radius = baseDot * (0.48f + 0.56f * d * envelope),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawBreathingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    val rings = if (isInline) 2 else 3
    val dots = if (isInline) 12 else 22
    val breathe = 0.5f + 0.5f * sin(t)
    for (ring in 0 until rings) {
        val ringScale = (0.58f + ring * 0.24f) * (0.86f + 0.16f * sin(t - ring * 0.7f))
        for (i in 0 until dots) {
            val a = (i.toFloat() / dots) * TWO_PI + (if (ring % 2 == 0) t * 0.25f else -t * 0.2f)
            val lobe = 1f + 0.08f * sin(a * 4f + t * 2f)
            val px = cx + cos(a) * r * ringScale * lobe
            val py = cy + sin(a) * r * ringScale * lobe
            val waveAlpha = 0.45f + 0.55f * sin(a * 2f - t * 2f)
            val col = if (ring == 0) accent else ink
            drawCircle(
                color = col.copy(alpha = (0.18f + 0.62f * waveAlpha * (0.6f + 0.4f * breathe)).coerceIn(0f, 1f)),
                radius = baseDot * (0.55f + 0.45f * waveAlpha),
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawShapingOrb(
    cx: Float,
    cy: Float,
    r: Float,
    baseDot: Float,
    t: Float,
    isInline: Boolean,
    ink: Color,
    accent: Color
) {
    // Morph cleanly: Circle (0) -> Triangle (1) -> Square (2) -> Circle (3)
    val morphPos = (t / TWO_PI) * 3f
    val seg = morphPos.toInt().coerceIn(0, 2)
    val rawF = morphPos - seg
    val f = rawF * rawF * (3f - 2f * rawF)
    val dots = if (isInline) 14 else 24

    fun polygonRadius(angle: Float, sides: Int): Float {
        val sector = TWO_PI / sides
        val local = (((angle + PI.toFloat() / 2f) % sector) + sector) % sector - sector / 2f
        return (cos(PI.toFloat() / sides) / cos(local)).coerceIn(0.65f, 1.35f)
    }

    for (i in 0 until dots) {
        val a = (i.toFloat() / dots) * TWO_PI + t * 0.35f
        val rCircle = 0.90f
        val rTri = polygonRadius(a, 3) * 0.78f
        val rSq = polygonRadius(a, 4) * 0.78f
        val rad = when (seg) {
            0 -> rCircle + (rTri - rCircle) * f
            1 -> rTri + (rSq - rTri) * f
            else -> rSq + (rCircle - rSq) * f
        }
        val px = cx + cos(a) * r * rad
        val py = cy + sin(a) * r * rad
        val highlight = 0.5f + 0.5f * sin(a * 2f - t * 2f)
        drawCircle(
            color = (if (highlight > 0.78f) accent else ink).copy(alpha = (0.30f + 0.68f * highlight).coerceIn(0f, 1f)),
            radius = baseDot * (0.62f + 0.45f * highlight),
            center = Offset(px, py)
        )
    }
}

/**
 * Compact glass pill combining a live [VelorixThinkingOrb] with smoothly swapping status text.
 */
@Composable
fun VelorixThinkingOrbPill(
    state: ThinkingOrbState,
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF38BDF8),
    orbSize: Dp = 18.dp
) {
    val isDark = LocalVelorixDarkTheme.current
    val pillBg = if (isDark) Color(0xFF121622).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.92f)
    val pillBorder = if (isDark) accentColor.copy(alpha = 0.28f) else Color(0xFFCBD5E1)
    val labelColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(pillBg)
            .border(1.dp, pillBorder, CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VelorixThinkingOrb(
            state = state,
            size = orbSize,
            color = labelColor.copy(alpha = 0.82f),
            accentColor = accentColor
        )
        VelorixTextStateSwap(
            text = label,
            color = labelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Sleek skeleton placeholder cards mimicking VeloRix Tournament cards, paired with a live
 * [VelorixThinkingOrb] header pill for seamless `VelorixSkeletonReveal` transitions.
 */
@Composable
fun VelorixSkeletonTournamentFeed(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
    orbState: ThinkingOrbState = ThinkingOrbState.SEARCHING,
    label: String = "Syncing live arena lobbies...",
    accentColor: Color = Color(0xFF38BDF8),
    cardCount: Int = 2
) {
    val isDark = LocalVelorixDarkTheme.current
    val cardBg = if (isDark) Color(0xFF0E1118) else Color.White
    val border = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
    val bone = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE2E8F0)
    val boneSoft = if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF1F5F9)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            VelorixThinkingOrbPill(
                state = orbState,
                label = label,
                accentColor = accentColor
            )
        }

        val skeletonHeroShape = concentricShape(22.dp, 14.dp, 1.dp, 16.dp)
        val skeletonStatShape = concentricShape(22.dp, 14.dp, 1.dp, 10.dp)
        repeat(cardCount) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(1.dp, border, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(skeletonHeroShape)
                        .background(boneSoft.copy(alpha = boneSoft.alpha * pulseAlpha))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bone.copy(alpha = bone.alpha * pulseAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(24.dp)
                            .clip(CircleShape)
                            .background(boneSoft.copy(alpha = boneSoft.alpha * pulseAlpha))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(skeletonStatShape)
                                .background(boneSoft.copy(alpha = boneSoft.alpha * pulseAlpha))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek skeleton placeholder rows mimicking Wallet ledger transactions, paired with a live
 * [VelorixThinkingOrb] status pill for seamless `VelorixSkeletonReveal` transitions.
 */
@Composable
fun VelorixSkeletonLedgerFeed(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
    orbState: ThinkingOrbState = ThinkingOrbState.SOLVING,
    label: String = "Syncing wallet ledger...",
    accentColor: Color = Color(0xFF10B981),
    rowCount: Int = 3
) {
    val isDark = LocalVelorixDarkTheme.current
    val cardBg = if (isDark) Color(0xFF0E1118) else Color.White
    val border = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
    val bone = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE2E8F0)
    val boneSoft = if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFF1F5F9)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            VelorixThinkingOrbPill(
                state = orbState,
                label = label,
                accentColor = accentColor
            )
        }

        repeat(rowCount) { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(boneSoft.copy(alpha = boneSoft.alpha * pulseAlpha))
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.70f else 0.56f)
                            .height(13.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bone.copy(alpha = bone.alpha * pulseAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(boneSoft.copy(alpha = boneSoft.alpha * pulseAlpha))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(bone.copy(alpha = bone.alpha * pulseAlpha))
                )
            }
        }
    }
}
