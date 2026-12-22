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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import com.tournaments.velorix.data.VelorixUtils
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tournaments.velorix.ui.components.ContinuousCornerShape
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
import com.tournaments.velorix.ui.theme.VelorixAmber
import com.tournaments.velorix.ui.theme.VelorixBlack
import com.tournaments.velorix.ui.theme.VelorixCoral
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile?,
    photoUrl: String? = null,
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
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedFeeFilter by remember { mutableStateOf("All Fees") }
    var selectedSort by remember { mutableStateOf("Soonest") }
    var showFilterBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val homeDataReady = hasLoadedTournaments || tournaments.isNotEmpty()
    var homeRevealSettled by remember { mutableStateOf(homeDataReady) }
    LaunchedEffect(homeDataReady) {
        if (homeDataReady && !homeRevealSettled) {
            kotlinx.coroutines.delay(460L)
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

    val filteredTournaments = remember(tournaments, selectedCategory, selectedFeeFilter, selectedSort, searchQuery) {
        val base = tournaments.filter { t ->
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VelorixBlack)
            .testTag("home_screen")
    ) {
        val metrics = rememberVelorixDisplayMetrics(maxWidth)
        val gutter = metrics.gutter

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTop + 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // 1. Top Header Bar (Avatar + Username + Verified + Cloud Online | Gemini | Bell + Badge | VT Pill)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val accountPress = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .velorixPressSpringScale(accountPress, 0.96f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(interactionSource = accountPress, indication = null) {
                                VelorixUtils.performTactileTick(view)
                                onOpenAccountMenu()
                            }
                            .padding(end = 6.dp, top = 2.dp, bottom = 2.dp)
                            .testTag("home_account_switcher_trigger")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(metrics.headerAvatarSize)
                                .clip(CircleShape)
                                .border(1.5.dp, Color(0xFF4A6FA5), CircleShape)
                                .background(Color(0xFF13161F))
                        ) {
                            if (!photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "Player Avatar",
                                    placeholder = painterResource(R.drawable.developer_pfp),
                                    error = painterResource(R.drawable.developer_pfp),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.developer_pfp),
                                    contentDescription = "Player Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(Modifier.width(9.dp))

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayHandle,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Verified Player",
                                    tint = VelorixRoyalBlueBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Open account menu",
                                    tint = Color(0xFF98A2B3),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.height(1.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(VelorixMint)
                                )
                                Text(
                                    text = "Cloud Online",
                                    color = Color(0xFFD0D5DD),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactPhone) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Gemini AI Squircle Button
                        val geminiPress = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(geminiPress, 0.92f)
                                .size(metrics.headerIconSize)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF11131A))
                                .border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        listOf(VelorixRoyalBlueBright, Color(0xFFE53935), VelorixRoyalBlue)
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(interactionSource = geminiPress, indication = null) { onOpenSupport() }
                                .testTag("home_ai_support_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_gemini_brand),
                                contentDescription = "24x7 Gemini Support",
                                modifier = Modifier.size(if (metrics.isCompactPhone) 20.dp else 22.dp)
                            )
                        }

                        // Notification Bell Squircle with Numeric Red Badge
                        val bellPress = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(bellPress, 0.92f)
                                .size(metrics.headerIconSize)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF11131A))
                                .border(1.dp, Color(0xFF232630), RoundedCornerShape(14.dp))
                                .clickable(interactionSource = bellPress, indication = null) { onOpenNotifications() }
                                .testTag("home_notifications_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_bell),
                                contentDescription = "Notifications",
                                tint = Color.White,
                                modifier = Modifier.size(if (metrics.isCompactPhone) 18.dp else 20.dp)
                            )
                            VelorixNotificationBadge(
                                visible = unreadNotificationsCount > 0,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(VelorixCoral)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    VelorixNumberPopIn(
                                        text = unreadNotificationsCount.coerceAtMost(99).toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Wallet VT Pill Button -> Opens Quick Balance Modal
                        val walletPress = remember { MutableInteractionSource() }
                        val walletShape = remember { ContinuousCornerShape(percent = 50) }
                        Surface(
                            color = Color(0xFF11131A),
                            shape = walletShape,
                            border = BorderStroke(1.dp, Color(0xFF232630)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velorixPressSpringScale(walletPress, 0.95f)
                                .heightIn(min = metrics.headerIconSize)
                                .clickable(interactionSource = walletPress, indication = null) {
                                    VelorixUtils.performTactileTick(view)
                                    onOpenWalletQuickPopup()
                                }
                                .testTag("home_wallet_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (metrics.isCompactPhone) 8.dp else 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_custom_wallet),
                                    contentDescription = "Wallet",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                VelorixNumberPopIn(
                                    text = VelorixUtils.formatVt(totalBalance),
                                    color = Color.White,
                                    fontSize = if (metrics.isCompactPhone) 11.5.sp else 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Live Admin Announcements (if published)
            items(visibleBanners, key = { it.id }) { banner ->
                Box(modifier = Modifier.padding(horizontal = gutter)) {
                    VelorixAnnouncementCard(
                        banner = banner,
                        onDismiss = { onDismissBanner(banner.id) }
                    )
                }
            }

            // 2. DAILY MISSIONS & STREAK Header + Full-Bleed Horizontal Mission Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "DAILY MISSIONS & STREAK",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AnimatedVisibility(
                                visible = claimableCount > 0,
                                enter = fadeIn(tween(260)) + scaleIn(
                                    initialScale = 0.7f,
                                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)
                                ),
                                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.75f)
                            ) {
                                Surface(
                                    color = Color.White,
                                    shape = ContinuousCornerShape(percent = 50),
                                    modifier = Modifier.velorixAmbientPulse(
                                        minAlpha = 0.88f,
                                        maxAlpha = 1f,
                                        minScale = 1f,
                                        maxScale = 1.05f,
                                        durationMs = 1500
                                    )
                                ) {
                                    Text(
                                        text = "$claimableCount CLAIMABLE",
                                        color = Color.Black,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Streak Flame Badge
                            Surface(
                                color = Color(0xFF24160A),
                                shape = RoundedCornerShape(percent = 50),
                                border = BorderStroke(1.dp, Color(0xFF6B3E16))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = VelorixAmber,
                                        modifier = Modifier
                                            .size(12.dp)
                                            .velorixAmbientPulse(
                                                enabled = streakDays > 0,
                                                minAlpha = 0.78f,
                                                maxAlpha = 1f,
                                                minScale = 0.96f,
                                                maxScale = 1.14f,
                                                durationMs = 1200
                                            )
                                    )
                                    VelorixNumberPopIn(
                                        text = "${streakDays.coerceAtLeast(1)}d",
                                        color = VelorixAmber,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // View All Pill -> Opens MISSIONS DIRECTIVE Modal
                            val viewAllPress = remember { MutableInteractionSource() }
                            Surface(
                                color = Color(0xFF14171F),
                                shape = RoundedCornerShape(percent = 50),
                                border = BorderStroke(1.dp, Color(0xFF262A34)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .velorixPressSpringScale(viewAllPress, 0.94f)
                                    .clickable(interactionSource = viewAllPress, indication = null) {
                                        VelorixUtils.performTactileTick(view)
                                        onOpenMissionsDirective()
                                    }
                                    .testTag("home_genesis_vault_card")
                            ) {
                                Text(
                                    text = "View All →",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Full-Bleed Horizontal Mission Cards Carousel (BitChord compact density)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = gutter),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Mission 1: Daily Check-In Streak
                        item {
                            val missionShape = remember { RoundedCornerShape(18.dp) }
                            Surface(
                                color = Color(0xFF0E1015),
                                shape = missionShape,
                                border = BorderStroke(
                                    width = if (isDailyClaimable) 1.2.dp else 1.dp,
                                    color = if (isDailyClaimable) Color.White.copy(alpha = 0.85f) else Color(0xFF232630)
                                ),
                                modifier = Modifier
                                    .width(metrics.missionCardWidth)
                                    .testTag("mission_card_daily_checkin")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Daily Check-In Streak",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = VelorixRoyalBlue.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, VelorixRoyalBlueBright.copy(alpha = 0.42f))
                                        ) {
                                            Text(
                                                text = "+10 Tokens",
                                                color = VelorixRoyalBlueBright,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Open Velorix daily to maintain your operational streak and receive bonus combat tokens.",
                                        color = VelorixTextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Progress", color = VelorixTextSecondary, fontSize = 9.5.sp)
                                            Text("1/1", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.5.dp)
                                                .clip(CircleShape)
                                                .background(if (isDailyClaimable) VelorixMint else Color.White)
                                        )
                                    }

                                    if (isDailyClaimable) {
                                        val claimShape = remember { RoundedCornerShape(10.dp) }
                                        val claimPress = remember { MutableInteractionSource() }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(32.dp)
                                                .velorixPressSpringScale(claimPress, 0.955f)
                                                .clip(claimShape)
                                                .background(Color.White)
                                                .velorixShimmerSweep(
                                                    enabled = !isBusy,
                                                    sweepColor = VelorixRoyalBlueBright.copy(alpha = 0.28f),
                                                    durationMs = 2200,
                                                    pauseMs = 1200
                                                )
                                                .clickable(
                                                    enabled = !isBusy,
                                                    interactionSource = claimPress,
                                                    indication = null
                                                ) { onClaimDailyStreak() }
                                                .testTag("claim_daily_streak_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "CLAIM 10 TOKENS",
                                                color = Color(0xFF09090B),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = Color(0xFF14171F),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFF262A34)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(32.dp)
                                                .testTag("claim_daily_streak_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                VelorixSuccessCheck(
                                                    visible = true,
                                                    size = 12.dp,
                                                    color = Color(0xFF64748B),
                                                    strokeWidth = 2.dp,
                                                    travelY = 10.dp
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = "CLAIMED",
                                                    color = Color(0xFF64748B),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Mission 2: Combat Deployment
                        item {
                            val missionShape = remember { RoundedCornerShape(18.dp) }
                            val deployPress = remember { MutableInteractionSource() }
                            Surface(
                                color = Color(0xFF0E1015),
                                shape = missionShape,
                                border = BorderStroke(1.dp, Color(0xFF232630)),
                                modifier = Modifier.width(metrics.secondaryCardWidth)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Combat Deployment",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = Color(0xFF181C24),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Color(0xFF2A2E38))
                                        ) {
                                            Text(
                                                text = "+25 Tokens",
                                                color = Color(0xFFD0D5DD),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Join and deploy in 1 verified tournament today.",
                                        color = VelorixTextSecondary,
                                        fontSize = 10.sp,
                                        lineHeight = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    val joinedToday = (profile?.matchesPlayed ?: 0) > 0
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Progress", color = VelorixTextSecondary, fontSize = 9.5.sp)
                                            Text(if (joinedToday) "1/1" else "0/1", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.5.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1D202A))
                                        ) {
                                            if (joinedToday) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.5.dp)
                                                        .clip(CircleShape)
                                                        .background(VelorixMint)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        color = Color(0xFF181C24),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF282C36)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(32.dp)
                                            .velorixPressSpringScale(deployPress, 0.96f)
                                            .clickable(interactionSource = deployPress, indication = null) { onOpenMatches() }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "BROWSE MATCHES",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Slim Dark Emerald LIVE CLOUD SYNC Strip (clear breathing room below Daily Missions)
            item {
                val stripBg = if (isOffline) Color(0xFF1A1208) else Color(0xFF061912)
                val stripBorder = if (isOffline) Color(0xFF5A3912) else Color(0xFF154730)
                val stripTint = if (isOffline) Color(0xFFF59E0B) else VelorixMint
                val stripPress = remember { MutableInteractionSource() }
                Surface(
                    color = stripBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, stripBorder),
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
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            VelorixIconSwap(
                                showSecond = isOffline,
                                modifier = Modifier.size(14.dp),
                                iconA = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_cloud_ok),
                                        contentDescription = "Live Cloud Synced",
                                        tint = stripTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                iconB = {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = "Offline Mode",
                                        tint = stripTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VelorixTextStateSwap(
                                    text = if (isOffline) "OFFLINE" else "LIVE CLOUD SYNC",
                                    color = stripTint,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.55.sp
                                )
                                VelorixTextStateSwap(
                                    text = if (isOffline) " • Cached" else " • Live Synced",
                                    color = VelorixTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Sync status details",
                            tint = VelorixTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // 4. BROWSE MATCHES Header + Expandable Filter/Sort Bar + Category Pills + Search Bar
            item {
                Column(
                    modifier = Modifier.velorixCardResize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BROWSE MATCHES",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        // Unified filter trigger pill (matches Open Slots ≡ in orig_home_filter.jpg)
                        val summaryText = listOfNotNull(
                            selectedFeeFilter.takeIf { it != "All Fees" },
                            selectedSort.takeIf { it != "Soonest" }
                        ).joinToString(" • ")

                        if (showFilterBar || hasActiveSubFilter) {
                            Surface(
                                color = Color(0xFF1A1E26),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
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
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_filter_lines),
                                        contentDescription = "Toggle match filters",
                                        tint = Color.White,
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
                                    tint = Color(0xFFCBD5E1),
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
                                        if (selected) Color(0xFF1D63D8) else Color(0xFF0E1117),
                                        animationSpec = tween(160),
                                        label = "fee_chip_bg"
                                    )
                                    Surface(
                                        color = chipBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFF3B82F6) else Color.White.copy(alpha = 0.12f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                selectedFeeFilter = fee
                                            }
                                            .testTag("fee_filter_${fee.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            text = fee,
                                            color = if (selected) Color.White else Color(0xFFD0D5DD),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(Color.White.copy(alpha = 0.15f))
                                )

                                sortOptions.forEach { sort ->
                                    val selected = selectedSort == sort
                                    val chipBg by animateColorAsState(
                                        if (selected) Color(0xFF1D63D8) else Color(0xFF0E1117),
                                        animationSpec = tween(160),
                                        label = "sort_chip_bg"
                                    )
                                    Surface(
                                        color = chipBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFF3B82F6) else Color.White.copy(alpha = 0.12f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                selectedSort = sort
                                            }
                                            .testTag("sort_filter_${sort.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            text = sort,
                                            color = if (selected) Color.White else Color(0xFFD0D5DD),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Clean Matte Category Pills (matching BitChord calm surface hierarchy)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCategory == cat
                            val pillPress = remember { MutableInteractionSource() }
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) Color.White else Color(0xFF151821),
                                animationSpec = tween(durationMillis = 180),
                                label = "cat_bg_$cat"
                            )
                            val pillBorder by animateColorAsState(
                                targetValue = if (selected) Color.White else Color(0xFF242833),
                                animationSpec = tween(durationMillis = 180),
                                label = "cat_border_$cat"
                            )
                            val pillText by animateColorAsState(
                                targetValue = if (selected) Color.Black else Color(0xFFD0D5DD),
                                animationSpec = tween(durationMillis = 180),
                                label = "cat_text_$cat"
                            )
                            Surface(
                                color = pillBg,
                                shape = RoundedCornerShape(percent = 50),
                                border = BorderStroke(1.dp, pillBorder),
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
                                    text = cat,
                                    color = pillText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.45.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.5.dp)
                                )
                            }
                        }
                    }

                    // Clean Matte Search Bar ("Search by title..." + Clear + Voice Mic)
                    // Decoupled 38.dp visual pill inside a 48.dp touch-target container so
                    // the visible bar stays crisp and compact while preserving 48.dp mic accessibility.
                    val searchBorderColor by animateColorAsState(
                        targetValue = if (searchQuery.isNotBlank()) VelorixRoyalBlueBright.copy(alpha = 0.55f) else Color(0xFF242833),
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
                            color = Color(0xFF13161E),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, searchBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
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
                                tint = VelorixTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by title...",
                                        color = VelorixTextMuted,
                                        fontSize = 13.sp
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                    cursorBrush = SolidColor(VelorixRoyalBlueBright),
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
                                        tint = VelorixTextSecondary,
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
                                    tint = Color(0xFFD0D5DD),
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
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                filteredTournaments.take(3).forEach { tournament ->
                                    TournamentArenaCard(
                                        tournament = tournament,
                                        isJoined = myParticipations.containsKey(tournament.id),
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
                    key = { idx -> filteredTournaments[idx].id }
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
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 55L, slideDp = 22.dp)
                            .padding(
                                start = gutter,
                                end = gutter,
                                top = if (idx == 0) 2.dp else 12.dp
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
