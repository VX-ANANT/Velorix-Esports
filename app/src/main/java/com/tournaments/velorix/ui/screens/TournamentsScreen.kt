package com.tournaments.velorix.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import com.tournaments.velorix.R
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentArtworkResolver
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.OfficialMatchPassBitChordModal
import com.tournaments.velorix.ui.components.SettledMatchCard
import com.tournaments.velorix.ui.components.SpecialMatchTagPill
import com.tournaments.velorix.ui.components.VelorixSlidingTabs
import com.tournaments.velorix.ui.components.VelorixTextsRevealLine
import com.tournaments.velorix.ui.components.ios.IosLiquidGlassCircleButton
import com.tournaments.velorix.ui.components.ios.IosPullToRefreshBox
import com.tournaments.velorix.ui.components.tournamentArchiveShortCode
import com.tournaments.velorix.ui.components.velorixStaggeredEntrance
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixBlack
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MyMatchesTab(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

private val MatchesMutedDark = Color(0xFF98989D)
private val MatchesMutedLight = Color(0xFF6E6E73)
private val MatchesCardDark = Color(0xFF141416)
private val MatchesChipDark = Color(0xFF1C1C1E)
private val MatchesGold = Color(0xFFF5B82E)
private val MatchesNoShowRed = Color(0xFFEF4444)

@Composable
fun TournamentsScreen(
    tournaments: List<Tournament>,
    hasLoadedTournaments: Boolean = true,
    myParticipations: Map<String, TournamentParticipant>,
    archiveParticipants: Map<String, List<TournamentParticipant>> = emptyMap(),
    loadingArchiveIds: Set<String> = emptySet(),
    onLoadArchiveStandings: (String) -> Unit = {},
    onSelectTournament: (Tournament) -> Unit,
    onToggleCheckIn: (tournamentId: String, checkedIn: Boolean) -> Unit,
    onNavigateHome: () -> Unit,
    onSyncHistory: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val refreshScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    val triggerRefresh: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true
            onSyncHistory()
            refreshScope.launch {
                delay(650L)
                isRefreshing = false
            }
        }
    }

    var showHistoryScreen by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(MyMatchesTab.UPCOMING) }
    var gameFilter by remember { mutableStateOf("ALL") }
    var feeFilter by remember { mutableStateOf("ANY") }
    var passPreviewPair by remember { mutableStateOf<Pair<Tournament, TournamentParticipant>?>(null) }

    val matchesDataReady = hasLoadedTournaments || tournaments.isNotEmpty()
    var matchesRevealSettled by remember { mutableStateOf(matchesDataReady) }
    LaunchedEffect(matchesDataReady) {
        if (matchesDataReady && !matchesRevealSettled) {
            delay(460L)
            matchesRevealSettled = true
        }
    }

    BackHandler(enabled = showHistoryScreen) {
        showHistoryScreen = false
    }

    if (showHistoryScreen) {
        TournamentHistoryScreen(
            tournaments = tournaments,
            myParticipations = myParticipations,
            archiveParticipants = archiveParticipants,
            loadingArchiveIds = loadingArchiveIds,
            onLoadArchiveStandings = onLoadArchiveStandings,
            onBack = { showHistoryScreen = false },
            onSelectTournament = {
                showHistoryScreen = false
                onSelectTournament(it)
            },
            onSyncHistory = onSyncHistory
        )
        return
    }

    val enrolledTournaments = remember(tournaments, myParticipations) {
        tournaments.filter { !it.status.equals("DRAFT", true) && myParticipations.containsKey(it.id) }
    }

    val hasActiveFilter = gameFilter != "ALL" || feeFilter != "ANY"

    val filteredMatches = remember(enrolledTournaments, activeTab, gameFilter, feeFilter) {
        enrolledTournaments.filter { t ->
            val isCompleted = t.status.equals("COMPLETED", true) ||
                t.status.equals("CANCELLED", true) ||
                t.status.equals("VERIFICATION", true)
            val tabMatch = when (activeTab) {
                MyMatchesTab.UPCOMING -> !isCompleted
                MyMatchesTab.COMPLETED -> isCompleted
            }
            val gameMatch = when (gameFilter) {
                "ALL" -> true
                "BGMI" -> t.game.contains("BGMI", true) || t.game.contains("PUBG", true)
                "FREE_FIRE" -> t.game.contains("Free Fire", true)
                else -> true
            }
            val feeMatch = when (feeFilter) {
                "ANY" -> true
                "FREE" -> t.entryFee <= 0.0
                else -> true
            }
            tabMatch && gameMatch && feeMatch
        }
    }

    val gameChips = remember {
        listOf("ALL" to "All Games", "BGMI" to "BGMI", "FREE_FIRE" to "Free Fire")
    }
    val feeChips = remember {
        listOf("ANY" to "Any Fee", "FREE" to "Free")
    }

    val metrics = rememberVelorixDisplayMetrics()
    val statusBarTop = velorixStatusBarTopPadding()
    val isDark = LocalVelorixDarkTheme.current
    val bgCanvas = if (isDark) VelorixBlack else Color(0xFFF2F2F7)
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) MatchesMutedDark else MatchesMutedLight
    val surfacePill = if (isDark) Color(0xFF1C1C1E) else Color.White
    val hairlineBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f)
    val chipInactiveBg = if (isDark) MatchesChipDark else Color.White
    val chipInactiveText = if (isDark) Color(0xFFEBEBF5) else Color(0xFF1C1C1E)
    val chipSelectedBg = if (isDark) Color.White else Color(0xFF000000)
    val chipSelectedText = if (isDark) Color(0xFF09090B) else Color.White
    val segmentedBarBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE3E3E8)
    val segmentedPillBg = if (isDark) Color(0xFF3A3A3C) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCanvas)
            .testTag("tournaments_screen")
    ) {
        IosPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = triggerRefresh,
            indicatorPaddingTop = statusBarTop + 8.dp,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTop + 16.dp, bottom = 168.dp)
        ) {
            // 2.1 Apple-Style Header Row
            item(key = "my_matches_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.gutter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        VelorixTextsRevealLine(shown = true, lineIndex = 0) {
                            Text(
                                text = "Your Schedule",
                                fontFamily = InterFont,
                                color = textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.08).sp
                            )
                        }
                        VelorixTextsRevealLine(shown = true, lineIndex = 1) {
                            Text(
                                text = "Matches",
                                fontFamily = InterFont,
                                color = textPrimary,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosLiquidGlassCircleButton(
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                onOpenLeaderboard()
                            },
                            contentDescription = "Leaderboard",
                            size = 38.dp,
                            tint = surfacePill,
                            testTag = "matches_leaderboard_button"
                        ) {
                            Icon(
                                imageVector = Icons.Default.Leaderboard,
                                contentDescription = "Leaderboard",
                                tint = MatchesGold,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Surface(
                            color = surfacePill,
                            shape = CircleShape,
                            border = BorderStroke(0.5.dp, hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    showHistoryScreen = true
                                }
                                .testTag("matches_history_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Tournament History",
                                    tint = textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "History",
                                    fontFamily = InterFont,
                                    color = textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.1).sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // 2.2 Unified Apple HIG Filter Chip Strip (Monochrome/Tonal + hairline vertical divider)
            item(key = "my_matches_filters") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = metrics.gutter),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = gameChips,
                        key = { "game_${it.first}" },
                        contentType = { "chip" }
                    ) { (key, label) ->
                        val selected = gameFilter == key
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) chipSelectedBg else chipInactiveBg,
                            animationSpec = tween(160),
                            label = "game_filter_bg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) chipSelectedText else chipInactiveText,
                            animationSpec = tween(160),
                            label = "game_filter_text"
                        )
                        Surface(
                            color = bgColor,
                            shape = CircleShape,
                            border = if (selected) null else BorderStroke(0.5.dp, hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    gameFilter = key
                                }
                                .testTag("matches_game_filter_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 15.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = InterFont,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = (-0.1).sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    item(key = "filter_group_divider", contentType = "divider") {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(0.5.dp)
                                .height(18.dp)
                                .background(dividerColor)
                        )
                    }

                    items(
                        items = feeChips,
                        key = { "fee_${it.first}" },
                        contentType = { "chip" }
                    ) { (key, label) ->
                        val selected = feeFilter == key
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) chipSelectedBg else chipInactiveBg,
                            animationSpec = tween(160),
                            label = "fee_filter_bg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) chipSelectedText else chipInactiveText,
                            animationSpec = tween(160),
                            label = "fee_filter_text"
                        )
                        Surface(
                            color = bgColor,
                            shape = CircleShape,
                            border = if (selected) null else BorderStroke(0.5.dp, hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    feeFilter = key
                                }
                                .testTag("matches_fee_filter_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 15.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = InterFont,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = (-0.1).sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // 2.3 Apple UISegmentedControl-style Switcher: Upcoming | Completed
            item(key = "my_matches_tabs") {
                VelorixSlidingTabs(
                    labels = MyMatchesTab.entries.map { it.label },
                    selectedIndex = MyMatchesTab.entries.indexOf(activeTab).coerceAtLeast(0),
                    onSelect = { idx ->
                        VelorixUtils.performTactileTick(view)
                        activeTab = MyMatchesTab.entries[idx]
                    },
                    fillWidth = true,
                    barColor = segmentedBarBg,
                    pillColor = segmentedPillBg,
                    activeTextColor = textPrimary,
                    mutedTextColor = textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.gutter)
                        .border(0.5.dp, hairlineBorder, RoundedCornerShape(48.dp)),
                    tabHeight = 36.dp,
                    fontSize = 12.5.sp,
                    testTagPrefix = "matches_tab"
                )
                Spacer(Modifier.height(16.dp))
            }

            // 2.4 & 2.5 UPCOMING / COMPLETED Tab Content with seamless Thinking Orb -> Skeleton -> Data reveal
            if (!matchesRevealSettled || filteredMatches.isEmpty()) {
                item(key = "my_matches_state") {
                    com.tournaments.velorix.ui.components.VelorixSkeletonReveal(
                        isRevealed = matchesDataReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = metrics.gutter, vertical = 10.dp),
                        skeleton = { pulseAlpha ->
                            com.tournaments.velorix.ui.components.VelorixSkeletonTournamentFeed(
                                pulseAlpha = pulseAlpha,
                                orbState = com.tournaments.velorix.ui.components.ThinkingOrbState.SEARCHING,
                                label = if (activeTab == MyMatchesTab.UPCOMING) "Loading enrolled passes..." else "Loading match archives...",
                                accentColor = if (activeTab == MyMatchesTab.UPCOMING) VelorixCyan else Color(0xFFF5B841),
                                cardCount = 2
                            )
                        }
                    ) {
                        if (filteredMatches.isEmpty()) {
                            if (activeTab == MyMatchesTab.UPCOMING) {
                                VelorixInteractiveEmptyState(
                                    variant = VelorixEmptyVariant.ENROLLED_PASSES,
                                    title = if (hasActiveFilter) "No enrolled matches match filters" else "No enrolled matches yet",
                                    subtitle = "Join hosted tournaments on your Home board — your room pass and auto check-in status will land here automatically.",
                                    primaryCtaLabel = if (hasActiveFilter) "Reset Filters" else "Browse Matches",
                                    primaryCtaTestTag = if (hasActiveFilter) "matches_reset_filters_button" else "matches_empty_upcoming_cta",
                                    onPrimaryCtaClick = {
                                        VelorixUtils.performTactileTick(view)
                                        if (hasActiveFilter) {
                                            gameFilter = "ALL"
                                            feeFilter = "ANY"
                                        } else {
                                            onNavigateHome()
                                        }
                                    }
                                )
                            } else {
                                VelorixInteractiveEmptyState(
                                    variant = VelorixEmptyVariant.SCOREBOARD_ARCHIVE,
                                    title = if (hasActiveFilter) "No completed matches match filters" else "No completed matches yet",
                                    subtitle = "Settled matches with verified final standings, kill counts, and prize payouts appear here.",
                                    accentColor = Color(0xFFF5B841),
                                    primaryCtaLabel = if (hasActiveFilter) "Reset Filters" else "Open History",
                                    primaryCtaTestTag = if (hasActiveFilter) "matches_reset_filters_button" else "matches_empty_completed_cta",
                                    onPrimaryCtaClick = {
                                        VelorixUtils.performTactileTick(view)
                                        if (hasActiveFilter) {
                                            gameFilter = "ALL"
                                            feeFilter = "ANY"
                                        } else {
                                            showHistoryScreen = true
                                        }
                                    }
                                )
                            }
                        } else if (activeTab == MyMatchesTab.UPCOMING) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredMatches.take(2).forEach { tournament ->
                                    val participant = myParticipations[tournament.id]
                                    if (participant != null) {
                                        EnrolledMatchCampaignCard(
                                            tournament = tournament,
                                            participant = participant,
                                            onOpenDetails = { onSelectTournament(tournament) },
                                            onOpenPass = { passPreviewPair = tournament to participant },
                                            onToggleCheckIn = { next ->
                                                VelorixUtils.performSuccessHaptic(view)
                                                onToggleCheckIn(tournament.id, next)
                                            },
                                            onInviteSquad = {
                                                VelorixUtils.performTactileTick(view)
                                                val shortTag = tournamentArchiveShortCode(tournament.id)
                                                val shareHeading = if (tournament.isTeamMode) "SQUAD INVITE" else "MATCH INVITE"
                                                VelorixUtils.shareText(
                                                    context,
                                                    "$shareHeading • ${tournament.title.uppercase()}",
                                                    "$shareHeading • ${tournament.title.uppercase()}\nMatch ID: $shortTag | Slot #${participant.slotNumber}"
                                                )
                                            },
                                            onCopyCredentials = {
                                                val creds = "Room ID: ${tournament.roomId}\nPass: ${tournament.roomPassword.ifBlank { "OPEN" }}"
                                                VelorixUtils.copyToClipboard(context, "Room Credentials", creds, sensitive = true)
                                                onToast("Room credentials copied!")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == MyMatchesTab.UPCOMING) {
                items(
                    count = filteredMatches.size,
                    key = { idx -> filteredMatches[idx].id },
                    contentType = { "enrolled_match" }
                ) { idx ->
                    val tournament = filteredMatches[idx]
                    val participant = myParticipations[tournament.id] ?: return@items
                    EnrolledMatchCampaignCard(
                        tournament = tournament,
                        participant = participant,
                        onOpenDetails = { onSelectTournament(tournament) },
                        onOpenPass = { passPreviewPair = tournament to participant },
                        onToggleCheckIn = { next ->
                            VelorixUtils.performSuccessHaptic(view)
                            onToggleCheckIn(tournament.id, next)
                        },
                        onInviteSquad = {
                            VelorixUtils.performTactileTick(view)
                            val shortTag = tournamentArchiveShortCode(tournament.id)
                            val shareHeading = if (tournament.isTeamMode) "SQUAD INVITE" else "MATCH INVITE"
                            VelorixUtils.shareText(
                                context,
                                "$shareHeading • ${tournament.title.uppercase()}",
                                "$shareHeading • ${tournament.title.uppercase()}\n" +
                                    "Match ID: $shortTag | Slot #${participant.slotNumber}\n" +
                                    "Game: ${tournament.game} (${tournament.mapType} • ${tournament.perspective})\n" +
                                    "Prize Pool: ${VelorixUtils.formatVt(tournament.prizePool)} — Join on VeloRix!"
                            )
                        },
                        onCopyCredentials = {
                            VelorixUtils.copyToClipboard(
                                context,
                                "Room Credentials",
                                "Room ID: ${tournament.roomId} | Pass: ${tournament.roomPassword.ifBlank { "OPEN" }}",
                                sensitive = true
                            )
                            onToast("Room ID & Password copied!")
                        },
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                placementSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                                fadeOutSpec = tween(180)
                            )
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 45L, slideDp = 14.dp)
                            .padding(horizontal = metrics.gutter, vertical = 6.dp)
                    )
                }
            } else {
                items(
                    count = filteredMatches.size,
                    key = { idx -> "settled_${filteredMatches[idx].id}" },
                    contentType = { "settled_match" }
                ) { idx ->
                    val tournament = filteredMatches[idx]
                    val participant = myParticipations[tournament.id]
                    SettledMatchCard(
                        tournament = tournament,
                        myParticipant = participant,
                        standings = archiveParticipants[tournament.id].orEmpty(),
                        isLoadingStandings = loadingArchiveIds.contains(tournament.id),
                        onExpandLeaderboard = onLoadArchiveStandings,
                        onOpenDetails = { onSelectTournament(tournament) },
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                placementSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                                fadeOutSpec = tween(180)
                            )
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 45L, slideDp = 14.dp)
                            .padding(horizontal = metrics.gutter, vertical = 6.dp)
                    )
                }
            }
        }
        }

        // Direct 1-Tap Official Match Pass Modal
        OfficialMatchPassBitChordModal(
            visible = passPreviewPair != null,
            tournament = passPreviewPair?.first ?: Tournament(),
            participant = passPreviewPair?.second,
            onToast = onToast,
            onDismiss = { passPreviewPair = null }
        )
    }
}

