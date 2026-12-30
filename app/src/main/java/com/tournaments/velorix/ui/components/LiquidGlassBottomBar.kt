package com.tournaments.velorix.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.audio.VelorixSfx
import com.tournaments.velorix.audio.VelorixSoundEngine
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import androidx.compose.foundation.layout.PaddingValues
import com.tournaments.velorix.ui.components.floatingtabbar.FloatingTabBar
import com.tournaments.velorix.ui.components.floatingtabbar.FloatingTabBarDefaults
import com.tournaments.velorix.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.tournaments.velorix.ui.components.floatingtabbar.rememberFloatingTabBarScrollConnection
import kotlin.math.abs
import kotlin.math.roundToInt

enum class VelorixTab(
    val label: String,
    val tag: String,
    val outlinedIconRes: Int,
    val filledIconRes: Int
) {
    HOME("Home", "nav_home", R.drawable.ic_nav_home_outline, R.drawable.ic_nav_home_filled),
    MATCHES("Matches", "nav_matches", R.drawable.ic_nav_matches_outline, R.drawable.ic_nav_matches_filled),
    WALLET("Wallet", "nav_wallet", R.drawable.ic_nav_wallet_outline, R.drawable.ic_nav_wallet_filled),
    PROFILE("Profile", "nav_profile", R.drawable.ic_nav_profile_outline, R.drawable.ic_nav_profile_filled)
}

/**
 * Floor inset for floating bars: honors system navigation bars while enforcing a 15.dp
 * ergonomic floor when the gesture pill is hidden so the dock never hugs the bottom bezel.
 */
internal val velorixFloatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = 14.dp))

private val BOTTOM_SCRIM_HEIGHT = 116.dp
private val BOTTOM_SCRIM_WITH_LIVE_BAR_HEIGHT = 184.dp
private val TAP_GUARD_MARGIN = 8.dp

private val PILL_INSET = 5.dp
private val NAV_BAR_GUTTER = 16.dp
private val NAV_BAR_LIFT = 6.dp
private val VelorixGlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)
private const val LIQUID_STRETCH = 0.16f
private const val LIQUID_SQUASH = 0.5f

/**
 * Deep smooth eased fade scrim pinned strictly below the floating Liquid Glass dock
 * (NO blur on the bottom scrim so the Liquid Glass nav bar remains the sole hero glass element).
 * Height: `navigationBarHeight + 116.dp` (`+ 186.dp` with live match bar).
 * Stops: `0.00 -> Transparent`, `0.25 -> 0.18`, `0.55 -> 0.62`, `0.80 -> 0.90`, `1.00 -> 1.00`.
 */
@Composable
fun VelorixBottomFadeScrim(
    modifier: Modifier = Modifier,
    withLiveMatchBar: Boolean = false,
    pageColor: Color = MaterialTheme.colorScheme.background
) {
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrimHeight by animateDpAsState(
        targetValue = navBarInset + if (withLiveMatchBar) BOTTOM_SCRIM_WITH_LIVE_BAR_HEIGHT else BOTTOM_SCRIM_HEIGHT,
        animationSpec = tween(220),
        label = "velorix_bottom_scrim_height"
    )
    val fadeBrush = remember(pageColor) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.25f to pageColor.copy(alpha = 0.18f),
                0.55f to pageColor.copy(alpha = 0.65f),
                0.80f to pageColor.copy(alpha = 0.92f),
                1.00f to pageColor
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(scrimHeight)
            .background(fadeBrush)
    )
}

/**
 * Invisible touch-absorbing strip directly behind the floating dock & live match bar (+8.dp margin)
 * so near-miss thumb taps in the gaps between islands never accidentally trigger scrolling cards behind.
 * Reads [barsHeight] strictly in the layout phase to avoid root recompositions.
 */
