package com.tournaments.velorix.ui.components

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Apple's continuous corner — the squircle every iOS surface is cut to — rather
 * than the circular arc of a [androidx.compose.foundation.shape.RoundedCornerShape].
 *
 * A circular corner meets its straight edge with a jump in curvature, from none
 * to all of it, and that jump is the hard "shoulder" a rounded rectangle shows
 * next to an Apple one. Here the curvature ramps in over a cubic either side of
 * a shorter arc, the construction Figma's corner smoothing uses, with
 * [smoothing] the share of each corner's quarter-turn handed to those ramps.
 *
 * Each corner smooths into each of its two edges separately, as far as the
 * straight run of that edge leaves room. So a capsule keeps a true semicircular
 * end — the short edge has no straight run to ramp into — while its long edges
 * ease into the curve, which is how a continuous capsule is drawn; a circle
 * stays a circle. Every point of the curve lies on or inside the circular corner
 * of the same radius, so a surface clipped by the plain shape loses nothing.
 *
 * A [CornerBasedShape], so the backdrop's lens and highlight shaders, which read
 * corner radii off one, take it as they would the plain shape.
 */
class ContinuousCornerShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = GLASS_CORNER_SMOOTHING,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(percent: Int, smoothing: Float = GLASS_CORNER_SMOOTHING) :
        this(CornerSize(percent), CornerSize(percent), CornerSize(percent), CornerSize(percent), smoothing)

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = ContinuousCornerShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)

    @Transient
    private val outlineCache = object : LinkedHashMap<OutlineCacheKey, Outline>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<OutlineCacheKey, Outline>?): Boolean =
            size > 8
    }

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(size.toRect())
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(size.toRect())

        val ltr = layoutDirection == LayoutDirection.Ltr
        val maxRadius = size.minDimension / 2f
        val topLeft = (if (ltr) topStart else topEnd).coerceAtMost(maxRadius)
        val topRight = (if (ltr) topEnd else topStart).coerceAtMost(maxRadius)
        val bottomRight = (if (ltr) bottomEnd else bottomStart).coerceAtMost(maxRadius)
        val bottomLeft = (if (ltr) bottomStart else bottomEnd).coerceAtMost(maxRadius)
        val w = size.width
        val h = size.height
        val s = smoothing.coerceIn(0f, 1f)

        val key = OutlineCacheKey(w, h, topLeft, topRight, bottomRight, bottomLeft)
        synchronized(outlineCache) {
            outlineCache[key]?.let { return it }
        }

        val path = Path()
        // Clockwise from the top edge, each corner drawn from the edge running
        // into it ([inward] along that edge) to the edge leaving it ([outward]).
        path.moveTo(topLeft * (1 + edgeSmoothing(s, topLeft, topRight, w)), 0f)
        path.corner(
            cornerX = w, cornerY = 0f, radius = topRight,
            inwardX = 1f, inwardY = 0f, outwardX = 0f, outwardY = 1f,
            smoothingIn = edgeSmoothing(s, topRight, topLeft, w),
            smoothingOut = edgeSmoothing(s, topRight, bottomRight, h),
        )
        path.corner(
            cornerX = w, cornerY = h, radius = bottomRight,
            inwardX = 0f, inwardY = 1f, outwardX = -1f, outwardY = 0f,
            smoothingIn = edgeSmoothing(s, bottomRight, topRight, h),
            smoothingOut = edgeSmoothing(s, bottomRight, bottomLeft, w),
        )
        path.corner(
            cornerX = 0f, cornerY = h, radius = bottomLeft,
            inwardX = -1f, inwardY = 0f, outwardX = 0f, outwardY = -1f,
            smoothingIn = edgeSmoothing(s, bottomLeft, bottomRight, w),
            smoothingOut = edgeSmoothing(s, bottomLeft, topLeft, h),
        )
        path.corner(
            cornerX = 0f, cornerY = 0f, radius = topLeft,
            inwardX = 0f, inwardY = -1f, outwardX = 1f, outwardY = 0f,
            smoothingIn = edgeSmoothing(s, topLeft, bottomLeft, h),
            smoothingOut = edgeSmoothing(s, topLeft, topRight, w),
        )
        path.close()
        val outline = Outline.Generic(path)
        synchronized(outlineCache) {
            outlineCache[key] = outline
        }
        return outline
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContinuousCornerShape) return false
        return topStart == other.topStart && topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd && bottomStart == other.bottomStart &&
            smoothing == other.smoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }

    override fun toString(): String =
        "ContinuousCornerShape(topStart = $topStart, topEnd = $topEnd, bottomEnd = " +
            "$bottomEnd, bottomStart = $bottomStart, smoothing = $smoothing)"
}

private data class OutlineCacheKey(
    val width: Float,
    val height: Float,
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
)

/**
 * The same corners as this shape, cut continuous — see [ContinuousCornerShape].
 */
