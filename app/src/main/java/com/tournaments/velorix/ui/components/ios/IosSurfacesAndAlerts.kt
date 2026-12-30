package com.tournaments.velorix.ui.components.ios

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.LocalVelorixGlassBlurIntensity
import com.tournaments.velorix.ui.components.LocalVelorixProgressiveBlur
import com.tournaments.velorix.ui.components.LocalVelorixReduceAnimation
import com.tournaments.velorix.ui.components.LocalVelorixReduceDynamicBlur
import com.tournaments.velorix.ui.components.isVelorixReducedMotionEnabled
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Refined iOS 26/27 neutral card surface with cached multi-stop ramp, directional
 * hairline rim, and optional subtle radial artwork tint (`drawWithCache` — zero allocs per frame).
 */
@Composable
fun IosRefinedCardSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ContinuousCornerShape(20.dp),
    ambientTint: Color? = null,
    ambientAnchor: Offset = Offset(0.18f, 0.08f),
    borderWidth: Dp = 0.6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val baseColors = if (isDark) {
                    listOf(Color(0xFF17171B), Color(0xFF111114), Color(0xFF0E0E11))
                } else {
                    listOf(Color(0xFFFFFFFF), Color(0xFFF9F9FC), Color(0xFFF2F2F7))
                }
                val baseBrush = Brush.verticalGradient(colors = baseColors)
                val ambientBrush = ambientTint?.let { tint ->
                    val center = Offset(size.width * ambientAnchor.x, size.height * ambientAnchor.y)
                    val radius = (size.maxDimension * 0.85f).coerceAtLeast(1f)
                    Brush.radialGradient(
                        colors = listOf(
                            tint.copy(alpha = if (isDark) 0.16f else 0.09f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    )
                }
                val rimWidth = borderWidth.toPx()
                val rimBrush = Brush.linearGradient(
                    colorStops = if (isDark) {
                        arrayOf(
                            0.0f to Color.White.copy(alpha = 0.16f),
                            0.45f to Color.White.copy(alpha = 0.05f),
                            1.0f to Color.White.copy(alpha = 0.09f)
                        )
                    } else {
                        arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.08f),
                            0.5f to Color.Black.copy(alpha = 0.04f),
                            1.0f to Color.Black.copy(alpha = 0.07f)
                        )
                    },
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val outline = shape.createOutline(size, layoutDirection, this)
                val outlinePath = Path().apply {
                    when (outline) {
                        is Outline.Rectangle -> addRect(outline.rect)
                        is Outline.Rounded -> addRoundRect(outline.roundRect)
                        is Outline.Generic -> addPath(outline.path)
                    }
                }
                val stroke = Stroke(width = rimWidth * 2f) // Clipped to inner half for crisp hairline
                onDrawWithContent {
                    drawRect(brush = baseBrush)
                    if (ambientBrush != null) {
                        drawRect(brush = ambientBrush)
                    }
                    drawContent()
                    clipPath(outlinePath) {
                        drawPath(path = outlinePath, brush = rimBrush, style = stroke)
                    }
                }
            },
        content = content
    )
}

enum class IosAlertActionRole { DEFAULT, PRIMARY, DESTRUCTIVE }

