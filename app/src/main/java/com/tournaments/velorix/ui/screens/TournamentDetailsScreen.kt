@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)

package com.tournaments.velorix.ui.screens

import android.content.Context
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import com.tournaments.velorix.ui.components.velorixCardResize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.math.pow
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import com.tournaments.velorix.R
import com.tournaments.velorix.data.LobbyChatMessage
import com.tournaments.velorix.data.TeamMember
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentArtworkResolver
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.BitChordGlassBackButton
import com.tournaments.velorix.ui.components.BitChordTopFadeBlur
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.LeaveTournamentConfirmModal
import com.tournaments.velorix.ui.components.SpecialMatchTagPill
import com.tournaments.velorix.ui.components.surfaceLiquidGlass
import com.tournaments.velorix.ui.components.GlassActionButton
import com.tournaments.velorix.ui.components.GlassActionMaterial
import com.tournaments.velorix.ui.components.GlassActionSize
import com.tournaments.velorix.ui.components.GlassSweepConfig
import com.tournaments.velorix.ui.components.GlassSweepFrom
import com.tournaments.velorix.ui.components.GlassSweepHost
import com.tournaments.velorix.ui.components.GlassToastAlign
import com.tournaments.velorix.ui.components.GlassToastSide
import com.tournaments.velorix.ui.components.GlassToasterHost
import com.tournaments.velorix.ui.components.SweepPalettes
import com.tournaments.velorix.ui.components.rememberGlassToaster
import com.tournaments.velorix.ui.components.rememberSweepController
import androidx.compose.runtime.rememberCoroutineScope
import com.tournaments.velorix.ui.components.InAppAlertData
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.components.JoinTournamentBitChordModal
import com.tournaments.velorix.ui.components.LobbyChatHudCard
import com.tournaments.velorix.ui.components.LocalVelorixDisableBlendEffects
import com.tournaments.velorix.ui.components.LocalVelorixReduceAnimation
import com.tournaments.velorix.ui.components.LocalVelorixReduceDynamicBlur
import com.tournaments.velorix.ui.components.isVelorixReducedMotionEnabled
import com.tournaments.velorix.ui.components.OfficialMatchPassBitChordModal
import com.tournaments.velorix.ui.components.PlayerProfilePreviewModal
import com.tournaments.velorix.ui.components.PrizePoolDonutChartSection
import com.tournaments.velorix.ui.components.QuickMatchStatusPopupCard
import com.tournaments.velorix.ui.components.TournamentContextMenu
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.SettledLedgerBottomDrawer
import com.tournaments.velorix.ui.components.StatusChip
import com.tournaments.velorix.ui.components.VelorixArenaAccents
import com.tournaments.velorix.ui.components.VelorixIconSwap
import com.tournaments.velorix.ui.components.VelorixNumberPopIn
import com.tournaments.velorix.ui.components.VelorixSlidingTabs
import com.tournaments.velorix.ui.components.computePrizeBreakdown
import com.tournaments.velorix.ui.components.coverUncoverGradientBrush
import com.tournaments.velorix.ui.components.rememberTournamentThemeTokens
import com.tournaments.velorix.ui.components.velorixAmbientPulse
import com.tournaments.velorix.ui.components.velorixHazeFrostedSurface
import com.tournaments.velorix.ui.components.velorixPressSpringScale
import com.tournaments.velorix.ui.components.velorixShimmerSweep
import com.tournaments.velorix.ui.components.velorixStaggeredEntrance
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.Locale

private enum class TournamentDetailTab(val label: String) {
    DETAILS("DETAILS"),
    LOBBY_CHAT("LOBBY"),
    PRIZE_POOL("PRIZES"),
    RULES("RULES")
}

