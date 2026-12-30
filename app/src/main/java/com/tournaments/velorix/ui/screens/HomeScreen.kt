package com.tournaments.velorix.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import java.util.Locale
import com.tournaments.velorix.data.BannerItem
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixFeatureFlags
import com.tournaments.velorix.data.VelorixUtils
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.FeaturedTournamentPeekCard
import com.tournaments.velorix.ui.components.TournamentArenaCard
import com.tournaments.velorix.ui.components.VelorixAnnouncementCard
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixIconSwap
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.ThinkingOrbState
import com.tournaments.velorix.ui.components.VelorixNotificationBadge
import com.tournaments.velorix.ui.components.VelorixNumberPopIn
import com.tournaments.velorix.ui.components.VelorixPanelReveal
import com.tournaments.velorix.ui.components.VelorixSkeletonReveal
import com.tournaments.velorix.ui.components.VelorixSkeletonTournamentFeed
import com.tournaments.velorix.ui.components.VelorixSuccessCheck
import com.tournaments.velorix.ui.components.VelorixTextStateSwap
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixAmbientPulse
import com.tournaments.velorix.ui.components.velorixCardResize
import com.tournaments.velorix.ui.components.velorixPressSpringScale
import com.tournaments.velorix.ui.components.velorixShimmerSweep
import com.tournaments.velorix.ui.components.velorixStaggeredEntrance
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import com.tournaments.velorix.ui.components.ios.IosOfflineStateView
import com.tournaments.velorix.ui.components.ios.IosPullToRefreshBox
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixAmber
import com.tournaments.velorix.ui.theme.VelorixBlack
import com.tournaments.velorix.ui.theme.VelorixCoral
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile?,
    photoUrl: String? = null,
    avatarSelection: String? = null,
    hasLiveMatchBar: Boolean = false,
    tournaments: List<Tournament>,
    hasLoadedTournaments: Boolean = true,
    myParticipations: Map<String, TournamentParticipant> = emptyMap(),
    banners: List<BannerItem>,
    dismissedBannerIds: Set<String>,
    unreadNotificationsCount: Int,
    isBusy: Boolean,
    isOffline: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onOpenWallet: () -> Unit,
    onOpenAccountMenu: () -> Unit = {},
    onOpenWalletQuickPopup: () -> Unit = onOpenWallet,
    onOpenSyncStatus: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenMatches: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onClaimDailyStreak: () -> Unit,
    onDismissBanner: (String) -> Unit,
    onOpenGenesisGift: () -> Unit = {},
    onOpenMissionsDirective: () -> Unit = onOpenGenesisGift,
    onOpenLeaderboard: () -> Unit = {},
    deviceIntegrity: VelorixUtils.DeviceIntegrityStatus = VelorixUtils.DeviceIntegrityStatus(),
    onRefresh: () -> Unit = {},
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val refreshScope = androidx.compose.runtime.rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedFeeFilter by remember { mutableStateOf("All Fees") }
    var selectedSort by remember { mutableStateOf("Soonest") }
    var showFilterBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var integrityBannerDismissed by remember { mutableStateOf(false) }

    val triggerRefresh: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true
            onRefresh()
            refreshScope.launch {
                kotlinx.coroutines.delay(650L)
                isRefreshing = false
            }
        }
    }

    val homeDataReady = hasLoadedTournaments || tournaments.isNotEmpty()
    var homeRevealSettled by remember { mutableStateOf(homeDataReady) }
    LaunchedEffect(homeDataReady) {
        if (homeDataReady && !homeRevealSettled) {
            homeRevealSettled = true
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
            }
        }
    }

    val categories = remember { listOf("ALL", "SURVIVAL MODE", "CLASH SQUAD", "LONE WOLF", "FREE FIRE") }
    val feeFilters = remember { listOf("All Fees", "Free", "Paid", "Open Slots") }
    val sortOptions = remember { listOf("Soonest", "Highest Prize", "Lowest Fee") }
    val visibleBanners = remember(banners, dismissedBannerIds) {
        banners.filter { it.id !in dismissedBannerIds }
    }

    val visibleTournaments = remember(tournaments) {
        tournaments.filter { !it.status.equals("DRAFT", true) }
    }

    val filteredTournaments = remember(visibleTournaments, selectedCategory, selectedFeeFilter, selectedSort, searchQuery) {
        val base = visibleTournaments.filter { t ->
            val catMatch = when (selectedCategory) {
                "ALL" -> true
                "SURVIVAL MODE" -> t.format.contains("Squad", true) || t.format.contains("Solo", true) || t.title.contains("Survival", true) || t.title.contains("BR", true)
                "CLASH SQUAD" -> t.format.contains("Clash", true) || t.title.contains("Clash", true) || t.format.contains("4v4", true)
                "LONE WOLF" -> t.title.contains("Lone Wolf", true) || t.format.contains("1v1", true) || t.format.contains("2v2", true)
                "FREE FIRE" -> t.game.contains("Free Fire", true) || t.title.contains("Free Fire", true)
                else -> true
            }
            val feeMatch = when (selectedFeeFilter) {
                "Free" -> t.entryFee <= 0.0
                "Paid" -> t.entryFee > 0.0
                "Open Slots" -> t.filledSlots < t.maxSlots && t.status != "COMPLETED" && t.status != "CANCELLED"
                else -> true
            }
            val queryMatch = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.game.contains(searchQuery, ignoreCase = true) ||
                t.mapType.contains(searchQuery, ignoreCase = true)
            catMatch && feeMatch && queryMatch
        }
        when (selectedSort) {
            "Highest Prize" -> base.sortedByDescending { it.prizePool }
            "Lowest Fee" -> base.sortedBy { it.entryFee }
            else -> base
        }
    }

    val hasActiveSubFilter = selectedFeeFilter != "All Fees" || selectedSort != "Soonest"
    val hasAnyFilter = selectedCategory != "ALL" || hasActiveSubFilter || searchQuery.isNotBlank()

    val totalBalance = profile?.totalPlayableVt ?: 0.0
    val displayHandle = profile?.email?.substringBefore("@")?.ifBlank { profile.username } ?: profile?.username ?: "velorix_player"
    val streakDays = profile?.loginStreak ?: 0
    val todayKey = remember { VelorixUtils.todayDateKey() }
    val isDailyClaimable = profile?.lastLoginClaimDate != todayKey
    val claimableCount = if (isDailyClaimable) 1 else 0

    val statusBarTop = velorixStatusBarTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val feedBottomPadding = navBarBottom + if (hasLiveMatchBar) 204.dp else 132.dp

    val isDark = LocalVelorixDarkTheme.current
    val bgCanvas = if (isDark) VelorixBlack else Color(0xFFF2F2F7)
    val surfaceCard = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val surfacePill = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA)
    val chipInactiveBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val chipSelectedBg = if (isDark) Color.White else Color(0xFF000000)
    val chipSelectedText = if (isDark) Color.Black else Color.White
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) VelorixTextSecondary else Color(0xFF6E6E73)
    val textMuted = if (isDark) VelorixTextMuted else Color(0xFF8E8E93)
    val accentBlue = if (isDark) VelorixRoyalBlueBright else Color(0xFF007AFF)
    val hairlineBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val greenTint = if (isDark) VelorixMint else Color(0xFF248A3D)
    val amberTint = if (isDark) VelorixAmber else Color(0xFFC93400)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCanvas)
            .testTag("home_screen")
    ) {
        val metrics = rememberVelorixDisplayMetrics(maxWidth)
        val gutter = metrics.gutter

        IosPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = triggerRefresh,
            indicatorPaddingTop = statusBarTop + 8.dp,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTop + 12.dp, bottom = feedBottomPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // 1. Minimal iOS / BitChord Large Title Header (Home + optional Beta AI + Bell + Wallet Pill + Avatar)
            item(key = "home_ios_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Home",
                            color = textPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactPhone) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (VelorixFeatureFlags.ENABLE_BETA_EXTRAS) {
                            val geminiPress = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .velorixPressSpringScale(geminiPress, 0.92f)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(surfacePill)
                                    .clickable(interactionSource = geminiPress, indication = null) { onOpenSupport() }
                                    .testTag("home_ai_support_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_gemini_brand),
                                    contentDescription = "24x7 Support",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Notification Bell with ring-cutout corner badge
                        val bellPress = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(bellPress, 0.92f)
                                .size(34.dp)
                                .clickable(interactionSource = bellPress, indication = null) { onOpenNotifications() }
                                .testTag("home_notifications_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(surfacePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_bell),
                                    contentDescription = "Notifications",
                                    tint = textPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            VelorixNotificationBadge(
                                visible = unreadNotificationsCount > 0,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(bgCanvas)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(VelorixCoral)
                                        .heightIn(min = 15.dp)
                                        .widthIn(min = 15.dp)
                                        .padding(horizontal = 3.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    VelorixNumberPopIn(
                                        text = unreadNotificationsCount.coerceAtMost(99).toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Compact Wallet Pill
                        val walletPress = remember { MutableInteractionSource() }
                        val walletShape = remember { ContinuousCornerShape(percent = 50) }
                        Surface(
                            color = surfacePill,
                            shape = walletShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(walletPress, 0.95f)
                                .heightIn(min = 34.dp)
                                .clickable(interactionSource = walletPress, indication = null) {
                                    VelorixUtils.performTactileTick(view)
                                    onOpenWalletQuickPopup()
                                }
                                .testTag("home_wallet_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_custom_wallet),
                                    contentDescription = "Wallet",
                                    tint = textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                VelorixNumberPopIn(
                                    text = VelorixUtils.formatVt(totalBalance),
                                    color = textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Circular Account Avatar Orb
                        val accountPress = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(accountPress, 0.92f)
                                .clickable(interactionSource = accountPress, indication = null) {
                                    VelorixUtils.performTactileTick(view)
                                    onOpenAccountMenu()
                                }
                                .testTag("home_account_switcher_trigger"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(
                                avatarSelection = avatarSelection,
                                fallbackPhotoUrl = photoUrl,
                                size = 34.dp,
                                borderColor = hairlineBorder
                            )
                        }
                    }
                }
            }

            // Live Admin Announcements (if published)
            items(
                items = visibleBanners,
                key = { it.id },
                contentType = { "banner" }
            ) { banner ->
                Box(modifier = Modifier.padding(start = gutter, end = gutter, top = 12.dp)) {
                    VelorixAnnouncementCard(
                        banner = banner,
                        onDismiss = { onDismissBanner(banner.id) }
                    )
                }
            }

            // Non-blocking Device Security Notice (VPN / Emulator / Root indicators)
            if (deviceIntegrity.hasWarnings && !integrityBannerDismissed) {
                item(key = "home_device_integrity_warning", contentType = "warning_banner") {
                    Box(modifier = Modifier.padding(start = gutter, end = gutter, top = 12.dp)) {
                        com.tournaments.velorix.ui.components.DeviceIntegrityWarningBanner(
                            status = deviceIntegrity,
                            onDismiss = { integrityBannerDismissed = true }
                        )
                    }
                }
            }

            // 2. Refined Apple HIG Inset-Grouped Daily Check-In Row
            item(key = "home_daily_checkin_row") {
                val stripShape = remember { ContinuousCornerShape(16.dp) }
                val iconShape = remember { ContinuousCornerShape(10.dp) }
                val stripBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                val appleOrange = if (isDark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
                val appleGreen = if (isDark) Color(0xFF30D158) else Color(0xFF248A3D)
                val rowPress = remember { MutableInteractionSource() }

                Surface(
                    color = surfaceCard,
                    shape = stripShape,
                    border = BorderStroke(0.5.dp, stripBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = gutter, end = gutter, top = 14.dp)
                        .velorixPressSpringScale(rowPress, 0.985f)
                        .testTag("mission_card_daily_checkin")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = rowPress,
                                indication = null
                            ) {
                                VelorixUtils.performTactileTick(view)
                                onOpenMissionsDirective()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("home_genesis_vault_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(iconShape)
                                .background(appleOrange.copy(alpha = if (isDark) 0.16f else 0.12f))
                                .border(
                                    0.5.dp,
                                    appleOrange.copy(alpha = if (isDark) 0.24f else 0.20f),
                                    iconShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Daily Streak",
                                tint = appleOrange,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Daily Check-In",
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.25).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${streakDays.coerceAtLeast(1)}-day streak · +10 Tokens",
                                color = textSecondary,
                                fontSize = 12.5.sp,
                                letterSpacing = (-0.1).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isDailyClaimable) {
                            val claimPress = remember { MutableInteractionSource() }
                            Surface(
                                color = chipSelectedBg,
                                shape = CircleShape,
                                modifier = Modifier
                                    .velorixPressSpringScale(claimPress, 0.94f)
                                    .clip(CircleShape)
                                    .clickable(
                                        enabled = !isBusy,
                                        interactionSource = claimPress,
                                        indication = null
                                    ) { onClaimDailyStreak() }
                                    .testTag("claim_daily_streak_button")
                            ) {
                                Text(
                                    text = "Claim",
                                    color = chipSelectedText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.1).sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.testTag("claim_daily_streak_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = appleGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Claimed",
                                    color = textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.1).sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "View all missions",
                            tint = textMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // 3. Peeking Featured Artwork Carousel (BitChord "Top Picks" rhythm)
            if (visibleTournaments.isNotEmpty()) {
                item(key = "home_featured_carousel") {
                    val featuredList = remember(visibleTournaments) {
                        val active = visibleTournaments.filter {
                            !it.status.equals("COMPLETED", true) && !it.status.equals("CANCELLED", true)
                        }
                        (if (active.isNotEmpty()) active else visibleTournaments).take(5)
                    }
                    Column(
                        modifier = Modifier.padding(top = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = gutter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Featured",
                                color = textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Rankings",
                                    color = amberTint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            onOpenLeaderboard()
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("home_leaderboard_button")
                                )
                                Text(
                                    text = "My Matches",
                                    color = accentBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            onOpenMatches()
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = gutter),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = featuredList,
                                key = { "feat_${it.id}" },
                                contentType = { "featured_match" }
                            ) { match ->
                                val featPress = remember { MutableInteractionSource() }
                                FeaturedTournamentPeekCard(
                                    tournament = match,
                                    isJoined = myParticipations.containsKey(match.id),
                                    onClick = { onSelectTournament(match) },
                                    modifier = Modifier
                                        .then(
                                            if (featuredList.size == 1) Modifier.fillParentMaxWidth()
                                            else Modifier
                                        )
                                        .velorixPressSpringScale(featPress, 0.97f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Offline-only connectivity banner (online state lives calmly in the header dot)
            if (isOffline) {
                item(key = "home_offline_strip") {
                    val stripBg = if (isDark) Color(0xFF1A1208) else Color(0xFFFFF4E5)
                    val stripBorder = if (isDark) Color(0xFF5A3912) else Color(0xFFF5C97B)
                    val stripTint = if (isDark) Color(0xFFF59E0B) else Color(0xFF9A5B00)
                    val stripPress = remember { MutableInteractionSource() }
                    Surface(
                        color = stripBg,
                        shape = ContinuousCornerShape(14.dp),
                        border = BorderStroke(0.5.dp, stripBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = gutter, end = gutter, top = 12.dp, bottom = 2.dp)
                            .minimumInteractiveComponentSize()
                            .velorixPressSpringScale(stripPress, 0.98f)
                            .clickable(interactionSource = stripPress, indication = null) {
                                VelorixUtils.performTactileTick(view)
                                onOpenSyncStatus()
                            }
                            .testTag("home_cloud_sync_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = "Offline Mode",
                                    tint = stripTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "You're offline — showing cached matches",
                                    color = stripTint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Sync status details",
                                tint = textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // 4. Tournaments Header + Expandable Filter/Sort Bar + Category Pills + Search Bar
            item {
                Column(
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .velorixCardResize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tournaments",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )

                        // Unified filter trigger pill
                        val summaryText = listOfNotNull(
                            selectedFeeFilter.takeIf { it != "All Fees" },
                            selectedSort.takeIf { it != "Soonest" }
                        ).joinToString(" • ")

                        if (showFilterBar || hasActiveSubFilter) {
                            Surface(
                                color = surfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.5.dp, hairlineBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        showFilterBar = !showFilterBar
                                    }
                                    .testTag("home_see_all_matches")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (summaryText.isNotEmpty()) {
                                        Text(
                                            text = summaryText,
                                            color = textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_filter_lines),
                                        contentDescription = "Toggle match filters",
                                        tint = textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        showFilterBar = !showFilterBar
                                    }
                                    .testTag("home_see_all_matches"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_filter_lines),
                                    contentDescription = "Toggle match filters",
                                    tint = textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Expandable Fee + Slot + Sort Chips Bar (transitions.dev Panel reveal + Card resize)
                    VelorixPanelReveal(
                        visible = showFilterBar,
                        travelDistance = 36.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = gutter),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                feeFilters.forEach { fee ->
                                    val selected = selectedFeeFilter == fee
                                    val chipBg by animateColorAsState(
                                        if (selected) accentBlue else chipInactiveBg,
                                        animationSpec = tween(160),
                                        label = "fee_chip_bg"
                                    )
                                    Surface(
                                        color = chipBg,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                selectedFeeFilter = fee
                                            }
                                            .testTag("fee_filter_${fee.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            text = fee,
                                            color = if (selected) Color.White else textPrimary.copy(alpha = 0.85f),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(hairlineBorder)
                                )

                                sortOptions.forEach { sort ->
                                    val selected = selectedSort == sort
                                    val chipBg by animateColorAsState(
                                        if (selected) accentBlue else chipInactiveBg,
                                        animationSpec = tween(160),
                                        label = "sort_chip_bg"
                                    )
                                    Surface(
                                        color = chipBg,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                selectedSort = sort
                                            }
                                            .testTag("sort_filter_${sort.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            text = sort,
                                            color = if (selected) Color.White else textPrimary.copy(alpha = 0.85f),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Clean Matte Category Pills (BitChord borderless tonal hierarchy)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCategory == cat
                            val displayLabel = when (cat) {
                                "ALL" -> "All"
                                "SURVIVAL MODE" -> "Survival"
                                "CLASH SQUAD" -> "Clash Squad"
                                "LONE WOLF" -> "Lone Wolf"
                                "FREE FIRE" -> "Free Fire"
                                else -> cat
                            }
                            val pillPress = remember { MutableInteractionSource() }
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) chipSelectedBg else chipInactiveBg,
                                animationSpec = tween(durationMillis = 180),
                                label = "cat_bg_$cat"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (selected) chipSelectedText else textPrimary.copy(alpha = 0.86f),
                                animationSpec = tween(durationMillis = 180),
                                label = "cat_text_$cat"
                            )
                            Surface(
                                color = pillBg,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .velorixPressSpringScale(pillPress, 0.94f)
                                    .clickable(interactionSource = pillPress, indication = null) {
                                        VelorixUtils.performTactileTick(view)
                                        selectedCategory = cat
                                    }
                                    .testTag("game_filter_${cat.lowercase().replace(" ", "_")}")
                            ) {
                                Text(
                                    text = displayLabel,
                                    color = pillText,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Clean Tonal Search Bar ("Search by title..." + Clear + Voice Mic)
                    val searchBorderColor by animateColorAsState(
                        targetValue = if (searchQuery.isNotBlank()) accentBlue.copy(alpha = 0.55f) else Color.Transparent,
                        animationSpec = tween(180),
                        label = "search_border_tint"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter)
                            .heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = surfacePill,
                            shape = ContinuousCornerShape(14.dp),
                            border = if (searchQuery.isNotBlank()) BorderStroke(1.dp, searchBorderColor) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {}
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_search),
                                contentDescription = "Search",
                                tint = textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by title...",
                                        color = textMuted,
                                        fontSize = 13.sp
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(accentBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_search_input")
                                )
                            }

                            if (searchQuery.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            searchQuery = ""
                                        }
                                        .testTag("home_search_clear_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(
                                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                            )
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak tournament title, mode, or map")
                                        }
                                        try {
                                            speechLauncher.launch(intent)
                                        } catch (_: Exception) {
                                            onToast("Voice recognition is not available on this device.")
                                        }
                                    }
                                    .testTag("home_voice_search_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Full-Bleed Tournament Cards Feed with seamless Thinking Orb -> Skeleton -> Data reveal
            if (!homeRevealSettled || filteredTournaments.isEmpty()) {
                item(key = "home_feed_state") {
                    VelorixSkeletonReveal(
                        isRevealed = homeDataReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        skeleton = { pulseAlpha ->
                            VelorixSkeletonTournamentFeed(
                                pulseAlpha = pulseAlpha,
                                orbState = ThinkingOrbState.SEARCHING,
                                label = "Syncing live arena lobbies...",
                                accentColor = VelorixRoyalBlueBright,
                                cardCount = 2
                            )
                        }
                    ) {
                        if (filteredTournaments.isEmpty()) {
                            if (isOffline) {
                                IosOfflineStateView(
                                    onRetry = triggerRefresh,
                                    compact = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                            VelorixInteractiveEmptyState(
                                variant = VelorixEmptyVariant.ARENA_LOBBIES,
                                title = if (hasAnyFilter) "No matching tournaments" else "Next season lobbies opening soon",
                                subtitle = if (hasAnyFilter) {
                                    "Try clearing your search query or adjusting the active fee and sort filters."
                                } else {
                                    "Live tournaments published to the arena drop in here automatically."
                                },
                                primaryCtaLabel = if (hasAnyFilter) "Reset Filters" else null,
                                primaryCtaTestTag = if (hasAnyFilter) "home_reset_filters_button" else null,
                                onPrimaryCtaClick = if (hasAnyFilter) {
                                    {
                                        VelorixUtils.performTactileTick(view)
                                        selectedCategory = "ALL"
                                        selectedFeeFilter = "All Fees"
                                        selectedSort = "Soonest"
                                        searchQuery = ""
                                    }
                                } else {
                                    null
                                }
                            )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                filteredTournaments.take(4).forEach { tournament ->
                                    TournamentArenaCard(
                                        tournament = tournament,
                                        isJoined = myParticipations.containsKey(tournament.id),
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        onClick = { onSelectTournament(tournament) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    count = filteredTournaments.size,
                    key = { idx -> filteredTournaments[idx].id },
                    contentType = { "tournament_card" }
                ) { idx ->
                    val tournament = filteredTournaments[idx]
                    val cardPress = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                placementSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                                fadeOutSpec = tween(180)
                            )
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 40L, slideDp = 16.dp)
                            .padding(
                                start = gutter,
                                end = gutter,
                                top = if (idx == 0) 6.dp else 14.dp
                            )
                            .let { mod ->
                                if (metrics.isWideScreen) mod.widthIn(max = metrics.maxContentWidth) else mod
                            }
                            .velorixPressSpringScale(cardPress, 0.985f)
                    ) {
                        TournamentArenaCard(
                            tournament = tournament,
                            isJoined = myParticipations.containsKey(tournament.id),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onClick = { onSelectTournament(tournament) }
                        )
                    }
                }
            }
        }
        }
    }
}