@Immutable
data class IosAlertAction(
    val label: String,
    val role: IosAlertActionRole = IosAlertActionRole.DEFAULT,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Velorix-native iOS 26/27 frosted capsule modal alert (replacing plain Material `AlertDialog`).
 *
 * - Concentric `34.dp` continuous rounded card with specular rim & API 31+ `FLAG_BLUR_BEHIND`.
 * - Start-aligned title & readable message + optional custom `content` body.
 * - Full `CircleShape` capsule actions (side-by-side for 1–2 actions, stacked for 3+).
 * - Zero per-frame `createBlurEffect` calls; scrim & card motion run purely in draw/layer phase.
 */
@Composable
fun Ios26LiquidGlassAlert(
    visible: Boolean,
    title: String,
    message: String,
    actions: List<IosAlertAction>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnScrimClick: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val progressiveBlur = LocalVelorixProgressiveBlur.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)

    var keepMounted by remember { mutableStateOf(visible) }
    val alphaAnim = remember { Animatable(if (visible) 1f else 0f) }
    val scaleAnim = remember { Animatable(if (visible) 1f else 0.92f) }

    LaunchedEffect(visible, reduceMotion) {
        if (reduceMotion) {
            keepMounted = visible
            alphaAnim.snapTo(if (visible) 1f else 0f)
            scaleAnim.snapTo(if (visible) 1f else 0.96f)
            return@LaunchedEffect
        }
        if (visible) {
            keepMounted = true
            alphaAnim.snapTo(0f)
            scaleAnim.snapTo(0.92f)
            launch { scaleAnim.animateTo(1f, VeloRixMotion.defaultSpatial(false)) }
            alphaAnim.animateTo(1f, VeloRixMotion.fastEffects())
        } else if (keepMounted) {
            launch { scaleAnim.animateTo(0.95f, VeloRixMotion.fastSpatial(false)) }
            alphaAnim.animateTo(0f, VeloRixMotion.fastEffects())
            keepMounted = false
        }
    }

    if (!keepMounted) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur, progressiveBlur, blurIntensity) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && progressiveBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (28 + (32 * blurIntensity)).toInt()
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = radiusPx
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }

        val scrimBaseAlpha = when {
            isDark && reduceBlur -> 0.72f
            isDark -> 0.44f
            reduceBlur -> 0.42f
            else -> 0.24f
        }
        val cardShape = remember { ContinuousCornerShape(34.dp) }
        val cardFill = if (isDark) {
            Color(if (reduceBlur) 0xF818181C else 0xEC16161A)
        } else {
            Color(if (reduceBlur) 0xFCFFFFFF else 0xF0FFFFFF)
        }
        val titleColor = if (isDark) Color.White else Color(0xFF0A0A0D)
        val messageColor = if (isDark) Color(0xFFD1D1D6) else Color(0xFF48484A)

        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = scrimBaseAlpha * alphaAnim.value.coerceIn(0f, 1f)))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (dismissOnScrimClick) onDismissRequest() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .graphicsLayer {
                        val a = alphaAnim.value.coerceIn(0f, 1f)
                        val s = scaleAnim.value
                        alpha = a
                        scaleX = s
                        scaleY = s
                        translationY = (1f - a) * 10f * density
                        transformOrigin = TransformOrigin.Center
                    }
                    .shadow(
                        elevation = if (isDark) 24.dp else 18.dp,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.18f)
                    )
                    .clip(cardShape)
                    .background(cardFill)
                    .drawWithCache {
                        val strokeW = 0.75.dp.toPx()
                        val rimBrush = Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.14f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.06f), Color.Black.copy(alpha = 0.09f))
                            }
                        )
                        val sheenBrush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.07f else 0.45f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f
                        )
                        val outline = cardShape.createOutline(size, layoutDirection, this)
                        val outlinePath = Path().apply {
                            when (outline) {
                                is Outline.Rectangle -> addRect(outline.rect)
                                is Outline.Rounded -> addRoundRect(outline.roundRect)
                                is Outline.Generic -> addPath(outline.path)
                            }
                        }
                        val stroke = Stroke(width = strokeW * 2f)
                        onDrawWithContent {
                            drawRect(brush = sheenBrush)
                            drawContent()
                            clipPath(outlinePath) {
                                drawPath(path = outlinePath, brush = rimBrush, style = stroke)
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* absorb clicks inside card */ }
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = title,
                    fontFamily = InterFont,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = titleColor
                )
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = message,
                        fontFamily = InterFont,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = messageColor
                    )
                }
                if (content != null) {
                    Spacer(Modifier.height(14.dp))
                    content()
                }
                if (actions.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    if (actions.size <= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            actions.forEach { action ->
                                IosAlertCapsuleButton(
                                    action = action,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f),
                                    onTap = {
                                        VelorixUtils.performTactileTick(view)
                                        action.onClick()
                                    }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            actions.forEach { action ->
                                IosAlertCapsuleButton(
                                    action = action,
                                    isDark = isDark,
                                    modifier = Modifier.fillMaxWidth(),
                                    onTap = {
                                        VelorixUtils.performTactileTick(view)
                                        action.onClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosAlertCapsuleButton(
    action: IosAlertAction,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val bgColor = when (action.role) {
        IosAlertActionRole.PRIMARY -> if (isDark) Color.White else Color(0xFF0A0A0D)
        IosAlertActionRole.DESTRUCTIVE -> if (isDark) VelorixCrimson.copy(alpha = 0.18f) else Color(0xFFFFE5E5)
        IosAlertActionRole.DEFAULT -> if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f)
    }
    val textColor = when (action.role) {
        IosAlertActionRole.PRIMARY -> if (isDark) Color(0xFF0A0A0D) else Color.White
        IosAlertActionRole.DESTRUCTIVE -> if (isDark) Color(0xFFFF6961) else Color(0xFFD70015)
        IosAlertActionRole.DEFAULT -> if (isDark) Color.White else Color(0xFF0A0A0D)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && action.enabled) 0.95f else 1f,
        animationSpec = VeloRixMotion.fastSpatial(false),
        label = "ios_alert_btn_scale"
    )
    Box(
        modifier = modifier
            .height(46.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
                alpha = if (action.enabled) 1f else 0.45f
            }
            .clip(CircleShape)
            .background(bgColor)
            .semantics { role = Role.Button }
            .clickable(
                enabled = action.enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = action.label,
            fontFamily = InterFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Immutable
data class IosPopoverMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val iconRes: Int? = null,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Clean anchored iOS pull-down / overflow popover menu (`ContinuousCornerShape(16.dp)`,
 * `0.5.dp` hairline separators, trailing icons, destructive red support, fast spring scale/fade).
 */
@Composable
fun IosPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<IosPopoverMenuItem>,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset.Zero,
    minWidth: Dp = 216.dp
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }

    var keepMounted by remember { mutableStateOf(expanded) }
    val scale = remember { Animatable(if (expanded) 1f else 0.94f) }
    val alpha = remember { Animatable(if (expanded) 1f else 0f) }

    LaunchedEffect(expanded, reduceMotion) {
        if (reduceMotion) {
            keepMounted = expanded
            scale.snapTo(if (expanded) 1f else 0.96f)
            alpha.snapTo(if (expanded) 1f else 0f)
            return@LaunchedEffect
        }
        if (expanded) {
            keepMounted = true
            scale.snapTo(0.92f)
            alpha.snapTo(0f)
            launch { scale.animateTo(1f, VeloRixMotion.fastSpatial(false)) }
            alpha.animateTo(1f, VeloRixMotion.fastEffects())
        } else if (keepMounted) {
            launch { scale.animateTo(0.95f, VeloRixMotion.fastSpatial(false)) }
            alpha.animateTo(0f, VeloRixMotion.fastEffects())
            keepMounted = false
        }
    }

    if (!keepMounted) return

    val origin = remember(alignment) {
        when (alignment) {
            Alignment.TopStart -> TransformOrigin(0f, 0f)
            Alignment.TopCenter -> TransformOrigin(0.5f, 0f)
            Alignment.BottomStart -> TransformOrigin(0f, 1f)
            Alignment.BottomEnd -> TransformOrigin(1f, 1f)
            Alignment.BottomCenter -> TransformOrigin(0.5f, 1f)
            else -> TransformOrigin(1f, 0f)
        }
    }
    val shape = remember { ContinuousCornerShape(16.dp) }
    val bgColor = if (isDark) Color(0xEC1E1E22) else Color(0xF5FFFFFF)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = modifier
                .widthIn(min = minWidth, max = 276.dp)
                .graphicsLayer {
                    transformOrigin = origin
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                }
                .shadow(
                    elevation = if (isDark) 18.dp else 14.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f)
                )
                .clip(shape)
                .background(bgColor)
                .drawWithCache {
                    val strokeW = 0.55.dp.toPx()
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val path = Path().apply {
                        when (outline) {
                            is Outline.Rectangle -> addRect(outline.rect)
                            is Outline.Rounded -> addRoundRect(outline.roundRect)
                            is Outline.Generic -> addPath(outline.path)
                        }
                    }
                    val stroke = Stroke(width = strokeW * 2f)
                    onDrawWithContent {
                        drawContent()
                        clipPath(path) {
                            drawPath(path = path, color = rimColor, style = stroke)
                        }
                    }
                }
        ) {
            items.forEachIndexed { idx, item ->
                val ink = when {
                    !item.enabled -> if (isDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.35f)
                    item.isDestructive -> if (isDark) Color(0xFFFF6961) else Color(0xFFD70015)
                    else -> if (isDark) Color.White else Color(0xFF0A0A0D)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier)
                        .clickable(enabled = item.enabled) {
                            VelorixUtils.performTactileTick(view)
                            onDismissRequest()
                            item.onClick()
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.label,
                        fontFamily = InterFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.15).sp,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    when {
                        item.icon != null -> Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(18.dp)
                        )
                        item.iconRes != null -> Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                }
            }
        }
    }
}

/**
 * Compact floating Dynamic Island-style status / notification capsule sliding down from
 * the top status bar. Tap or swipe up to dismiss. Zero idle loops.
 */
@Composable
fun IosDynamicIslandPill(
    visible: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accentColor: Color = VelorixEmerald,
    icon: ImageVector? = null,
    autoDismissMs: Long = 3_600L,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val reduceMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }

    var keepMounted by remember { mutableStateOf(visible) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val enterAnim = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible, reduceMotion) {
        dragY = 0f
        if (reduceMotion) {
            keepMounted = visible
            enterAnim.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            keepMounted = true
            enterAnim.animateTo(1f, VeloRixMotion.defaultSpatial(false))
        } else if (keepMounted) {
            enterAnim.animateTo(0f, VeloRixMotion.fastEffects())
            keepMounted = false
        }
    }

    LaunchedEffect(visible, title, subtitle, autoDismissMs) {
        if (visible && autoDismissMs > 0L && onDismiss != null) {
            delay(autoDismissMs)
            onDismiss()
        }
    }

    if (!keepMounted) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 160.dp, max = 340.dp)
                .graphicsLayer {
                    val p = enterAnim.value.coerceIn(0f, 1.05f)
                    val clamped = p.coerceIn(0f, 1f)
                    alpha = clamped
                    val s = 0.88f + 0.12f * clamped
                    scaleX = s
                    scaleY = s
                    translationY = ((1f - p) * -42f * density) + dragY.coerceAtMost(14f)
                }
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.50f),
                    spotColor = Color.Black.copy(alpha = 0.50f)
                )
                .clip(CircleShape)
                .background(Color(0xF2101014))
                .drawWithCache {
                    val strokeW = 0.65.dp.toPx()
                    val rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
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
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                this.size.height / 2f,
                                this.size.height / 2f
                            ),
                            style = stroke
                        )
                    }
                }
                .pointerInput(onDismiss) {
                    if (onDismiss == null) return@pointerInput
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragY < -28f) onDismiss()
                            else dragY = 0f
                        },
                        onDragCancel = { dragY = 0f },
                        onVerticalDrag = { _, delta -> dragY += delta }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    VelorixUtils.performTactileTick(view)
                    if (onClick != null) onClick()
                    else onDismiss?.invoke()
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontFamily = InterFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontFamily = InterFont,
                        fontSize = 11.5.sp,
                        color = Color(0xFFB5B5BE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
