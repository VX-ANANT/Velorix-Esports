package com.tournaments.velorix.ui.screens

import androidx.activity.compose.BackHandler
import com.tournaments.velorix.ui.components.PredictiveBackContainer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.ArchiveSettlementState
import com.tournaments.velorix.ui.components.SettledMatchCard
import com.tournaments.velorix.ui.components.resolveSettlementState
import com.tournaments.velorix.ui.components.tournamentArchiveShortCode
import com.tournaments.velorix.ui.components.tournamentSettledRef
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import kotlinx.coroutines.launch

private val HistoryEmeraldDark = Color(0xFF10B981)
private val HistoryEmeraldLight = Color(0xFF059669)
private val HistoryGoldDark = Color(0xFFF59E0B)
private val HistoryGoldLight = Color(0xFFB45309)

@Composable
fun TournamentHistoryScreen(
    tournaments: List<Tournament>,
    myParticipations: Map<String, TournamentParticipant>,
    archiveParticipants: Map<String, List<TournamentParticipant>> = emptyMap(),
    loadingArchiveIds: Set<String> = emptySet(),
    onLoadArchiveStandings: (String) -> Unit = {},
    onBack: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onSyncHistory: () -> Unit
) {

    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val refreshRotation = remember { Animatable(0f) }

    var query by remember { mutableStateOf("") }
    var filterChip by remember { mutableStateOf("ALL") }

    val archiveTournaments = remember(tournaments) {
        tournaments.filter {
            it.status.equals("COMPLETED", true) ||
                it.status.equals("VERIFICATION", true) ||
                it.status.equals("CANCELLED", true)
        }
    }
    val completedTournaments = remember(archiveTournaments) {
        archiveTournaments.filter { it.status.equals("COMPLETED", true) }
    }
    val totalDisbursed = remember(completedTournaments) {
        completedTournaments.sumOf { it.prizePool }
    }
    val myTotalWinnings = remember(completedTournaments, myParticipations) {
        completedTournaments.sumOf { t -> myParticipations[t.id]?.prizeWon ?: 0.0 }
    }

    val filterOptions = remember {
        listOf(
            "ALL" to "ALL",
            "MY_MATCHES" to "MY MATCHES",
            "FREE_FIRE" to "FREE FIRE INDIA",
            "BGMI" to "BGMI",
            "PAID" to "PAID",
            "PROCESSING" to "PROCESSING",
            "PENDING" to "PENDING"
        )
    }

    val filteredArchive = remember(
        archiveTournaments,
        myParticipations,
        archiveParticipants,
        query,
        filterChip
    ) {
        archiveTournaments.filter { t ->
            val settlement = resolveSettlementState(t)
            val chipMatch = when (filterChip) {
                "ALL" -> true
                "MY_MATCHES" -> myParticipations.containsKey(t.id)
                "FREE_FIRE" -> t.game.contains("Free Fire", true)
                "BGMI" -> t.game.contains("BGMI", true) || t.game.contains("PUBG", true)
                "PAID" -> settlement == ArchiveSettlementState.PAID
                "PROCESSING" -> settlement == ArchiveSettlementState.PROCESSING
                "PENDING" -> settlement == ArchiveSettlementState.PENDING
                else -> true
            }
            val q = query.trim()
            val winnerIgnMatch = archiveParticipants[t.id].orEmpty().any { p ->
                p.inGameName.contains(q, true) || p.username.contains(q, true)
            }
            val queryMatch = q.isEmpty() ||
                t.title.contains(q, true) ||
                t.game.contains(q, true) ||
                t.mapType.contains(q, true) ||
                tournamentArchiveShortCode(t.id).contains(q, true) ||
                tournamentSettledRef(t.id).contains(q, true) ||
                winnerIgnMatch
            chipMatch && queryMatch
        }
    }

    val isDark = LocalVelorixDarkTheme.current
    val bgColorPage = MaterialTheme.colorScheme.background
    val cardSurface = if (isDark) Color(0xFF0B0D10) else Color.White
    val innerSurface = if (isDark) Color(0xFF111318) else Color(0xFFF2F2F7)
    val headerBtnBg = if (isDark) Color(0xFF0E1015) else Color.White
    val searchBg = if (isDark) Color(0xFF060709) else Color(0xFFF2F2F7)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val placeholderColor = if (isDark) Color(0xFF52525B) else Color(0xFF94A3B8)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val btnBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val emerald = if (isDark) HistoryEmeraldDark else HistoryEmeraldLight
    val emeraldBg = emerald.copy(alpha = if (isDark) 0.18f else 0.12f)
    val gold = if (isDark) HistoryGoldDark else HistoryGoldLight
    val goldBg = gold.copy(alpha = if (isDark) 0.18f else 0.12f)

    val metrics = rememberVelorixDisplayMetrics()
    val statusBarTop = velorixStatusBarTopPadding()

    PredictiveBackContainer(onBack = onBack) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColorPage)
            .testTag("tournament_history_screen"),
        contentPadding = PaddingValues(
            start = metrics.gutter,
            end = metrics.gutter,
            top = statusBarTop + 12.dp,
            bottom = 152.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3.1 Top Header Bar
        item(key = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(headerBtnBg)
                            .border(1.dp, btnBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                onBack()
                            }
                            .testTag("history_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "OFFICIAL ARCHIVE",
                            color = textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Tournament History",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(headerBtnBg)
                        .border(1.dp, btnBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            scope.launch {
                                refreshRotation.snapTo(0f)
                                refreshRotation.animateTo(
                                    targetValue = 360f,
                                    animationSpec = tween(durationMillis = 600)
                                )
                            }
                            onSyncHistory()
                        }
                        .testTag("history_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Sync History",
                        tint = textPrimary,
                        modifier = Modifier
                            .size(19.dp)
                            .rotate(refreshRotation.value)
                    )
                }
            }
        }

        // 3.2 Settlement Overview Card
        item(key = "history_settlement_overview") {
            val overviewContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.dp) }
            val overviewIconShape = remember(overviewContainer) { overviewContainer.shape(padding = 16.dp, desiredRadius = 8.dp) }
            val overviewKpiShape = remember(overviewContainer) { overviewContainer.shape(padding = 16.dp, desiredRadius = 14.dp) }
            Surface(
                color = cardSurface,
                shape = RoundedCornerShape(overviewContainer.outerRadius),
                border = BorderStroke(overviewContainer.borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(overviewIconShape)
                                    .background(goldBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = gold,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "SETTLEMENT OVERVIEW",
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }

                        Surface(
                            color = emeraldBg,
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, emerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "${completedTournaments.size}/${archiveTournaments.size} SETTLED",
                                color = emerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettlementKpiCard(
                            label = "COMPLETED",
                            value = "${completedTournaments.size}",
                            subLabel = "Matches",
                            valueColor = textPrimary,
                            surfaceColor = innerSurface,
                            borderColor = borderColor,
                            mutedColor = textMuted,
                            shape = overviewKpiShape,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementKpiCard(
                            label = "DISBURSED",
                            value = VelorixUtils.formatInrCompact(totalDisbursed),
                            subLabel = "Prize Pool",
                            valueColor = emerald,
                            surfaceColor = innerSurface,
                            borderColor = borderColor,
                            mutedColor = textMuted,
                            shape = overviewKpiShape,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementKpiCard(
                            label = "YOUR WINNINGS",
                            value = VelorixUtils.formatInrCompact(myTotalWinnings),
                            subLabel = "Credited",
                            valueColor = gold,
                            surfaceColor = innerSurface,
                            borderColor = borderColor,
                            mutedColor = textMuted,
                            shape = overviewKpiShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3.3 Search & Filter Container
        item(key = "history_search_and_filters") {
            val searchContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.dp) }
            val searchInputShape = remember(searchContainer) { searchContainer.shape(padding = 14.dp, desiredRadius = 14.dp) }
            Surface(
                color = cardSurface,
                shape = RoundedCornerShape(searchContainer.outerRadius),
                border = BorderStroke(searchContainer.borderWidth, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    // Search Input
                    Surface(
                        color = searchBg,
                        shape = searchInputShape,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Archive",
                                tint = textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search match, #VLX ID, winner IGN, or UTR...",
                                        color = placeholderColor,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(textPrimary),
                                    textStyle = TextStyle(
                                        fontFamily = GffDevanagariFont,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_search_input")
                                )
                            }
                            if (query.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { query = "" }
                                        .testTag("history_clear_search"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear Search",
                                        tint = textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Filter Chips Row
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(filterOptions, key = { it.first }) { (key, label) ->
                            val selected = filterChip == key
                            val bgColor by animateColorAsState(
                                targetValue = if (selected) (if (isDark) Color.White else Color(0xFF0F172A)) else innerSurface,
                                animationSpec = tween(180),
                                label = "history_chip_bg"
                            )
                            val txtColor by animateColorAsState(
                                targetValue = if (selected) (if (isDark) Color(0xFF09090B) else Color.White) else (if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)),
                                animationSpec = tween(180),
                                label = "history_chip_text"
                            )
                            val brdColor by animateColorAsState(
                                targetValue = if (selected) Color.Transparent else btnBorder,
                                animationSpec = tween(180),
                                label = "history_chip_border"
                            )
                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, brdColor),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        filterChip = key
                                    }
                                    .testTag("history_filter_${key.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = txtColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.4 History List & Empty State
        if (filteredArchive.isEmpty()) {
            item(key = "history_empty_card") {
                val hasFilterOrQuery = query.isNotBlank() || filterChip != "ALL"
                VelorixInteractiveEmptyState(
                    variant = VelorixEmptyVariant.SCOREBOARD_ARCHIVE,
                    title = if (hasFilterOrQuery) "No matching tournaments" else "No archived standings yet",
                    subtitle = if (hasFilterOrQuery) {
                        "Try clearing your search or switching the filter above to view all settled matches."
                    } else {
                        "Once matches finish and payouts settle, verified leaderboards archive right here."
                    },
                    accentColor = gold,
                    primaryCtaLabel = if (hasFilterOrQuery) "Reset Filters" else "Sync History",
                    primaryCtaTestTag = "history_reset_filters_button",
                    onPrimaryCtaClick = {
                        VelorixUtils.performTactileTick(view)
                        if (hasFilterOrQuery) {
                            query = ""
                            filterChip = "ALL"
                        } else {
                            onSyncHistory()
                        }
                    }
                )
            }
        } else {
            items(filteredArchive, key = { it.id }) { tournament ->
                SettledMatchCard(
                    tournament = tournament,
                    myParticipant = myParticipations[tournament.id],
                    standings = archiveParticipants[tournament.id].orEmpty(),
                    isLoadingStandings = loadingArchiveIds.contains(tournament.id),
                    onExpandLeaderboard = onLoadArchiveStandings,
                    onOpenDetails = { onSelectTournament(tournament) }
                )
            }
        }
    }
    }
}

@Composable
private fun SettlementKpiCard(
    label: String,
    value: String,
    subLabel: String,
    valueColor: Color,
    surfaceColor: Color,
    borderColor: Color,
    mutedColor: Color,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    modifier: Modifier = Modifier
) {
    Surface(
        color = surfaceColor,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = mutedColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                color = mutedColor,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
