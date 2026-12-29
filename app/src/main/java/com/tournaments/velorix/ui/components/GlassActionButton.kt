package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.theme.InterFont
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class GlassActionMaterial { CLEAR, TINTED }

enum class GlassActionSize(
    val height: Dp,
    val fontSize: TextUnit,
    val horizontalPadding: Dp,
    val dropletGap: Dp,
    val iconSize: Dp
) {
    SM(32.dp, 12.sp, 14.dp, 8.dp, 15.dp),
    MD(40.dp, 13.sp, 18.dp, 9.dp, 17.dp),
    LG(48.dp, 14.sp, 22.dp, 10.dp, 19.dp)
}

enum class GlassActionState { IDLE, PENDING, SUCCESS, ERROR }

enum class GlassSweepFrom { TOP, BOTTOM, LEFT, RIGHT, CENTER }

/**
 * Optional full-screen/container color sweep triggered on [GlassActionButton] success.
 * Skips animation automatically when reduced motion is enabled, still calling [change].
 */
data class GlassSweepConfig(
    val from: GlassSweepFrom = GlassSweepFrom.CENTER,
    val colors: List<Color> = listOf(
        Color(0xFF0B3FB8),
        Color(0xFF0A6CFF),
        Color(0xFF5AA9FF),
        Color(0xFFD6E9FF)
    ),
    val change: (() -> Unit)? = null
)

/**
 * Native Jetpack Compose recreation of `GlassActionButton`
 * (https://liquidglass.onemorethink.dev/docs/action-button).
 *
 * State flow:
 * - **Idle:** Arrow (or custom [icon]) floats apart as a separate glass droplet.
 * - **Press:** Droplet stretches back on a quadratic Bézier gooey bridge and melts into the body.
 * - **Pending:** Single merged body; label morphs letter-by-letter to [pendingLabel] with a spinner.
 * - **Success:** Single merged body; [successLabel] + self-drawing checkmark, subtle glass swell
 *   and radial center light-up. Stays merged unless [resetAfterMs] > 0.
 * - **Error:** If [onAction] throws, droplet splits off again, [errorLabel] shows until next press,
 *   and [onActionError] receives the error.
 * - **Start over:** Changing [resetKey] splits the droplet off from any state and drops in-flight work.
 *
 * Keep to **one per screen** so the gooey droplet remains a signature interaction.
 */
