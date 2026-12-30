package com.tournaments.velorix.ui.components.ios

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.LocalVelorixHazeState
import com.tournaments.velorix.ui.components.LocalVelorixLiquidGlassEnabled
import com.tournaments.velorix.ui.components.LocalVelorixProgressiveBlur
import com.tournaments.velorix.ui.components.LocalVelorixReduceAnimation
import com.tournaments.velorix.ui.components.LocalVelorixReduceDynamicBlur
import com.tournaments.velorix.ui.components.isVelorixReducedMotionEnabled
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixEmerald
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Velorix-native iOS 26/27 circular optical glass button.
 *
 * Uses cached directional specular rim + top sheen via `drawWithCache` and a draw-phase
 * spring press scale (zero per-frame allocations or recompositions). Optionally enables
 * Haze backdrop sampling on API 31+ when [useBackdropBlur] is true over rich artwork.
 */
@Composable
fun IosLiquidGlassCircleButton(
    onClick: () -> Unit,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color? = null,
    enabled: Boolean = true,
    useBackdropBlur: Boolean = false,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceAnim = LocalVelorixReduceAnimation.current || remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val progressiveBlur = LocalVelorixProgressiveBlur.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current
    val hazeState = LocalVelorixHazeState.current

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.91f else 1f,
        animationSpec = if (reduceAnim) snap() else VeloRixMotion.fastSpatial(false),
        label = "ios_circle_btn_scale"
    )

    val enableLiveBlur = useBackdropBlur &&
        glassEnabled &&
        !reduceBlur &&
        progressiveBlur &&
        hazeState != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseFill = remember(tint, isDark, enableLiveBlur, reduceBlur) {
        when {
            tint != null -> tint
            enableLiveBlur -> if (isDark) Color(0x88141418) else Color(0xB8FFFFFF)
            reduceBlur -> if (isDark) Color(0xFF1C1C20) else Color(0xFFFFFFFF)
            else -> if (isDark) Color(0xD81B1B20) else Color(0xEBFFFFFF)
        }
    }

    val blurModifier = if (enableLiveBlur && hazeState != null) {
        val bg = if (isDark) Color(0xFF0A0A0E) else Color(0xFFF2F2F7)
        val style = remember(bg, baseFill) {
            HazeBlurStyle {
                backgroundColor(bg)
                blurRadius(16.dp)
                colorEffects(listOf(HazeColorEffect.tint(baseFill)))
                noiseFactor(0.02f)
            }
        }
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = style
        )
    } else {
        Modifier.background(baseFill, CircleShape)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
                alpha = if (enabled) 1f else 0.45f
            }
            .semantics {
                role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                VelorixUtils.performTactileTick(view)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (isDark) 4.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.12f)
                )
                .clip(CircleShape)
                .then(blurModifier)
                .drawWithCache {
                    val strokeW = 0.65.dp.toPx()
                    val radius = (this.size.minDimension - strokeW) / 2f
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val sheenBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = this.size.height * 0.55f
                    )
                    val rimBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = if (isDark) 0.28f else 0.90f),
                            0.48f to Color.White.copy(alpha = if (isDark) 0.06f else 0.30f),
                            1.0f to if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
                        ),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height)
                    )
                    val stroke = Stroke(width = strokeW)
                    onDrawWithContent {
                        drawContent()
                        drawCircle(brush = sheenBrush, radius = this.size.minDimension / 2f, center = center)
                        drawCircle(brush = rimBrush, radius = radius, center = center, style = stroke)
                    }
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Immutable
private data class SegmentBounds(val left: Float, val width: Float)

/**
 * Velorix-native iOS 26/27 segmented control with tap AND drag-to-switch pill physics.
 *
 * - Uses `onPlaced` (never `onGloballyPositioned`) so parent scrolling never triggers callbacks.
 * - Reads pill offset strictly inside `graphicsLayer` (draw phase) and animates width smoothly.
 * - Fires a subtle tactile tick whenever tap or horizontal drag crosses into another segment.
 * - Adapts cleanly across high-end and low-end devices in both Dark and Light themes.
 */
