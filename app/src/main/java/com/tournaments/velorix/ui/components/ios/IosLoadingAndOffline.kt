package com.tournaments.velorix.ui.components.ios

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.LocalVelorixReduceAnimation
import com.tournaments.velorix.ui.components.isVelorixReducedMotionEnabled
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.ceil

private const val SPINNER_TICK_COUNT = 12
private const val SPINNER_TICK_MS = 83L

/**
 * Authentic 12-tick clockwise iOS `UIActivityIndicatorView` spinner.
 *
 * - Idle (`animating == false && progress == null`): **zero coroutines & zero GPU churn**.
 * - Pulling (`progress != null`): reveals `ceil(progress * 12)` ticks progressively.
 * - Refreshing (`animating == true`): discrete `83ms` tick stepping read strictly inside `onDrawBehind`.
 */
@Composable
fun IosRadialActivitySpinner(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color? = null,
    animating: Boolean = true,
    progress: Float? = null
) {
    val context = LocalContext.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }
    val resolvedColor = color ?: if (isDark) Color.White else Color(0xFF3A3A3C)

    var tickIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(animating, progress, reduceMotion) {
        if (!animating || progress != null || reduceMotion) return@LaunchedEffect
        while (true) {
            delay(SPINNER_TICK_MS)
            tickIndex = (tickIndex + 1) % SPINNER_TICK_COUNT
        }
    }

    val tickColors = remember(resolvedColor) {
        Array(SPINNER_TICK_COUNT) { idx ->
            val alpha = 0.16f + (0.84f * (idx.toFloat() / (SPINNER_TICK_COUNT - 1)))
            resolvedColor.copy(alpha = alpha)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerR = this.size.minDimension * 0.46f
                val innerR = this.size.minDimension * 0.24f
                val strokeW = (this.size.minDimension * 0.088f).coerceAtLeast(1.4f)
                val startPt = Offset(center.x, center.y - outerR)
                val endPt = Offset(center.x, center.y - innerR)
                onDrawBehind {
                    val p = progress
                    if (p != null) {
                        val visibleTicks = ceil(p.coerceIn(0f, 1f) * SPINNER_TICK_COUNT).toInt()
                        for (i in 0 until visibleTicks) {
                            rotate(degrees = i * 30f, pivot = center) {
                                drawLine(
                                    color = resolvedColor.copy(alpha = 0.30f + 0.65f * p.coerceIn(0f, 1f)),
                                    start = startPt,
                                    end = endPt,
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    } else if (!animating || reduceMotion) {
                        val baseAlpha = if (animating) 0.72f else 0.24f
                        for (i in 0 until SPINNER_TICK_COUNT) {
                            rotate(degrees = i * 30f, pivot = center) {
                                drawLine(
                                    color = resolvedColor.copy(alpha = baseAlpha),
                                    start = startPt,
                                    end = endPt,
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    } else {
                        val head = tickIndex
                        for (i in 0 until SPINNER_TICK_COUNT) {
                            val trailIdx = (i - head + SPINNER_TICK_COUNT) % SPINNER_TICK_COUNT
                            rotate(degrees = i * 30f, pivot = center) {
                                drawLine(
                                    color = tickColors[trailIdx],
                                    start = startPt,
                                    end = endPt,
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
    )
}

/**
 * Wraps Material 3 `PullToRefreshBox` with an iOS-styled frosted pill housing
 * [IosRadialActivitySpinner] and fires a tactile tick when crossing the pull threshold.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    indicatorPaddingTop: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = LocalVelorixDarkTheme.current
    val state = rememberPullToRefreshState()

    var crossedThreshold by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction }
            .map { it >= 1f }
            .distinctUntilChanged()
            .collect { over ->
                if (over && !crossedThreshold) {
                    VelorixUtils.performTactileTick(view)
                }
                crossedThreshold = over
            }
    }

    val topOffsetPx = remember(density, indicatorPaddingTop) { with(density) { indicatorPaddingTop.toPx() } }
    val travelPx = remember(density) { with(density) { 58.dp.toPx() } }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        contentAlignment = contentAlignment,
        indicator = {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val frac = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1.35f)
                        val clamped = frac.coerceIn(0f, 1f)
                        alpha = clamped
                        val s = 0.72f + 0.28f * clamped
                        scaleX = s
                        scaleY = s
                        translationY = topOffsetPx + (frac * travelPx) - 24f
                    }
                    .size(38.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f)
                    )
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xEC1C1C20) else Color(0xF5FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                IosRadialActivitySpinner(
                    size = 20.dp,
                    animating = isRefreshing,
                    progress = if (isRefreshing) null else state.distanceFraction.coerceIn(0f, 1f)
                )
            }
        },
        content = content
    )
}

/**
 * Lightweight Apple-style subtle sheen sweep for loading skeletons & placeholders.
 * Completely skipped (zero infinite transition) when [enabled] is false or reduced motion is active.
 */
fun Modifier.iosShimmer(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val context = LocalContext.current
    val reduceMotion = LocalVelorixReduceAnimation.current ||
        remember(context) { isVelorixReducedMotionEnabled(context) }
    if (reduceMotion) return@composed this

    val isDark = LocalVelorixDarkTheme.current
    val transition = rememberInfiniteTransition(label = "ios_shimmer")
    val shiftState = transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ios_shimmer_shift"
    )
    val sheenColors = remember(isDark) {
        if (isDark) {
            listOf(Color.Transparent, Color.White.copy(alpha = 0.08f), Color.Transparent)
        } else {
            listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent)
        }
    }

    drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val band = (w * 0.42f).coerceAtLeast(48f)
        onDrawWithContent {
            drawContent()
            val cx = w * shiftState.value
            drawRect(
                brush = Brush.linearGradient(
                    colors = sheenColors,
                    start = Offset(cx - band, 0f),
                    end = Offset(cx + band * 0.6f, h)
                )
            )
        }
    }
}

/**
 * Clean, compact iOS-styled offline state view with high-contrast Retry capsule button.
 */
@Composable
fun IosOfflineStateView(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "You're Offline",
    message: String = "Check your connection and try again to load live tournaments.",
    retryLabel: String = "Retry",
    compact: Boolean = false
) {
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val titleColor = if (isDark) Color.White else Color(0xFF0A0A0D)
    val msgColor = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
    val retryBg = if (isDark) Color.White else Color(0xFF0A0A0D)
    val retryInk = if (isDark) Color(0xFF0A0A0D) else Color.White
    val iconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)

    IosRefinedCardSurface(
        shape = ContinuousCornerShape(if (compact) 16.dp else 22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = InterFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                    Text(
                        text = message,
                        fontFamily = InterFont,
                        fontSize = 11.5.sp,
                        color = msgColor,
                        maxLines = 2
                    )
                }
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(retryBg)
                        .semantics { role = Role.Button }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            VelorixUtils.performTactileTick(view)
                            onRetry()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = retryLabel,
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = retryInk
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    fontFamily = InterFont,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.25).sp,
                    color = titleColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    fontFamily = InterFont,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = msgColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(retryBg)
                        .semantics { role = Role.Button }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            VelorixUtils.performTactileTick(view)
                            onRetry()
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = retryInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = retryLabel,
                        fontFamily = InterFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = retryInk
                    )
                }
            }
        }
    }
}