fun CornerBasedShape.continuous(smoothing: Float = GLASS_CORNER_SMOOTHING): CornerBasedShape =
    when (this) {
        is ContinuousCornerShape -> this
        else -> ContinuousCornerShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)
    }

/**
 * Convenience factory for uniform [androidx.compose.ui.unit.Dp] G2-continuous squircle corners.
 */
fun ContinuousCornerShape(
    radius: androidx.compose.ui.unit.Dp,
    smoothing: Float = GLASS_CORNER_SMOOTHING,
): ContinuousCornerShape {
    val size = CornerSize(radius)
    return ContinuousCornerShape(
        topStart = size,
        topEnd = size,
        bottomEnd = size,
        bottomStart = size,
        smoothing = smoothing,
    )
}

/**
 * Apple's corner smoothing, as the share of each corner's turn given over to the
 * curvature ramps. Figma calls 60% "iOS"; measured off Apple's own glass it
 * comes to a touch over that.
 */
const val GLASS_CORNER_SMOOTHING = 0.607f

/**
 * How much of [smoothing] a corner of [radius] can spend along an edge of
 * [length] whose other end has a corner of [otherRadius]: the straight run
 * between the two arcs is shared between them in proportion to their radii,
 * so neither ramp reaches into the other's.
 */
private fun edgeSmoothing(smoothing: Float, radius: Float, otherRadius: Float, length: Float): Float {
    if (radius <= 0f) return 0f
    val straight = (length - radius - otherRadius).coerceAtLeast(0f)
    val share = straight * radius / (radius + otherRadius)
    return smoothing.coerceAtMost(share / radius)
}

/**
 * One corner, from the end of the straight edge running into it to the start
 * of the straight edge leaving it. Zero intermediate object allocations.
 */
private fun Path.corner(
    cornerX: Float,
    cornerY: Float,
    radius: Float,
    inwardX: Float,
    inwardY: Float,
    outwardX: Float,
    outwardY: Float,
    smoothingIn: Float,
    smoothingOut: Float,
) {
    if (radius <= 0f) {
        lineTo(cornerX, cornerY)
        return
    }
    val centerX = cornerX - inwardX * radius + outwardX * radius
    val centerY = cornerY - inwardY * radius + outwardY * radius

    // Incoming half metrics
    val inTurn = Math.toRadians(45.0 * smoothingIn)
    val inEdge = (1f + smoothingIn) * radius
    val inArcAlong = radius - radius * sin(inTurn).toFloat()
    val inArcDepth = radius * (1f - cos(inTurn).toFloat())
    val inC = radius * (tan(inTurn / 2.0) * cos(inTurn)).toFloat()
    val inB = (inEdge - inArcAlong - inC) / 3f
    val inA = 2f * inB

    lineTo(cornerX - inwardX * inEdge, cornerY - inwardY * inEdge)
    val arcStartX = cornerX - inwardX * inArcAlong + outwardX * inArcDepth
    val arcStartY = cornerY - inwardY * inArcAlong + outwardY * inArcDepth
    if (smoothingIn > 0f) {
        val d1 = inEdge - inA
        val d2 = d1 - inB
        cubicTo(
            cornerX - inwardX * d1, cornerY - inwardY * d1,
            cornerX - inwardX * d2, cornerY - inwardY * d2,
            arcStartX, arcStartY,
        )
    }

    // Outgoing half metrics
    val outTurn = Math.toRadians(45.0 * smoothingOut)
    val outEdge = (1f + smoothingOut) * radius
    val outArcAlong = radius - radius * sin(outTurn).toFloat()
    val outArcDepth = radius * (1f - cos(outTurn).toFloat())
    val outC = radius * (tan(outTurn / 2.0) * cos(outTurn)).toFloat()
    val outB = (outEdge - outArcAlong - outC) / 3f
    val outA = 2f * outB

    val startAngle = angleOf(arcStartX - centerX, arcStartY - centerY)
    val sweep = 90f - 45f * smoothingIn - 45f * smoothingOut
    arcTo(
        rect = Rect(centerX - radius, centerY - radius, centerX + radius, centerY + radius),
        startAngleDegrees = startAngle,
        sweepAngleDegrees = sweep,
        forceMoveTo = false,
    )
    if (smoothingOut > 0f) {
        val d1 = outEdge - outA - outB
        val d2 = outEdge - outA
        cubicTo(
            cornerX + outwardX * d1, cornerY + outwardY * d1,
            cornerX + outwardX * d2, cornerY + outwardY * d2,
            cornerX + outwardX * outEdge, cornerY + outwardY * outEdge,
        )
    } else {
        lineTo(
            cornerX + outwardX * outArcAlong - inwardX * outArcDepth,
            cornerY + outwardY * outArcAlong - inwardY * outArcDepth,
        )
    }
}

private fun angleOf(dx: Float, dy: Float): Float = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
