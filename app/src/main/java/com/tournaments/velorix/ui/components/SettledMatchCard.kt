package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.concentricShape
import kotlin.math.abs

private val SettledCardBg = Color(0xFF0B0D10)
private val SettledRowBg = Color(0xFF121419)
private val SettledBadgeBg = Color(0xFF14171D)
private val SettledAccordionTableBg = Color(0xFF07080B)
private val SettledEmerald = Color(0xFF10B981)
private val SettledEmeraldBg = Color(0xFF06281E)
private val SettledGold = Color(0xFFF59E0B)
private val SettledGoldBg = Color(0xFF1F1707)
private val SettledMuted = Color(0xFF71717A)

enum class ArchiveSettlementState(
    val badgeLabel: String,
    val bgColor: Color,
    val borderColor: Color,
    val accentColor: Color
) {
    PAID(
        badgeLabel = "PAYOUT SETTLED • CREDITED",
        bgColor = SettledEmeraldBg,
        borderColor = SettledEmerald.copy(alpha = 0.35f),
        accentColor = SettledEmerald
    ),
    PROCESSING(
        badgeLabel = "PROCESSING PAYOUT",
        bgColor = SettledGoldBg,
        borderColor = SettledGold.copy(alpha = 0.35f),
        accentColor = SettledGold
    ),
    PENDING(
        badgeLabel = "PENDING SETTLEMENT",
        bgColor = SettledBadgeBg,
        borderColor = Color.White.copy(alpha = 0.14f),
        accentColor = Color(0xFFA1A1AA)
    )
}

fun resolveSettlementState(tournament: Tournament): ArchiveSettlementState {
    return when {
        tournament.status.equals("COMPLETED", ignoreCase = true) -> ArchiveSettlementState.PAID
        tournament.status.equals("VERIFICATION", ignoreCase = true) -> ArchiveSettlementState.PROCESSING
        else -> ArchiveSettlementState.PENDING
    }
}

fun tournamentArchiveShortCode(tournamentId: String): String {
    val n = (abs(tournamentId.hashCode()) % 89) + 10
    return "#VLX-$n"
}