@Composable
fun VelorixFloatingBarsTapGuard(
    barsHeight: () -> Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val bars = barsHeight()
                val height = if (bars <= 0) 0 else (bars + TAP_GUARD_MARGIN.roundToPx())
                val placeable = measurable.measure(
                    Constraints.fixed(
                        width = constraints.maxWidth,
                        height = height.coerceAtMost(constraints.maxHeight)
                    )
                )
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
    )
}

/**
 * Authentic BlurMorphIcon:
 * Snappy EaseInOut crossfade + cross-scale morph entirely in the Draw/layer phase (zero RenderEffect thrashing).
 */
@Composable
fun BlurMorphIcon(
    isSelected: Boolean,
    outlinedRes: Int,
    filledRes: Int,
    contentDescription: String,
    tint: Color,
    iconSize: Dp = 22.dp
) {
    val progressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = EaseInOut),
        label = "blur_morph"
    )

    Box(
        modifier = Modifier.size(iconSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(outlinedRes),
            contentDescription = if (!isSelected) contentDescription else null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val p = progressState.value
                    alpha = (1f - p).coerceIn(0f, 1f)
                    val s = 1f - 0.14f * p
                    scaleX = s
                    scaleY = s
                }
        )
        Icon(
            painter = painterResource(filledRes),
            contentDescription = if (isSelected) contentDescription else null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val p = progressState.value
                    alpha = p.coerceIn(0f, 1f)
                    val s = 0.86f + 0.14f * p
                    scaleX = s
                    scaleY = s
                }
        )
    }
}

private val INLINE_GUTTER = 16.dp
private val INLINE_SPACING = 12.dp
private val INLINE_LIFT = 0.dp
private val TAB_VERTICAL_PADDING = 4.dp
private val TAB_ICON_SIZE = 23.dp
private val TAB_ICON_LABEL_GAP = 2.dp

