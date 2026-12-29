package com.tournaments.velorix.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.VelorixAmber
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 00:01 - 00:05: Frosted Modal shown when tapping the Home "LIVE CLOUD SYNC / Offline" bar.
 */
@Composable
fun RealtimeSyncActiveModal(
    visible: Boolean,
    isOffline: Boolean,
    lastSyncMillis: Long,
    tournamentsCount: Int,
    onForceRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val tileBg = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF2F2F7)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    val accent = if (isOffline) (if (isDark) VelorixGold else Color(0xFFB45309)) else (if (isDark) Color(0xFF10B981) else Color(0xFF059669))
    val badgeBg = accent.copy(alpha = if (isDark) 0.16f else 0.12f)
    val formattedTime = remember(lastSyncMillis) {
        SimpleDateFormat("hh:mm:ss a, dd MMM", Locale.US).format(Date(lastSyncMillis))
    }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss,
        accentBorderColor = accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("realtime_sync_modal"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isOffline) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = "Offline Mode",
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_cloud_ok),
                        contentDescription = "Realtime Sync Active",
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = if (isOffline) "Offline (Cached Mode)" else "Realtime Sync Active",
                color = textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (isOffline) {
                    "Showing cached arena schedules and balances. Live cloud syncing resumes automatically once your network reconnects."
                } else {
                    "Your tournament slots, wallet balances, and room credentials sync automatically in real time."
                },
                color = textMuted,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            Surface(
                color = tileBg,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                border = BorderStroke(1.dp, tileBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    SyncTelemetryRow(
                        label = "Live Cloud Channel",
                        value = if (isOffline) "Offline" else "Connected",
                        valueColor = accent
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SyncTelemetryRow(
                        label = "Active Interval Sync",
                        value = formattedTime,
                        valueColor = textPrimary
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    SyncTelemetryRow(
                        label = "Match Feed",
                        value = "$tournamentsCount Tournaments Cached",
                        valueColor = if (isDark) VelorixCyan else Color(0xFF0284C7)
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    val artStatus = com.tournaments.velorix.data.TournamentArtworkResolver.lastDiagnosticStatus
                    val artColor = when {
                        artStatus.startsWith("OK") -> if (isDark) Color(0xFF10B981) else Color(0xFF059669)
                        artStatus.contains("401") || artStatus.contains("403") || artStatus.contains("unreachable") ->
                            if (isDark) VelorixGold else Color(0xFFB45309)
                        else -> textMuted
                    }
                    SyncTelemetryRow(
                        label = "Artwork Sync",
                        value = artStatus,
                        valueColor = artColor
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    val skewStatus = com.tournaments.velorix.data.VelorixSkewGuard.lastVersionSkewLabel
                    val skewColor = if (skewStatus.startsWith("Synced")) {
                        if (isDark) Color(0xFF10B981) else Color(0xFF059669)
                    } else {
                        if (isDark) VelorixGold else Color(0xFFB45309)
                    }
                    SyncTelemetryRow(
                        label = "Skew Guard",
                        value = skewStatus,
                        valueColor = skewColor
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textPrimary),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sync_modal_close_button")
                ) {
                    Text("Close", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onForceRefresh()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color.White else Color(0xFF0F172A),
                        contentColor = if (isDark) Color(0xFF09090B) else Color.White
                    ),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("sync_modal_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Force Refresh", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SyncTelemetryRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (LocalVelorixDarkTheme.current) Color(0xFF94A3B8) else Color(0xFF64748B),
            fontSize = 12.5.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * 00:09 - 00:24: Frosted WALLET BALANCE quick-view modal triggered by tapping the top-right VT Pill.
 */
@Composable
fun WalletBalanceQuickModal(
    visible: Boolean,
    profile: UserProfile?,
    onNavigateWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val tileBg = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF2F2F7)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val emerald = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val totalBalance = profile?.totalPlayableVt ?: 0.0
    val deposited = profile?.balance ?: 0.0
    val winnings = profile?.winningBalance ?: 0.0
    val bonus = profile?.bonusBalance ?: 0.0
    val tokens = profile?.tokens ?: 0

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss,
        accentBorderColor = Color(0xFF10B981)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF10B981).copy(alpha = 0.09f)
                        )
                    ),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding)
                )
                .testTag("wallet_quick_balance_modal")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding))
                            .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                            .border(1.dp, emerald.copy(alpha = 0.35f), VelorixModalContainer.shape(padding = VelorixModalContentPadding)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_custom_wallet),
                            contentDescription = "Wallet Balance",
                            tint = emerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "WALLET BALANCE",
                                color = textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                color = emerald.copy(alpha = if (isDark) 0.18f else 0.12f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, emerald.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = "AVAILABLE",
                                    color = emerald,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = VelorixUtils.formatVt(totalBalance),
                            color = textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF181B24) else Color(0xFFE5E5EA))
                            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f), CircleShape)
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                onDismiss()
                            }
                            .testTag("wallet_quick_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close wallet balance",
                            tint = textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = tileBg,
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                        border = BorderStroke(1.dp, tileBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "DEPOSITED",
                                color = textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = VelorixUtils.formatVt(deposited),
                                color = textPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Entry & Matches",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        color = tileBg,
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                        border = BorderStroke(1.dp, tileBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "WINNINGS",
                                color = textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = VelorixUtils.formatVt(winnings),
                                color = emerald,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Withdrawable",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (bonus > 0.0 || tokens > 0) {
                    Surface(
                        color = tileBg,
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                        border = BorderStroke(1.dp, tileBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bonus VT: ${VelorixUtils.formatVt(bonus)}",
                                color = if (isDark) VelorixRoyalBlueBright else Color(0xFF1D4ED8),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$tokens Combat Tokens",
                                color = if (isDark) VelorixGold else Color(0xFFB45309),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onNavigateWallet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E676),
                        contentColor = Color(0xFF041C10)
                    ),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wallet_quick_open_full_button")
                ) {
                    Text(
                        text = "Wallet",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private enum class MissionDirectiveAction {
    CLAIM_DAILY,
    OPEN_MATCHES,
    SHARE_REFERRAL,
    OPEN_WALLET
}

private data class DirectiveMissionSpec(
    val id: String,
    val tag: String,
    val tagColor: Color,
    val rewardTokens: Int,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val action: MissionDirectiveAction,
    val actionLabel: String
)

/**
 * 00:46 - 01:00: MISSIONS DIRECTIVE Frosted Sheet triggered from Home `View All ->`.
 */
@Composable
fun MissionsDirectiveModal(
    visible: Boolean,
    profile: UserProfile?,
    isBusy: Boolean,
    onClaimDailyStreak: () -> Unit,
    onOpenMatches: () -> Unit,
    onOpenWallet: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    var selectedTab by remember(visible) { mutableIntStateOf(0) } // 0 = Daily, 1 = Weekly, 2 = Monthly
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(visible) {
        while (visible) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val istCountdown = remember(nowMillis) {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMins = ((cal.timeInMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
        val hours = diffMins / 60L
        val mins = diffMins % 60L
        "${hours}h ${mins}m"
    }

    val todayKey = remember { VelorixUtils.todayDateKey() }
    val isDailyClaimable = profile?.lastLoginClaimDate != todayKey
    val streakDays = profile?.loginStreak ?: 0
    val matchesPlayed = profile?.matchesPlayed ?: 0
    val totalKills = profile?.totalKills ?: 0
    val totalWins = profile?.totalWins ?: 0
    val referralCount = profile?.referralCount ?: 0
    val tokensBalance = profile?.tokens ?: 0
    val referralCode = profile?.referralCode?.ifBlank {
        profile.id.takeIf { it.isNotBlank() }?.let { VelorixUtils.generateReferralCode(it) } ?: "VRX-SQUAD"
    } ?: "VRX-SQUAD"

    val earnedTodayTokens = remember(isDailyClaimable, matchesPlayed) {
        var sum = 0
        if (!isDailyClaimable) sum += 10
        if (matchesPlayed > 0) sum += 25
        sum.coerceAtMost(100)
    }

    val dailyMissions = remember(isDailyClaimable, matchesPlayed, totalKills, referralCount, tokensBalance) {
        listOf(
            DirectiveMissionSpec(
                id = "d_streak",
                tag = "STREAK",
                tagColor = VelorixAmber,
                rewardTokens = 10,
                title = "Daily Check-In",
                description = "Open Velorix once a day to keep your streak alive and earn bonus tokens.",
                current = 1,
                target = 1,
                action = MissionDirectiveAction.CLAIM_DAILY,
                actionLabel = if (isDailyClaimable) "Claim +10 Tokens" else "Claimed"
            ),
            DirectiveMissionSpec(
                id = "d_deploy",
                tag = "MATCH",
                tagColor = Color(0xFFE25D5D),
                rewardTokens = 25,
                title = "Play a Match",
                description = "Join any tournament lobby today.",
                current = minOf(matchesPlayed, 1),
                target = 1,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "d_kills",
                tag = "SKILL",
                tagColor = Color(0xFFE25D5D),
                rewardTokens = 20,
                title = "First 3 Eliminations",
                description = "Score 3 verified eliminations in official matches.",
                current = minOf(totalKills, 3),
                target = 3,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "d_ref",
                tag = "FRIENDS",
                tagColor = VelorixEmerald,
                rewardTokens = 15,
                title = "Invite a Teammate",
                description = "Share your code $referralCode with your squad.",
                current = minOf(referralCount, 1),
                target = 1,
                action = MissionDirectiveAction.SHARE_REFERRAL,
                actionLabel = "Share Code"
            ),
            DirectiveMissionSpec(
                id = "d_conv",
                tag = "WALLET",
                tagColor = VelorixCyan,
                rewardTokens = 10,
                title = "Convert Tokens",
                description = "Swap 10 tokens for 1 VT bonus balance in your Wallet.",
                current = minOf(tokensBalance / 10, 1),
                target = 1,
                action = MissionDirectiveAction.OPEN_WALLET,
                actionLabel = "Open Wallet"
            )
        )
    }

    val weeklyMissions = remember(matchesPlayed, totalKills, totalWins, referralCount, streakDays) {
        listOf(
            DirectiveMissionSpec(
                id = "w_matches",
                tag = "MATCHES",
                tagColor = VelorixRoyalBlueBright,
                rewardTokens = 40,
                title = "5 Matches This Week",
                description = "Complete 5 tournament matches in any game mode.",
                current = minOf(matchesPlayed, 5),
                target = 5,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "w_kills",
                tag = "SKILL",
                tagColor = Color(0xFFE25D5D),
                rewardTokens = 50,
                title = "15 Eliminations",
                description = "Reach 15 confirmed eliminations across verified matches.",
                current = minOf(totalKills, 15),
                target = 15,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "w_wins",
                tag = "WINS",
                tagColor = VelorixGold,
                rewardTokens = 60,
                title = "2 First-Place Finishes",
                description = "Win 2 matches with a #1 finish.",
                current = minOf(totalWins, 2),
                target = 2,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "w_ref",
                tag = "FRIENDS",
                tagColor = VelorixEmerald,
                rewardTokens = 35,
                title = "Invite 2 Friends",
                description = "Bring 2 teammates onto Velorix with your invite code.",
                current = minOf(referralCount, 2),
                target = 2,
                action = MissionDirectiveAction.SHARE_REFERRAL,
                actionLabel = "Share Code"
            ),
            DirectiveMissionSpec(
                id = "w_streak",
                tag = "STREAK",
                tagColor = VelorixAmber,
                rewardTokens = 30,
                title = "5-Day Streak",
                description = "Check in 5 days in a row.",
                current = minOf(streakDays, 5),
                target = 5,
                action = MissionDirectiveAction.CLAIM_DAILY,
                actionLabel = if (isDailyClaimable) "Check In" else "View"
            )
        )
    }

    val monthlyMissions = remember(matchesPlayed, totalKills, totalWins, referralCount, streakDays) {
        listOf(
            DirectiveMissionSpec(
                id = "m_matches",
                tag = "MATCHES",
                tagColor = VelorixRoyalBlueBright,
                rewardTokens = 100,
                title = "15 Season Matches",
                description = "Complete 15 verified tournament matches.",
                current = minOf(matchesPlayed, 15),
                target = 15,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "m_kills",
                tag = "SKILL",
                tagColor = Color(0xFFE25D5D),
                rewardTokens = 120,
                title = "50 Career Eliminations",
                description = "Reach 50 verified eliminations across your matches.",
                current = minOf(totalKills, 50),
                target = 50,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "m_wins",
                tag = "WINS",
                tagColor = VelorixGold,
                rewardTokens = 150,
                title = "5 Tournament Wins",
                description = "Win 5 official Velorix tournaments.",
                current = minOf(totalWins, 5),
                target = 5,
                action = MissionDirectiveAction.OPEN_MATCHES,
                actionLabel = "Browse Matches"
            ),
            DirectiveMissionSpec(
                id = "m_ref",
                tag = "FRIENDS",
                tagColor = VelorixEmerald,
                rewardTokens = 80,
                title = "Invite 5 Players",
                description = "Refer 5 teammates to join Velorix.",
                current = minOf(referralCount, 5),
                target = 5,
                action = MissionDirectiveAction.SHARE_REFERRAL,
                actionLabel = "Share Code"
            ),
            DirectiveMissionSpec(
                id = "m_streak",
                tag = "STREAK",
                tagColor = VelorixAmber,
                rewardTokens = 75,
                title = "14-Day Streak",
                description = "Check in 14 days in a row.",
                current = minOf(streakDays, 14),
                target = 14,
                action = MissionDirectiveAction.CLAIM_DAILY,
                actionLabel = if (isDailyClaimable) "Check In" else "View"
            )
        )
    }

    val activeList = when (selectedTab) {
        1 -> weeklyMissions
        2 -> monthlyMissions
        else -> dailyMissions
    }

    val resetNote = when (selectedTab) {
        1 -> "Weekly Missions reset every Monday at 12:00 AM IST"
        2 -> "Monthly Missions reset on the 1st of each month at 12:00 AM IST"
        else -> "Daily Missions reset every midnight at 12:00 AM IST (Time left: $istCountdown)"
    }

    val isDark = LocalVelorixDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val tileBg = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF2F2F7)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val trackBg = if (isDark) Color(0xFF1D2028) else Color(0xFFE2E8F0)
    val accentBtnBg = if (isDark) Color.White else Color(0xFF0F172A)
    val accentBtnInk = if (isDark) Color(0xFF09090B) else Color.White
    val emerald = if (isDark) Color(0xFF10B981) else Color(0xFF059669)

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss,
        fillVerticalSheet = true,
        showHandle = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .testTag("missions_directive_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header (matches orig_missions.jpg: dark slate rounded square + white ribbon medal)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding))
                        .background(if (isDark) Color(0xFF1A202C) else Color(0xFFE2E8F0))
                        .border(1.dp, tileBorder, VelorixModalContainer.shape(padding = VelorixModalContentPadding)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = "Missions Directive",
                        tint = textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MISSIONS DIRECTIVE",
                        color = textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = "Daily, Weekly & Monthly Operations",
                        color = textMuted,
                        fontSize = 11.5.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF11141B) else Color(0xFFE5E5EA))
                        .border(1.dp, tileBorder, CircleShape)
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            onDismiss()
                        }
                        .testTag("missions_modal_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close missions",
                        tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Daily Token Cap Limit Card (shield icon + crisp white bar & count)
            Surface(
                color = tileBg,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding),
                border = BorderStroke(1.dp, tileBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_shield_tick),
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "DAILY TOKEN CAP LIMIT",
                                color = textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        VelorixNumberPopIn(
                            text = "$earnedTodayTokens / 100 Tokens",
                            color = textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val capProgress = (earnedTodayTokens / 100f).coerceIn(0.05f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(capProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(accentBtnBg)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp)
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(accentBtnBg.copy(alpha = 0.9f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Streak: ${streakDays.coerceAtLeast(1)} Days",
                                color = Color(0xFFF97316),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Resets in: $istCountdown",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // 3-Tab Pill Switcher
            val tabTrackRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding)
            val tabTrackShape = RoundedCornerShape(tabTrackRadius)
            val tabItemShape = concentricShape(outerRadius = tabTrackRadius, padding = 4.dp, borderWidth = 1.dp)
            Surface(
                color = tileBg,
                shape = tabTrackShape,
                border = BorderStroke(1.dp, tileBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Daily (5)", "Weekly (5)", "Monthly (5)").forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        val bg by animateColorAsState(
                            targetValue = if (selected) accentBtnBg else Color.Transparent,
                            animationSpec = tween(180),
                            label = "mission_tab_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) accentBtnInk else textMuted,
                            animationSpec = tween(180),
                            label = "mission_tab_fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .clip(tabItemShape)
                                .background(bg)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    selectedTab = idx
                                }
                                .testTag("missions_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = fg,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = resetNote,
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )

            // Mission List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeList, key = { it.id }) { spec ->
                    val ratio = (spec.current.toFloat() / spec.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val isClaimedDaily = spec.id == "d_streak" && !isDailyClaimable
                    val isComplete = spec.current >= spec.target

                    val missionCardRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding)
                    val missionBorderWidth = if (spec.action == MissionDirectiveAction.CLAIM_DAILY && isDailyClaimable) 1.2.dp else 1.dp
                    val missionInnerChipShape = concentricShape(
                        outerRadius = missionCardRadius,
                        padding = 14.dp,
                        borderWidth = missionBorderWidth,
                        desiredRadius = 8.dp
                    )
                    val missionActionShape = concentricShape(
                        outerRadius = missionCardRadius,
                        padding = 14.dp,
                        borderWidth = missionBorderWidth,
                        desiredRadius = 12.dp
                    )

                    Surface(
                        color = if (isDark) Color.White.copy(alpha = if (isClaimedDaily || isComplete) 0.055f else 0.03f) else Color(0xFFF2F2F7),
                        shape = RoundedCornerShape(missionCardRadius),
                        border = BorderStroke(
                            width = missionBorderWidth,
                            color = when {
                                spec.action == MissionDirectiveAction.CLAIM_DAILY && isDailyClaimable -> accentBtnBg.copy(alpha = 0.80f)
                                isClaimedDaily || isComplete -> Color(0xFF10B981).copy(alpha = 0.35f)
                                else -> tileBorder
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = if (isDark) Color(0xFF11141B) else Color.White,
                                    shape = missionInnerChipShape,
                                    border = BorderStroke(1.dp, tileBorder)
                                ) {
                                    Text(
                                        text = spec.tag,
                                        color = if (isDark) Color(0xFFD1D5DB) else Color(0xFF334155),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = spec.title,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    color = if (isDark) Color(0xFF0E1D3B) else Color(0xFFEFF6FF),
                                    shape = missionInnerChipShape,
                                    border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "+${spec.rewardTokens} Tokens",
                                        color = Color(0xFF60A5FA),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = spec.description,
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Operational Progress",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "${spec.current}/${spec.target}",
                                        color = textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(trackBg)
                                ) {
                                    if (ratio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(accentBtnBg)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 2.dp)
                                            .size(3.5.dp)
                                            .clip(CircleShape)
                                            .background(accentBtnBg.copy(alpha = 0.85f))
                                    )
                                }
                            }

                            Surface(
                                color = when {
                                    spec.action == MissionDirectiveAction.CLAIM_DAILY && isDailyClaimable -> accentBtnBg
                                    isClaimedDaily -> emerald.copy(alpha = if (isDark) 0.22f else 0.12f)
                                    else -> if (isDark) Color(0xFF080A0E) else Color.White
                                },
                                shape = missionActionShape,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        spec.action == MissionDirectiveAction.CLAIM_DAILY && isDailyClaimable -> accentBtnBg
                                        isClaimedDaily -> emerald.copy(alpha = 0.40f)
                                        else -> tileBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(missionActionShape)
                                    .clickable(enabled = !isBusy && !isClaimedDaily) {
                                        VelorixUtils.performTactileTick(view)
                                        when (spec.action) {
                                            MissionDirectiveAction.CLAIM_DAILY -> {
                                                if (isDailyClaimable) {
                                                    onClaimDailyStreak()
                                                } else {
                                                    onToast("Daily streak already claimed today! Come back tomorrow.")
                                                }
                                            }
                                            MissionDirectiveAction.OPEN_MATCHES -> {
                                                onDismiss()
                                                onOpenMatches()
                                            }
                                            MissionDirectiveAction.SHARE_REFERRAL -> {
                                                VelorixUtils.copyToClipboard(context, "Referral Code", referralCode)
                                                VelorixUtils.shareText(
                                                    context,
                                                    "Join VeloRix Esports",
                                                    "Join me in VeloRix Tournaments! Use my squad referral code: $referralCode"
                                                )
                                                onToast("Referral code $referralCode copied!")
                                            }
                                            MissionDirectiveAction.OPEN_WALLET -> {
                                                onDismiss()
                                                onOpenWallet()
                                            }
                                        }
                                    }
                                    .testTag("mission_action_${spec.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isClaimedDaily) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = spec.actionLabel,
                                        color = when {
                                            spec.action == MissionDirectiveAction.CLAIM_DAILY && isDailyClaimable -> accentBtnInk
                                            isClaimedDaily -> emerald
                                            else -> textPrimary
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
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
}
