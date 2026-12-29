package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

enum class GlassToastType { DEFAULT, SUCCESS, INFO, WARNING, ERROR, LOADING }

enum class GlassToastSide { TOP, BOTTOM }

enum class GlassToastAlign { START, CENTER, END }

enum class GlassToastDismissReason { TIMEOUT, SWIPE, CLOSE_PRESS, ACTION, CLEAR }

@Immutable
data class GlassToastAction(
    val label: String,
    val dismissOnAction: Boolean = true,
    val onAction: (suspend () -> Unit)? = null
)

@Immutable
data class GlassToastData(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String? = null,
    val type: GlassToastType = GlassToastType.DEFAULT,
    val durationMs: Long = 5_000L,
    val dismissible: Boolean = true,
    val action: GlassToastAction? = null,
    val cancelLabel: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val onDismiss: ((GlassToastDismissReason) -> Unit)? = null
)

/**
 * Controller for [GlassToasterHost].
 * Supports stacked pile → expandable list, `promise()` in-place updates, swipe dismissal,
 * gather/ripple arrival cue, and automatic timer pausing while expanded.
 */
@Stable
class GlassToasterController(
    private val defaultDurationMs: Long = 5_000L
) {
    private val _toasts = mutableStateListOf<GlassToastData>()
    val toasts: List<GlassToastData> get() = _toasts

    var isExpanded by mutableStateOf(false)
        private set

    val gatherProgress = Animatable(0f)
    val rippleProgress = Animatable(0f)
    var arrivalCounter by mutableStateOf(0)
        private set

    fun updateExpanded(expanded: Boolean) {
        isExpanded = expanded && _toasts.size > 1
    }

    fun show(
        title: String,
        description: String? = null,
        type: GlassToastType = GlassToastType.DEFAULT,
        durationMs: Long = if (type == GlassToastType.LOADING) Long.MAX_VALUE else defaultDurationMs,
        dismissible: Boolean = true,
        action: GlassToastAction? = null,
        cancelLabel: String? = null,
        id: String = UUID.randomUUID().toString(),
        onDismiss: ((GlassToastDismissReason) -> Unit)? = null
    ): String {
        val data = GlassToastData(
            id = id,
            title = title,
            description = description,
            type = type,
            durationMs = durationMs,
            dismissible = dismissible,
            action = action,
            cancelLabel = cancelLabel,
            onDismiss = onDismiss
        )
        val existingIdx = _toasts.indexOfFirst { it.id == id }
        if (existingIdx >= 0) {
            _toasts[existingIdx] = data
        } else {
            _toasts.add(0, data)
            arrivalCounter += 1
        }
        return id
    }

    fun success(
        title: String,
        description: String? = null,
        action: GlassToastAction? = null,
        durationMs: Long = defaultDurationMs
    ): String = show(title, description, GlassToastType.SUCCESS, durationMs, action = action)

    fun info(
        title: String,
        description: String? = null,
        action: GlassToastAction? = null,
        durationMs: Long = defaultDurationMs
    ): String = show(title, description, GlassToastType.INFO, durationMs, action = action)

    fun warning(
        title: String,
        description: String? = null,
        action: GlassToastAction? = null,
        durationMs: Long = defaultDurationMs
    ): String = show(title, description, GlassToastType.WARNING, durationMs, action = action)

    fun error(
        title: String,
        description: String? = null,
        action: GlassToastAction? = null,
        durationMs: Long = defaultDurationMs
    ): String = show(title, description, GlassToastType.ERROR, durationMs, action = action)

    fun loading(
        title: String,
        description: String? = null,
        id: String = UUID.randomUUID().toString()
    ): String = show(title, description, GlassToastType.LOADING, Long.MAX_VALUE, dismissible = false, id = id)

    /**
     * Shows a loading toast immediately, runs [work], and morphs the same toast in place
     * into either success or error when it settles.
     */
    fun <T> promise(
        scope: CoroutineScope,
        loadingTitle: String,
        successTitle: String,
        errorTitle: String,
        successDescription: String? = null,
        errorDescription: String? = null,
        retryAction: GlassToastAction? = null,
        work: suspend () -> T
    ): String {
        val id = loading(loadingTitle)
        scope.launch {
            try {
                work()
                update(
                    id = id,
                    title = successTitle,
                    description = successDescription,
                    type = GlassToastType.SUCCESS,
                    durationMs = defaultDurationMs,
                    dismissible = true
                )
            } catch (e: CancellationException) {
                dismiss(id)
                throw e
            } catch (err: Throwable) {
                update(
                    id = id,
                    title = errorTitle,
                    description = errorDescription ?: err.localizedMessage,
                    type = GlassToastType.ERROR,
                    durationMs = defaultDurationMs,
                    dismissible = true,
                    action = retryAction
                )
            }
        }
        return id
    }

    fun update(
        id: String,
        title: String? = null,
        description: String? = null,
        type: GlassToastType? = null,
        durationMs: Long? = null,
        dismissible: Boolean? = null,
        action: GlassToastAction? = null
    ) {
        val idx = _toasts.indexOfFirst { it.id == id }
        if (idx < 0) return
        val cur = _toasts[idx]
        _toasts[idx] = cur.copy(
            title = title ?: cur.title,
            description = description ?: cur.description,
            type = type ?: cur.type,
            durationMs = durationMs ?: cur.durationMs,
            dismissible = dismissible ?: cur.dismissible,
            action = action ?: cur.action
        )
    }

    fun dismiss(id: String? = null, reason: GlassToastDismissReason = GlassToastDismissReason.CLOSE_PRESS) {
        if (id == null) {
            val copy = _toasts.toList()
            _toasts.clear()
            isExpanded = false
            copy.forEach { it.onDismiss?.invoke(reason) }
            return
        }
        val idx = _toasts.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val removed = _toasts.removeAt(idx)
            if (_toasts.size <= 1) isExpanded = false
            removed.onDismiss?.invoke(reason)
        }
    }
}