/**
 * VeloRix Dual-Island Liquid Glass Bottom Dock powered directly by BitChord's
 * full `FloatingTabBar`, `GlassSelectionPill`, `ContinuousCornerShape`, and
 * vendored Kyant0/backdrop v2.0.0 AGSL `RuntimeShader` + `RenderEffect` lens engine.
 *
 * - API 31+ (full refraction lens on API 33+): uses BitChord's real `liquidGlass`
 *   backdrop refraction, chromatic aberration, directional specular rim highlight,
 *   lifted traveling `GlassSelectionPill` with acceleration squash/stretch,
 *   scroll-driven collapse/expand morphing, and docked Live Match Pass accessory.
 * - API 29–30: falls back seamlessly to the translucent frosted capsule bar.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun LiquidGlassBottomBar(
    currentTab: VelorixTab,
    onSelectTab: (VelorixTab) -> Unit,
    profilePhotoUrl: String? = null,
    avatarSelection: String? = null,
    scrollConnection: FloatingTabBarScrollConnection = rememberFloatingTabBarScrollConnection(),
    liveMatch: Tournament? = null,
    onOpenLiveMatch: (() -> Unit)? = null,
    onToast: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current
    val useBitChordEngine = isGlassSupported() && glassEnabled && !reduceBlur

    val isProfileSelected = currentTab == VelorixTab.PROFILE
    val profileAnimProgress = remember { Animatable(if (isProfileSelected) 1f else 0f) }
    LaunchedEffect(isProfileSelected) {
        profileAnimProgress.animateTo(
            targetValue = if (isProfileSelected) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f)
        )
    }

    if (useBitChordEngine) {
        val mainTabs = remember { listOf(VelorixTab.HOME, VelorixTab.MATCHES, VelorixTab.WALLET) }
        val pillShape = remember { ContinuousCornerShape(percent = 50) }
        val contentColor = glassContentColor()
        val selectedColor = if (isDark) contentColor else VelorixRoyalBlue
        val unselectedColor = if (isDark) contentColor.copy(alpha = 0.65f) else Color(0xFF475467)
        val surfaceTint = if (isDark) Color(0x660B0D14) else Color(0xB8FFFFFF)
        val currentOnSelectTab by rememberUpdatedState(onSelectTab)
        val currentTabState by rememberUpdatedState(currentTab)
        val currentSelectedColor by rememberUpdatedState(selectedColor)
        val currentUnselectedColor by rememberUpdatedState(unselectedColor)
        val currentProfilePhotoUrl by rememberUpdatedState(profilePhotoUrl)
        val currentAvatarSelection by rememberUpdatedState(avatarSelection)
        val currentIsDark by rememberUpdatedState(isDark)

        // Each surface gets its own modifier instance from this factory so the
        // backdrop shape-outline cache stays warm independently across islands.
        val glassSurface: @Composable () -> Modifier = {
            Modifier.liquidGlass(shape = pillShape, surfaceTint = surfaceTint)
        }

        val selectedKey: Any = when (currentTab) {
            VelorixTab.HOME -> VelorixTab.HOME
            VelorixTab.MATCHES -> VelorixTab.MATCHES
            VelorixTab.WALLET -> VelorixTab.WALLET
            VelorixTab.PROFILE -> VelorixTab.PROFILE
        }

        FloatingTabBar(
            selectedTabKey = selectedKey,
            scrollConnection = scrollConnection,
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(velorixFloatingBarInsets)
                .padding(horizontal = NAV_BAR_GUTTER)
                .padding(bottom = NAV_BAR_LIFT)
                .testTag("liquid_glass_bottom_bar"),
            tabBarContentModifier = glassSurface,
            inlineAccessory = liveMatch?.let { tournament ->
                { accessoryModifier, _ ->
                    BitChordLiveMatchAccessory(
                        tournament = tournament,
                        isInline = true,
                        onOpenDetails = { onOpenLiveMatch?.invoke() },
                        onToast = { msg -> onToast?.invoke(msg) },
                        modifier = accessoryModifier.then(glassSurface())
                    )
                }
            },
            expandedAccessory = liveMatch?.let { tournament ->
                { accessoryModifier, _ ->
                    BitChordLiveMatchAccessory(
                        tournament = tournament,
                        isInline = false,
                        onOpenDetails = { onOpenLiveMatch?.invoke() },
                        onToast = { msg -> onToast?.invoke(msg) },
                        modifier = accessoryModifier
                            .fillMaxWidth()
                            .then(glassSurface())
                    )
                }
            },
            colors = FloatingTabBarDefaults.colors(
                backgroundColor = Color.Transparent,
                accessoryBackgroundColor = Color.Transparent,
                indicatorColor = glassIndicatorColor(),
            ),
            shapes = FloatingTabBarDefaults.shapes(
                tabBarShape = pillShape,
                tabShape = pillShape,
                standaloneTabShape = CircleShape,
                accessoryShape = pillShape
            ),
            elevations = FloatingTabBarDefaults.elevations(
                inlineElevation = 0.dp,
                expandedElevation = 0.dp,
            ),
            sizes = FloatingTabBarDefaults.sizes(
                tabBarContentPadding = PaddingValues(PILL_INSET),
                tabExpandedContentPadding = PaddingValues(vertical = TAB_VERTICAL_PADDING, horizontal = 4.dp),
                tabInlineContentPadding = PaddingValues(13.dp),
                componentSpacing = 12.dp,
                inlineComponentSpacing = INLINE_SPACING,
                inlineBarPadding = PaddingValues(
                    start = (INLINE_GUTTER - NAV_BAR_GUTTER).coerceAtLeast(0.dp),
                    end = (INLINE_GUTTER - NAV_BAR_GUTTER).coerceAtLeast(0.dp),
                    bottom = INLINE_LIFT,
                ),
            ),
            contentKey = remember(isDark) { listOf(isDark) },
            mergeStandaloneWhenExpanded = false,
        ) {
            mainTabs.forEach { tab ->
                tab(
                    key = tab,
                    icon = {
                        val isSelected = currentTabState == tab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) currentSelectedColor else currentUnselectedColor,
                            animationSpec = tween(200),
                            label = "nav_tab_tint_${tab.name}"
                        )
                        Box(modifier = Modifier.testTag(tab.tag)) {
                            BlurMorphIcon(
                                isSelected = isSelected,
                                outlinedRes = tab.outlinedIconRes,
                                filledRes = tab.filledIconRes,
                                contentDescription = tab.label,
                                tint = tint,
                                iconSize = TAB_ICON_SIZE
                            )
                        }
                    },
                    title = {
                        val isSelected = currentTabState == tab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) currentSelectedColor else currentUnselectedColor,
                            animationSpec = tween(200),
                            label = "nav_label_tint_${tab.name}"
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(tween(180, easing = EaseInOut)) + expandVertically(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                expandFrom = Alignment.Top
                            ),
                            exit = fadeOut(tween(120, easing = EaseInCubic)) + shrinkVertically(
                                animationSpec = tween(150, easing = EaseInCubic),
                                shrinkTowards = Alignment.Top
                            )
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = GffDevanagariFont,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 0.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP)
                            )
                        }
                    },
                    onClick = {
                        if (currentTabState != tab) {
                            VelorixUtils.performTactileTick(view)
                            VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                            currentOnSelectTab(tab)
                        }
                    }
                )
            }

            standaloneTab(
                key = VelorixTab.PROFILE,
                icon = {
                    AnimatedProfileOrbContent(
                        progressProvider = { profileAnimProgress.value },
                        avatarSelection = currentAvatarSelection,
                        profilePhotoUrl = currentProfilePhotoUrl,
                        selectedColor = currentSelectedColor,
                        inactiveBorder = if (currentIsDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD0D5DD),
                        compact = false
                    )
                },
                onClick = {
                    if (currentTabState != VelorixTab.PROFILE) {
                        VelorixUtils.performTactileTick(view)
                        VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                        currentOnSelectTab(VelorixTab.PROFILE)
                    }
                }
            )
        }
        return
    }

    // Fallback for API 29–30 or when Liquid Glass / dynamic blur is disabled
    val density = LocalDensity.current
    val mainTabs = remember { listOf(VelorixTab.HOME, VelorixTab.MATCHES, VelorixTab.WALLET) }
    val activeMainIndex = when (currentTab) {
        VelorixTab.HOME -> 0
        VelorixTab.MATCHES -> 1
        VelorixTab.WALLET -> 2
        VelorixTab.PROFILE -> -1
    }
    val capsuleShape = remember { ContinuousCornerShape(percent = 50) }
    val surfaceTint = if (isDark) Color(0x880B0D14) else Color(0xCCFFFFFF)
    val specularBorder = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.24f)
            )
        )
    } else {
        Brush.verticalGradient(colors = listOf(Color.White, Color(0xFFD0D5DD)))
    }
    val contentColor = velorixGlassContentColor()
    val activeTint = if (isDark) contentColor else VelorixRoyalBlue
    val inactiveTint = if (isDark) contentColor.copy(alpha = 0.72f) else Color(0xFF475467)
    val indicatorColor = velorixGlassIndicatorColor()

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var lastHapticTab by remember { mutableIntStateOf(activeMainIndex.coerceAtLeast(0)) }

    val gapPx = with(density) { 4.dp.toPx() }
    val count = mainTabs.size
    val tabWidthPx = if (rowSize.width > 0) (rowSize.width - gapPx * (count - 1)) / count else 0f
    val tabStepPx = if (rowSize.width > 0) (rowSize.width + gapPx) / count else 0f
    val currentActiveIndex by rememberUpdatedState(activeMainIndex)
    val currentTabStepPx by rememberUpdatedState(tabStepPx)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val safeIndex = activeMainIndex.coerceIn(0, mainTabs.lastIndex)
    val pillTargetPx = if (tabStepPx > 0f) safeIndex * tabStepPx + dragOffset else 0f
    val animatedPillOffset by animateFloatAsState(
        targetValue = pillTargetPx,
        animationSpec = VelorixGlassSpring,
        label = "velorix_pill_offset"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (activeMainIndex >= 0) 1f else 0f,
        animationSpec = tween(200),
        label = "velorix_pill_alpha"
    )
    val lag = if (tabStepPx > 0f) {
        (abs(pillTargetPx - animatedPillOffset) / tabStepPx).coerceIn(0f, 1f)
    } else 0f

    LaunchedEffect(activeMainIndex) {
        dragOffset = 0f
        if (activeMainIndex >= 0) lastHapticTab = activeMainIndex
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("liquid_glass_bottom_bar")
    ) {
        if (liveMatch != null && onOpenLiveMatch != null && onToast != null) {
            LiveMatchMiniPlayerBar(
                tournament = liveMatch,
                onOpenDetails = onOpenLiveMatch,
                onToast = onToast
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(velorixFloatingBarInsets)
                .padding(horizontal = NAV_BAR_GUTTER)
                .padding(bottom = NAV_BAR_LIFT, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .velorixKyantLiquidGlass(
                        shape = capsuleShape,
                        blurRadius = 10.dp,
                        surfaceTint = surfaceTint,
                        borderBrush = specularBorder,
                        borderWidth = 1.dp
                    )
                    .padding(PILL_INSET)
            ) {
                if (tabWidthPx > 0f && pillAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .width(with(density) { tabWidthPx.toDp() })
                            .height(with(density) { rowSize.height.toDp() })
                            .graphicsLayer {
                                alpha = pillAlpha
                                translationX = animatedPillOffset
                                scaleX = 1f + lag * LIQUID_STRETCH
                                scaleY = 1f - lag * LIQUID_STRETCH * LIQUID_SQUASH
                            }
                            .clip(capsuleShape)
                            .background(indicatorColor)
                            .velorixLiquidGlassRim(shape = capsuleShape, strokeWidth = 0.75.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { rowSize = it }
                        .pointerInput(Unit) {
                            var totalDrag = 0f
                            var dragStartIndex = 0
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    totalDrag = 0f
                                    dragStartIndex = currentActiveIndex.coerceIn(0, mainTabs.lastIndex)
                                },
                                onDragCancel = { dragOffset = 0f },
                                onDragEnd = {
                                    val step = currentTabStepPx
                                    if (step > 0f) {
                                        val targetIdx = (dragStartIndex + totalDrag / step)
                                            .coerceIn(0f, mainTabs.lastIndex.toFloat())
                                            .roundToInt()
                                        if (targetIdx != currentActiveIndex) {
                                            VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                                            currentOnSelectTab(mainTabs[targetIdx])
                                        }
                                    }
                                    dragOffset = 0f
                                },
                                onHorizontalDrag = { change, delta ->
                                    change.consume()
                                    val step = currentTabStepPx
                                    if (step <= 0f) return@detectHorizontalDragGestures
                                    totalDrag += delta
                                    val absIndexFloat = (dragStartIndex + totalDrag / step)
                                        .coerceIn(0f, mainTabs.lastIndex.toFloat())
                                    val anchor = currentActiveIndex.coerceIn(0, mainTabs.lastIndex)
                                    dragOffset = absIndexFloat * step - anchor * step
                                    val approxTab = absIndexFloat.roundToInt()
                                    if (approxTab != lastHapticTab) {
                                        VelorixUtils.performTactileTick(view)
                                        lastHapticTab = approxTab
                                    }
                                }
                            )
                        },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mainTabs.forEachIndexed { idx, tab ->
                        val selected = activeMainIndex == idx
                        val tint by animateColorAsState(
                            targetValue = if (selected) activeTint else inactiveTint,
                            animationSpec = tween(200),
                            label = "tab_tint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(capsuleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (currentTab != tab) {
                                        VelorixUtils.performTactileTick(view)
                                        VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                                        onSelectTab(tab)
                                    }
                                }
                                .testTag(tab.tag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BlurMorphIcon(
                                isSelected = selected,
                                outlinedRes = tab.outlinedIconRes,
                                filledRes = tab.filledIconRes,
                                contentDescription = tab.label,
                                tint = tint,
                                iconSize = TAB_ICON_SIZE
                            )
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(tween(180, easing = EaseInOut)) + expandVertically(
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                    expandFrom = Alignment.Top
                                ),
                                exit = fadeOut(tween(120, easing = EaseInCubic)) + shrinkVertically(
                                    animationSpec = tween(150, easing = EaseInCubic),
                                    shrinkTowards = Alignment.Top
                                )
                            ) {
                                Text(
                                    text = tab.label,
                                    fontFamily = GffDevanagariFont,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    letterSpacing = 0.2.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tint,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP)
                                )
                            }
                        }
                    }
                }
            }
            val profileSelected = currentTab == VelorixTab.PROFILE
            val profilePressSource = remember { MutableInteractionSource() }
            val profilePressed by profilePressSource.collectIsPressedAsState()
            val profileScaleState = animateFloatAsState(
                targetValue = if (profilePressed) 1.06f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "profile_orb_press_scale"
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        val s = profileScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .velorixKyantLiquidGlass(
                        shape = CircleShape,
                        blurRadius = 10.dp,
                        surfaceTint = surfaceTint,
                        borderBrush = if (profileSelected) {
                            Brush.sweepGradient(listOf(Color.White, VelorixRoyalBlueBright, Color.White))
                        } else specularBorder,
                        borderWidth = if (profileSelected) 1.5.dp else 1.dp
                    )
                    .clickable(
                        interactionSource = profilePressSource,
                        indication = null
                    ) {
                        if (!profileSelected) {
                            VelorixUtils.performTactileTick(view)
                            VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                            onSelectTab(VelorixTab.PROFILE)
                        }
                    }
                    .testTag(VelorixTab.PROFILE.tag),
                contentAlignment = Alignment.Center
            ) {
                AnimatedProfileOrbContent(
                    progressProvider = { profileAnimProgress.value },
                    avatarSelection = avatarSelection,
                    profilePhotoUrl = profilePhotoUrl,
                    selectedColor = activeTint,
                    inactiveBorder = Color.White.copy(alpha = 0.25f),
                    compact = true
                )
            }
        }
    }
}

/**
 * Smoothly animated detached Profile Orb content:
 * - Drives PFP scale bounce, subtle vertical lift, active ring color morph, and cached quantized
 *   optical blur during transitions, reading [progressProvider] strictly in the Draw/layer phase.
 */
