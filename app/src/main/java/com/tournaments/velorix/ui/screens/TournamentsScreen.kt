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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.tournaments.velorix.ui.components.OfficialMatchPassBitChordModal
import com.tournaments.velorix.ui.components.SettledMatchCard
import com.tournaments.velorix.ui.components.SpecialMatchTagPill
import com.tournaments.velorix.ui.components.VelorixSlidingTabs
import com.tournaments.velorix.ui.components.VelorixTextsRevealLine
import com.tournaments.velorix.ui.components.tournamentArchiveShortCode
import com.tournaments.velorix.ui.components.velorixStaggeredEntrance
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixBlack
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixTextSecondary

private enum class MyMatchesTab(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

private val MatchesHistoryBlue = Color(0xFF0A84FF)
private val MatchesFeeBlue = Color(0xFF0A84FF)
private val MatchesMuted = Color(0xFF8E8E93)
private val MatchesFilterInactiveBg = Color(0xFF1C1C1E)
private val MatchesFilterInactiveText = Color(0xFFEBEBF5)
private val MatchesEmptySurface = Color(0xFF1C1C1E)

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

    var showHistoryScreen by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(MyMatchesTab.UPCOMING) }
    var gameFilter by remember { mutableStateOf("ALL") }
    var feeFilter by remember { mutableStateOf("ANY") }
    var passPreviewPair by remember { mutableStateOf<Pair<Tournament, TournamentParticipant>?>(null) }

    val matchesDataReady = hasLoadedTournaments || tournaments.isNotEmpty()
    var matchesRevealSettled by remember { mutableStateOf(matchesDataReady) }
    LaunchedEffect(matchesDataReady) {
        if (matchesDataReady && !matchesRevealSettled) {
            kotlinx.coroutines.delay(460L)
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
    val textSecondary = if (isDark) MatchesMuted else Color(0xFF6E6E73)
    val surfacePill = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE5E5EA)
    val chipInactiveBg = if (isDark) MatchesFilterInactiveBg else Color(0xFFE5E5EA)
    val chipInactiveText = if (isDark) MatchesFilterInactiveText else Color(0xFF000000)
    val chipSelectedBg = if (isDark) Color.White else Color(0xFF000000)
    val chipSelectedText = if (isDark) Color(0xFF09090B) else Color.White
    val feeActiveBg = if (isDark) MatchesFeeBlue else Color(0xFF007AFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCanvas)
            .testTag("tournaments_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTop + 16.dp, bottom = 152.dp)
        ) {
            // 2.1 Top Header Row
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
                                color = textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        VelorixTextsRevealLine(shown = true, lineIndex = 1) {
                            Text(
                                text = "Matches",
                                color = textPrimary,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.41).sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = surfacePill,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    onOpenLeaderboard()
                                }
                                .testTag("matches_leaderboard_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Leaderboard,
                                    contentDescription = "Leaderboard",
                                    tint = Color(0xFFF5B82E),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            color = surfacePill,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    showHistoryScreen = true
                                }
                                .testTag("matches_history_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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
                                    color = textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // 2.2 Dual-Group Horizontal Filter Strip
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
                            animationSpec = tween(180),
                            label = "game_filter_bg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) chipSelectedText else chipInactiveText,
                            animationSpec = tween(180),
                            label = "game_filter_text"
                        )
                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    gameFilter = key
                                }
                                .testTag("matches_game_filter_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    items(
                        items = feeChips,
                        key = { "fee_${it.first}" },
                        contentType = { "chip" }
                    ) { (key, label) ->
                        val selected = feeFilter == key
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) feeActiveBg else chipInactiveBg,
                            animationSpec = tween(180),
                            label = "fee_filter_bg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) Color.White else chipInactiveText,
                            animationSpec = tween(180),
                            label = "fee_filter_text"
                        )
                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    feeFilter = key
                                }
                                .testTag("matches_fee_filter_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // 2.3 Two-Tab Bar: UPCOMING | COMPLETED (transitions.dev Tabs sliding)
            item(key = "my_matches_tabs") {
                VelorixSlidingTabs(
                    labels = MyMatchesTab.entries.map { it.label },
                    selectedIndex = MyMatchesTab.entries.indexOf(activeTab).coerceAtLeast(0),
                    onSelect = { idx ->
                        VelorixUtils.performTactileTick(view)
                        activeTab = MyMatchesTab.entries[idx]
                    },
                    fillWidth = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.gutter),
                    tabHeight = 38.dp,
                    fontSize = 12.sp,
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
                                                VelorixUtils.shareText(
                                                    context,
                                                    "SQUAD INVITE • ${tournament.title.uppercase()}",
                                                    "SQUAD INVITE • ${tournament.title.uppercase()}\nMatch ID: $shortTag | Slot #${participant.slotNumber}"
                                                )
                                            },
                                            onCopyCredentials = {
                                                val creds = "Room ID: ${tournament.roomId}\nPass: ${tournament.roomPassword}"
                                                VelorixUtils.copyToClipboard(context, "Room Credentials", creds)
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
                            VelorixUtils.shareText(
                                context,
                                "SQUAD INVITE • ${tournament.title.uppercase()}",
                                "SQUAD INVITE • ${tournament.title.uppercase()}\n" +
                                    "Match ID: $shortTag | Slot #${participant.slotNumber}\n" +
                                    "Game: ${tournament.game} (${tournament.mapType} • ${tournament.perspective})\n" +
                                    "Prize Pool: ${VelorixUtils.formatVt(tournament.prizePool)} — Join on VeloRix!"
                            )
                        },
                        onCopyCredentials = {
                            VelorixUtils.copyToClipboard(
                                context,
                                "Room Credentials",
                                "Room ID: ${tournament.roomId} | Pass: ${tournament.roomPassword}"
                            )
                            onToast("Room ID & Password copied!")
                        },
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                placementSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
                                fadeOutSpec = tween(180)
                            )
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 50L, slideDp = 18.dp)
                            .padding(horizontal = 16.dp, vertical = 7.dp)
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
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 50L, slideDp = 18.dp)
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Direct 1-Tap Official Match Pass Modal when tapping PASS #N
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
    onToggleCheckIn: (Boolean) -> Unit,
    onInviteSquad: () -> Unit,
    onCopyCredentials: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalVelorixDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) VelorixTextSecondary else Color(0xFF6E6E73)
    val btnSecondaryBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val btnSecondaryBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val blueChipBg = if (isDark) Color(0xFF142442) else Color(0xFFDCEBFF)
    val blueChipText = if (isDark) Color(0xFF66A3FF) else Color(0xFF007AFF)
    val mintColor = if (isDark) VelorixMint else Color(0xFF248A3D)
    val mintBg = if (isDark) Color(0xFF0C2A1E) else Color(0xFFDDF5E4)

    val shortCode = remember(tournament.id) { tournamentArchiveShortCode(tournament.id) }
    val shortGameLabel = remember(tournament.game) {
        when {
            tournament.game.contains("Free Fire", true) -> "Free Fire"
            tournament.game.contains("BGMI", true) -> "BGMI"
            tournament.game.contains("COD", true) -> "CODM"
            else -> tournament.game.take(12)
        }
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
    val statusText = when {
        tournament.status.equals("COMPLETED", true) -> "COMPLETED"
        isLive -> "LIVE"
        else -> "UPCOMING"
    }

    val nowServerMs = remember(tournament.id, participant.noShow) { VelorixSkewGuard.nowServerMillis() }
    val isNoShow = tournament.startTimeMillis > 0L && nowServerMs >= tournament.startTimeMillis && participant.noShow
    val checkInBg = if (isNoShow) Color(0xFFEF4444).copy(alpha = 0.14f) else mintBg
    val checkInBorder = if (isNoShow) Color(0xFFEF4444).copy(alpha = 0.55f) else mintColor.copy(alpha = 0.55f)
    val checkInTextColor = if (isNoShow) Color(0xFFEF4444) else mintColor

    val cardContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 0.5.dp) }
    val cardPadding = 16.dp
    val shape = RoundedCornerShape(cardContainer.outerRadius)
    val chipShape = remember(cardContainer) { cardContainer.shape(padding = cardPadding, desiredRadius = 8.dp) }
    val thumbShape = remember(cardContainer) { cardContainer.shape(padding = cardPadding, desiredRadius = 14.dp) }
    val ctaShape = remember(cardContainer) { cardContainer.shape(padding = cardPadding, desiredRadius = 12.dp) }
    Surface(
        color = cardBg,
        shape = shape,
        border = BorderStroke(cardContainer.borderWidth, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpenDetails)
            .testTag("enrolled_match_card_${tournament.id}")
    ) {
        Column(
            modifier = Modifier.padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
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
                    Surface(
                        color = blueChipBg,
                        shape = chipShape
                    ) {
                        Text(
                            text = shortCode,
                            color = blueChipText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = if (isDark) Color.White else Color(0xFF000000),
                        shape = chipShape
                    ) {
                        Text(
                            text = shortGameLabel,
                            color = if (isDark) Color(0xFF090B10) else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    SpecialMatchTagPill(
                        tournament = tournament,
                        isLight = !isDark
                    )

                    Text(
                        text = statusText,
                        color = if (isLive) mintColor else blueChipText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.width(6.dp))

                Surface(
                    color = mintBg,
                    shape = chipShape,
                    border = BorderStroke(0.5.dp, mintColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(chipShape)
                        .clickable(onClick = onOpenPass)
                        .testTag("match_card_pass_badge_${tournament.id}")
                ) {
                    Text(
                        text = "PASS #${participant.slotNumber}",
                        color = mintColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(thumbShape)
                        .background(btnSecondaryBg)
                        .border(0.5.dp, cardBorder, thumbShape)
                ) {
                    val thumbContext = LocalContext.current
                    val artworkModel = remember(tournament.bannerUrl) {
                        TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
                    }
                    if (artworkModel != null) {
                        var loadFailed by remember(artworkModel) { mutableStateOf(false) }
                        AsyncImage(
                            model = remember(artworkModel, loadFailed) {
                                ImageRequest.Builder(thumbContext)
                                    .data(if (loadFailed) R.drawable.img_mobile_hero_community else artworkModel)
                                    .allowHardware(true)
                                    .crossfade(true)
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tournament.title,
                        color = textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val teamSuffix = if (tournament.isTeamMode && participant.teamName.isNotBlank()) {
                        " • ${participant.teamName}"
                    } else ""
                    Text(
                        text = "${tournament.mapType} • ${tournament.perspective} • $scheduleText$teamSuffix",
                        color = textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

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
                        tint = if (unlocked) mintColor else textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            unlocked -> "Room ID: ${tournament.roomId} • Pass: ${tournament.roomPassword.ifBlank { "OPEN" }}"
                            tournament.startTimeMillis > 0L && revealLeftMs > 0L -> "Room Vault unlocks in ~$revealCountdownText (T-15m)"
                            else -> "Awaiting host room publish (T-15m open)"
                        },
                        color = if (unlocked) textPrimary else textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (unlocked) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(chipShape)
                            .clickable(onClick = onCopyCredentials)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COPY",
                            color = blueChipText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = checkInBg,
                    shape = ctaShape,
                    border = BorderStroke(0.5.dp, checkInBorder),
                    modifier = Modifier
                        .weight(1.45f)
                        .height(46.dp)
                        .testTag("match_card_checkin_${tournament.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isNoShow) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = checkInTextColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isNoShow) "NO SHOW" else "AUTO CHECKED-IN",
                            color = checkInTextColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    color = btnSecondaryBg,
                    shape = ctaShape,
                    border = BorderStroke(0.5.dp, btnSecondaryBorder),
                    modifier = Modifier
                        .weight(0.95f)
                        .minimumInteractiveComponentSize()
                        .height(46.dp)
                        .clip(ctaShape)
                        .clickable(onClick = onInviteSquad)
                        .testTag("match_card_invite_${tournament.id}")
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tournament.isTeamMode) "INVITE SQUAD" else "SHARE MATCH",
                            color = textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

