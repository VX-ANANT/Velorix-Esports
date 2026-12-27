package com.tournaments.velorix.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.tournaments.velorix.ui.components.ContinuousCornerShape

/**
 * Exact 3-step Concentric Border Radius system matching optical corner alignment:
 *
 * Given an outer container radius [outerRadius] (`R`), outer stroke [borderWidth] (`b`),
 * inner gap/padding [padding] (`p`), and the inner element's natural radius [desiredRadius] (`r0`):
 *
 * Total edge distance `d = borderWidth + padding`.
 * 1. **Concentric zone (`0 <= d <= R / 2`):** `R - d` (exact shared circle center).
 * 2. **Floor zone (`R / 2 < d <= R`):** `R / 2` (prevents pinched/sharp inner corners).
 * 3. **Recovery zone (`R < d < 2 * R`):** linear interpolation from `R / 2` back to `r0`.
 * 4. **Independent zone (`d >= 2 * R`):** `r0` (edges are far enough apart to stand alone).
 */
fun concentricRadius(
    outerRadius: Dp,
    padding: Dp,
    borderWidth: Dp = 0.dp,
    desiredRadius: Dp = outerRadius
): Dp {
    val r = outerRadius.value.coerceAtLeast(0f)
    if (r == 0f) return 0.dp

    val d = (borderWidth.value + padding.value).coerceAtLeast(0f)
    val floor = r * 0.5f
    val target = desiredRadius.value.coerceAtLeast(0f)

    val result = when {
        d <= floor -> r - d
        d <= r -> floor
        d < r * 2f -> {
            val t = (d - r) / r
            lerp(floor.dp, target.dp, t).value
        }
        else -> target
    }
    return result.coerceAtLeast(0f).dp
}

/**
 * Standard [RoundedCornerShape] derived with [concentricRadius].
 */
fun concentricShape(
    outerRadius: Dp,
    padding: Dp,
    borderWidth: Dp = 0.dp,
    desiredRadius: Dp = outerRadius
): RoundedCornerShape = RoundedCornerShape(
    concentricRadius(
        outerRadius = outerRadius,
        padding = padding,
        borderWidth = borderWidth,
        desiredRadius = desiredRadius
    )
)

/**
 * Continuous squircle corner shape derived with [concentricRadius] for Liquid Glass containers.
 */
fun concentricContinuousShape(
    outerRadius: Dp,
    padding: Dp,
    borderWidth: Dp = 0.dp,
    desiredRadius: Dp = outerRadius
): ContinuousCornerShape = ContinuousCornerShape(
    concentricRadius(
        outerRadius = outerRadius,
        padding = padding,
        borderWidth = borderWidth,
        desiredRadius = desiredRadius
    )
)

/**
 * Convenience container spec holding an outer card/popup's geometry so nested children
 * can derive optically aligned corners without manually repeating `R`, `b`, and `p`.
 */
@Immutable
data class ConcentricContainer(
    val outerRadius: Dp,
    val borderWidth: Dp = 0.dp
) {
    fun radius(padding: Dp, desiredRadius: Dp = outerRadius): Dp =
        concentricRadius(
            outerRadius = outerRadius,
            padding = padding,
            borderWidth = borderWidth,
            desiredRadius = desiredRadius
        )

    fun shape(padding: Dp, desiredRadius: Dp = outerRadius): RoundedCornerShape =
        concentricShape(
            outerRadius = outerRadius,
            padding = padding,
            borderWidth = borderWidth,
            desiredRadius = desiredRadius
        )

    fun continuousShape(padding: Dp, desiredRadius: Dp = outerRadius): ContinuousCornerShape =
        concentricContinuousShape(
            outerRadius = outerRadius,
            padding = padding,
            borderWidth = borderWidth,
            desiredRadius = desiredRadius
        )
}