@Composable
fun GlassActionButton(
    label: String,
    onAction: suspend () -> Unit,
    modifier: Modifier = Modifier,
    pendingLabel: String = label,
    successLabel: String = label,
    successPendingLabel: String? = null,
    errorLabel: String? = null,
    material: GlassActionMaterial = GlassActionMaterial.TINTED,
    size: GlassActionSize = GlassActionSize.MD,
    tintColor: Color = Color(0xFF0A6CFF),
    contentColor: Color = if (tintColor.luminance() > 0.5f) Color(0xFF09090B) else Color.White,
    enabled: Boolean = true,
    initialSuccess: Boolean = false,
    allowClickOnSuccess: Boolean = false,
    resetAfterMs: Long = 0L,
    resetKey: Any? = Unit,
    onSuccessClick: (suspend () -> Unit)? = null,
    onActionError: ((Throwable) -> Unit)? = null,
    onSweepTrigger: ((GlassSweepConfig) -> Unit)? = null,
    sweep: GlassSweepConfig? = null,
    icon: (@Composable (tint: Color, iconSize: Dp) -> Unit)? = null
) {
    val reduceMotion = LocalVelorixReduceAnimation.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var state by remember { mutableStateOf(if (initialSuccess) GlassActionState.SUCCESS else GlassActionState.IDLE) }
    var isReversing by remember { mutableStateOf(false) }
    var runGeneration by remember { mutableIntStateOf(0) }

    // 0f = droplet floating apart, 1f = droplet melted into pill body
    val mergeProgress = remember { Animatable(if (initialSuccess) 1f else 0f) }
    // Success swell & center light-up (0f = rest, 1f = peak)
    val successPulse = remember { Animatable(0f) }
    val checkDrawProgress = remember { Animatable(if (initialSuccess) 1f else 0f) }

    // Sync initialSuccess when external state changes cleanly
    LaunchedEffect(initialSuccess) {
        if (initialSuccess && state == GlassActionState.IDLE) {
            state = GlassActionState.SUCCESS
            if (reduceMotion) {
                mergeProgress.snapTo(1f)
                checkDrawProgress.snapTo(1f)
            } else {
                launch { mergeProgress.animateTo(1f, VeloRixMotion.defaultSpatial(false)) }
                launch { checkDrawProgress.animateTo(1f, VeloRixMotion.fastEffects()) }
            }
        } else if (!initialSuccess && state == GlassActionState.SUCCESS && resetAfterMs == 0L) {
            state = GlassActionState.IDLE
            if (reduceMotion) {
                mergeProgress.snapTo(0f)
                checkDrawProgress.snapTo(0f)
            } else {
                launch { mergeProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false)) }
                checkDrawProgress.snapTo(0f)
            }
        }
    }

    // Reset from any state when resetKey changes (drops any in-flight action result)
    LaunchedEffect(resetKey) {
        if (runGeneration > 0 || (state != GlassActionState.IDLE && !initialSuccess)) {
            runGeneration += 1
            isReversing = false
            state = GlassActionState.IDLE
            successPulse.snapTo(0f)
            checkDrawProgress.snapTo(0f)
            if (reduceMotion) {
                mergeProgress.snapTo(0f)
            } else {
                mergeProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
            }
        }
    }

    // Pull droplet closer during press; settle back if released without commit
    LaunchedEffect(isPressed, state, reduceMotion) {
        val target = when {
            state == GlassActionState.PENDING || state == GlassActionState.SUCCESS -> 1f
            isPressed -> 0.58f
            else -> 0f
        }
        if (reduceMotion) {
            mergeProgress.snapTo(target)
        } else {
            mergeProgress.animateTo(
                targetValue = target,
                animationSpec = if (target == 1f) {
                    VeloRixMotion.defaultSpatial(false)
                } else {
                    VeloRixMotion.fastSpatial(false)
                }
            )
        }
    }

    val activeLabel = when (state) {
        GlassActionState.IDLE -> label
        GlassActionState.PENDING -> if (isReversing) (successPendingLabel ?: pendingLabel) else pendingLabel
        GlassActionState.SUCCESS -> successLabel
        GlassActionState.ERROR -> errorLabel ?: label
    }

    val fillColor = when (material) {
        GlassActionMaterial.TINTED -> tintColor
        GlassActionMaterial.CLEAR -> Color.White.copy(alpha = 0.14f)
    }
    val rimTopColor = Color.White.copy(alpha = if (material == GlassActionMaterial.TINTED) 0.42f else 0.50f)
    val rimBottomColor = Color.White.copy(alpha = if (material == GlassActionMaterial.TINTED) 0.10f else 0.14f)

    val canPress = enabled &&
        state != GlassActionState.PENDING &&
        (state != GlassActionState.SUCCESS || allowClickOnSuccess)
    val announcement = when (state) {
        GlassActionState.PENDING -> if (isReversing) (successPendingLabel ?: pendingLabel) else pendingLabel
        GlassActionState.SUCCESS -> successLabel
        GlassActionState.ERROR -> errorLabel ?: label
        GlassActionState.IDLE -> ""
    }

    val triggerAction: () -> Unit = {
        if (canPress) {
            val reversingFromSuccess = state == GlassActionState.SUCCESS && allowClickOnSuccess
            val myGen = ++runGeneration
            isReversing = reversingFromSuccess
            state = GlassActionState.PENDING
            scope.launch {
                if (reversingFromSuccess) {
                    if (reduceMotion) {
                        mergeProgress.snapTo(1f)
                    } else {
                        launch { mergeProgress.animateTo(1f, VeloRixMotion.defaultSpatial(false)) }
                    }
                    try {
                        onSuccessClick?.invoke()
                        if (myGen != runGeneration) return@launch
                        isReversing = false
                        state = GlassActionState.IDLE
                        successPulse.snapTo(0f)
                        checkDrawProgress.snapTo(0f)
                        if (reduceMotion) {
                            mergeProgress.snapTo(0f)
                        } else {
                            mergeProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (err: Throwable) {
                        if (myGen != runGeneration) return@launch
                        isReversing = false
                        state = GlassActionState.SUCCESS
                        checkDrawProgress.snapTo(1f)
                        onActionError?.invoke(err)
                    }
                } else {
                    checkDrawProgress.snapTo(0f)
                    if (reduceMotion) {
                        mergeProgress.snapTo(1f)
                    } else {
                        launch { mergeProgress.animateTo(1f, VeloRixMotion.defaultSpatial(false)) }
                    }
                    try {
                        onAction()
                        if (myGen != runGeneration) return@launch
                        isReversing = false
                        state = GlassActionState.SUCCESS
                        if (sweep != null) {
                            if (reduceMotion || onSweepTrigger == null) {
                                sweep.change?.invoke()
                            } else {
                                onSweepTrigger(sweep)
                            }
                        }
                        if (reduceMotion) {
                            checkDrawProgress.snapTo(1f)
                            successPulse.snapTo(0f)
                        } else {
                            launch {
                                checkDrawProgress.animateTo(1f, tween(durationMillis = 300))
                            }
                            launch {
                                successPulse.snapTo(0f)
                                successPulse.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
                                delay(140L)
                                successPulse.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                            }
                        }
                        if (resetAfterMs > 0L) {
                            delay(resetAfterMs)
                            if (myGen == runGeneration) {
                                state = GlassActionState.IDLE
                                checkDrawProgress.snapTo(0f)
                                if (reduceMotion) {
                                    mergeProgress.snapTo(0f)
                                } else {
                                    mergeProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (err: Throwable) {
                        if (myGen != runGeneration) return@launch
                        isReversing = false
                        state = GlassActionState.ERROR
                        checkDrawProgress.snapTo(0f)
                        onActionError?.invoke(err)
                        if (reduceMotion) {
                            mergeProgress.snapTo(0f)
                        } else {
                            mergeProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .height(size.height)
            .graphicsLayer {
                val p = successPulse.value
                val pressScale = if (isPressed && canPress) 0.97f else 1f
                val swellScale = 1f + (p * 0.045f)
                scaleX = pressScale * swellScale
                scaleY = pressScale * swellScale
                alpha = if (enabled) 1f else 0.52f
            }
            .semantics {
                role = Role.Button
                contentDescription = if (state == GlassActionState.SUCCESS && allowClickOnSuccess) {
                    "$successLabel, tap to undo"
                } else {
                    activeLabel
                }
                if (announcement.isNotBlank()) {
                    stateDescription = announcement
                    liveRegion = LiveRegionMode.Polite
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = triggerAction
            )
    ) {
        // Unified cached Canvas layer drawing the pill body, gooey quadratic Bézier bridge,
        // floating glass droplet, specular rim, and success radial center light-up.
        val bridgePath = remember { Path() }
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val h = this.size.height
                    val w = this.size.width
                    val r = h / 2f
                    val gapPx = size.dropletGap.toPx()
                    val glassTop = when (material) {
                        GlassActionMaterial.TINTED -> tintColor.copy(alpha = 0.72f)
                        GlassActionMaterial.CLEAR -> Color.White.copy(alpha = 0.24f)
                    }
                    val glassBottom = when (material) {
                        GlassActionMaterial.TINTED -> tintColor.copy(alpha = 0.44f)
                        GlassActionMaterial.CLEAR -> Color.White.copy(alpha = 0.08f)
                    }
                    val glassBrush = Brush.verticalGradient(listOf(glassTop, glassBottom))
                    val sheenBrush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.46f),
                        0.55f to Color.White.copy(alpha = 0.08f),
                        1f to Color.Transparent,
                        startY = 0f,
                        endY = h * 0.56f
                    )
                    val rimBrush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.72f),
                        0.45f to Color.White.copy(alpha = 0.22f),
                        1f to tintColor.copy(alpha = 0.38f)
                    )
                    val rimStroke = Stroke(width = 1.35f)
                    val haloColor = tintColor.copy(alpha = if (material == GlassActionMaterial.TINTED) 0.22f else 0.10f)
                    val haloCorner = CornerRadius(r + 2f, r + 2f)
                    val bodyCorner = CornerRadius(r, r)
                    val sheenCorner = CornerRadius(r * 0.92f, r * 0.92f)
                    val pulseCenter = Offset(w / 2f, r)
                    val pulseRadius = (w * 0.6f).coerceAtLeast(h)
                    val dropletCenterX = w - r
                    val dropletLeftX = dropletCenterX - r

                    onDrawBehind {
                        val m = mergeProgress.value.coerceIn(0f, 1f)
                        val currentGap = gapPx * (1f - m)
                        val bodyRightX = (dropletCenterX - r - currentGap).coerceAtLeast(h)
                        val actualBodyRightX = bodyRightX + (w - bodyRightX) * m

                        drawRoundRect(
                            color = haloColor,
                            topLeft = Offset(-2f, 2f),
                            size = Size(actualBodyRightX + 4f, h),
                            cornerRadius = haloCorner
                        )
                        drawRoundRect(
                            brush = glassBrush,
                            topLeft = Offset.Zero,
                            size = Size(actualBodyRightX, h),
                            cornerRadius = bodyCorner
                        )
                        drawRoundRect(
                            brush = sheenBrush,
                            topLeft = Offset(2f, 1.5f),
                            size = Size((actualBodyRightX - 4f).coerceAtLeast(1f), h * 0.52f),
                            cornerRadius = sheenCorner
                        )

                        if (m in 0.02f..0.98f && actualBodyRightX < dropletCenterX) {
                            val bridgeThickness = (h * 0.38f * (1f - kotlin.math.abs(m - 0.5f) * 1.4f)).coerceAtLeast(2f)
                            val midX = (actualBodyRightX - r * 0.12f + dropletLeftX + r * 0.12f) / 2f
                            bridgePath.rewind()
                            bridgePath.moveTo(actualBodyRightX - r * 0.25f, r - bridgeThickness)
                            bridgePath.quadraticTo(midX, r - bridgeThickness * 0.38f, dropletLeftX + r * 0.25f, r - bridgeThickness)
                            bridgePath.lineTo(dropletLeftX + r * 0.25f, r + bridgeThickness)
                            bridgePath.quadraticTo(midX, r + bridgeThickness * 0.38f, actualBodyRightX - r * 0.25f, r + bridgeThickness)
                            bridgePath.close()
                            drawPath(bridgePath, brush = glassBrush)
                        }

                        if (m < 0.99f) {
                            drawCircle(color = haloColor, radius = r + 2f, center = Offset(dropletCenterX, r + 2f))
                            drawCircle(brush = glassBrush, radius = r, center = Offset(dropletCenterX, r))
                            drawCircle(brush = sheenBrush, radius = r * 0.86f, center = Offset(dropletCenterX, r - h * 0.09f))
                            drawCircle(brush = rimBrush, radius = r - 0.7f, center = Offset(dropletCenterX, r), style = rimStroke)
                        }

                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = Offset(0.7f, 0.7f),
                            size = Size((actualBodyRightX - 1.4f).coerceAtLeast(1f), h - 1.4f),
                            cornerRadius = bodyCorner,
                            style = rimStroke
                        )

                        val pulse = successPulse.value
                        if (pulse > 0.01f) {
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.36f * pulse),
                                        Color.White.copy(alpha = 0f)
                                    ),
                                    center = pulseCenter,
                                    radius = pulseRadius
                                ),
                                topLeft = Offset.Zero,
                                size = Size(actualBodyRightX, h),
                                cornerRadius = bodyCorner
                            )
                        }
                    }
                }
        )

        // Foreground label + trailing icon/spinner/checkmark row
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = size.horizontalPadding, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = size.dropletGap * 0.5f)
                    .graphicsLayer {
                        val stretch = 1f + (successPulse.value * 0.03f)
                        scaleX = stretch
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                GlassMorphingLabel(
                    text = activeLabel,
                    color = contentColor,
                    fontSize = size.fontSize,
                    reduceMotion = reduceMotion
                )
            }

            // Right droplet / merged status slot (square matching height)
            Box(
                modifier = Modifier
                    .size(size.height)
                    .graphicsLayer {
                        val stretch = 1f + (successPulse.value * 0.08f)
                        scaleX = stretch
                        scaleY = stretch
                    },
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    GlassActionState.PENDING -> {
                        val angleState = if (!reduceMotion) {
                            val spinTransition = rememberInfiniteTransition(label = "glass_action_spin")
                            spinTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 780, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "glass_spinner_angle"
                            )
                        } else {
                            null
                        }
                        Box(
                            modifier = Modifier
                                .size(size.iconSize)
                                .drawWithCache {
                                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                    val trackColor = contentColor.copy(alpha = 0.25f)
                                    onDrawBehind {
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            color = contentColor,
                                            startAngle = angleState?.value ?: 0f,
                                            sweepAngle = 105f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                }
                        )
                    }

                    GlassActionState.SUCCESS -> {
                        val partialPath = remember { Path() }
                        val measured = remember { PathMeasure() }
                        Box(
                            modifier = Modifier
                                .size(size.iconSize)
                                .drawWithCache {
                                    val w = this.size.width
                                    val h = this.size.height
                                    val fullPath = Path().apply {
                                        moveTo(w * 0.18f, h * 0.52f)
                                        lineTo(w * 0.42f, h * 0.76f)
                                        lineTo(w * 0.84f, h * 0.26f)
                                    }
                                    measured.setPath(fullPath, forceClosed = false)
                                    val totalLen = measured.length
                                    val checkStroke = Stroke(
                                        width = 2.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    onDrawBehind {
                                        partialPath.rewind()
                                        measured.getSegment(
                                            startDistance = 0f,
                                            stopDistance = totalLen * checkDrawProgress.value.coerceIn(0f, 1f),
                                            destination = partialPath,
                                            startWithMoveTo = true
                                        )
                                        drawPath(
                                            path = partialPath,
                                            color = contentColor,
                                            style = checkStroke
                                        )
                                    }
                                }
                        )
                    }

                    GlassActionState.IDLE, GlassActionState.ERROR -> {
                        if (icon != null) {
                            icon(contentColor, size.iconSize)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(size.iconSize)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassMorphingLabel(
    text: String,
    color: Color,
    fontSize: TextUnit,
    reduceMotion: Boolean
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(80)) togetherWith fadeOut(tween(60))
            } else {
                fadeIn(VeloRixMotion.fastEffects()) togetherWith fadeOut(VeloRixMotion.fastEffects())
            }
        },
        label = "glass_action_label_morph"
    ) { currentText ->
        Text(
            text = currentText,
            fontFamily = InterFont,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-screen/container radial or directional color wave overlay driven by [GlassSweepConfig].
 * Mount once at the root of a screen that hosts a sweeping [GlassActionButton].
 */
@Composable
fun GlassSweepOverlay(
    sweep: GlassSweepConfig?,
    triggerId: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalVelorixReduceAnimation.current
    val progress = remember { Animatable(0f) }
    var active by remember(triggerId) { mutableStateOf(false) }

    LaunchedEffect(triggerId) {
        if (sweep == null || triggerId == 0) {
            active = false
            return@LaunchedEffect
        }
        if (reduceMotion) {
            sweep.change?.invoke()
            active = false
            return@LaunchedEffect
        }
        active = true
        progress.snapTo(0f)
        launch {
            delay(220L)
            sweep.change?.invoke()
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = LinearEasing)
        )
        progress.snapTo(0f)
        active = false
    }

    if (sweep == null || !active || reduceMotion) return

    val colors = remember(sweep.colors) {
        if (sweep.colors.size >= 2) sweep.colors else listOf(
            Color(0xFF0B3FB8), Color(0xFF0A6CFF), Color(0xFF5AA9FF), Color(0xFFD6E9FF)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p <= 0.001f) return@Canvas
        val alpha = (1f - (p - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f) * 0.42f
        val maxRadius = kotlin.math.hypot(this.size.width.toDouble(), this.size.height.toDouble()).toFloat() * 1.15f
        val center = when (sweep.from) {
            GlassSweepFrom.TOP -> Offset(this.size.width / 2f, 0f)
            GlassSweepFrom.BOTTOM -> Offset(this.size.width / 2f, this.size.height)
            GlassSweepFrom.LEFT -> Offset(0f, this.size.height / 2f)
            GlassSweepFrom.RIGHT -> Offset(this.size.width, this.size.height / 2f)
            GlassSweepFrom.CENTER -> Offset(this.size.width / 2f, this.size.height * 0.85f)
        }
        val radius = (maxRadius * p).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = colors.map { it.copy(alpha = alpha) } + Color.Transparent,
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