@Composable
private fun AnimatedProfileOrbContent(
    progressProvider: () -> Float,
    avatarSelection: String?,
    profilePhotoUrl: String?,
    selectedColor: Color,
    inactiveBorder: Color,
    compact: Boolean
) {
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val density = LocalDensity.current.density
    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    val isDark = LocalVelorixDarkTheme.current
    val essence = rememberProfileEssencePalette(
        avatarSelection = avatarSelection,
        fallbackPhotoUrl = profilePhotoUrl,
        isDark = isDark
    )
    val clampedSnapshot = progressProvider().coerceIn(0f, 1f)
    val ringColor = lerp(inactiveBorder, essence.avatarRing, clampedSnapshot)

    val localDensity = LocalDensity.current
    var orbSize by remember { mutableStateOf(IntSize.Zero) }
    val available = if (orbSize.width > 0 && orbSize.height > 0) {
        with(localDensity) { minOf(orbSize.width, orbSize.height).toDp() }
    } else if (compact) {
        42.dp
    } else {
        54.dp
    }
    val baseSize = (available - (if (compact) 4.dp else 6.dp)).coerceIn(32.dp, 46.dp)
    val maxBlurPx = (5.0f * density).roundToInt().coerceIn(1, 16)
    val cachedBlurEffects = remember(allowBlur, maxBlurPx) {
        if (allowBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Array(maxBlurPx + 1) { r ->
                if (r <= 0) null
                else AndroidRenderEffect.createBlurEffect(r.toFloat(), r.toFloat(), Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            emptyArray()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .onSizeChanged { orbSize = it }
            .testTag(VelorixTab.PROFILE.tag),
        contentAlignment = Alignment.Center
    ) {

        com.tournaments.velorix.ui.screens.ProfileAvatarImage(
            avatarSelection = avatarSelection,
            fallbackPhotoUrl = profilePhotoUrl,
            size = baseSize,
            borderColor = ringColor,
            modifier = Modifier.graphicsLayer {
                val p = progressProvider().coerceIn(0f, 1.15f)
                val clamped = p.coerceIn(0f, 1f)
                val midPeak = (clamped * (1f - clamped) * 4f).coerceIn(0f, 1f)
                val avatarScale = (1f - 0.24f * p).coerceIn(0.68f, 1.06f)
                scaleX = avatarScale
                scaleY = avatarScale
                translationY = (-7.5f * clamped) * density
                if (allowBlur && cachedBlurEffects.isNotEmpty()) {
                    val idx = (midPeak * 3.8f * density).roundToInt().coerceIn(0, cachedBlurEffects.lastIndex)
                    renderEffect = cachedBlurEffects[idx]
                } else {
                    renderEffect = null
                }
            }
        )

        if (available >= 44.dp) {
            Text(
                text = "Profile",
                fontFamily = GffDevanagariFont,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = selectedColor,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        val p = progressProvider().coerceIn(0f, 1.15f)
                        val clamped = p.coerceIn(0f, 1f)
                        alpha = clamped
                        val labelScale = (0.72f + 0.28f * p).coerceIn(0.65f, 1.08f)
                        scaleX = labelScale
                        scaleY = labelScale
                        translationY = ((1f - clamped) * 5f) * density
                        if (allowBlur && cachedBlurEffects.isNotEmpty()) {
                            val idx = ((1f - clamped) * 5.0f * density).roundToInt().coerceIn(0, cachedBlurEffects.lastIndex)
                            renderEffect = cachedBlurEffects[idx]
                        } else {
                            renderEffect = null
                        }
                    }
            )
        }
    }
}

/**
 * BitChord-style Live Match Pass accessory docked inside [FloatingTabBar] in both
 * inline (compact next to the collapsed tab pill) and expanded (full-width above the bar) states.
 */
@Composable
private fun BitChordLiveMatchAccessory(
    tournament: Tournament,
    isInline: Boolean,
    onOpenDetails: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val contentColor = glassContentColor()
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bitchord_live_match_press"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .then(modifier)
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onOpenDetails
            )
            .testTag("live_match_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(
                    start = 14.dp,
                    end = if (isInline) 10.dp else 12.dp,
                    top = 7.dp,
                    bottom = 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .velorixAmbientPulse(
                            enabled = !LocalVelorixReduceAnimation.current,
                            minAlpha = 0.50f,
                            maxAlpha = 1f,
                            minScale = 0.90f,
                            maxScale = 1.28f,
                            durationMs = 1200
                        )
                        .clip(CircleShape)
                        .background(VelorixEmerald)
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tournament.title,
                        fontFamily = InterFont,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.15).sp,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = contentColor.copy(alpha = 0.68f), fontFamily = InterFont)) {
                                append("ID ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = contentColor.copy(alpha = 0.92f),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append(tournament.roomId)
                            }
                            withStyle(SpanStyle(color = contentColor.copy(alpha = 0.68f), fontFamily = InterFont)) {
                                append("  •  Pass ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = contentColor.copy(alpha = 0.92f),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append(tournament.roomPassword.ifBlank { "Open" })
                            }
                        },
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isInline) {
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = contentColor.copy(alpha = 0.14f),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            VelorixUtils.copyToClipboard(
                                context,
                                "Room Credentials",
                                "ID: ${tournament.roomId} | Pass: ${tournament.roomPassword.ifBlank { "Open" }}",
                                sensitive = true
                            )
                            onToast("Room credentials copied")
                        }
                        .testTag("mini_player_copy_room")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_untitledui_copy),
                            contentDescription = "Copy Room ID",
                            tint = contentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Copy",
                            fontFamily = InterFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass Live Match Pass Accessory docked cleanly above the Dual-Island bar
 * whenever a joined tournament's Room ID is unlocked. Features spring press-scale physics.
 */