@Composable
fun rememberGlassToaster(defaultDurationMs: Long = 5_000L): GlassToasterController =
    remember(defaultDurationMs) { GlassToasterController(defaultDurationMs) }

/**
 * Native Jetpack Compose recreation of `GlassToaster`
 * (https://liquidglass.onemorethink.dev/docs/toast).
 *
 * Mount once near the root of a screen. Toasts pile up behind the newest card; tap the pile to
 * expand into a list under a frosted header with **Show less** & **Clear** glass buttons. Each
 * toast supports swipe-to-dismiss, async action pills, and automatic reduced-motion fallback.
 */
@Composable
fun GlassToasterHost(
    controller: GlassToasterController,
    modifier: Modifier = Modifier,
    side: GlassToastSide = GlassToastSide.TOP,
    align: GlassToastAlign = GlassToastAlign.END,
    title: String = "Notifications",
    lessLabel: String = "Show less",
    clearLabel: String = "Clear",
    maxVisible: Int = 3,
    gather: Boolean = true,
    offset: Dp = 16.dp
) {
    val reduceMotion = LocalVelorixReduceAnimation.current
    val isDark = LocalVelorixDarkTheme.current
    val scope = rememberCoroutineScope()

    val toasts = controller.toasts
    val visibleToasts = if (controller.isExpanded) toasts else toasts.take(maxVisible)

    // Arrival gather & outward ripple cue
    LaunchedEffect(controller.arrivalCounter, gather, reduceMotion) {
        if (!gather || reduceMotion || controller.arrivalCounter == 0) return@LaunchedEffect
        controller.gatherProgress.snapTo(0f)
        controller.rippleProgress.snapTo(0f)
        coroutineScope {
            launch {
                controller.gatherProgress.animateTo(1f, tween(220))
                controller.gatherProgress.animateTo(0f, VeloRixMotion.defaultSpatial(false))
            }
            launch {
                delay(150L)
                controller.rippleProgress.animateTo(1f, tween(520, easing = LinearEasing))
                controller.rippleProgress.snapTo(0f)
            }
        }
    }

    // Auto-dismiss timer for each visible toast (pauses while expanded)
    visibleToasts.forEach { toast ->
        LaunchedEffect(toast.id, toast.durationMs, controller.isExpanded, toast.type) {
            if (toast.durationMs == Long.MAX_VALUE || controller.isExpanded) return@LaunchedEffect
            delay(toast.durationMs)
            controller.dismiss(toast.id, GlassToastDismissReason.TIMEOUT)
        }
    }

    val boxAlignment = when (side) {
        GlassToastSide.TOP -> when (align) {
            GlassToastAlign.START -> Alignment.TopStart
            GlassToastAlign.CENTER -> Alignment.TopCenter
            GlassToastAlign.END -> Alignment.TopEnd
        }
        GlassToastSide.BOTTOM -> when (align) {
            GlassToastAlign.START -> Alignment.BottomStart
            GlassToastAlign.CENTER -> Alignment.BottomCenter
            GlassToastAlign.END -> Alignment.BottomEnd
        }
    }

    val showRipple by remember(controller, gather, reduceMotion) {
        androidx.compose.runtime.derivedStateOf {
            gather && !reduceMotion && controller.rippleProgress.value > 0.005f
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle arrival ripple crest
        if (showRipple) {
            val rippleColor = if (isDark) Color.White else Color(0xFF0A6CFF)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ripple = controller.rippleProgress.value
                if (ripple <= 0.005f) return@Canvas
                val originX = when (align) {
                    GlassToastAlign.START -> size.width * 0.18f
                    GlassToastAlign.CENTER -> size.width * 0.50f
                    GlassToastAlign.END -> size.width * 0.82f
                }
                val originY = if (side == GlassToastSide.TOP) size.height * 0.09f else size.height * 0.90f
                val maxR = size.width * 0.72f
                val alpha = (1f - ripple) * 0.22f
                drawCircle(
                    color = rippleColor.copy(alpha = alpha),
                    radius = (maxR * ripple).coerceAtLeast(1f),
                    center = Offset(originX, originY),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        AnimatedVisibility(
            visible = toasts.isNotEmpty(),
            enter = fadeIn(VeloRixMotion.fastEffects()) +
                scaleIn(
                    initialScale = if (reduceMotion) 1f else 0.84f,
                    animationSpec = VeloRixMotion.defaultSpatial(reduceMotion)
                ),
            exit = fadeOut(VeloRixMotion.fastEffects()) +
                scaleOut(
                    targetScale = if (reduceMotion) 1f else 1.03f,
                    animationSpec = VeloRixMotion.fastEffects()
                ),
            modifier = Modifier
                .align(boxAlignment)
                .padding(offset)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            val pillFill = if (isDark) Color(0xB818181B) else Color(0xCCFFFFFF)
            val pillInk = if (isDark) Color.White else Color(0xFF09090B)
            val pillBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Expanded list header with Show less & Clear glass buttons
                AnimatedVisibility(visible = controller.isExpanded && toasts.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontFamily = InterFont,
                            color = pillInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillFill)
                                    .border(0.8.dp, pillBorder, CircleShape)
                                    .clickable { controller.updateExpanded(false) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = pillInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = lessLabel,
                                        fontFamily = InterFont,
                                        color = pillInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillFill)
                                    .border(0.8.dp, pillBorder, CircleShape)
                                    .clickable { controller.dismiss(null, GlassToastDismissReason.CLEAR) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = pillInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = clearLabel,
                                        fontFamily = InterFont,
                                        color = pillInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (controller.isExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleToasts.forEach { item ->
                            GlassToastCard(
                                toast = item,
                                isDark = isDark,
                                scope = scope,
                                onDismiss = { reason -> controller.dismiss(item.id, reason) },
                                onTap = {}
                            )
                        }
                    }
                } else {
                    // Collapsed pile — newest in front, older cards peeking 10.dp behind & slightly scaled down
                    Box(contentAlignment = if (side == GlassToastSide.TOP) Alignment.TopCenter else Alignment.BottomCenter) {
                        visibleToasts.asReversed().forEachIndexed { revIdx, item ->
                            val depth = (visibleToasts.lastIndex - revIdx).coerceAtLeast(0)
                            val targetOffsetYState = animateDpAsState(
                                targetValue = (depth * 10).dp,
                                animationSpec = VeloRixMotion.defaultSpatial(reduceMotion),
                                label = "toast_pile_offset_$depth"
                            )
                            val targetScaleState = animateFloatAsState(
                                targetValue = (1f - depth * 0.045f).coerceAtLeast(0.86f),
                                animationSpec = VeloRixMotion.defaultSpatial(reduceMotion),
                                label = "toast_pile_scale_$depth"
                            )
                            val targetAlphaState = animateFloatAsState(
                                targetValue = (1f - depth * 0.22f).coerceAtLeast(0.45f),
                                animationSpec = VeloRixMotion.fastEffects(),
                                label = "toast_pile_alpha_$depth"
                            )
                            GlassToastCard(
                                toast = item,
                                isDark = isDark,
                                scope = scope,
                                onDismiss = { reason -> controller.dismiss(item.id, reason) },
                                onTap = {
                                    if (toasts.size > 1) controller.updateExpanded(true)
                                },
                                modifier = Modifier.graphicsLayer {
                                    val offsetPx = targetOffsetYState.value.toPx()
                                    translationY = if (side == GlassToastSide.TOP) offsetPx else -offsetPx
                                    scaleX = targetScaleState.value
                                    scaleY = targetScaleState.value
                                    alpha = targetAlphaState.value
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassToastCard(
    toast: GlassToastData,
    isDark: Boolean,
    scope: CoroutineScope,
    onDismiss: (GlassToastDismissReason) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragX by remember(toast.id) { mutableFloatStateOf(0f) }
    var dragY by remember(toast.id) { mutableFloatStateOf(0f) }
    var actionPending by remember(toast.id) { mutableStateOf(false) }

    val surfaceTint = if (isDark) Color(0xCC16181F) else Color(0xDBFFFFFF)
    val textPrimary = if (isDark) Color.White else Color(0xFF09090B)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF52525B)
    val rimBrush = remember(isDark) {
        val rimTop = if (isDark) Color.White.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.12f)
        val rimBottom = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        Brush.verticalGradient(listOf(rimTop, rimBottom))
    }

    val shape = remember { RoundedCornerShape(22.dp) }
    val actionShape = remember { concentricShape(outerRadius = 22.dp, padding = 12.dp, borderWidth = 0.85.dp) }
    val liveMode = if (toast.type == GlassToastType.ERROR) LiveRegionMode.Assertive else LiveRegionMode.Polite

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = dragX
                translationY = dragY
                val dragRatio = (abs(dragX) / 260f).coerceIn(0f, 1f)
                alpha = 1f - dragRatio * 0.65f
            }
            .clip(shape)
            .background(surfaceTint)
            .border(
                width = 0.85.dp,
                brush = rimBrush,
                shape = shape
            )
            .semantics {
                liveRegion = liveMode
                contentDescription = listOfNotNull(toast.title, toast.description).joinToString(". ")
            }
            .then(
                if (toast.dismissible) {
                    Modifier
                        .pointerInput(toast.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (abs(dragX) > 120f) onDismiss(GlassToastDismissReason.SWIPE)
                                    else dragX = 0f
                                },
                                onDragCancel = { dragX = 0f },
                                onHorizontalDrag = { _, delta -> dragX += delta }
                            )
                        }
                        .pointerInput(toast.id) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (abs(dragY) > 75f) onDismiss(GlassToastDismissReason.SWIPE)
                                    else dragY = 0f
                                },
                                onDragCancel = { dragY = 0f },
                                onVerticalDrag = { _, delta -> dragY += delta }
                            )
                        }
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassToastLeadingIcon(type = toast.type, tintDefault = textPrimary)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AnimatedContent(
                targetState = toast.title,
                transitionSpec = { fadeIn(VeloRixMotion.fastEffects()) togetherWith fadeOut(VeloRixMotion.fastEffects()) },
                label = "glass_toast_title"
            ) { t ->
                Text(
                    text = t,
                    fontFamily = InterFont,
                    color = textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!toast.description.isNullOrBlank()) {
                Text(
                    text = toast.description,
                    fontFamily = InterFont,
                    color = textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!toast.cancelLabel.isNullOrBlank()) {
            Text(
                text = toast.cancelLabel,
                fontFamily = InterFont,
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onDismiss(GlassToastDismissReason.CLOSE_PRESS) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (toast.action != null) {
            val act = toast.action
            Box(
                modifier = Modifier
                    .clip(actionShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f))
                    .semantics { role = Role.Button }
                    .clickable(enabled = !actionPending) {
                        val cb = act.onAction
                        if (cb == null) {
                            if (act.dismissOnAction) onDismiss(GlassToastDismissReason.ACTION)
                        } else {
                            actionPending = true
                            scope.launch {
                                try {
                                    cb()
                                } finally {
                                    actionPending = false
                                    if (act.dismissOnAction) onDismiss(GlassToastDismissReason.ACTION)
                                }
                            }
                        }
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                if (actionPending) {
                    CircularProgressIndicator(
                        color = textPrimary,
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Text(
                        text = act.label,
                        fontFamily = InterFont,
                        color = textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else if (toast.dismissible) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss notification",
                tint = textSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onDismiss(GlassToastDismissReason.CLOSE_PRESS) }
            )
        }
    }
}

@Composable
private fun GlassToastLeadingIcon(type: GlassToastType, tintDefault: Color) {
    when (type) {
        GlassToastType.SUCCESS -> Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF10B981),
            modifier = Modifier.size(20.dp)
        )
        GlassToastType.INFO -> Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(20.dp)
        )
        GlassToastType.WARNING -> Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = Color(0xFFF59E0B),
            modifier = Modifier.size(20.dp)
        )
        GlassToastType.ERROR -> Icon(
            imageVector = Icons.Rounded.Error,
            contentDescription = null,
            tint = Color(0xFFFF453A),
            modifier = Modifier.size(20.dp)
        )
        GlassToastType.LOADING -> CircularProgressIndicator(
            color = tintDefault,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp)
        )
        GlassToastType.DEFAULT -> Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = null,
            tint = tintDefault,
            modifier = Modifier.size(18.dp)
        )
    }
}