fun tournamentSettledRef(tournamentId: String): String {
    val hex = abs(tournamentId.hashCode()).toString(16).uppercase().padStart(6, '0').take(6)
    return "SETTLED-$hex"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettledMatchCard(
    tournament: Tournament,
    myParticipant: TournamentParticipant?,
    standings: List<TournamentParticipant>,
    isLoadingStandings: Boolean,
    onExpandLeaderboard: (String) -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var expanded by remember(tournament.id) { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "settled_leaderboard_chevron"
    )

    val shortCode = remember(tournament.id) { tournamentArchiveShortCode(tournament.id) }
    val settledRef = remember(tournament.id) { tournamentSettledRef(tournament.id) }
    val settlementState = remember(tournament.status) { resolveSettlementState(tournament) }

    val scheduleText = remember(tournament.dateTimeStr, tournament.startTimeMillis) {
        tournament.dateTimeStr.ifBlank {
            if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
            else "Settled Match"
        }
    }

    val sortedStandings = remember(standings) {
        standings.sortedWith(
            compareBy<TournamentParticipant> { if (it.rank > 0) it.rank else Int.MAX_VALUE }
                .thenByDescending { it.prizeWon }
                .thenByDescending { it.kills }
                .thenBy { it.slotNumber }
        )
    }

    val countDisplay = remember(sortedStandings.size, tournament.filledSlots) {
        if (sortedStandings.isNotEmpty()) sortedStandings.size else tournament.filledSlots
    }

    val cardContainer = remember { ConcentricContainer(outerRadius = 20.dp, borderWidth = 1.dp) }
    val cardShape = remember { RoundedCornerShape(20.dp) }
    val innerBadgeShape = remember { cardContainer.shape(padding = 16.dp, desiredRadius = 8.dp) }
    val innerStripShape = remember { cardContainer.shape(padding = 16.dp, desiredRadius = 14.dp) }
    val accordionContainer = remember {
        ConcentricContainer(
            outerRadius = cardContainer.radius(padding = 16.dp, desiredRadius = 14.dp),
            borderWidth = 1.dp
        )
    }
    Surface(
        color = SettledCardBg,
        shape = cardShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        modifier = modifier
            .fillMaxWidth()
            .velorixCardResize()
            .testTag("settled_match_card_${tournament.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Row 1: Badges (#VLX-XX + GAME • FORMAT + • PAYOUT SETTLED • CREDITED)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    color = SettledBadgeBg,
                    shape = innerBadgeShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Text(
                        text = shortCode,
                        fontFamily = GffDevanagariFont,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = SettledBadgeBg,
                    shape = innerBadgeShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Text(
                        text = "${tournament.game.uppercase()} • ${tournament.format.ifBlank { "SOLO" }.uppercase()}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = settlementState.bgColor,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, settlementState.borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(settlementState.accentColor)
                        )
                        Text(
                            text = settlementState.badgeLabel,
                            color = settlementState.accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Row 2: Title & Prize Amount
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clickable(onClick = onOpenDetails),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = tournament.title.ifBlank { "Untitled Match" },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                Text(
                    text = VelorixUtils.formatInrCompact(tournament.prizePool),
                    color = SettledEmerald,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Row 3: Date + Settled Ref + PRIZE POOL caption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = SettledMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "$scheduleText • Ref: ",
                        color = SettledMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = settledRef,
                        fontFamily = GffDevanagariFont,
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                Text(
                    text = "PRIZE POOL",
                    color = SettledMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            // Row 4: Personal Result Strip
            Surface(
                color = SettledRowBg,
                shape = innerStripShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Your Match Finish",
                            tint = SettledGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                myParticipant != null && myParticipant.rank > 0 ->
                                    "Your Finish: Rank #${myParticipant.rank}"
                                myParticipant != null ->
                                    "Your Finish: Participated"
                                else ->
                                    "Official Match Archive"
                            },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val myPrize = myParticipant?.prizeWon ?: 0.0
                    Text(
                        text = VelorixUtils.formatInrCompact(myPrize),
                        color = if (myPrize > 0.0) SettledEmerald else Color(0xFFCBD5E1),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Row 5: Expandable Leaderboard Accordion Header Button
            Surface(
                color = SettledRowBg,
                shape = innerStripShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .minimumInteractiveComponentSize()
                    .clip(innerStripShape)
                    .clickable {
                        VelorixUtils.performTactileTick(view)
                        val nextExpanded = !expanded
                        expanded = nextExpanded
                        if (nextExpanded) {
                            onExpandLeaderboard(tournament.id)
                        }
                    }
                    .testTag("settled_leaderboard_toggle_${tournament.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Leaderboard,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (expanded) {
                                "HIDE FINAL LEADERBOARD & PAYOUTS ($countDisplay)"
                            } else {
                                "VIEW FINAL LEADERBOARD & PAYOUTS ($countDisplay)"
                            },
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse Leaderboard" else "Expand Leaderboard",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            // Expanded Leaderboard Table Body
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(160))
            ) {
                Surface(
                    color = SettledAccordionTableBg,
                    shape = innerStripShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("settled_leaderboard_body_${tournament.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        // Table Column Headers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RANK",
                                color = SettledMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(40.dp)
                            )
                            Text(
                                text = "PLAYER / IGN",
                                color = SettledMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = "KILLS",
                                color = SettledMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(40.dp)
                            )
                            Text(
                                text = "PRIZE",
                                color = SettledMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(54.dp)
                            )
                            Text(
                                text = "STATUS",
                                color = SettledMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(64.dp)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = 1.dp)

                        VelorixSkeletonReveal(
                            isRevealed = !(isLoadingStandings && sortedStandings.isEmpty()),
                            modifier = Modifier.fillMaxWidth(),
                            skeleton = { pulseAlpha ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VelorixThinkingOrb(
                                            state = ThinkingOrbState.SEARCHING,
                                            size = 18.dp,
                                            color = SettledMuted,
                                            accentColor = SettledEmerald
                                        )
                                        Text(
                                            text = "Syncing official standings...",
                                            color = SettledMuted,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    VelorixSkeletonRows(pulseAlpha = pulseAlpha, rowCount = 3)
                                }
                            }
                        ) {
                            if (sortedStandings.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Final standings are syncing...",
                                        color = SettledMuted,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Spacer(Modifier.height(2.dp))
                                    sortedStandings.take(15).forEach { entry ->
                                        val hasRank = entry.rank > 0
                                        val rankLabel = if (hasRank) "#${entry.rank}" else "—"
                                        val rankTint = when (if (hasRank) entry.rank else -1) {
                                            1 -> SettledGold
                                            2 -> Color(0xFFE2E8F0)
                                            3 -> Color(0xFFD97706)
                                            else -> Color(0xFFA1A1AA)
                                        }
                                        val statusLabel = if (entry.prizeWon > 0.0) "CREDITED" else "PLAYED"
                                        val statusTint = if (entry.prizeWon > 0.0) SettledEmerald else SettledMuted

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rankLabel,
                                                color = rankTint,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.width(40.dp)
                                            )
                                            Text(
                                                text = entry.inGameName.ifBlank { entry.username.ifBlank { "Player" } },
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .padding(end = 4.dp)
                                            )
                                            Text(
                                                text = "${entry.kills}",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.width(40.dp)
                                            )
                                            Text(
                                                text = VelorixUtils.formatInrCompact(entry.prizeWon),
                                                color = if (entry.prizeWon > 0.0) SettledEmerald else Color(0xFFA1A1AA),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(54.dp)
                                            )
                                            Text(
                                                text = statusLabel,
                                                color = statusTint,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(64.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.06f),
                            thickness = 1.dp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(accordionContainer.shape(padding = 12.dp, desiredRadius = 10.dp))
                                .clickable(onClick = onOpenDetails)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open Full Match Details",
                                color = Color(0xFF60A5FA),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