@Composable
fun LiveMatchMiniPlayerBar(
    tournament: Tournament,
    onOpenDetails: () -> Unit,
    onToast: (String) -> Unit,
    applyBottomInsets: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val pressSource = remember { MutableInteractionSource() }
    val isPressed by pressSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "live_match_bar_press"
    )
    val contentColor = velorixGlassContentColor()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyBottomInsets) Modifier.windowInsetsPadding(velorixFloatingBarInsets) else Modifier)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(top = 4.dp, bottom = 6.dp)
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .velorixKyantLiquidGlass(
                shape = pillShape,
                blurRadius = 14.dp,
                surfaceTint = if (isDark) Color(0xD40E1117) else Color(0xEEFFFFFF),
                borderBrush = Brush.horizontalGradient(
                    listOf(
                        VelorixEmerald.copy(alpha = 0.62f),
                        contentColor.copy(alpha = 0.16f),
                        VelorixCyan.copy(alpha = 0.45f)
                    )
                ),
                borderWidth = 0.8.dp
            )
            .clickable(
                interactionSource = pressSource,
                indication = null,
                onClick = onOpenDetails
            )
            .testTag("live_match_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .velorixAmbientPulse(
                            enabled = !LocalVelorixReduceAnimation.current,
                            minAlpha = 0.50f,
                            maxAlpha = 1f,
                            minScale = 0.90f,
                            maxScale = 1.28f,
                            durationMs = 1200
                        )
                        .clip(CircleShape)
                        .background(VelorixEmerald)
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tournament.title,
                        fontFamily = InterFont,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.15).sp,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = contentColor.copy(alpha = 0.68f), fontFamily = InterFont)) {
                                append("ID ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = contentColor.copy(alpha = 0.92f),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append(tournament.roomId)
                            }
                            withStyle(SpanStyle(color = contentColor.copy(alpha = 0.68f), fontFamily = InterFont)) {
                                append("  •  Pass ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = contentColor.copy(alpha = 0.92f),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append(tournament.roomPassword.ifBlank { "Open" })
                            }
                        },
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Surface(
                color = contentColor.copy(alpha = 0.14f),
                shape = CircleShape,
                border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.18f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        VelorixUtils.performTactileTick(view)
                        VelorixUtils.copyToClipboard(
                            context,
                            "Room Credentials",
                            "ID: ${tournament.roomId} | Pass: ${tournament.roomPassword.ifBlank { "Open" }}",
                            sensitive = true
                        )
                        onToast("Room credentials copied")
                    }
                    .testTag("mini_player_copy_room")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_untitledui_copy),
                        contentDescription = "Copy Room ID",
                        tint = contentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Copy",
                        fontFamily = InterFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor
                    )
                }
            }
        }
    }
}

/**
 * Adaptive NavigationRail for Medium / Expanded tablets & foldables.
 */
@Composable
fun VelorixNavigationRail(
    currentTab: VelorixTab,
    onSelectTab: (VelorixTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Spacer(Modifier.height(16.dp))
        VelorixTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    BlurMorphIcon(
                        isSelected = selected,
                        outlinedRes = tab.outlinedIconRes,
                        filledRes = tab.filledIconRes,
                        contentDescription = tab.label,
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = { Text(tab.label, fontSize = 11.sp) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = VelorixRoyalBlue.copy(alpha = 0.25f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("${tab.tag}_rail")
            )
        }
    }
}
