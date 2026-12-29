package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.concentricShape
import kotlin.math.abs

/**
 * Expandable Settled Ledger Drawer anchored to the bottom dock when a match is COMPLETED / SETTLED.
 */
@Composable
fun SettledLedgerBottomDrawer(
    tournament: Tournament,
    participants: List<TournamentParticipant>,
    myParticipant: TournamentParticipant?,
    panelSurface: Color,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var expanded by remember(tournament.id) { mutableStateOf(false) }

    val settledRef = remember(tournament.id) {
        val hex = abs(tournament.id.hashCode()).toString(16).uppercase().padStart(4, '0').take(6)
        "SETTLED-$hex"
    }

    val rankedStandings = remember(participants) {
        participants
            .sortedWith(
                compareBy<TournamentParticipant> { if (it.rank > 0) it.rank else Int.MAX_VALUE }
                    .thenByDescending { it.prizeWon }
                    .thenByDescending { it.kills }
                    .thenBy { it.slotNumber }
            )
            .take(5)
    }

    Surface(
        color = panelSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
            .fillMaxWidth()
            .velorixCardResize()
            .testTag("settled_ledger_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header Row: ✓ WINNINGS DISTRIBUTED + SETTLED-... + Prize Total
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        color = VelorixArenaAccents.Emerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.8.dp, VelorixArenaAccents.Emerald.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = VelorixArenaAccents.Emerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "WINNINGS DISTRIBUTED",
                                fontFamily = InterFont,
                                color = VelorixArenaAccents.Emerald,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }

                    Text(
                        text = settledRef,
                        fontFamily = InterFont,
                        color = Color(0xFF94A3B8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = VelorixUtils.formatVt(tournament.prizePool),
                    fontFamily = OrbitronFont,
                    color = VelorixArenaAccents.Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Expandable Ledger Body
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(concentricShape(outerRadius = 24.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 16.dp))
                        .background(Color(0xFF06080B))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.08f),
                            concentricShape(outerRadius = 24.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 16.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Official Final Standings & Prize Ledger",
                        fontFamily = InterFont,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    if (rankedStandings.isEmpty()) {
                        Text(
                            text = "Ledger verified and closed • Prize pool finalized at ${VelorixUtils.formatVt(tournament.prizePool)}.",
                            fontFamily = InterFont,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    } else {
                        rankedStandings.forEach { p ->
                            val hasRank = p.rank > 0
                            val rankText = if (hasRank) "#${p.rank}" else "—"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (p.rank == 1) VelorixArenaAccents.Gold.copy(alpha = 0.22f)
                                                else Color.White.copy(alpha = 0.08f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = rankText,
                                            fontFamily = OrbitronFont,
                                            color = if (p.rank == 1) VelorixArenaAccents.Gold else Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = p.inGameName.ifBlank { p.username },
                                        fontFamily = InterFont,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${p.kills} Kills • ${VelorixUtils.formatVt(p.prizeWon)}",
                                    fontFamily = OrbitronFont,
                                    color = if (p.prizeWon > 0) VelorixArenaAccents.Emerald else Color(0xFF94A3B8),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Footer Row: Your Result + Toggle Button (VIEW LEDGER / HIDE LEDGER)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Your Result:",
                        fontFamily = InterFont,
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                    Text(
                        text = when {
                            myParticipant != null && myParticipant.rank > 0 ->
                                "Completed (#${myParticipant.rank} • ${VelorixUtils.formatVt(myParticipant.prizeWon)})"
                            else -> "Completed"
                        },
                        fontFamily = InterFont,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            expanded = !expanded
                        }
                        .testTag("toggle_settled_ledger_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (expanded) "HIDE LEDGER" else "VIEW LEDGER",
                            fontFamily = OrbitronFont,
                            color = Color(0xFF09090B),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (expanded) "Hide Ledger" else "View Ledger",
                            tint = Color(0xFF09090B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