@Composable
fun TournamentDetailsScreen(
    tournament: Tournament,
    profile: UserProfile?,
    photoUrl: String?,
    participants: List<TournamentParticipant>,
    lobbyMessages: List<LobbyChatMessage>,
    isBusy: Boolean,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onBack: () -> Unit,
    onJoin: (ign: String, gameUid: String, slotNumber: Int, teamName: String, paymentMode: String, teammates: List<TeamMember>) -> Unit,
    onLeave: () -> Unit = {},
    onToggleCheckIn: (checkedIn: Boolean) -> Unit = {},
    onSendLobbyMessage: (slotNumber: Int, channel: String, text: String) -> Unit,
    onCheckRoomNow: () -> Unit,
    isAccountSuspended: Boolean = false,
    deviceIntegrity: VelorixUtils.DeviceIntegrityStatus = VelorixUtils.DeviceIntegrityStatus(),
    onTriggerAlertBanner: (InAppAlertData) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val listState = rememberLazyListState()
    val tokens = rememberTournamentThemeTokens(tournament)

    var activeTab by remember { mutableStateOf(TournamentDetailTab.DETAILS) }
    var lastTabOrdinal by remember { mutableStateOf(activeTab.ordinal) }
    val tabSlideOffsetPx = remember { androidx.compose.animation.core.Animatable(0f) }
    val tabContentAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
    val tabDensity = androidx.compose.ui.platform.LocalDensity.current
    var showQuickStatusPopup by remember { mutableStateOf(false) }
    var showContextMenu by remember { mutableStateOf(false) }
    var showMatchPassModal by remember { mutableStateOf(false) }
    var showJoinModal by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var preferredJoinSlot by remember { mutableIntStateOf(1) }
    var previewParticipant by remember { mutableStateOf<TournamentParticipant?>(null) }
    var isVaultExpanded by remember { mutableStateOf(false) }
    val predictiveBackProgress = remember { Animatable(0f) }
    var predictiveBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var predictiveBackStartY by remember { mutableFloatStateOf(0f) }
    var predictiveBackTouchYOffsetPx by remember { mutableFloatStateOf(0f) }
    var predictiveBackStarted by remember { mutableStateOf(false) }
    var revealInnerChrome by remember(tournament.id) { mutableStateOf(true) }
    var alertArmed by remember(tournament.id) {
        mutableStateOf(prefs.getBoolean("match_alert_${tournament.id}", false))
    }
    var isSaved by remember(tournament.id) {
        mutableStateOf(prefs.getBoolean("saved_match_${tournament.id}", false))
    }
    var nowServerMs by remember(tournament.id) { mutableLongStateOf(VelorixSkewGuard.nowServerMillis()) }
    LaunchedEffect(tournament.id, tournament.startTimeMillis, tournament.roomId) {
        while (tournament.status != "COMPLETED" && tournament.status != "CANCELLED") {
            nowServerMs = VelorixSkewGuard.nowServerMillis()
            delay(1_000L)
        }
    }
    val detailHazeState = remember { HazeState() }
    val detailBackdrop = rememberLayerBackdrop(
        onDraw = remember(tokens.bgBase) {
            {
                drawRect(tokens.bgBase)
                drawContent()
            }
        }
    )
    val reduceDynamicBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlendEffects = LocalVelorixDisableBlendEffects.current
    val appReduceMotion = LocalVelorixReduceAnimation.current
    val reduceMotion = appReduceMotion || remember(context) { isVelorixReducedMotionEnabled(context) }
    val tabSlideModifier = Modifier.graphicsLayer {
        translationX = tabSlideOffsetPx.value
        alpha = tabContentAlpha.value
    }
    LaunchedEffect(activeTab, reduceMotion) {
        val nextOrd = activeTab.ordinal
        if (nextOrd != lastTabOrdinal) {
            val dir = if (nextOrd > lastTabOrdinal) 1f else -1f
            lastTabOrdinal = nextOrd
            if (!reduceMotion) {
                val startPx = with(tabDensity) { 28.dp.toPx() } * dir
                tabSlideOffsetPx.snapTo(startPx)
                tabContentAlpha.snapTo(0.35f)
                coroutineScope {
                    launch {
                        tabSlideOffsetPx.animateTo(0f, VeloRixMotion.defaultSpatial(false))
                    }
                    launch {
                        tabContentAlpha.animateTo(1f, VeloRixMotion.fastEffects())
                    }
                }
            }
        }
    }
    val backButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(tournament.id, reduceMotion) {
        if (!reduceMotion) delay(260L)
        runCatching { backButtonFocusRequester.requestFocus() }
    }

    val hasActiveOverlay = showMatchPassModal || showJoinModal || showLeaveConfirm || previewParticipant != null || showQuickStatusPopup || showContextMenu

    BackHandler(enabled = hasActiveOverlay) {
        when {
            showContextMenu -> showContextMenu = false
            showMatchPassModal -> showMatchPassModal = false
            showJoinModal -> showJoinModal = false
            showLeaveConfirm -> showLeaveConfirm = false
            previewParticipant != null -> previewParticipant = null
            showQuickStatusPopup -> showQuickStatusPopup = false
        }
    }

    PredictiveBackHandler(enabled = !hasActiveOverlay) { progressFlow ->
        predictiveBackStarted = false
        try {
            progressFlow.collect { backEvent ->
                if (!reduceMotion) {
                    if (!predictiveBackStarted) {
                        predictiveBackStarted = true
                        predictiveBackEdge = backEvent.swipeEdge
                        predictiveBackStartY = backEvent.touchY
                    }
                    predictiveBackTouchYOffsetPx = backEvent.touchY - predictiveBackStartY
                    predictiveBackProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
                }
            }
            predictiveBackProgress.snapTo(0f)
            predictiveBackTouchYOffsetPx = 0f
            predictiveBackStarted = false
            onBack()
        } catch (_: CancellationException) {
            predictiveBackProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            predictiveBackTouchYOffsetPx = 0f
            predictiveBackStarted = false
        }
    }

    val myParticipant = remember(participants, profile?.id) {
        profile?.let { p -> participants.firstOrNull { it.userId == p.id } }
    }
    val alreadyJoined = myParticipant != null
    val takenSlots = remember(participants, tournament.takenSlots) {
        (participants.map { it.slotNumber } + tournament.takenSlots).toSet()
    }
    val firstAvailableSlot = remember(takenSlots, tournament.maxSlots) {
        (1..tournament.maxSlots.coerceAtLeast(1)).firstOrNull { it !in takenSlots } ?: 1
    }
    val matchStarted = tournament.startTimeMillis > 0L && nowServerMs >= tournament.startTimeMillis
    val noShowCount = remember(participants, matchStarted) {
        if (matchStarted) participants.count { it.noShow } else 0
    }
    val checkedInCount = remember(participants, noShowCount) {
        (participants.size - noShowCount).coerceAtLeast(0)
    }
    val effectiveFilledSlots = maxOf(tournament.filledSlots, participants.size, tournament.takenSlots.size)
    val shortCode = remember(tournament.id) { VelorixUtils.tournamentShortCode(tournament.id) }
    val breakdown = remember(tournament) { computePrizeBreakdown(tournament) }

    val isLive = tournament.status.equals("LIVE", true) ||
        tournament.status.equals("LIVE_SCRIM", true) ||
        tournament.roomId.isNotBlank()
    val isCompleted = tournament.status.equals("COMPLETED", true)
    val selfLeaveAllowed = alreadyJoined && !isCompleted && tournament.isSelfLeaveAllowed(nowServerMs)
    val scheduleText = remember(tournament.dateTimeStr, tournament.startTimeMillis) {
        tournament.dateTimeStr.ifBlank {
            if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
            else "Scheduled Soon"
        }
    }

    val scrollOffsetPx by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 900f
        }
    }
    val topBarScrollFactor by remember {
        derivedStateOf { (scrollOffsetPx / 160f).coerceIn(0f, 1f) }
    }
    val showFrostedTopBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 190
        }
    }
    val tabsAreStuck by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 1 }
    }

    val rulesList = remember(tournament.rules) {
        val parsed = tournament.rules
            .split("\n", "•")
            .map { it.trim().removePrefix("-").trim() }
            .filter { it.length >= 6 }
        if (parsed.size >= 4) {
            parsed.take(6)
        } else {
            listOf(
                "Custom Room ID & Password unlock in the Room Vault 15 minutes before match launch.",
                "Emulators, GFX injectors, scripts, macros, and third-party overlays are strictly banned.",
                "Recordings or final scoreboard screenshots may be requested within 15 minutes of match end.",
                "Cross-squad teaming or stream sniping triggers immediate disqualification and prize forfeiture.",
                "Active VPNs, DNS relays, or GPS spoofing violate regional fair-play verification.",
                "Admin verification is final; instant VT winnings settle directly into your Wallet Ledger."
            )
        }
    }

    // Floating Room Unlocked overlay card removed; Room ID quick-copy lives inside the single merged sticky bottom bar.
    val bottomScrollPadding = if (isCompleted) 150.dp else 112.dp

    val containerSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "card_container_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                },
                clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(0.dp))
            )
        }
    } else {
        Modifier
    }

    val thumbSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "thumb_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val idPillSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "id_pill_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "title_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val statsSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "stats_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    // Avoid stacking Modifier.blur directly on the LazyColumn that owns .hazeSource/.layerBackdrop
    // (causes RenderNode recording crashes on Android 14–16 / HyperOS when opening overlays).
    val modalBlurModifier = Modifier

    val sweepController = rememberSweepController()
    val glassToaster = rememberGlassToaster()
    val detailScope = rememberCoroutineScope()

    GlassSweepHost(controller = sweepController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val raw = predictiveBackProgress.value
                if (raw <= 0.001f) {
                    scaleX = 1f
                    scaleY = 1f
                    translationX = 0f
                    translationY = 0f
                    shadowElevation = 0f
                    clip = false
                    return@graphicsLayer
                }
                val eased = 1f - (1f - raw).pow(2.2f)
                val isLeftEdge = predictiveBackEdge == BackEventCompat.EDGE_LEFT
                val scale = 1f - (0.10f * eased)
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (isLeftEdge) 0.92f else 0.08f,
                    pivotFractionY = 0.5f
                )
                val maxShiftX = 36.dp.toPx()
                translationX = (if (isLeftEdge) maxShiftX else -maxShiftX) * eased
                val maxShiftY = 16.dp.toPx()
                translationY = (predictiveBackTouchYOffsetPx * 0.06f * eased).coerceIn(-maxShiftY, maxShiftY)
                val cornerPx = 28.dp.toPx() * eased
                clip = true
                shape = RoundedCornerShape(cornerPx)
                shadowElevation = 12.dp.toPx() * eased
            }
            .then(containerSharedModifier)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to tokens.bgBase,
                        0.55f to tokens.bgDeep,
                        1.00f to (if (tokens.isLight) tokens.bgDeep else Color(0xFF06080B))
                    )
                )
            )
            .imePadding()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (event.key == Key.Escape || event.key == Key.Back)) {
                    when {
                        showContextMenu -> showContextMenu = false
                        showMatchPassModal -> showMatchPassModal = false
                        showJoinModal -> showJoinModal = false
                        previewParticipant != null -> previewParticipant = null
                        showQuickStatusPopup -> showQuickStatusPopup = false
                        else -> onBack()
                    }
                    true
                } else {
                    false
                }
            }
            .testTag("tournament_detail_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(detailBackdrop)
                .hazeSource(state = detailHazeState)
                .then(modalBlurModifier),
            contentPadding = PaddingValues(bottom = bottomScrollPadding)
        ) {
            // Item 0: 215.dp Hero Banner + Cover/Uncover Divider + Shared Badges, Title & Stats Strip
            item(key = "hero_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                            .clipToBounds()
                            .then(thumbSharedModifier)
                    ) {
                        val heroModifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (!reduceMotion) {
                                    translationY = scrollOffsetPx * 0.42f
                                    val sc = 1f + (scrollOffsetPx / 2600f).coerceIn(0f, 0.08f)
                                    scaleX = sc
                                    scaleY = sc
                                }
                                alpha = (1f - scrollOffsetPx / 760f).coerceIn(0.24f, 1f)
                            }

                        val artworkModel = remember(tournament.bannerUrl) {
                            TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
                        }
                        if (artworkModel != null) {
                            var loadFailed by remember(artworkModel) { mutableStateOf(false) }
                            AsyncImage(
                                model = remember(artworkModel, loadFailed) {
                                    ImageRequest.Builder(context)
                                        .data(if (loadFailed) R.drawable.img_mobile_hero_community else artworkModel)
                                        .allowHardware(true)
                                        .crossfade(true)
                                        .build()
                                },
                                contentDescription = tournament.title,
                                contentScale = ContentScale.Crop,
                                onError = { if (!loadFailed) loadFailed = true },
                                modifier = heroModifier
                            )
                        } else {
                            AsyncImage(
                                model = remember {
                                    ImageRequest.Builder(context)
                                        .data(R.drawable.img_mobile_hero_community)
                                        .allowHardware(true)
                                        .crossfade(false)
                                        .build()
                                },
                                contentDescription = tournament.title,
                                contentScale = ContentScale.Crop,
                                modifier = heroModifier
                            )
                        }

                        // Multi-stop Cover/Uncover Divider
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(coverUncoverGradientBrush(tokens.bgBase))
                        )
                    }

                    // Header Info Column: Badges + 24.sp Title + Subtitle + 3-Col Stats Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .then(idPillSharedModifier)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = tournament.game.uppercase(),
                                fontFamily = InterFont,
                                color = if (tokens.isLight) Color(0xFF0369A1) else VelorixArenaAccents.Cyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "•",
                                fontFamily = InterFont,
                                color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tournament.format.uppercase(),
                                fontFamily = InterFont,
                                color = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "•",
                                fontFamily = InterFont,
                                color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = shortCode,
                                fontFamily = OrbitronFont,
                                color = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            )
                            SpecialMatchTagPill(
                                tournament = tournament,
                                isLight = tokens.isLight
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = tournament.title,
                                fontFamily = OrbitronFont,
                                color = tokens.textPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 30.sp,
                                modifier = titleSharedModifier
                            )
                            Text(
                                text = "${tournament.customRuleBadge.ifBlank { "STANDARD RULES" }.uppercase()}  •  ${tournament.mapType} (${tournament.perspective})  •  $scheduleText",
                                fontFamily = InterFont,
                                color = tokens.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(statsSharedModifier),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroMetricCol(
                                label = "PRIZE POOL",
                                value = VelorixUtils.formatVt(tournament.prizePool),
                                accent = if (tokens.isLight) Color(0xFFB45309) else VelorixArenaAccents.Gold,
                                alignment = Alignment.Start
                            )
                            HeroMetricCol(
                                label = "PER KILL",
                                value = VelorixUtils.formatVt(tournament.killBounty),
                                accent = tokens.textPrimary,
                                alignment = Alignment.CenterHorizontally
                            )
                            HeroMetricCol(
                                label = "ENTRY",
                                value = if (tournament.entryFee <= 0.0) "FREE" else VelorixUtils.formatVt(tournament.entryFee),
                                accent = if (tournament.entryFee <= 0.0) (if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald) else tokens.textPrimary,
                                alignment = Alignment.End
                            )
                        }
                    }
                }
            }

            // Sticky 4-Tab Bar with 2.dp Emerald (#10B981) Active Underline
            stickyHeader(key = "detail_tabs") {
                val topInset = velorixStatusBarTopPadding()
                val stickyTopClearance by animateDpAsState(
                    targetValue = if (tabsAreStuck) topInset + 58.dp else 0.dp,
                    animationSpec = if (reduceMotion) snap() else tween(180, easing = FastOutSlowInEasing),
                    label = "sticky_tabs_top_clearance"
                )
                AnimatedVisibility(
                    visible = revealInnerChrome,
                    enter = fadeIn(tween(220, delayMillis = 80)) + slideInVertically(tween(220, delayMillis = 80)) { it / 16 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (tabsAreStuck || showFrostedTopBar) tokens.bgBase else Color.Transparent)
                            .padding(top = stickyTopClearance)
                    ) {
                        VelorixSlidingTabs(
                            labels = TournamentDetailTab.entries.map { it.label },
                            selectedIndex = TournamentDetailTab.entries.indexOf(activeTab).coerceAtLeast(0),
                            onSelect = { idx ->
                                VelorixUtils.performTactileTick(view)
                                activeTab = TournamentDetailTab.entries[idx]
                            },
                            fillWidth = true,
                            barColor = if (tokens.isLight) Color.Black.copy(alpha = 0.06f) else Color(0xFF141820),
                            pillColor = (if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald).copy(alpha = if (tokens.isLight) 0.14f else 0.22f),
                            activeTextColor = if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald,
                            mutedTextColor = tokens.textSecondary,
                            tabHeight = 34.dp,
                            fontSize = 11.sp,
                            testTagPrefix = "detail_tab",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(
                            color = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha),
                            thickness = EditorialTokens.HairlineThickness
                        )
                    }
                }
            }

            // Tab Body Content
            when (activeTab) {
                TournamentDetailTab.DETAILS -> {
                    // 1. Room Access — Single tonal bordered credential strip (ROOM ID | PASSWORD) on the open canvas
                    item(key = "details_room_access") {
                        AnimatedVisibility(
                            visible = revealInnerChrome,
                            enter = fadeIn(tween(240, delayMillis = 70)) +
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f)
                                ) { it / 14 }
                        ) {
                            val roomUnlocked = tournament.roomId.isNotBlank()
                            val roomBadgeText = when {
                                roomUnlocked -> "CREDENTIALS LIVE"
                                alreadyJoined -> "REGISTERED"
                                else -> "LOCKED"
                            }
                            val roomBadgeColor by animateColorAsState(
                                targetValue = when {
                                    roomUnlocked -> VelorixArenaAccents.Cyan
                                    alreadyJoined -> VelorixArenaAccents.Emerald
                                    else -> tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha)
                                },
                                animationSpec = tween(320, easing = FastOutSlowInEasing),
                                label = "room_badge_color"
                            )
                            val launchGameInteraction = remember { MutableInteractionSource() }
                            val stripFill = tokens.textPrimary.copy(alpha = EditorialTokens.CredentialStripFillAlpha)
                            val stripBorder = if (roomUnlocked) {
                                VelorixArenaAccents.Cyan.copy(alpha = 0.45f)
                            } else {
                                tokens.textPrimary.copy(alpha = EditorialTokens.CredentialStripBorderAlpha)
                            }
                            val vHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineVerticalAlpha)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(tabSlideModifier)
                                    .padding(horizontal = EditorialTokens.HorizontalGutter)
                                    .padding(top = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(EditorialTokens.HeadlineBottomGap)
                            ) {
                                EditorialSectionHeader(
                                    title = "Room Access",
                                    titleColor = tokens.textPrimary,
                                    trailing = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (roomUnlocked) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .velorixAmbientPulse(
                                                            enabled = !reduceMotion,
                                                            minAlpha = 0.45f,
                                                            maxAlpha = 1f,
                                                            minScale = 0.9f,
                                                            maxScale = 1.28f,
                                                            durationMs = 1050
                                                        )
                                                        .clip(CircleShape)
                                                        .background(VelorixArenaAccents.Cyan)
                                                )
                                            }
                                            AnimatedContent(
                                                targetState = roomBadgeText,
                                                transitionSpec = {
                                                    (fadeIn(tween(220)) + slideInVertically { it / 2 }) togetherWith
                                                        (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                                                },
                                                label = "room_access_badge"
                                            ) { label ->
                                                Text(
                                                    text = label,
                                                    fontFamily = OrbitronFont,
                                                    color = roomBadgeColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                        }
                                    }
                                )

                                AnimatedContent(
                                    targetState = roomUnlocked,
                                    transitionSpec = {
                                        (fadeIn(tween(260)) +
                                            expandVertically(
                                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f)
                                            )) togetherWith
                                            (fadeOut(tween(180)) + shrinkVertically(tween(200)))
                                    },
                                    label = "room_access_body"
                                ) { isLiveCreds ->
                                    if (isLiveCreds) {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            // ONLY tonal bordered container on the entire DETAILS tab (no nested boxes!)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(stripFill)
                                                    .border(
                                                        EditorialTokens.HairlineThickness,
                                                        stripBorder,
                                                        RoundedCornerShape(14.dp)
                                                    ),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val idPress = remember { MutableInteractionSource() }
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .velorixPressSpringScale(idPress, 0.96f)
                                                        .clickable(interactionSource = idPress, indication = null) {
                                                            VelorixUtils.performTactileTick(view)
                                                            VelorixUtils.copyToClipboard(context, "Room ID", tournament.roomId)
                                                            glassToaster.success(
                                                                title = "Room ID Copied",
                                                                description = tournament.roomId
                                                            )
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "ROOM ID",
                                                            fontFamily = InterFont,
                                                            color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.6.sp
                                                        )
                                                        Text(
                                                            text = tournament.roomId,
                                                            fontFamily = OrbitronFont,
                                                            color = tokens.textPrimary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = "Copy Room ID",
                                                        tint = VelorixArenaAccents.Cyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .width(EditorialTokens.HairlineThickness)
                                                        .height(34.dp)
                                                        .background(vHairline)
                                                )

                                                val passPress = remember { MutableInteractionSource() }
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .velorixPressSpringScale(passPress, 0.96f)
                                                        .clickable(interactionSource = passPress, indication = null) {
                                                            VelorixUtils.performTactileTick(view)
                                                            VelorixUtils.copyToClipboard(context, "Room Password", tournament.roomPassword)
                                                            glassToaster.success(
                                                                title = "Password Copied",
                                                                description = "Ready to paste in custom room."
                                                            )
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "PASSWORD",
                                                            fontFamily = InterFont,
                                                            color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.6.sp
                                                        )
                                                        Text(
                                                            text = tournament.roomPassword.ifBlank { "OPEN" },
                                                            fontFamily = OrbitronFont,
                                                            color = tokens.textPrimary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = "Copy Password",
                                                        tint = VelorixArenaAccents.Cyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    val ok = VelorixUtils.launchEsportsGame(context, tournament.game)
                                                    if (!ok) onToast("Install ${tournament.game} to launch directly.")
                                                },
                                                interactionSource = launchGameInteraction,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (tokens.isLight) Color(0xFF0F172A) else Color.White,
                                                    contentColor = if (tokens.isLight) Color.White else Color(0xFF09090B)
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .velorixPressSpringScale(launchGameInteraction, 0.965f)
                                            ) {
                                                Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Launch ${tournament.game}",
                                                    fontFamily = InterFont,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    } else {
                                        val revealLeftMs = tournament.millisUntilRoomReveal(nowServerMs)
                                        val revealCountdown = remember(revealLeftMs) {
                                            val totalSec = (revealLeftMs / 1000L).coerceAtLeast(0L)
                                            val hrs = totalSec / 3600L
                                            val mins = (totalSec % 3600L) / 60L
                                            val secs = totalSec % 60L
                                            if (hrs > 0L) String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
                                            else String.format(Locale.US, "%02d:%02d", mins, secs)
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (tournament.startTimeMillis > 0L && revealLeftMs > 0L) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Unlocks in",
                                                        fontFamily = InterFont,
                                                        color = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha),
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        text = revealCountdown,
                                                        style = TextStyle(
                                                            fontFamily = OrbitronFont,
                                                            color = VelorixArenaAccents.Gold,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                    Text(
                                                        text = "(T-15m Vault)",
                                                        fontFamily = InterFont,
                                                        color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (!alreadyJoined) {
                                                    "Join & confirm your slot to receive Room ID and Password here 15 minutes before start."
                                                } else if (tournament.startTimeMillis > 0L && revealLeftMs > 0L) {
                                                    "Credentials unlock securely here 15 minutes before scheduled drop."
                                                } else {
                                                    "T-15m window is open — waiting for host to publish Room ID & Password."
                                                },
                                                fontFamily = InterFont,
                                                color = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha),
                                                fontSize = 13.sp,
                                                lineHeight = 19.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Lobby Capacity — Box-free directly on the open canvas
                    item(key = "details_lobby_capacity") {
                        val remaining = (tournament.maxSlots - effectiveFilledSlots).coerceAtLeast(0)
                        val fillRatio = if (tournament.maxSlots > 0) {
                            (effectiveFilledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val animatedFillRatio by animateFloatAsState(
                            targetValue = fillRatio.coerceAtLeast(0.04f),
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 190f),
                            label = "lobby_capacity_progress"
                        )
                        val slotCount = tournament.maxSlots.coerceIn(4, 16)
                        val slotRows = remember(slotCount) { (1..slotCount).toList().chunked(4) }
                        val chatShortcutPress = remember { MutableInteractionSource() }
                        val inviteSquadPress = remember { MutableInteractionSource() }
                        val sectionHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha)
                        val chipFill = tokens.textPrimary.copy(alpha = EditorialTokens.TonalChipAlpha)

                        Column(modifier = Modifier.fillMaxWidth().then(tabSlideModifier)) {
                            EditorialSectionDivider(color = sectionHairline)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = EditorialTokens.HorizontalGutter),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                EditorialSectionHeader(
                                    title = "Lobby Capacity",
                                    titleColor = tokens.textPrimary,
                                    trailing = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (myParticipant != null) {
                                                Text(
                                                    text = "SLOT #${myParticipant.slotNumber}",
                                                    fontFamily = OrbitronFont,
                                                    color = VelorixArenaAccents.Emerald,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .velorixPressSpringScale(chatShortcutPress, 0.94f)
                                                    .clickable(
                                                        interactionSource = chatShortcutPress,
                                                        indication = null
                                                    ) {
                                                        VelorixUtils.performTactileTick(view)
                                                        activeTab = TournamentDetailTab.LOBBY_CHAT
                                                    }
                                                    .padding(vertical = 4.dp)
                                                    .testTag("shortcut_lobby_chat_button"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                                    contentDescription = null,
                                                    tint = VelorixArenaAccents.Cyan,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "CHAT",
                                                    fontFamily = OrbitronFont,
                                                    color = if (tokens.isLight) Color(0xFF0369A1) else VelorixArenaAccents.Cyan,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$effectiveFilledSlots / ${tournament.maxSlots} slots • $remaining remaining",
                                        fontFamily = InterFont,
                                        color = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha),
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = if (noShowCount > 0) {
                                            "$checkedInCount Auto In • $noShowCount No Show"
                                        } else {
                                            "$checkedInCount Auto Checked-In"
                                        },
                                        fontFamily = InterFont,
                                        color = if (noShowCount > 0) Color(0xFFF59E0B) else VelorixArenaAccents.Emerald,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(tokens.textPrimary.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFillRatio)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(VelorixArenaAccents.Emerald)
                                    )
                                }

                                if (myParticipant != null) {
                                    val isMyNoShow = matchStarted && myParticipant.noShow
                                    val statusAccent = if (isMyNoShow) Color(0xFFEF4444) else VelorixArenaAccents.Emerald
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(statusAccent.copy(alpha = 0.14f))
                                                .border(0.8.dp, statusAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                                .testTag("ready_checkin_button"),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!isMyNoShow) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = statusAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = if (isMyNoShow) "NO SHOW" else "AUTO CHECKED-IN",
                                                fontFamily = InterFont,
                                                color = statusAccent,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }

                                        if (selfLeaveAllowed) {
                                            val leavePress = remember { MutableInteractionSource() }
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .velorixPressSpringScale(leavePress, 0.955f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                                    .border(0.8.dp, Color(0xFFEF4444).copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                                    .clickable(
                                                        enabled = !isBusy,
                                                        interactionSource = leavePress,
                                                        indication = null
                                                    ) {
                                                        VelorixUtils.performTactileTick(view)
                                                        showLeaveConfirm = true
                                                    }
                                                    .testTag("leave_and_refund_button"),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "LEAVE & REFUND",
                                                    fontFamily = InterFont,
                                                    color = if (tokens.isLight) Color(0xFFB91C1C) else Color(0xFFFCA5A5),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    if (!selfLeaveAllowed && !isCompleted) {
                                        Text(
                                            text = "Roster locked — refunds closed 30m before start",
                                            fontFamily = InterFont,
                                            color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.testTag("roster_locked_note")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .velorixPressSpringScale(inviteSquadPress, 0.955f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipFill)
                                            .clickable(interactionSource = inviteSquadPress, indication = null) {
                                                VelorixUtils.performTactileTick(view)
                                                VelorixUtils.shareText(
                                                    context,
                                                    "Join me in ${tournament.title}",
                                                    "Drop into ${tournament.title} ($shortCode) on VeloRix!\n" +
                                                        "Game: ${tournament.game} • ${tournament.mapType} (${tournament.format})\n" +
                                                        "Prize Pool: ${VelorixUtils.formatVt(tournament.prizePool)} | Entry: " +
                                                        if (tournament.entryFee <= 0.0) "FREE" else VelorixUtils.formatVt(tournament.entryFee)
                                                )
                                            }
                                            .testTag("invite_squad_button"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GroupAdd,
                                            contentDescription = null,
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (tournament.isTeamMode) "INVITE SQUAD" else "SHARE MATCH",
                                            fontFamily = InterFont,
                                            color = tokens.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // 4-Column Slot Grid directly on the open canvas (borderless tonal cells)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    slotRows.forEach { rowSlots ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowSlots.forEach { slotNum ->
                                                val holder = participants.firstOrNull { it.slotNumber == slotNum }
                                                val isMe = holder != null && holder.userId == profile?.id
                                                val isHolderNoShow = matchStarted && holder != null && holder.noShow
                                                val cellPress = remember(slotNum) { MutableInteractionSource() }
                                                val slotText = when {
                                                    isHolderNoShow && isMe -> "#$slotNum NO SHOW"
                                                    isHolderNoShow -> "#$slotNum NS"
                                                    isMe -> "#$slotNum YOU"
                                                    holder != null -> "#$slotNum ${holder.username.take(5).uppercase()}"
                                                    else -> "#$slotNum OPEN"
                                                }
                                                val cellBg by animateColorAsState(
                                                    targetValue = when {
                                                        isHolderNoShow -> Color(0xFFEF4444).copy(alpha = 0.16f)
                                                        isMe -> VelorixArenaAccents.Emerald.copy(alpha = 0.16f)
                                                        holder != null -> chipFill
                                                        else -> tokens.textPrimary.copy(alpha = 0.028f)
                                                    },
                                                    animationSpec = tween(220),
                                                    label = "slot_bg_$slotNum"
                                                )
                                                val cellTextColor by animateColorAsState(
                                                    targetValue = when {
                                                        isHolderNoShow -> Color(0xFFEF4444)
                                                        isMe -> if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald
                                                        holder != null -> tokens.textPrimary
                                                        else -> tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha)
                                                    },
                                                    animationSpec = tween(220),
                                                    label = "slot_text_$slotNum"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .velorixPressSpringScale(cellPress, 0.94f)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(cellBg)
                                                        .clickable(interactionSource = cellPress, indication = null) {
                                                            VelorixUtils.performTactileTick(view)
                                                            if (holder != null) {
                                                                previewParticipant = holder
                                                            } else if (!alreadyJoined && !isCompleted) {
                                                                if (isAccountSuspended) {
                                                                    onToast("Joining matches is locked while your account is suspended.")
                                                                } else {
                                                                    preferredJoinSlot = slotNum
                                                                    showJoinModal = true
                                                                }
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = slotText,
                                                        fontFamily = OrbitronFont,
                                                        color = cellTextColor,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                            repeat(4 - rowSlots.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Match Specifications — Box-free editorial key/value rows with 0.5.dp hairlines
                    item(key = "details_specs") {
                        val sectionHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha)
                        val rowHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineRowAlpha)
                        val labelColor = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha)

                        Column(modifier = Modifier.fillMaxWidth().then(tabSlideModifier)) {
                            EditorialSectionDivider(color = sectionHairline)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = EditorialTokens.HorizontalGutter)
                            ) {
                                EditorialSectionHeader(
                                    title = "Match Specifications",
                                    titleColor = tokens.textPrimary,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                EditorialKeyValueRow("Schedule", scheduleText, labelColor, tokens.textPrimary, rowHairline)
                                EditorialKeyValueRow("Arena Map", tournament.mapType, labelColor, tokens.textPrimary, rowHairline)
                                EditorialKeyValueRow("Perspective", tournament.perspective, labelColor, tokens.textPrimary, rowHairline)
                                EditorialKeyValueRow(
                                    "Format",
                                    "${tournament.format.uppercase()} • ${tournament.customRuleBadge.ifBlank { "STANDARD RULES" }.uppercase()}",
                                    labelColor,
                                    tokens.textPrimary,
                                    dividerColor = null
                                )
                            }
                        }
                    }

                    // 4. Match Briefing — Box-free editorial prose directly on the open canvas
                    item(key = "details_briefing") {
                        val sectionHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha)

                        Column(modifier = Modifier.fillMaxWidth().then(tabSlideModifier)) {
                            EditorialSectionDivider(color = sectionHairline)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = EditorialTokens.HorizontalGutter)
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EditorialSectionHeader(
                                    title = "Match Briefing",
                                    titleColor = tokens.textPrimary
                                )
                                Text(
                                    text = tournament.rules.ifBlank {
                                        "Mobile devices only. Enter the custom lobby at least 5 minutes prior to launch using your T-15 Room Vault credentials."
                                    },
                                    fontFamily = InterFont,
                                    color = tokens.textPrimary.copy(alpha = EditorialTokens.TextBodyAlpha),
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }

                TournamentDetailTab.LOBBY_CHAT -> {
                    if (tournament.isTeamMode && myParticipant != null && (myParticipant.teamName.isNotBlank() || myParticipant.teammates.isNotEmpty())) {
                        item(key = "lobby_my_team_card") {
                            Surface(
                                color = tokens.panelSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.8.dp, tokens.panelBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(tabSlideModifier)
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 14.dp)
                                    .testTag("lobby_team_roster_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = myParticipant.teamName.ifBlank { "Your Registered Team" },
                                            fontFamily = InterFont,
                                            color = tokens.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusChip(
                                            text = if (myParticipant.paymentMode.equals("FULL_TEAM", true)) "FULL TEAM" else "SOLO SEAT",
                                            accent = if (myParticipant.paymentMode.equals("FULL_TEAM", true)) VelorixArenaAccents.Emerald else VelorixArenaAccents.Cyan
                                        )
                                    }
                                    Text(
                                        text = "IGL: ${myParticipant.inGameName.ifBlank { myParticipant.username }} • UID: ${myParticipant.freeFireId.ifBlank { "N/A" }}",
                                        fontFamily = InterFont,
                                        color = tokens.textSecondary,
                                        fontSize = 12.sp
                                    )
                                    myParticipant.teammates.forEachIndexed { idx, mate ->
                                        Text(
                                            text = "M${idx + 2}: ${mate.ign.ifBlank { "Teammate" }} • UID: ${mate.gameUid.ifBlank { "TBD" }}",
                                            fontFamily = InterFont,
                                            color = tokens.textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (matchStarted && myParticipant.noShow) {
                                        StatusChip(text = "NO SHOW", accent = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                    }
                    item(key = "lobby_chat_hud") {
                        LobbyChatHudCard(
                            tournament = tournament,
                            myParticipant = myParticipant,
                            currentUserId = profile?.id,
                            participantsCount = participants.size.coerceAtLeast(tournament.filledSlots),
                            messages = lobbyMessages,
                            onSendMessage = onSendLobbyMessage,
                            isAccountSuspended = isAccountSuspended,
                            modifier = Modifier
                                .then(tabSlideModifier)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                TournamentDetailTab.PRIZE_POOL -> {
                    item(key = "prize_pool_tab_body") {
                        val sectionHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha)
                        val rowHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineRowAlpha)
                        val labelColor = tokens.textPrimary.copy(alpha = EditorialTokens.TextSecondaryAlpha)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(tabSlideModifier)
                                .padding(top = 18.dp, bottom = 12.dp)
                        ) {
                            PrizePoolDonutChartSection(
                                breakdown = breakdown,
                                modifier = Modifier.padding(horizontal = EditorialTokens.HorizontalGutter)
                            )

                            EditorialSectionDivider(color = sectionHairline)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = EditorialTokens.HorizontalGutter)
                            ) {
                                EditorialSectionHeader(
                                    title = "Standing Payouts",
                                    titleColor = tokens.textPrimary,
                                    modifier = Modifier.padding(bottom = EditorialTokens.HeadlineBottomGap),
                                    trailing = {
                                        Text(
                                            text = "POOL ${VelorixUtils.formatVt(breakdown.totalPool)}",
                                            fontFamily = OrbitronFont,
                                            color = VelorixArenaAccents.Gold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                )

                                breakdown.slices.forEachIndexed { idx, slice ->
                                    Box(modifier = Modifier.velorixStaggeredEntrance(index = idx, staggerStepMs = 40L, slideDp = 12.dp)) {
                                        StandingPayoutRow(
                                            label = slice.standingLabel,
                                            amount = VelorixUtils.formatVt(slice.amount),
                                            labelColor = labelColor,
                                            valueColor = if (idx == 0) VelorixArenaAccents.Gold else tokens.textPrimary,
                                            dividerColor = rowHairline
                                        )
                                    }
                                }
                                if (breakdown.rank4To10Each > 0.0) {
                                    Box(modifier = Modifier.velorixStaggeredEntrance(index = breakdown.slices.size, staggerStepMs = 40L, slideDp = 12.dp)) {
                                        StandingPayoutRow(
                                            label = "Rank 4 – 10",
                                            amount = VelorixUtils.formatVt(breakdown.rank4To10Each),
                                            labelColor = labelColor,
                                            valueColor = tokens.textPrimary,
                                            dividerColor = rowHairline
                                        )
                                    }
                                }
                                Box(modifier = Modifier.velorixStaggeredEntrance(index = breakdown.slices.size + 1, staggerStepMs = 40L, slideDp = 12.dp)) {
                                    StandingPayoutRow(
                                        label = "Per Kill Bounty",
                                        amount = VelorixUtils.formatVt(tournament.killBounty),
                                        labelColor = labelColor,
                                        valueColor = tokens.textPrimary,
                                        showDivider = false
                                    )
                                }
                            }
                        }
                    }
                }

                TournamentDetailTab.RULES -> {
                    item(key = "rules_tab_body") {
                        val rowHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineRowAlpha)
                        val bodyColor = tokens.textPrimary.copy(alpha = EditorialTokens.TextBodyAlpha)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(tabSlideModifier)
                                .padding(horizontal = EditorialTokens.HorizontalGutter, vertical = 18.dp)
                        ) {
                            EditorialSectionHeader(
                                title = "Rules & Fair Play",
                                titleColor = tokens.textPrimary,
                                modifier = Modifier.padding(bottom = EditorialTokens.HeadlineBottomGap),
                                trailing = {
                                    Text(
                                        text = tournament.customRuleBadge.ifBlank { "STANDARD RULES" }.uppercase(),
                                        fontFamily = OrbitronFont,
                                        color = VelorixArenaAccents.Emerald,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            )

                            rulesList.forEachIndexed { idx, ruleText ->
                                Column(
                                    modifier = Modifier.velorixStaggeredEntrance(index = idx, staggerStepMs = 40L, slideDp = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 13.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%02d", idx + 1),
                                            fontFamily = OrbitronFont,
                                            color = VelorixArenaAccents.Emerald,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 1.dp)
                                        )
                                        Text(
                                            text = ruleText,
                                            fontFamily = InterFont,
                                            color = bodyColor,
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < rulesList.lastIndex) {
                                        HorizontalDivider(
                                            thickness = EditorialTokens.HairlineThickness,
                                            color = rowHairline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // REAL Progressive Top Blur behind status bar & header (fades in smoothly as hero scrolls up)
        val useLightBarInk = !tokens.isLight || !showFrostedTopBar
        val topBarGlassTint by animateColorAsState(
            targetValue = if (useLightBarInk) Color(0x520B0D14) else Color(0xD8FFFFFF),
            animationSpec = if (reduceMotion) snap() else tween(200),
            label = "detail_top_bar_glass_tint"
        )
        val topBarIconInk by animateColorAsState(
            targetValue = if (useLightBarInk) Color.White else Color(0xFF0F172A),
            animationSpec = if (reduceMotion) snap() else tween(200),
            label = "detail_top_bar_icon_ink"
        )
        val topBarAccentRim = if (useLightBarInk) null else Color.Black.copy(alpha = 0.09f)

        BitChordTopFadeBlur(
            chromeHeight = 72.dp,
            scrimColor = if (tokens.isLight) tokens.bgBase else tokens.bgDeep,
            backdrop = detailBackdrop,
            hazeState = detailHazeState,
            scrollFactor = topBarScrollFactor,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Sticky Top Bar (44.dp circular glass back button, scroll-linked title pill, bell + context menu trigger)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitChordGlassBackButton(
                    onClick = onBack,
                    useLightInk = useLightBarInk,
                    backdrop = detailBackdrop,
                    contentDescription = "Back to tournaments",
                    testTag = "detail_back_button",
                    modifier = Modifier
                        .focusRequester(backButtonFocusRequester)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Back to tournaments"
                        }
                )

                // Center Scroll-Linked Title OR Quick Status Pill — real refracting liquid glass
                val pillText = if (showFrostedTopBar) {
                    tournament.title
                } else {
                    when {
                        isCompleted -> "Settled • $effectiveFilledSlots/${tournament.maxSlots}"
                        myParticipant != null -> "${if (isLive) "Live" else "In"} • #${myParticipant.slotNumber}"
                        isLive -> "Live • $effectiveFilledSlots/${tournament.maxSlots}"
                        else -> "Open • $effectiveFilledSlots/${tournament.maxSlots}"
                    }
                }
                val topPillShape = remember { ContinuousCornerShape(percent = 50) }
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                        .surfaceLiquidGlass(
                            backdrop = detailBackdrop,
                            shape = topPillShape,
                            surfaceTint = topBarGlassTint,
                            blurRadiusDp = 8f,
                            lensHeightDp = 14f,
                            lensAmountDp = 16f,
                            resolutionScale = 0.5f,
                            accentRimColor = topBarAccentRim,
                        )
                        .semantics {
                            role = Role.Button
                            liveRegion = LiveRegionMode.Polite
                            stateDescription = pillText
                        }
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            showQuickStatusPopup = !showQuickStatusPopup
                        }
                        .testTag("detail_top_status_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .velorixCardResize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .velorixAmbientPulse(
                                    enabled = isLive && !isCompleted && !reduceMotion,
                                    minAlpha = 0.45f,
                                    maxAlpha = 1f,
                                    minScale = 0.9f,
                                    maxScale = 1.3f,
                                    durationMs = 1100
                                )
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCompleted -> Color(0xFF94A3B8)
                                        isLive -> VelorixArenaAccents.Emerald
                                        else -> VelorixArenaAccents.Gold
                                    }
                                )
                        )
                        AnimatedContent(
                            targetState = pillText to showFrostedTopBar,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(snap()) togetherWith fadeOut(snap())
                                } else {
                                    (fadeIn(tween(200)) + slideInVertically { it / 2 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutVertically { -it / 2 })
                                }
                            },
                            label = "top_status_pill_swap"
                        ) { (text, isTitle) ->
                            Text(
                                text = text,
                                fontFamily = if (isTitle) OrbitronFont else InterFont,
                                color = topBarIconInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.tournaments.velorix.ui.components.ios.IosLiquidGlassCircleButton(
                        onClick = {
                            VelorixUtils.performTactileTick(view)
                            val next = !alertArmed
                            alertArmed = next
                            prefs.edit().putBoolean("match_alert_${tournament.id}", next).apply()
                            if (next) {
                                onTriggerAlertBanner(
                                    InAppAlertData(
                                        id = "armed_${tournament.id}_${System.currentTimeMillis()}",
                                        title = "Match Alert Armed • ${tournament.title}",
                                        body = "Instant alert enabled when Room ID & Password publish.",
                                        actionLabel = "Vault",
                                        actionRoute = "TOURNAMENT:${tournament.id}"
                                    )
                                )
                                onToast("Match alert enabled for ${tournament.title}!")
                            } else {
                                onToast("Match alert muted for ${tournament.title}.")
                            }
                        },
                        contentDescription = if (alertArmed) "Mute Match Alert" else "Enable Match Alert",
                        size = 40.dp,
                        tint = if (alertArmed) {
                            if (useLightBarInk) Color(0x550A2E38) else Color(0xE6ECFEFF)
                        } else {
                            topBarGlassTint
                        },
                        testTag = "detail_match_alert_bell"
                    ) {
                        VelorixIconSwap(
                            showSecond = alertArmed,
                            iconA = {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Enable Match Alert",
                                    tint = topBarIconInk,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            iconB = {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Mute Match Alert",
                                    tint = VelorixArenaAccents.Cyan,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        )
                    }

                    // Overflow menu trigger (⋮) — opens crisp IosPopoverMenu
                    var showOverflowPopover by remember { mutableStateOf(false) }
                    Box {
                        com.tournaments.velorix.ui.components.ios.IosLiquidGlassCircleButton(
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                showOverflowPopover = true
                            },
                            contentDescription = "More match actions",
                            size = 40.dp,
                            tint = topBarGlassTint,
                            testTag = "detail_more_menu_button"
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More match actions",
                                tint = topBarIconInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val popoverOffsetY = with(androidx.compose.ui.platform.LocalDensity.current) { 46.dp.roundToPx() }
                        com.tournaments.velorix.ui.components.ios.IosPopoverMenu(
                            expanded = showOverflowPopover,
                            onDismissRequest = { showOverflowPopover = false },
                            alignment = Alignment.TopEnd,
                            offset = androidx.compose.ui.unit.IntOffset(0, popoverOffsetY),
                            items = listOf(
                                com.tournaments.velorix.ui.components.ios.IosPopoverMenuItem(
                                    label = if (alreadyJoined) "Match Pass" else "Join Match",
                                    icon = Icons.Default.ConfirmationNumber,
                                    testTag = "popover_primary_lobby",
                                    onClick = {
                                        if (alreadyJoined) showMatchPassModal = true
                                        else if (isAccountSuspended) onToast("Joining matches is locked while suspended.")
                                        else {
                                            preferredJoinSlot = firstAvailableSlot
                                            showJoinModal = true
                                        }
                                    }
                                ),
                                com.tournaments.velorix.ui.components.ios.IosPopoverMenuItem(
                                    label = if (isSaved) "Remove Saved" else "Save Match",
                                    icon = Icons.Default.Bookmark,
                                    testTag = "popover_toggle_save",
                                    onClick = {
                                        val next = !isSaved
                                        isSaved = next
                                        prefs.edit().putBoolean("saved_match_${tournament.id}", next).apply()
                                        onToast(if (next) "Saved ${tournament.title}." else "Removed from saved matches.")
                                    }
                                ),
                                com.tournaments.velorix.ui.components.ios.IosPopoverMenuItem(
                                    label = "Copy Code #$shortCode",
                                    icon = Icons.Default.ContentCopy,
                                    testTag = "popover_copy_code",
                                    onClick = {
                                        VelorixUtils.copyToClipboard(context, "Tournament Code", shortCode)
                                        onToast("Match code #$shortCode copied!")
                                    }
                                ),
                                com.tournaments.velorix.ui.components.ios.IosPopoverMenuItem(
                                    label = "Share Match",
                                    icon = Icons.Default.Share,
                                    testTag = "popover_share_match",
                                    onClick = {
                                        VelorixUtils.shareText(
                                            context = context,
                                            subject = "${tournament.title} • VeloRix Esports",
                                            text = "Join ${tournament.title} (${tournament.game}) on VeloRix!\nPrize Pool: ₹${tournament.prizePool.toInt()}\nCode: #$shortCode\nSlots: ${tournament.filledSlots}/${tournament.maxSlots}"
                                        )
                                    }
                                ),
                                com.tournaments.velorix.ui.components.ios.IosPopoverMenuItem(
                                    label = "All Match Actions",
                                    icon = Icons.Rounded.MoreVert,
                                    testTag = "popover_full_menu",
                                    onClick = { showContextMenu = true }
                                )
                            )
                        )
                    }
                }
            }
        }

        // Quick Match Status Floating Card
        QuickMatchStatusPopupCard(
            visible = showQuickStatusPopup,
            tournament = tournament,
            myParticipant = myParticipant,
            onDismiss = { showQuickStatusPopup = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        )

        // Pinned Bottom Dock: Settled Ledger Drawer OR Room Vault + Active Sticky Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            if (isCompleted) {
                SettledLedgerBottomDrawer(
                    tournament = tournament,
                    participants = participants,
                    myParticipant = myParticipant,
                    panelSurface = tokens.panelSurface
                )
            } else {
                // Single Merged Sticky Bottom Bar (Hairline + Optional Room ID Quick-Copy + Entry Fee + Primary CTA)
                val barBg = tokens.bgBase
                val barHairline = tokens.textPrimary.copy(alpha = EditorialTokens.HairlineSectionAlpha)
                val roomLive = tournament.roomId.isNotBlank()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(barBg)
                ) {
                    HorizontalDivider(color = barHairline, thickness = EditorialTokens.HairlineThickness)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = EditorialTokens.HorizontalGutter, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (roomLive) {
                            val quickCopyPress = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .velorixPressSpringScale(quickCopyPress, 0.95f)
                                    .clickable(interactionSource = quickCopyPress, indication = null) {
                                        VelorixUtils.performTactileTick(view)
                                        VelorixUtils.copyToClipboard(context, "Room ID", tournament.roomId)
                                        glassToaster.success(
                                            title = "Room ID Copied",
                                            description = tournament.roomId
                                        )
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("sticky_quick_copy_room_id"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(VelorixArenaAccents.Emerald)
                                )
                                Column {
                                    Text(
                                        text = "ROOM ID",
                                        fontFamily = InterFont,
                                        color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = tournament.roomId,
                                        fontFamily = OrbitronFont,
                                        color = tokens.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Room ID",
                                    tint = VelorixArenaAccents.Cyan,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else {
                            Column {
                                Text(
                                    text = "ENTRY FEE",
                                    fontFamily = InterFont,
                                    color = tokens.textPrimary.copy(alpha = EditorialTokens.TextMutedAlpha),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                                val isFree = tournament.entryFee <= 0.0
                                Text(
                                    text = if (isFree) "FREE" else VelorixUtils.formatVt(tournament.entryFee),
                                    fontFamily = OrbitronFont,
                                    color = if (isFree) (if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald) else tokens.textPrimary,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (myParticipant != null) {
                            val matchPassPress = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    VelorixUtils.performTactileTick(view)
                                    showMatchPassModal = true
                                },
                                interactionSource = matchPassPress,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (tokens.isLight) Color(0xFF0F172A) else Color.White,
                                    contentColor = if (tokens.isLight) Color.White else Color(0xFF09090B)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .velorixPressSpringScale(matchPassPress, 0.96f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .velorixShimmerSweep(
                                        enabled = true,
                                        sweepColor = VelorixArenaAccents.Emerald.copy(alpha = 0.2f),
                                        durationMs = 2600,
                                        pauseMs = 1600
                                    )
                                    .testTag("sticky_match_pass_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "Match Pass",
                                    tint = if (tokens.isLight) Color.White else Color(0xFF09090B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "MATCH PASS • #${myParticipant.slotNumber}",
                                    fontFamily = OrbitronFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            val isFull = tournament.filledSlots >= tournament.maxSlots
                            val canJoin = !isFull && !isBusy && !isAccountSuspended
                            val joinPress = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    VelorixUtils.performTactileTick(view)
                                    if (isAccountSuspended) {
                                        onToast("Joining matches is locked while your account is suspended.")
                                    } else {
                                        preferredJoinSlot = firstAvailableSlot
                                        showJoinModal = true
                                    }
                                },
                                enabled = canJoin,
                                interactionSource = joinPress,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (tokens.isLight) Color(0xFF0F172A) else Color.White,
                                    contentColor = if (tokens.isLight) Color.White else Color(0xFF09090B),
                                    disabledContainerColor = if (tokens.isLight) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                                    disabledContentColor = Color(0xFF94A3B8)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .velorixPressSpringScale(joinPress, 0.96f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .velorixShimmerSweep(
                                        enabled = canJoin,
                                        sweepColor = VelorixArenaAccents.Cyan.copy(alpha = 0.2f),
                                        durationMs = 2600,
                                        pauseMs = 1500
                                    )
                                    .testTag("sticky_join_match_button")
                            ) {
                                Text(
                                    text = when {
                                        isAccountSuspended -> "SUSPENDED"
                                        isFull -> "LOBBY FULL"
                                        else -> "JOIN MATCH"
                                    },
                                    fontFamily = OrbitronFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        OfficialMatchPassBitChordModal(
            visible = showMatchPassModal,
            tournament = tournament,
            participant = myParticipant,
            onToast = onToast,
            onDismiss = { showMatchPassModal = false }
        )

        JoinTournamentBitChordModal(
            visible = showJoinModal,
            tournament = tournament,
            profile = profile,
            takenSlots = takenSlots,
            initialSlot = preferredJoinSlot,
            isBusy = isBusy,
            deviceIntegrity = deviceIntegrity,
            onConfirmJoin = { ign, uid, slot, teamName, paymentMode, teammates ->
                onJoin(ign, uid, slot, teamName, paymentMode, teammates)
                showJoinModal = false
            },
            onDismiss = { showJoinModal = false }
        )

        LeaveTournamentConfirmModal(
            visible = showLeaveConfirm,
            tournament = tournament,
            participant = myParticipant,
            isBusy = isBusy,
            onConfirmLeave = {
                showLeaveConfirm = false
                onLeave()
            },
            onDismiss = { showLeaveConfirm = false }
        )

        PlayerProfilePreviewModal(
            participant = previewParticipant,
            currentUserProfile = profile,
            isCurrentUser = previewParticipant?.userId == profile?.id,
            photoUrl = photoUrl,
            tournament = tournament,
            onToast = onToast,
            onDismiss = { previewParticipant = null }
        )

        // Exact 1:1 BitChord In-Tournament Action Popup (Frosted Context Menu)
        TournamentContextMenu(
            visible = showContextMenu,
            tournament = tournament,
            bgBase = tokens.bgBase,
            isSaved = isSaved,
            alreadyJoined = alreadyJoined,
            isCheckedIn = alreadyJoined && !(matchStarted && myParticipant?.noShow == true),
            alertArmed = alertArmed,
            shortCode = shortCode,
            localHazeState = detailHazeState,
            onDismiss = { showContextMenu = false },
            onToggleSave = {
                val next = !isSaved
                isSaved = next
                prefs.edit().putBoolean("saved_match_${tournament.id}", next).apply()
                onToast(if (next) "Saved ${tournament.title} to favorites." else "Removed from saved matches.")
            },
            onCheckInOrJoin = {
                if (alreadyJoined) {
                    if (matchStarted && myParticipant?.noShow == true) {
                        onToast("Marked NO SHOW — contact support if this looks incorrect.")
                    } else {
                        onToast("Auto check-in is active — your slot is locked!")
                    }
                } else if (isAccountSuspended) {
                    onToast("Joining matches is locked while your account is suspended.")
                } else {
                    preferredJoinSlot = firstAvailableSlot
                    showJoinModal = true
                }
            },
            onShare = {
                VelorixUtils.shareText(
                    context = context,
                    subject = "${tournament.title} • VeloRix Esports",
                    text = "Join ${tournament.title} (${tournament.game}) on VeloRix!\nPrize Pool: ₹${tournament.prizePool.toInt()}\nCode: #$shortCode\nSlots: ${tournament.filledSlots}/${tournament.maxSlots}"
                )
            },
            onPrimaryLobbyAction = {
                if (alreadyJoined) showMatchPassModal = true
                else if (isAccountSuspended) {
                    onToast("Joining matches is locked while your account is suspended.")
                } else {
                    preferredJoinSlot = firstAvailableSlot
                    showJoinModal = true
                }
            },
            onToggleAlert = {
                val next = !alertArmed
                alertArmed = next
                prefs.edit().putBoolean("match_alert_${tournament.id}", next).apply()
                onToast(if (next) "Match alert armed!" else "Match alert muted.")
            },
            onCopyCode = {
                VelorixUtils.copyToClipboard(context, "Tournament Code", shortCode)
                onToast("Copied tournament code #$shortCode")
            },
            onRoomAction = {
                if (tournament.roomId.isNotBlank()) {
                    VelorixUtils.copyToClipboard(context, "Room ID", tournament.roomId, sensitive = true)
                    onToast("Room ID ${tournament.roomId} copied!")
                } else {
                    onCheckRoomNow()
                }
            },
            onInviteSquad = {
                VelorixUtils.shareText(
                    context = context,
                    subject = "Squad Invite • ${tournament.title}",
                    text = "Drop in with my squad for ${tournament.title} (#$shortCode) on VeloRix Esports!"
                )
            },
            onOpenLobbyChat = { activeTab = TournamentDetailTab.LOBBY_CHAT },
            onOpenPrizePool = { activeTab = TournamentDetailTab.PRIZE_POOL },
            onOpenRules = { activeTab = TournamentDetailTab.RULES },
            onAddToCalendar = {
                val ok = VelorixUtils.addMatchToCalendar(
                    context = context,
                    title = tournament.title,
                    description = "VeloRix ${tournament.game} Match (#$shortCode) • Prize Pool ₹${tournament.prizePool.toInt()}",
                    location = "VeloRix Custom Room",
                    startMillis = tournament.startTimeMillis
                )
                if (!ok) glassToaster.warning("No calendar app found on this device.")
            }
        )

        // Live Stacked GlassToaster Host (pile → expandable list, swipe-to-dismiss, arrival ripple)
        GlassToasterHost(
            controller = glassToaster,
            side = GlassToastSide.TOP,
            align = GlassToastAlign.END,
            title = "Match Alerts",
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 56.dp)
        )
    }
    }
}

@Composable
private fun HeroMetricCol(
    label: String,
    value: String,
    accent: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontFamily = InterFont,
            color = Color(0xFF94A3B8),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            fontFamily = OrbitronFont,
            color = accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun CredentialTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    onCopy: () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val tilePress = remember { MutableInteractionSource() }
    Surface(
        color = if (isDark) Color(0xCC0B1114) else Color.White,
        shape = shape,
        border = BorderStroke(1.dp, (if (isDark) VelorixArenaAccents.Cyan else Color(0xFF0284C7)).copy(alpha = 0.38f)),
        modifier = modifier
            .velorixPressSpringScale(tilePress, 0.95f)
            .clip(shape)
            .clickable(interactionSource = tilePress, indication = null, onClick = onCopy)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(label, fontFamily = InterFont, color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = value,
                    color = if (isDark) VelorixArenaAccents.Cyan else Color(0xFF0284C7),
                    fontFamily = OrbitronFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy $label",
                tint = VelorixArenaAccents.Cyan,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun JoinedPlayerRosterCard(
    participant: TournamentParticipant,
    isMe: Boolean,
    photoUrl: String?,
    panelSurface: Color,
    panelBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initials = remember(participant.username, participant.inGameName) {
        val parts = (participant.username.ifBlank { participant.inGameName })
            .trim()
            .split(" ", "_", "-")
            .filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "VX"
        }
    }

    val rosterContainer = remember { ConcentricContainer(outerRadius = 18.dp, borderWidth = 1.dp) }
    val rosterShape = RoundedCornerShape(rosterContainer.outerRadius)
    val slotBadgeShape = remember(rosterContainer) { rosterContainer.shape(padding = 12.dp, desiredRadius = 9.dp) }

    Surface(
        color = panelSurface,
        shape = rosterShape,
        border = BorderStroke(
            rosterContainer.borderWidth,
            if (isMe) VelorixArenaAccents.Emerald.copy(alpha = 0.35f) else panelBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(rosterShape)
            .clickable(onClick = onClick)
            .testTag("joined_player_card_${participant.slotNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1A4358), Color(0xFF121D2B)))
                    )
                    .border(
                        1.5.dp,
                        if (isMe) VelorixArenaAccents.Emerald else VelorixArenaAccents.SkyBlue.copy(alpha = 0.6f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = participant.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initials,
                        fontFamily = OrbitronFont,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = participant.username.ifBlank { participant.inGameName },
                        fontFamily = InterFont,
                        color = if (LocalVelorixDarkTheme.current) Color.White else Color(0xFF0F172A),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isMe) {
                        StatusChip("YOU", VelorixArenaAccents.Emerald)
                    }
                    if (participant.checkedIn) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(VelorixArenaAccents.Emerald)
                        )
                    }
                }
                Text(
                    text = "IGN: ${participant.inGameName.ifBlank { participant.username }} • UID: ${participant.freeFireId.ifBlank { "N/A" }}",
                    fontFamily = InterFont,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = if (LocalVelorixDarkTheme.current) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                shape = slotBadgeShape
            ) {
                Text(
                    text = "#${participant.slotNumber}",
                    fontFamily = OrbitronFont,
                    color = if (LocalVelorixDarkTheme.current) Color.White else Color(0xFF0F172A),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View Player",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MatchSpecRow(label: String, value: String) {
    val isDark = LocalVelorixDarkTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = InterFont,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontFamily = InterFont,
            color = if (isDark) Color.White else Color(0xFF0F172A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StandingPayoutRow(
    label: String,
    amount: String,
    showDivider: Boolean = true,
    labelColor: Color? = null,
    valueColor: Color? = null,
    dividerColor: Color? = null
) {
    val isDark = LocalVelorixDarkTheme.current
    val resolvedLabel = labelColor ?: if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
    val resolvedValue = valueColor ?: if (isDark) Color.White else Color(0xFF0F172A)
    val resolvedDivider = dividerColor ?: if (isDark) Color.White.copy(alpha = EditorialTokens.HairlineRowAlpha) else Color.Black.copy(alpha = EditorialTokens.HairlineRowAlpha)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = EditorialTokens.RowHeight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = InterFont,
                color = resolvedLabel,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = amount,
                fontFamily = OrbitronFont,
                color = resolvedValue,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = EditorialTokens.HairlineThickness,
                color = resolvedDivider
            )
        }
    }
}

@Composable
private fun ExpandableRoomVaultFloatingCard(
    tournament: Tournament,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCheckAgain: () -> Unit,
    onCopyCredentials: () -> Unit,
    onLaunchGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalVelorixDarkTheme.current
    val unlocked = tournament.roomId.isNotBlank()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(unlocked, tournament.startTimeMillis) {
        if (!unlocked && tournament.startTimeMillis > 0L) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val matchRemainingMs = (tournament.startTimeMillis - nowMillis).coerceAtLeast(0L)
    // Match the 2-minute reveal gate window when close, or T-15m when earlier
    val revealGateOffsetMs = if (matchRemainingMs in 1L..15L * 60_000L && matchRemainingMs > 2L * 60_000L) 2L * 60_000L else 15L * 60_000L
    val revealRemainingMs = (matchRemainingMs - revealGateOffsetMs).coerceAtLeast(0L)
    fun formatCountdown(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hrs > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
    val hasActiveCountdown = !unlocked && tournament.startTimeMillis > nowMillis && revealRemainingMs > 0L
    val revealCountdownStr = formatCountdown(revealRemainingMs)
    val matchCountdownStr = formatCountdown(matchRemainingMs)

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "vault_chevron"
    )
    val accentPrimary by animateColorAsState(
        targetValue = if (unlocked) VelorixArenaAccents.Emerald else VelorixArenaAccents.Gold,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "vault_accent_primary"
    )
    val accentSecondary by animateColorAsState(
        targetValue = if (unlocked) Color(0xFF06B6D4) else Color(0xFFF59E0B),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "vault_accent_secondary"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentSecondary.copy(alpha = 0.88f),
            accentPrimary.copy(alpha = 0.65f),
            accentSecondary.copy(alpha = 0.88f)
        )
    )
    val vaultContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.3.dp) }
    val shape = RoundedCornerShape(vaultContainer.outerRadius)
    val vaultTileShape = remember(vaultContainer) { vaultContainer.shape(padding = 14.dp, desiredRadius = 14.dp) }
    val vaultWaitRadius = remember(vaultContainer) { vaultContainer.radius(padding = 14.dp, desiredRadius = 16.dp) }
    val vaultWaitContainer = remember(vaultWaitRadius) { ConcentricContainer(outerRadius = vaultWaitRadius, borderWidth = 1.dp) }
    val vaultWaitShape = RoundedCornerShape(vaultWaitRadius)
    val vaultWaitBtnShape = remember(vaultWaitContainer) { vaultWaitContainer.shape(padding = 14.dp, desiredRadius = 14.dp) }
    val copyBothPress = remember { MutableInteractionSource() }
    val launchPress = remember { MutableInteractionSource() }
    val checkAgainPress = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isDark) Color(0xFA080D10) else Color(0xFCFFFFFF))
            .border(vaultContainer.borderWidth, borderBrush, shape)
            .velorixCardResize()
            .testTag("expandable_room_vault_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accentPrimary.copy(alpha = 0.16f))
                        .border(1.dp, accentPrimary.copy(alpha = 0.48f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    VelorixIconSwap(
                        showSecond = unlocked,
                        iconA = {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Awaiting Room Credentials",
                                tint = VelorixArenaAccents.Gold,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        iconB = {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = "Room Unlocked",
                                tint = VelorixArenaAccents.Emerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AnimatedContent(
                        targetState = unlocked to hasActiveCountdown,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically { it / 2 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                        },
                        label = "vault_header_title"
                    ) { (isUnlocked, countingDown) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .velorixAmbientPulse(
                                        enabled = true,
                                        minAlpha = 0.45f,
                                        maxAlpha = 1f,
                                        minScale = 0.9f,
                                        maxScale = 1.28f,
                                        durationMs = if (isUnlocked) 1100 else 1550
                                    )
                                    .clip(CircleShape)
                                    .background(accentPrimary)
                            )
                            if (isUnlocked) {
                                Text(
                                    text = "Room Unlocked • Live",
                                    fontFamily = InterFont,
                                    color = accentPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (countingDown) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Unlocks in ",
                                        fontFamily = InterFont,
                                        color = accentPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    VelorixNumberPopIn(
                                        text = revealCountdownStr,
                                        color = accentPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = TextStyle(fontFamily = OrbitronFont, fontFeatureSettings = "tnum")
                                    )
                                }
                            } else {
                                Text(
                                    text = "Window Open • Awaiting Host",
                                    fontFamily = InterFont,
                                    color = accentPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = unlocked to (tournament.startTimeMillis > nowMillis),
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "vault_header_subtitle"
                    ) { (isUnlocked, beforeStart) ->
                        Text(
                            text = when {
                                isUnlocked -> "Room ID: ${tournament.roomId} • Tap to copy & launch"
                                beforeStart -> "Match starts in $matchCountdownStr"
                                else -> "Checking host broadcast • T-15 Vault active"
                            },
                            fontFamily = InterFont,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = if (expanded) "Collapse Room Vault" else "Expand Room Vault",
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f)
                ) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            StatusChip("LIVE SYNC", VelorixArenaAccents.Emerald)
                            StatusChip(if (unlocked) "CREDENTIALS" else "T-15 VAULT", VelorixArenaAccents.Cyan)
                        }
                        AnimatedContent(
                            targetState = if (unlocked) "ROOM LIVE" else if (hasActiveCountdown) "T-$revealCountdownStr" else "MATCH LIVE",
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "vault_gate_label"
                        ) { gateText ->
                            Text(
                                text = gateText,
                                fontFamily = OrbitronFont,
                                color = accentPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = unlocked,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
                            )) togetherWith
                                (fadeOut(tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(160)))
                        },
                        label = "vault_body_swap"
                    ) { isUnlocked ->
                        if (isUnlocked) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CredentialTile(
                                        label = "ROOM ID",
                                        value = tournament.roomId,
                                        modifier = Modifier.weight(1f),
                                        shape = vaultTileShape,
                                        onCopy = onCopyCredentials
                                    )
                                    CredentialTile(
                                        label = "PASSWORD",
                                        value = tournament.roomPassword.ifBlank { "OPEN" },
                                        modifier = Modifier.weight(1f),
                                        shape = vaultTileShape,
                                        onCopy = onCopyCredentials
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                        shape = vaultTileShape,
                                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .velorixPressSpringScale(copyBothPress, 0.955f)
                                            .clip(vaultTileShape)
                                            .clickable(interactionSource = copyBothPress, indication = null, onClick = onCopyCredentials)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = if (isDark) Color.White else Color(0xFF0F172A), modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Both", fontFamily = InterFont, color = if (isDark) Color.White else Color(0xFF0F172A), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        color = if (isDark) Color.White else Color(0xFF0F172A),
                                        shape = vaultTileShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .velorixPressSpringScale(launchPress, 0.955f)
                                            .clip(vaultTileShape)
                                            .velorixShimmerSweep(
                                                enabled = true,
                                                sweepColor = VelorixArenaAccents.Cyan.copy(alpha = 0.24f),
                                                durationMs = 2400,
                                                pauseMs = 1300
                                            )
                                            .clickable(interactionSource = launchPress, indication = null, onClick = onLaunchGame)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = if (isDark) Color(0xFF09090B) else Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Launch Game", fontFamily = InterFont, color = if (isDark) Color(0xFF09090B) else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = if (isDark) Color(0xFF101316) else Color(0xFFFFFBEB),
                                shape = vaultWaitShape,
                                border = BorderStroke(1.dp, VelorixArenaAccents.Gold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (hasActiveCountdown) "Countdown to Reveal Active" else "2-Minute Reveal Window Active",
                                        fontFamily = InterFont,
                                        color = VelorixArenaAccents.Gold,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Waiting for host broadcast. Credentials unlock automatically here as soon as Room ID goes live.",
                                        fontFamily = InterFont,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                    if (hasActiveCountdown) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "Reveals in ",
                                                    fontFamily = InterFont,
                                                    color = Color(0xFFE2E8F0),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                VelorixNumberPopIn(
                                                    text = revealCountdownStr,
                                                    color = VelorixArenaAccents.Gold,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    style = TextStyle(fontFamily = OrbitronFont, fontFeatureSettings = "tnum")
                                                )
                                            }
                                            Text(
                                                text = "Match in $matchCountdownStr",
                                                fontFamily = InterFont,
                                                color = Color(0xFF94A3B8),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    Surface(
                                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                        shape = vaultWaitBtnShape,
                                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .velorixPressSpringScale(checkAgainPress, 0.96f)
                                            .clip(vaultWaitBtnShape)
                                            .clickable(interactionSource = checkAgainPress, indication = null, onClick = onCheckAgain)
                                            .testTag("vault_check_again_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = if (isDark) Color.White else Color(0xFF0F172A),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = "Check Again Now",
                                                fontFamily = InterFont,
                                                color = if (isDark) Color.White else Color(0xFF0F172A),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
