package com.tournaments.velorix.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.LeaderboardEntry
import com.tournaments.velorix.data.LeaderboardSort
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixTextSecondary

private val LeaderGold = Color(0xFFF5B82E)
private val LeaderSilver = Color(0xFFCBD5E1)
private val LeaderBronze = Color(0xFFD97706)
private val LeaderEmerald = Color(0xFF10B981)

/**
 * Read-only, PII-free Arena Leaderboard sheet.
 * Displays strictly sanitized public stats (`username`/`inGameName`, rank medal, matches, wins, kills, earnings).
 */
@Composable
fun LeaderboardSheet(
    visible: Boolean,
    entries: List<LeaderboardEntry>,
    selectedSort: LeaderboardSort,
    onSelectSort: (LeaderboardSort) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val sorts = remember { LeaderboardSort.entries }

    val sortedEntries = remember(entries, selectedSort) {
        when (selectedSort) {
            LeaderboardSort.EARNINGS -> entries.sortedWith(
                compareByDescending<LeaderboardEntry> { it.earnings }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.kills }
            )
            LeaderboardSort.WINS -> entries.sortedWith(
                compareByDescending<LeaderboardEntry> { it.wins }
                    .thenByDescending { it.earnings }
                    .thenByDescending { it.kills }
            )
            LeaderboardSort.KILLS -> entries.sortedWith(
                compareByDescending<LeaderboardEntry> { it.kills }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.earnings }
            )
        }
    }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss,
        fillVerticalSheet = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 640.dp)
                .testTag("leaderboard_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LeaderGold.copy(alpha = 0.16f))
                            .border(1.dp, LeaderGold.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Leaderboard",
                            tint = LeaderGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Arena Leaderboard",
                            fontFamily = InterFont,
                            color = velorixModalInk(),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Public standings • Read-only verified stats",
                            fontFamily = InterFont,
                            color = VelorixTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(velorixModalTile())
                        .border(0.8.dp, velorixModalBorder(), CircleShape)
                        .testTag("close_leaderboard_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Leaderboard",
                        tint = velorixModalInk(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Sort Tabs: Earnings / Wins / Kills
            VelorixSlidingTabs(
                labels = sorts.map { it.label },
                selectedIndex = sorts.indexOf(selectedSort).coerceAtLeast(0),
                onSelect = { idx ->
                    VelorixUtils.performTactileTick(view)
                    onSelectSort(sorts[idx])
                },
                fillWidth = true,
                barColor = velorixModalTile(),
                pillColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                activeTextColor = velorixModalInk(),
                mutedTextColor = VelorixTextSecondary,
                tabHeight = 36.dp,
                fontSize = 12.sp,
                testTagPrefix = "leaderboard_sort_tab",
                modifier = Modifier.fillMaxWidth()
            )

            // Column Header
            if (sortedEntries.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RANK",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(42.dp)
                    )
                    Text(
                        text = "PLAYER",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "WINS",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(44.dp)
                    )
                    Text(
                        text = "KILLS",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(46.dp)
                    )
                    Text(
                        text = "EARNED",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(72.dp)
                    )
                }
                HorizontalDivider(color = velorixModalHairline(), thickness = 0.5.dp)
            }

            if (sortedEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 36.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(velorixModalTile())
                                .border(0.8.dp, velorixModalBorder(), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = VelorixTextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "Standings populate after the first finalized match",
                            fontFamily = InterFont,
                            color = velorixModalInk(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Top competitors ranked by verified earnings, wins, and eliminations appear here automatically.",
                            fontFamily = InterFont,
                            color = VelorixTextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = sortedEntries,
                        key = { idx, item -> item.userId.ifBlank { item.id.ifBlank { "lb_$idx" } } },
                        contentType = { _, _ -> "leaderboard_row" }
                    ) { index, entry ->
                        val rank = index + 1
                        val medalColor = when (rank) {
                            1 -> LeaderGold
                            2 -> if (isDark) LeaderSilver else Color(0xFF475569)
                            3 -> LeaderBronze
                            else -> VelorixTextSecondary
                        }
                        val displayName = entry.inGameName.ifBlank { entry.username.ifBlank { "Competitor" } }
                        val secondaryHandle = entry.username.takeIf { it.isNotBlank() && !it.equals(displayName, ignoreCase = true) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (rank <= 3) medalColor.copy(alpha = if (isDark) 0.08f else 0.09f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(36.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (rank <= 3) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(medalColor.copy(alpha = 0.20f))
                                            .border(0.8.dp, medalColor.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$rank",
                                            fontFamily = OrbitronFont,
                                            color = medalColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "#$rank",
                                        style = TextStyle(
                                            fontFamily = OrbitronFont,
                                            color = VelorixTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(start = 2.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontFamily = InterFont,
                                    color = velorixModalInk(),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = buildString {
                                    if (secondaryHandle != null) {
                                        append("@$secondaryHandle")
                                        append(" • ")
                                    }
                                    append("${entry.matches} matches")
                                }
                                Text(
                                    text = meta,
                                    fontFamily = InterFont,
                                    color = VelorixTextSecondary,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = "${entry.wins}",
                                style = TextStyle(
                                    fontFamily = OrbitronFont,
                                    color = if (selectedSort == LeaderboardSort.WINS) LeaderGold else velorixModalInk(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(44.dp)
                            )

                            Text(
                                text = "${entry.kills}",
                                style = TextStyle(
                                    fontFamily = OrbitronFont,
                                    color = if (selectedSort == LeaderboardSort.KILLS) Color(0xFF38BDF8) else velorixModalInk(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(46.dp)
                            )

                            Text(
                                text = VelorixUtils.formatVt(entry.earnings),
                                style = TextStyle(
                                    fontFamily = OrbitronFont,
                                    color = if (selectedSort == LeaderboardSort.EARNINGS) LeaderEmerald else velorixModalInk(),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                modifier = Modifier.width(72.dp)
                            )
                        }

                        if (index < sortedEntries.lastIndex) {
                            HorizontalDivider(
                                color = velorixModalHairline(),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 48.dp)
                            )
                        }
                    }
                }
            }

            // Subtle Footer Note
            Surface(
                color = velorixModalTile(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.6.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Top 50 players • Updated when matches settle",
                        fontFamily = InterFont,
                        color = VelorixTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