@Composable
fun IosLiquidGlassSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
    barColor: Color? = null,
    pillColor: Color? = null,
    activeTextColor: Color? = null,
    mutedTextColor: Color? = null,
    tabHeight: Dp = 32.dp,
    fontSize: TextUnit = 12.5.sp,
    testTagPrefix: String? = null
) {
    if (labels.isEmpty()) return

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }

    val resolvedBar = barColor ?: if (isDark) Color(0xFF1C1C1F) else Color(0xFFE5E5EA)
    val resolvedPill = pillColor ?: if (isDark) Color(0xFF3A3A3E) else Color.White
    val resolvedActive = activeTextColor ?: if (isDark) Color.White else Color.Black
    val resolvedMuted = mutedTextColor ?: if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)

    val currentSelected by rememberUpdatedState(selectedIndex.coerceIn(0, labels.lastIndex))
    val currentOnSelect by rememberUpdatedState(onSelect)

    val tabPositions = remember(labels.size) { mutableStateMapOf<Int, SegmentBounds>() }
    val pillX = remember { Animatable(0f) }
    val pillW = remember { Animatable(0f) }
    var hasSnapped by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIdx by remember { mutableIntStateOf(selectedIndex.coerceIn(0, labels.lastIndex)) }

    val targetBounds = tabPositions[selectedIndex.coerceIn(0, labels.lastIndex)]
    LaunchedEffect(selectedIndex, targetBounds, reducedMotion, isDragging) {
        if (isDragging) return@LaunchedEffect
        val bounds = targetBounds ?: return@LaunchedEffect
        if (!hasSnapped || reducedMotion) {
            pillX.snapTo(bounds.left)
            pillW.snapTo(bounds.width)
            hasSnapped = true
            lastHapticIdx = selectedIndex.coerceIn(0, labels.lastIndex)
        } else {
            val spatial = VeloRixMotion.fastSpatial<Float>(false)
            launch { pillX.animateTo(bounds.left, spatial) }
            pillW.animateTo(bounds.width, spatial)
            lastHapticIdx = selectedIndex.coerceIn(0, labels.lastIndex)
        }
    }

    val outerShape = remember { RoundedCornerShape(percent = 50) }
    val pillPressScaleState = animateFloatAsState(
        targetValue = if (isDragging && !reducedMotion) 1.035f else 1f,
        animationSpec = if (reducedMotion) snap() else VeloRixMotion.fastSpatial(false),
        label = "ios_seg_pill_press"
    )
    val trackPaddingPx = remember(density) { with(density) { 3.dp.toPx() } }

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(resolvedBar)
            .drawWithCache {
                val strokeW = 0.6.dp.toPx()
                val cr = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                val rimBrush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
                    } else {
                        listOf(Color.Black.copy(alpha = 0.09f), Color.Black.copy(alpha = 0.04f))
                    }
                )
                val stroke = Stroke(width = strokeW)
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                        size = Size(
                            (this.size.width - strokeW).coerceAtLeast(1f),
                            (this.size.height - strokeW).coerceAtLeast(1f)
                        ),
                        cornerRadius = cr,
                        style = stroke
                    )
                }
            }
            .padding(3.dp)
            .pointerInput(labels.size, reducedMotion) {
                if (labels.size <= 1) return@pointerInput
                var activeIndex = currentSelected
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        activeIndex = findSegmentAt(tabPositions, startOffset.x - trackPaddingPx, currentSelected)
                        lastHapticIdx = activeIndex
                    },
                    onDragCancel = {
                        isDragging = false
                        val bounds = tabPositions[currentSelected]
                        if (bounds != null) {
                            scope.launch {
                                launch { pillX.animateTo(bounds.left, VeloRixMotion.fastSpatial(reducedMotion)) }
                                pillW.animateTo(bounds.width, VeloRixMotion.fastSpatial(reducedMotion))
                            }
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val finalIdx = activeIndex.coerceIn(0, labels.lastIndex)
                        if (finalIdx != currentSelected) {
                            currentOnSelect(finalIdx)
                        } else {
                            val bounds = tabPositions[finalIdx]
                            if (bounds != null) {
                                scope.launch {
                                    launch { pillX.animateTo(bounds.left, VeloRixMotion.fastSpatial(reducedMotion)) }
                                    pillW.animateTo(bounds.width, VeloRixMotion.fastSpatial(reducedMotion))
                                }
                            }
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val localX = change.position.x - trackPaddingPx
                        val hit = findSegmentAt(tabPositions, localX, activeIndex)
                        val hitBounds = tabPositions[hit]
                        if (hitBounds != null) {
                            scope.launch {
                                pillX.snapTo(hitBounds.left)
                                pillW.snapTo(hitBounds.width)
                            }
                        }
                        if (hit != lastHapticIdx) {
                            VelorixUtils.performTactileTick(view)
                            lastHapticIdx = hit
                            activeIndex = hit
                            if (hit != currentSelected) {
                                currentOnSelect(hit)
                            }
                        }
                    }
                )
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        val next = (selectedIndex + 1).coerceAtMost(labels.lastIndex)
                        if (next != selectedIndex) {
                            VelorixUtils.performTactileTick(view)
                            onSelect(next)
                        }
                        true
                    }
                    Key.DirectionLeft -> {
                        val prev = (selectedIndex - 1).coerceAtLeast(0)
                        if (prev != selectedIndex) {
                            VelorixUtils.performTactileTick(view)
                            onSelect(prev)
                        }
                        true
                    }
                    Key.MoveHome -> {
                        if (selectedIndex != 0) {
                            VelorixUtils.performTactileTick(view)
                            onSelect(0)
                        }
                        true
                    }
                    Key.MoveEnd -> {
                        if (selectedIndex != labels.lastIndex) {
                            VelorixUtils.performTactileTick(view)
                            onSelect(labels.lastIndex)
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Layout/Draw-phase sliding optical capsule behind labels (zero recomposition per frame)
        if (hasSnapped) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = pillX.value
                        val s = pillPressScaleState.value
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin.Center
                    }
                    .layout { measurable, constraints ->
                        val w = pillW.value.roundToInt().coerceIn(0, constraints.maxWidth)
                        val h = tabHeight.roundToPx().coerceIn(0, constraints.maxHeight)
                        val placeable = measurable.measure(Constraints.fixed(w, h))
                        layout(w, h) { placeable.placeRelative(0, 0) }
                    }
                    .shadow(
                        elevation = if (isDark) 3.dp else 2.dp,
                        shape = outerShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f)
                    )
                    .clip(outerShape)
                    .background(resolvedPill)
                    .drawWithCache {
                        val strokeW = 0.6.dp.toPx()
                        val cr = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                        val sheen = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = this.size.height * 0.6f
                        )
                        val rim = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.24f else 0.90f),
                                Color.White.copy(alpha = if (isDark) 0.05f else 0.10f)
                            )
                        )
                        val stroke = Stroke(width = strokeW)
                        onDrawBehind {
                            drawRoundRect(brush = sheen, cornerRadius = cr)
                            drawRoundRect(
                                brush = rim,
                                topLeft = Offset(strokeW / 2f, strokeW / 2f),
                                size = Size(
                                    (this.size.width - strokeW).coerceAtLeast(1f),
                                    (this.size.height - strokeW).coerceAtLeast(1f)
                                ),
                                cornerRadius = cr,
                                style = stroke
                            )
                        }
                    }
            )
        }

        Row(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val textColorState = animateColorAsState(
                    targetValue = if (isSelected) resolvedActive else resolvedMuted,
                    animationSpec = if (reducedMotion) snap() else tween(160),
                    label = "ios_seg_label_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                        .height(tabHeight)
                        .onPlaced { coords ->
                            val left = coords.positionInParent().x
                            val width = coords.size.width.toFloat()
                            val prev = tabPositions[index]
                            if (prev == null || abs(prev.left - left) > 0.5f || abs(prev.width - width) > 0.5f) {
                                tabPositions[index] = SegmentBounds(left, width)
                            }
                        }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clip(outerShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (index != selectedIndex) {
                                VelorixUtils.performTactileTick(view)
                                onSelect(index)
                            }
                        }
                        .padding(horizontal = 12.dp)
                        .then(
                            if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_${index}") else Modifier
                        )
                ) {
                    Text(
                        text = label,
                        fontFamily = InterFont,
                        color = textColorState.value,
                        fontSize = fontSize,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = (-0.12).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun findSegmentAt(
    positions: Map<Int, SegmentBounds>,
    x: Float,
    fallback: Int
): Int {
    if (positions.isEmpty()) return fallback
    var closestKey = fallback
    var closestDist = Float.MAX_VALUE
    for ((idx, bounds) in positions) {
        if (x in bounds.left..(bounds.left + bounds.width)) return idx
        val center = bounds.left + bounds.width / 2f
        val d = abs(x - center)
        if (d < closestDist) {
            closestDist = d
            closestKey = idx
        }
    }
    return closestKey
}

private val IOS_SWITCH_TRACK_W = 58.dp
private val IOS_SWITCH_TRACK_H = 28.dp
private val IOS_SWITCH_THUMB_W = 38.dp
private val IOS_SWITCH_THUMB_H = 26.dp
private val IOS_SWITCH_THUMB_PAD_X = 1.dp
private val IOS_SWITCH_TRAVEL = 18.dp // 58 - 38 - 2

/**
 * Velorix-native iOS 26/27 liquid toggle switch (`58×28.dp` track, expanding `38×26` -> `44×32.dp`
 * pill thumb on press/drag via GPU `scaleX/Y` with zero layout passes or shader thrashing).
 */
@Composable
fun IosLiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = VelorixEmerald,
    testTag: String? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val reducedMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }

    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val currentEnabled by rememberUpdatedState(enabled)

    var holding by remember { mutableStateOf(false) }
    var pulsing by remember { mutableStateOf(false) }
    var pulseToken by remember { mutableIntStateOf(0) }
    var dragRatio by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(pulseToken, reducedMotion) {
        if (pulseToken > 0 && !reducedMotion) {
            pulsing = true
            delay(200L)
            pulsing = false
        }
    }

    val targetRatio = dragRatio ?: if (checked) 1f else 0f
    val ratioState = animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = if (dragRatio != null || reducedMotion) {
            snap()
        } else {
            VeloRixMotion.fastSpatial(false)
        },
        label = "ios_switch_ratio"
    )

    val visualOn = dragRatio?.let { it >= 0.5f } ?: checked
    val lensActive = (holding || pulsing) && !reducedMotion

    val inactiveTrack = if (isDark) Color(0xFF39393D) else Color(0xFFD5D5DA)
    val trackColorState = animateColorAsState(
        targetValue = when {
            !enabled && visualOn -> activeColor.copy(alpha = 0.45f)
            !enabled -> inactiveTrack.copy(alpha = 0.45f)
            visualOn -> activeColor
            else -> inactiveTrack
        },
        animationSpec = if (reducedMotion) snap() else tween(160),
        label = "ios_switch_track"
    )
    // Scale GPU-side from resting 38x26.dp to expanded 44x32.dp (no per-frame Layout remeasure!)
    val scaleXState = animateFloatAsState(
        targetValue = if (lensActive) (44f / 38f) else 1f,
        animationSpec = if (reducedMotion) snap() else VeloRixMotion.fastSpatial(false),
        label = "ios_switch_thumb_sx"
    )
    val scaleYState = animateFloatAsState(
        targetValue = if (lensActive) (32f / 26f) else 1f,
        animationSpec = if (reducedMotion) snap() else VeloRixMotion.fastSpatial(false),
        label = "ios_switch_thumb_sy"
    )
    val lensAlphaState = animateFloatAsState(
        targetValue = if (lensActive) 0.42f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(140),
        label = "ios_switch_lens_alpha"
    )

    val padXPx = remember(density) { with(density) { IOS_SWITCH_THUMB_PAD_X.toPx() } }
    val travelPx = remember(density) { with(density) { IOS_SWITCH_TRAVEL.toPx() } }
    val dragThresholdPx = remember(density) { with(density) { 4.dp.toPx() } }
    val pillShape = remember { CircleShape }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .width(IOS_SWITCH_TRACK_W)
            .height(32.dp)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .pointerInput(travelPx) {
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
                        if (change == null || !change.pressed) break
                        totalDx += change.positionChange().x
                        if (!moved && abs(totalDx) >= dragThresholdPx) {
                            moved = true
                        }
                        if (moved) {
                            change.consume()
                            latestRatio = (startRatio + totalDx / travelPx).coerceIn(0f, 1f)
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
        // Track capsule (58x28.dp)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(IOS_SWITCH_TRACK_W)
                .height(IOS_SWITCH_TRACK_H)
                .clip(pillShape)
                .drawBehind { drawRect(trackColorState.value) }
                .drawWithCache {
                    val strokeW = 0.6.dp.toPx()
                    val cr = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                    val innerShade = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.14f), Color.Transparent, Color.White.copy(alpha = 0.08f))
                    )
                    val stroke = Stroke(width = strokeW)
                    onDrawBehind {
                        drawRoundRect(brush = innerShade, cornerRadius = cr)
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (isDark) 0.10f else 0.25f),
                            topLeft = Offset(strokeW / 2f, strokeW / 2f),
                            size = Size(
                                (this.size.width - strokeW).coerceAtLeast(1f),
                                (this.size.height - strokeW).coerceAtLeast(1f)
                            ),
                            cornerRadius = cr,
                            style = stroke
                        )
                    }
                }
        )

        // Expanding translucent glass pill thumb (resting 38x26.dp -> expanded 44x32.dp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    translationX = padXPx + (travelPx * ratioState.value)
                    scaleX = scaleXState.value
                    scaleY = scaleYState.value
                    transformOrigin = TransformOrigin.Center
                }
                .size(width = IOS_SWITCH_THUMB_W, height = IOS_SWITCH_THUMB_H)
                .shadow(
                    elevation = 3.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.30f)
                )
                .clip(pillShape)
                .drawWithCache {
                    val strokeW = 0.9.dp.toPx()
                    val cr = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                    val rimBrush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.30f))
                    )
                    val activeRimBrush = Brush.verticalGradient(
                        colors = listOf(activeColor.copy(alpha = 0.45f), Color.Transparent, activeColor.copy(alpha = 0.45f))
                    )
                    val stroke = Stroke(width = strokeW)
                    onDrawBehind {
                        val a = lensAlphaState.value
                        drawRoundRect(color = Color.White.copy(alpha = if (enabled) a else a * 0.75f), cornerRadius = cr)
                        if (a < 0.95f && visualOn) {
                            drawRoundRect(brush = activeRimBrush, cornerRadius = cr, style = Stroke(width = 1.6.dp.toPx()))
                        }
                        drawRoundRect(
                            brush = rimBrush,
                            topLeft = Offset(strokeW / 2f, strokeW / 2f),
                            size = Size(
                                (this.size.width - strokeW).coerceAtLeast(1f),
                                (this.size.height - strokeW).coerceAtLeast(1f)
                            ),
                            cornerRadius = cr,
                            style = stroke
                        )
                    }
                }
        )
    }
}
