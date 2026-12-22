package com.tournaments.velorix.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure visual Liquid Glass appearance primitives modelled 1:1 on BitChord's
 * `HighlightModifier.kt`, `InnerShadowModifier.kt`, `ShadowModifier.kt`, and `CoverPlaceholder.kt`.
 */

/**
 * Directional 1.dp specular rim highlight simulating light catching a beveled glass edge:
 * top-left White @ 24% -> mid White @ 6% -> bottom-right White @ 14%.
 */
fun Modifier.bitChordSpecularRim(
    shape: Shape,
    width: Dp = 1.dp,
    topLeftAlpha: Float = 0.24f,
    midAlpha: Float = 0.06f,
    bottomRightAlpha: Float = 0.14f
): Modifier = this.border(
    width = width,
    brush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = topLeftAlpha),
            0.5f to Color.White.copy(alpha = midAlpha),
            1.0f to Color.White.copy(alpha = bottomRightAlpha)
        )
    ),
    shape = shape
)

/**
 * Subtle inner glass bevel:
 * - 2.dp top-edge inner highlight (`Color.White.copy(0.08f)`)
 * - 4.dp bottom-edge inner shadow (`Color.Black.copy(0.35f)`)
 */
fun Modifier.bitChordInnerBevel(
    topAlpha: Float = 0.08f,
    bottomAlpha: Float = 0.35f
): Modifier = this.drawWithContent {
    drawContent()
    val topH = 2.dp.toPx()
    val botH = 4.dp.toPx()
    clipRect {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = topAlpha), Color.Transparent),
                startY = 0f,
                endY = topH
            ),
            topLeft = Offset.Zero,
            size = size.copy(height = topH)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = bottomAlpha)),
                startY = (size.height - botH).coerceAtLeast(0f),
                endY = size.height
            ),
            topLeft = Offset(0f, (size.height - botH).coerceAtLeast(0f)),
            size = size.copy(height = botH)
        )
    }
}

/**
 * Soft diffused ambient drop shadow lifting floating glass elements cleanly off OLED `#000000`.
 */
fun Modifier.bitChordAmbientShadow(
    shape: Shape,
    elevation: Dp = 24.dp,
    alpha: Float = 0.55f
): Modifier = this.shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = Color.Black.copy(alpha = alpha),
    spotColor = Color.Black.copy(alpha = alpha)
)

/**
 * Full BitChord glass surface stack:
 * ambient drop shadow + clipped translucent obsidian fill + inner glass bevel + directional specular rim.
 * Gracefully strips tint blending when `LocalVelorixDisableBlendEffects` is enabled.
 */
@Composable
fun Modifier.bitChordGlassSurface(
    shape: CornerBasedShape,
    surfaceTint: Color = Color.Black.copy(alpha = 0.91f),
    withShadow: Boolean = true,
    shadowElevation: Dp = 24.dp
): Modifier {
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val fillColor = when {
        reduceBlur -> Color.Black.copy(alpha = 0.96f)
        disableBlend -> Color.Black.copy(alpha = 0.93f)
        else -> surfaceTint
    }
    return this
        .then(if (withShadow) Modifier.bitChordAmbientShadow(shape, elevation = shadowElevation) else Modifier)
        .clip(shape)
        .background(fillColor)
        .bitChordInnerBevel()
        .bitChordSpecularRim(shape)
}

/**
 * Smooth obsidian-to-slate (`#0E1015` -> `#171A21`) shimmer placeholder modelled 1:1 on
 * BitChord's `CoverPlaceholder.kt`, preventing layout jumps while tournament banners load.
 */
@Composable
fun CoverPlaceholder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp
) {
    val reduceMotion = LocalVelorixReduceAnimation.current
    val shape = remember(cornerRadius) { ContinuousCornerShape(cornerRadius) }
    val base = Color(0xFF0E1015)
    val highlight = Color(0xFF171A21)

    if (reduceMotion) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(base)
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "cover_placeholder_shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cover_placeholder_shift"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to base,
                        0.5f to highlight,
                        1.0f to base
                    ),
                    start = Offset(shift * 420f, 0f),
                    end = Offset((shift + 1f) * 420f, 360f)
                )
            )
    )
}