@Composable
private fun EnrolledMatchCampaignCard(
    tournament: Tournament,
    participant: TournamentParticipant,
    onOpenDetails: () -> Unit,
    onOpenPass: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleCheckIn: (Boolean) -> Unit,
    onInviteSquad: () -> Unit,
    onCopyCredentials: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalVelorixDarkTheme.current
    val cardBg = if (isDark) MatchesCardDark else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) MatchesMutedDark else MatchesMutedLight
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f)
    val gameAccent = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val emerald = if (isDark) VelorixMint else Color(0xFF248A3D)
    val primaryCtaBg = if (isDark) Color.White else Color(0xFF000000)
    val primaryCtaText = if (isDark) Color(0xFF09090B) else Color.White
    val secondaryCtaBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFEFEFF4)
    val secondaryCtaText = if (isDark) Color.White else Color(0xFF000000)
    val thumbBg = if (isDark) Color(0xFF222226) else Color(0xFFE5E5EA)

    val shortCode = remember(tournament.id) { tournamentArchiveShortCode(tournament.id) }
    val shortGameLabel = remember(tournament.game) {
        when {
            tournament.game.contains("Free Fire", true) -> "FREE FIRE"
            tournament.game.contains("BGMI", true) -> "BGMI"
            tournament.game.contains("COD", true) -> "CODM"
            else -> tournament.game.take(12).uppercase()
        }
    }
    val formatLabel = remember(tournament.format) {
        tournament.format.ifBlank { "SOLO" }.uppercase()
    }
    val scheduleText = remember(tournament.dateTimeStr, tournament.startTimeMillis) {
        tournament.dateTimeStr.ifBlank {
            if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
            else "Scheduled Soon"
        }
    }
    val isLive = tournament.status.equals("LIVE", true) ||
        tournament.status.equals("LIVE_SCRIM", true) ||
        tournament.roomId.isNotBlank()

    val nowServerMs = remember(tournament.id, participant.noShow) { VelorixSkewGuard.nowServerMillis() }
    val isNoShow = tournament.startTimeMillis > 0L && nowServerMs >= tournament.startTimeMillis && participant.noShow
    val statusColor = if (isNoShow) MatchesNoShowRed else emerald

    val cardShape = remember { ContinuousCornerShape(20.dp) }
    val thumbShape = remember { ContinuousCornerShape(12.dp) }

    Surface(
        color = cardBg,
        shape = cardShape,
        border = BorderStroke(0.5.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onOpenDetails)
            .testTag("enrolled_match_card_${tournament.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Box-free editorial eyebrow line: FREE FIRE • SOLO • #VLX-62  • LIVE      PASS #1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = gameAccent, fontWeight = FontWeight.Bold)) {
                                append(shortGameLabel)
                            }
                            withStyle(SpanStyle(color = textSecondary)) {
                                append("  •  ")
                                append(formatLabel)
                                append("  •  ")
                                append(shortCode)
                            }
                        },
                        style = TextStyle(
                            fontFamily = InterFont,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.45.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (isLive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(emerald)
                            )
                            Text(
                                text = "LIVE",
                                fontFamily = InterFont,
                                color = emerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }

                    SpecialMatchTagPill(
                        tournament = tournament,
                        isLight = !isDark
                    )
                }

                Spacer(Modifier.width(8.dp))

                Text(
                    text = "PASS #${participant.slotNumber}",
                    style = TextStyle(
                        fontFamily = InterFont,
                        color = emerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.35.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenPass)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("match_card_pass_badge_${tournament.id}")
                )
            }

            // 2. Squircle artwork + crisp Title, schedule, and flat inline Auto Check-In / NO SHOW
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(thumbShape)
                        .background(thumbBg)
                        .border(0.5.dp, cardBorder, thumbShape)
                ) {
                    val thumbContext = LocalContext.current
                    val artworkModel = remember(tournament.bannerUrl) {
                        TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
                    }
                    if (artworkModel != null) {
                        var loadFailed by remember(artworkModel) { mutableStateOf(false) }
                        val cacheKey = remember(artworkModel) { artworkModel.toString() }
                        AsyncImage(
                            model = remember(artworkModel, loadFailed) {
                                ImageRequest.Builder(thumbContext)
                                    .data(if (loadFailed) R.drawable.img_mobile_hero_community else artworkModel)
                                    .memoryCacheKey(if (loadFailed) null else cacheKey)
                                    .diskCacheKey(if (loadFailed) null else cacheKey)
                                    .allowHardware(true)
                                    .crossfade(160)
                                    .build()
                            },
                            contentDescription = tournament.title,
                            contentScale = ContentScale.Crop,
                            onError = { if (!loadFailed) loadFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = remember {
                                ImageRequest.Builder(thumbContext)
                                    .data(R.drawable.img_mobile_hero_community)
                                    .allowHardware(true)
                                    .crossfade(false)
                                    .build()
                            },
                            contentDescription = tournament.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = tournament.title,
                        fontFamily = InterFont,
                        color = textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tournament.mapType} • ${tournament.perspective} • $scheduleText",
                        fontFamily = InterFont,
                        color = textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.testTag("match_card_checkin_${tournament.id}")
                    ) {
                        if (isNoShow) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MatchesNoShowRed)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = emerald,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (isNoShow) "NO SHOW" else "Auto Checked-In",
                            fontFamily = InterFont,
                            color = statusColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (tournament.isTeamMode && participant.teamName.isNotBlank()) {
                            Text(
                                text = "• ${participant.teamName}",
                                fontFamily = InterFont,
                                color = textPrimary.copy(alpha = 0.84f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

            // 3. Room Credentials row (tabular monospace ID/Pass + sleek Copy capsule)
            val unlocked = tournament.roomId.isNotBlank()
            val revealLeftMs = tournament.millisUntilRoomReveal(nowServerMs)
            val revealCountdownText = remember(revealLeftMs) {
                val totalSec = (revealLeftMs / 1000L).coerceAtLeast(0L)
                val hrs = totalSec / 3600L
                val mins = (totalSec % 3600L) / 60L
                if (hrs > 0L) "${hrs}h ${mins}m" else "${mins.coerceAtLeast(1)}m"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.Key else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (unlocked) emerald else textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    if (unlocked) {
                        val roomPass = tournament.roomPassword.ifBlank { "OPEN" }
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = textSecondary, fontFamily = InterFont)) {
                                    append("ID ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = textPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ) {
                                    append(tournament.roomId)
                                }
                                withStyle(SpanStyle(color = textSecondary, fontFamily = InterFont)) {
                                    append("  •  Pass ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = textPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ) {
                                    append(roomPass)
                                }
                            },
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = if (tournament.startTimeMillis > 0L && revealLeftMs > 0L) {
                                "Room Vault unlocks in ~$revealCountdownText (T-15m)"
                            } else {
                                "Awaiting host room publish (T-15m open)"
                            },
                            style = TextStyle(
                                fontFamily = InterFont,
                                color = textSecondary,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (unlocked) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = secondaryCtaBg,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, cardBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCopyCredentials)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Room Credentials",
                                tint = textPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Copy",
                                fontFamily = InterFont,
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 4. Clean Action Pills: high-contrast Match Pass + understated Share / Invite Squad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = primaryCtaBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenPass)
                        .testTag("match_card_open_pass_${tournament.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = primaryCtaText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Match Pass",
                            fontFamily = InterFont,
                            color = primaryCtaText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    color = secondaryCtaBg,
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onInviteSquad)
                        .testTag("match_card_invite_${tournament.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (tournament.isTeamMode) Icons.Default.GroupAdd else Icons.Default.Share,
                            contentDescription = null,
                            tint = secondaryCtaText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (tournament.isTeamMode) "Invite Squad" else "Share Match",
                            fontFamily = InterFont,
                            color = secondaryCtaText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


