package com.tournaments.velorix.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.widthIn
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.data.TeamMember
import com.tournaments.velorix.data.isAdminEmail
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixMagenta
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

data class PrizeBreakdownSlice(
    val label: String,
    val standingLabel: String,
    val amount: Double,
    val color: Color
)

data class ComputedPrizeBreakdown(
    val totalPool: Double,
    val slices: List<PrizeBreakdownSlice>,
    val rank4To10Each: Double
)

fun computePrizeBreakdown(tournament: Tournament): ComputedPrizeBreakdown {
    val total = tournament.prizePool.coerceAtLeast(0.0)
    val r1 = if (tournament.rank1Prize > 0.0) tournament.rank1Prize else (total * 0.50).roundToInt().toDouble()
    val r2 = if (tournament.rank2Prize > 0.0) tournament.rank2Prize else (total * 0.30).roundToInt().toDouble()
    val r3 = if (tournament.rank3Prize > 0.0) tournament.rank3Prize else (total * 0.20).roundToInt().toDouble()
    val r4to10 = if (tournament.rank4To10Prize > 0.0) tournament.rank4To10Prize
    else ((total - r1 - r2 - r3).coerceAtLeast(0.0) / 7.0).roundToInt().toDouble()

    val slices = listOf(
        PrizeBreakdownSlice("1st Place (50%)", "Rank 1 (Winner)", r1, Color(0xFFF59E0B)),
        PrizeBreakdownSlice("2nd Place (30%)", "Rank 2 (Runner-Up)", r2, Color(0xFF10B981)),
        PrizeBreakdownSlice("3rd Place (20%)", "Rank 3 (3rd Place)", r3, Color(0xFF6366F1))
    )
    return ComputedPrizeBreakdown(
        totalPool = total,
        slices = slices,
        rank4To10Each = r4to10
    )
}

/**
 * Animated Custom Canvas Donut Chart matching VeloRix Tournament Details & Prize Pool tabs:
 * 50% Gold (#F59E0B), 30% Emerald (#10B981), 20% Indigo (#6366F1), center total, right legend.
 */
@Composable
fun PrizePoolDonutChartSection(
    breakdown: ComputedPrizeBreakdown,
    modifier: Modifier = Modifier
) {
    var revealed by remember(breakdown.totalPool) { mutableStateOf(false) }
    LaunchedEffect(breakdown.totalPool) { revealed = true }

    val sweepProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "prize_donut_sweep"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prize Pool Breakdown",
                fontFamily = InterFont,
                color = velorixModalInk(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Total ${VelorixUtils.formatVt(breakdown.totalPool)}",
                fontFamily = OrbitronFont,
                color = if (LocalVelorixDarkTheme.current) VelorixArenaAccents.Gold else Color(0xFFB45309),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(134.dp),
                contentAlignment = Alignment.Center
            ) {
                val weights = remember(breakdown) {
                    val raw = breakdown.slices.map { it.amount.coerceAtLeast(0.0) }
                    val sum = raw.sum()
                    if (sum <= 0.0) listOf(0.50f, 0.30f, 0.20f)
                    else raw.map { (it / sum).toFloat().coerceAtLeast(0.08f) }.let { adjusted ->
                        val adjSum = adjusted.sum()
                        adjusted.map { it / adjSum }
                    }
                }

                val donutTrack = velorixModalHairline()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 18.dp.toPx()
                    val inset = strokePx / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = donutTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )

                    val gapDegrees = 5f
                    var startAngle = -90f
                    breakdown.slices.forEachIndexed { idx, slice ->
                        val rawSweep = (weights[idx] * 360f) * sweepProgress
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                        startAngle += rawSweep
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TOTAL",
                        fontFamily = InterFont,
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = VelorixUtils.formatVt(breakdown.totalPool),
                        fontFamily = OrbitronFont,
                        color = velorixModalInk(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                breakdown.slices.forEachIndexed { idx, slice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .velorixStaggeredEntrance(index = idx, staggerStepMs = 55L, slideDp = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Text(
                                text = slice.label,
                                fontFamily = InterFont,
                                color = velorixModalMuted(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = VelorixUtils.formatVt(slice.amount),
                            fontFamily = OrbitronFont,
                            color = velorixModalInk(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating Quick Match Status Card displayed when tapping the top center `● Live • Slot #1` pill.
 */
@Composable
fun QuickMatchStatusPopupCard(
    visible: Boolean,
    tournament: Tournament,
    myParticipant: TournamentParticipant?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLive = tournament.status.equals("LIVE", true) ||
        tournament.status.equals("LIVE_SCRIM", true) ||
        tournament.roomId.isNotBlank()
    val scheduleText = tournament.dateTimeStr.ifBlank {
        if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
        else "Scheduled Soon"
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
        ),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f, animationSpec = tween(150)),
        modifier = modifier
    ) {
        val cardShape = remember { RoundedCornerShape(24.dp) }
        val isDark = LocalVelorixDarkTheme.current
        val popupBg = if (isDark) Color(0xF50C101A) else Color(0xFAFFFFFF)
        val popupBorder = if (isLive) VelorixMint.copy(alpha = 0.42f) else velorixModalBorder()
        val bodyInk = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
        val subInk = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .shadow(28.dp, cardShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(cardShape)
                .background(popupBg)
                .border(1.dp, popupBorder, cardShape)
                .testTag("quick_match_status_popup")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .velorixAmbientPulse(
                                enabled = isLive,
                                minAlpha = 0.45f,
                                maxAlpha = 1f,
                                minScale = 0.9f,
                                maxScale = 1.3f,
                                durationMs = 1100
                            )
                            .clip(CircleShape)
                            .background(if (isLive) VelorixMint else VelorixGold)
                    )
                    Text(
                        text = if (isLive) "Match Live" else "Match Upcoming",
                        color = velorixModalInk(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${tournament.customRuleBadge.ifBlank { "STANDARD RULES" }.uppercase()} • ${tournament.format.uppercase()} • ${tournament.mapType} (${tournament.perspective})",
                    color = subInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = if (myParticipant != null) {
                        "Joined • Slot #${myParticipant.slotNumber}"
                    } else {
                        "${tournament.filledSlots}/${tournament.maxSlots} Slots Filled • Open for registration"
                    },
                    color = if (myParticipant != null) VelorixMint else velorixModalInk(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = subInk,
                        modifier = Modifier.padding(top = 2.dp).size(15.dp)
                    )
                    Text(
                        text = if (tournament.roomId.isNotBlank()) {
                            "Room ID ${tournament.roomId} is live! View & copy credentials in Room Access below."
                        } else {
                            "Match start reached — check Room Access below for live credentials."
                        },
                        color = bodyInk,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = Color(0xFF9EA8C7),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = scheduleText,
                        color = Color(0xFFD0D5DD),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Close",
                        color = velorixModalInk(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(concentricShape(outerRadius = 24.dp, padding = 18.dp, borderWidth = 1.dp, desiredRadius = 10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("close_quick_status_popup")
                    )
                }
            }
        }
    }
}

/**
 * Official Entry Pass BitChord Modal (matching 00:31 of VeloRix screen recording):
 * - Header badge: ● OFFICIAL ENTRY PASS • #VLX (-N) + circular X button
 * - Centered tournament title + game/map/perspective subtitle
 * - High-contrast ZXing QR code with VeloRix crest centered inside
 * - Monospace PASS code, 2x2 details grid, Room Vault unlock status
 * - Bottom Add Calendar & Share Pass actions
 */
@Composable
fun OfficialMatchPassBitChordModal(
    visible: Boolean,
    tournament: Tournament,
    participant: TournamentParticipant?,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val shortCode = remember(tournament.id) { VelorixUtils.tournamentShortCode(tournament.id) }
    val slotNum = participant?.slotNumber ?: 1
    val passCode = "PASS-${shortCode.replace(" ", "")}-SLOT-$slotNum"
    val scheduleText = tournament.dateTimeStr.ifBlank {
        if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
        else "Starting Soon"
    }
    val qrPayload = remember(tournament.id, participant?.userId, slotNum) {
        "VELORIX_PASS|CODE:$passCode|MATCH:${tournament.id}|IGN:${participant?.inGameName.orEmpty()}|UID:${participant?.freeFireId.orEmpty()}|SLOT:$slotNum"
    }
    val qrBitmap = remember(qrPayload) { VelorixUtils.generateQrBitmap(qrPayload, 560) }

    VelorixBitChordModalOverlay(
        visible = visible && participant != null,
        onDismiss = onDismiss
    ) {
        if (participant == null) return@VelorixBitChordModalOverlay

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Pill + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = velorixModalTile(),
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(0.8.dp, velorixModalBorder())
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(VelorixMint)
                        )
                        Text(
                            text = "OFFICIAL ENTRY PASS • $shortCode",
                            color = velorixModalInk(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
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
                        .testTag("close_match_pass_modal")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Pass",
                        tint = velorixModalInk(),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = tournament.title,
                color = velorixModalInk(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${tournament.game} • ${tournament.mapType} • ${tournament.perspective}",
                color = VelorixTextSecondary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            // White QR Card with Centered VeloRix Crest
            val qrOuterRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding, desiredRadius = 22.dp)
            Surface(
                color = velorixModalInk(),
                shape = RoundedCornerShape(qrOuterRadius),
                modifier = Modifier.size(216.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Official Match Pass QR Code",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                    // Center VeloRix Brand Crest inside QR
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(concentricShape(outerRadius = qrOuterRadius, padding = 12.dp, desiredRadius = 10.dp))
                            .background(Color.Black)
                            .border(2.5.dp, Color.White, concentricShape(outerRadius = qrOuterRadius, padding = 12.dp, desiredRadius = 10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.velorix_logo_image),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = passCode,
                color = Color(0xFF6FA8FF),
                fontFamily = OrbitronFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        VelorixUtils.performTactileTick(view)
                        VelorixUtils.copyToClipboard(context, "VeloRix Match Pass", passCode)
                        onToast("Pass code copied!")
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = velorixModalHairline())
            Spacer(Modifier.height(14.dp))

            // 2x2 Pass Telemetry Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PassInfoField(
                    label = "ASSIGNED SLOT",
                    value = "Slot #$slotNum",
                    valueColor = Color(0xFF6FA8FF),
                    alignment = Alignment.Start
                )
                PassInfoField(
                    label = "MATCH TIME",
                    value = scheduleText,
                    valueColor = Color.White,
                    alignment = Alignment.End
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PassInfoField(
                    label = "IN-GAME NAME (IGN)",
                    value = participant.inGameName.ifBlank { participant.username },
                    valueColor = Color.White,
                    alignment = Alignment.Start,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                PassInfoField(
                    label = "CHARACTER UID",
                    value = participant.freeFireId.ifBlank { "N/A" },
                    valueColor = Color.White,
                    alignment = Alignment.End
                )
            }

            // Auto Check-In / NO SHOW Status Pill
            val nowServerMs = remember(visible) { VelorixSkewGuard.nowServerMillis() }
            val isNoShow = tournament.startTimeMillis > 0L && nowServerMs >= tournament.startTimeMillis && participant.noShow
            val statusColor = if (isNoShow) Color(0xFFEF4444) else VelorixMint
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = if (isNoShow) "NO SHOW" else "AUTO CHECKED-IN • READY",
                        color = statusColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Team Name & Teammate Roster (Strictly Duo/Squad ONLY — never on Solo!)
            if (tournament.isTeamMode && (participant.teamName.isNotBlank() || participant.teammates.isNotEmpty())) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = velorixModalTile(),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    border = BorderStroke(0.8.dp, velorixModalBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = VelorixCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = participant.teamName.ifBlank { "Registered Squad" },
                                    color = velorixModalInk(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (participant.paymentMode.equals("FULL_TEAM", true)) "FULL TEAM" else "SOLO SEAT",
                                color = if (participant.paymentMode.equals("FULL_TEAM", true)) VelorixMint else VelorixTextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                        if (participant.teammates.isNotEmpty()) {
                            participant.teammates.forEachIndexed { idx, mate ->
                                Text(
                                    text = "M${idx + 2}: ${mate.ign.ifBlank { "Teammate" }} • UID: ${mate.gameUid.ifBlank { "TBD" }}",
                                    color = VelorixTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Room Credential Unlock Status Callout (with live T-15m countdown)
            val unlocked = tournament.roomId.isNotBlank()
            var liveNowMs by remember(visible, tournament.id) { mutableLongStateOf(VelorixSkewGuard.nowServerMillis()) }
            LaunchedEffect(visible, unlocked, tournament.startTimeMillis) {
                if (visible && !unlocked && tournament.startTimeMillis > 0L) {
                    while (true) {
                        liveNowMs = VelorixSkewGuard.nowServerMillis()
                        delay(1_000L)
                    }
                }
            }
            val revealLeftMs = tournament.millisUntilRoomReveal(liveNowMs)
            val revealCountdown = remember(revealLeftMs) {
                val totalSec = (revealLeftMs / 1000L).coerceAtLeast(0L)
                val h = totalSec / 3600L
                val m = (totalSec % 3600L) / 60L
                val s = totalSec % 60L
                if (h > 0L) String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
                else String.format(Locale.US, "%02d:%02d", m, s)
            }
            Surface(
                color = if (unlocked) VelorixMint.copy(alpha = 0.10f) else velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                border = BorderStroke(
                    1.dp,
                    if (unlocked) VelorixMint.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.09f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.Key else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (unlocked) VelorixMint else Color(0xFFF4B886),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                unlocked -> "ROOM CREDENTIALS LIVE"
                                tournament.startTimeMillis > 0L && revealLeftMs > 0L -> "UNLOCKS IN $revealCountdown (T-15M)"
                                else -> "AWAITING HOST ROOM PUBLISH"
                            },
                            color = if (unlocked) VelorixMint else Color(0xFFF4B886),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    if (unlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ID: ${tournament.roomId}  •  Pass: ${tournament.roomPassword.ifBlank { "OPEN" }}",
                                color = velorixModalInk(),
                                fontFamily = OrbitronFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Copy",
                                color = VelorixCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable {
                                        VelorixUtils.copyToClipboard(
                                            context,
                                            "Room Credentials",
                                            "Room ID: ${tournament.roomId} | Pass: ${tournament.roomPassword}",
                                            sensitive = true
                                        )
                                        onToast("Room credentials copied!")
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (tournament.startTimeMillis > 0L && revealLeftMs > 0L) {
                                "Credentials unlock securely here 15 minutes before the match starts."
                            } else {
                                "T-15m window is open — Room ID & Password appear here as soon as the host publishes."
                            },
                            color = VelorixTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bottom Action Row: Add Calendar + Share Pass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = velorixModalTile(),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp))
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            val ok = VelorixUtils.addMatchToCalendar(
                                context = context,
                                title = tournament.title,
                                description = "VeloRix Official Entry Pass ($passCode) • Slot #$slotNum • IGN: ${participant.inGameName}",
                                location = "${tournament.game} — ${tournament.mapType}",
                                startMillis = tournament.startTimeMillis
                            )
                            if (!ok) onToast("No calendar app found on this device.")
                        }
                        .testTag("match_pass_calendar_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Add to Calendar",
                            tint = velorixModalInk(),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Add Calendar",
                            color = velorixModalInk(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = Color.Transparent,
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp))
                        .background(
                            Brush.horizontalGradient(listOf(VelorixRoyalBlue, VelorixRoyalBlueBright))
                        )
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            VelorixUtils.shareText(
                                context,
                                "VeloRix Match Pass — ${tournament.title}",
                                "I'm locked into ${tournament.title} on VeloRix!\n" +
                                    "Pass: $passCode | Slot #$slotNum\n" +
                                    "Game: ${tournament.game} (${tournament.mapType} • ${tournament.format})\n" +
                                    "Prize Pool: ${VelorixUtils.formatVt(tournament.prizePool)}"
                            )
                        }
                        .testTag("match_pass_share_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Pass",
                            tint = velorixModalInk(),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Share Pass",
                            color = velorixModalInk(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassInfoField(
    label: String,
    value: String,
    valueColor: Color,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = VelorixTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Interactive BitChord Modal for joining a tournament (Slot Picker + IGN/UID + Entry Fee confirmation).
 */
@Composable
fun JoinTournamentBitChordModal(
    visible: Boolean,
    tournament: Tournament,
    profile: UserProfile?,
    takenSlots: Set<Int>,
    initialSlot: Int,
    isBusy: Boolean,
    deviceIntegrity: VelorixUtils.DeviceIntegrityStatus = VelorixUtils.DeviceIntegrityStatus(),
    onConfirmJoin: (
        ign: String,
        gameUid: String,
        slotNumber: Int,
        teamName: String,
        paymentMode: String,
        teammates: List<TeamMember>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val firstOpen = remember(takenSlots, tournament.maxSlots, initialSlot) {
        if (initialSlot !in takenSlots && initialSlot in 1..tournament.maxSlots.coerceAtLeast(1)) initialSlot
        else (1..tournament.maxSlots.coerceAtLeast(1)).firstOrNull { it !in takenSlots } ?: 1
    }

    val isTeamMode = tournament.isTeamMode
    val maxTeammates = (tournament.teamSize - 1).coerceAtLeast(0)

    var selectedSlot by remember(firstOpen, visible) { mutableIntStateOf(firstOpen) }
    var ignInput by remember(profile?.inGameName, visible) {
        mutableStateOf(profile?.inGameName?.ifBlank { profile.username } ?: "")
    }
    var uidInput by remember(profile?.freeFireId, visible) {
        mutableStateOf(profile?.freeFireId ?: "")
    }
    var paymentMode by remember(visible, tournament.id, isTeamMode) {
        mutableStateOf("SOLO_SEAT")
    }
    var teamNameInput by remember(visible, tournament.id) { mutableStateOf("") }
    val teammateIgns = remember(visible, tournament.id, maxTeammates) {
        mutableStateListOf<String>().apply { repeat(maxTeammates) { add("") } }
    }
    val teammateUids = remember(visible, tournament.id, maxTeammates) {
        mutableStateListOf<String>().apply { repeat(maxTeammates) { add("") } }
    }

    val effectivePaymentMode = if (isTeamMode) paymentMode else "SOLO_SEAT"
    val isFullTeam = isTeamMode && effectivePaymentMode == "FULL_TEAM"
    val computedFee = remember(tournament.entryFee, tournament.format, effectivePaymentMode) {
        tournament.computeEntryFee(effectivePaymentMode)
    }
    val maxBonus = remember(tournament.entryFee, tournament.format, effectivePaymentMode) {
        tournament.maxBonusAllowed(effectivePaymentMode)
    }
    val usableBonus = min(profile?.bonusBalance ?: 0.0, maxBonus)
    val nonBonusBalance = (profile?.balance ?: 0.0) + (profile?.winningBalance ?: 0.0)
    val hasEnoughBalance = computedFee <= 0.0 || (nonBonusBalance + usableBonus + 0.001 >= computedFee)
    val cleanedTeammates = if (isFullTeam) {
        (0 until maxTeammates).mapNotNull { idx ->
            val mIgn = teammateIgns.getOrNull(idx)?.trim().orEmpty()
            val mUid = teammateUids.getOrNull(idx)?.trim().orEmpty()
            if (mIgn.isNotEmpty() || mUid.isNotEmpty()) TeamMember(ign = mIgn, gameUid = mUid) else null
        }
    } else emptyList()
    val hasPartialTeammate = isFullTeam && cleanedTeammates.any { it.ign.isBlank() || it.gameUid.isBlank() }
    val teamNameValid = !isFullTeam || teamNameInput.trim().isNotEmpty()

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lock Your Lobby Slot",
                        color = velorixModalInk(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tournament.title,
                        color = VelorixTextSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(velorixModalTile()),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = velorixModalInk(), modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (deviceIntegrity.hasWarnings) {
                DeviceIntegrityWarningBanner(
                    status = deviceIntegrity,
                    compact = true
                )
            }

            // Slot Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Slot",
                    color = velorixModalInk(),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                AnimatedContent(
                    targetState = selectedSlot,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
                    label = "picked_slot_label"
                ) { slotVal ->
                    Text(
                        text = "${tournament.filledSlots}/${tournament.maxSlots} Filled • Picked #$slotVal",
                        color = VelorixCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val totalDisplay = tournament.maxSlots.coerceIn(2, 36)
            val rows = (1..totalDisplay).chunked(6)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 156.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowSlots ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSlots.forEach { slot ->
                            val isTaken = slot in takenSlots
                            val isChosen = selectedSlot == slot && !isTaken
                            val slotPress = remember(slot) { MutableInteractionSource() }
                            val chosenScale by animateFloatAsState(
                                targetValue = if (isChosen) 1.06f else 1f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                                label = "slot_pick_scale_$slot"
                            )
                            val slotBg by animateColorAsState(
                                targetValue = when {
                                    isTaken -> velorixModalTile()
                                    isChosen -> VelorixRoyalBlue
                                    else -> velorixModalTile()
                                },
                                animationSpec = tween(200),
                                label = "slot_pick_bg_$slot"
                            )
                            val slotBorder by animateColorAsState(
                                targetValue = when {
                                    isChosen -> VelorixCyan
                                    isTaken -> velorixModalHairline()
                                    else -> velorixModalBorder()
                                },
                                animationSpec = tween(200),
                                label = "slot_pick_border_$slot"
                            )
                            val slotTextColor by animateColorAsState(
                                targetValue = when {
                                    isTaken -> VelorixTextSecondary.copy(alpha = 0.35f)
                                    isChosen -> Color.White
                                    else -> velorixModalInk()
                                },
                                animationSpec = tween(200),
                                label = "slot_pick_text_$slot"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .graphicsLayer {
                                        scaleX = chosenScale
                                        scaleY = chosenScale
                                    }
                                    .velorixPressSpringScale(slotPress, 0.90f)
                                    .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp))
                                    .background(slotBg)
                                    .border(
                                        if (isChosen) 1.4.dp else 1.dp,
                                        slotBorder,
                                        VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp)
                                    )
                                    .clickable(
                                        enabled = !isTaken,
                                        interactionSource = slotPress,
                                        indication = null
                                    ) {
                                        VelorixUtils.performTactileTick(view)
                                        selectedSlot = slot
                                    }
                                    .testTag("join_slot_cell_$slot"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isTaken) "×" else "#$slot",
                                    color = slotTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        repeat(6 - rowSlots.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // STRICT Duo / Squad Team Payment Options (COMPLETELY HIDDEN on Solo / 1v1!)
            if (isTeamMode) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (tournament.teamSize == 2) "Duo Entry Mode" else "Squad Entry Mode",
                        color = velorixModalInk(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    VelorixSlidingTabs(
                        labels = listOf("Pay for Myself", "Pay for Whole Team"),
                        selectedIndex = if (paymentMode == "FULL_TEAM") 1 else 0,
                        onSelect = { idx ->
                            VelorixUtils.performTactileTick(view)
                            paymentMode = if (idx == 1) "FULL_TEAM" else "SOLO_SEAT"
                        },
                        fillWidth = true,
                        barColor = velorixModalTile(),
                        pillColor = VelorixRoyalBlue,
                        activeTextColor = Color.White,
                        mutedTextColor = VelorixTextSecondary,
                        tabHeight = 36.dp,
                        fontSize = 11.5.sp,
                        testTagPrefix = "join_payment_mode",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (isFullTeam) {
                            "IGL covers all ${tournament.teamSize} seats (${VelorixUtils.formatVt(computedFee)} total)."
                        } else {
                            "Reserve your own seat (${VelorixUtils.formatVt(computedFee)}). Team Name optional."
                        },
                        color = VelorixTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = velorixModalTile(),
                unfocusedContainerColor = velorixModalTile(),
                focusedBorderColor = VelorixRoyalBlueBright,
                unfocusedBorderColor = velorixModalBorder(),
                focusedTextColor = velorixModalInk(),
                unfocusedTextColor = velorixModalInk(),
                focusedLabelColor = VelorixCyan,
                unfocusedLabelColor = VelorixTextSecondary
            )

            OutlinedTextField(
                value = ignInput,
                onValueChange = { ignInput = it.take(40) },
                label = { Text(if (isFullTeam) "Your In-Game Name (IGL IGN)" else "In-Game Name (IGN)") },
                singleLine = true,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_ign_input")
            )

            OutlinedTextField(
                value = uidInput,
                onValueChange = { uidInput = it.take(32) },
                label = { Text(if (isFullTeam) "Your Game UID (IGL)" else "Game UID / Character ID") },
                singleLine = true,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_uid_input")
            )

            if (isTeamMode) {
                OutlinedTextField(
                    value = teamNameInput,
                    onValueChange = { teamNameInput = it.take(60) },
                    label = { Text(if (isFullTeam) "Team Name *" else "Team Name (Optional)") },
                    singleLine = true,
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_team_name_input")
                )

                if (isFullTeam && maxTeammates > 0) {
                    Text(
                        text = if (tournament.teamSize == 2) "Teammate Roster (1 partner)" else "Teammate Roster (up to $maxTeammates partners)",
                        color = velorixModalInk(),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    repeat(maxTeammates) { idx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = teammateIgns.getOrElse(idx) { "" },
                                onValueChange = { if (idx < teammateIgns.size) teammateIgns[idx] = it.take(40) },
                                label = { Text("M${idx + 2} IGN", fontSize = 11.sp) },
                                singleLine = true,
                                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_mate_ign_${idx + 2}")
                            )
                            OutlinedTextField(
                                value = teammateUids.getOrElse(idx) { "" },
                                onValueChange = { if (idx < teammateUids.size) teammateUids[idx] = it.take(32) },
                                label = { Text("M${idx + 2} UID", fontSize = 11.sp) },
                                singleLine = true,
                                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_mate_uid_${idx + 2}")
                            )
                        }
                    }
                    if (hasPartialTeammate) {
                        Text(
                            text = "Enter both IGN and UID for each teammate you add (or leave both blank).",
                            color = Color(0xFFF59E0B),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Wallet Balance Info Strip
            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(1.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "WALLET PLAYABLE BALANCE",
                                color = VelorixTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = VelorixUtils.formatVt(profile?.totalPlayableVt ?: 0.0),
                                color = velorixModalInk(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isFullTeam) "TOTAL TEAM FEE" else "ENTRY FEE",
                                color = VelorixTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (computedFee <= 0.0) "FREE" else VelorixUtils.formatVt(computedFee),
                                color = if (computedFee <= 0.0) VelorixMint else VelorixGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (computedFee > 0.0) {
                        Text(
                            text = "Up to 20% bonus VT (${VelorixUtils.formatVt(maxBonus)}) applies • Auto check-in enabled",
                            color = VelorixTextSecondary,
                            fontSize = 10.5.sp
                        )
                    } else {
                        Text(
                            text = "Free entry • Auto check-in activates immediately on join",
                            color = VelorixMint,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            if (!hasEnoughBalance) {
                Text(
                    text = "Insufficient balance (with 20% bonus VT cap) for ${VelorixUtils.formatVt(computedFee)}. Add funds in Wallet.",
                    color = Color(0xFFEF4444),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = "Free refund available up to 30m before start • Rate limit: 10s.",
                color = VelorixTextSecondary,
                fontSize = 10.5.sp
            )

            val confirmEnabled = !isBusy &&
                ignInput.isNotBlank() &&
                uidInput.isNotBlank() &&
                teamNameValid &&
                !hasPartialTeammate &&
                hasEnoughBalance &&
                tournament.filledSlots < tournament.maxSlots
            val confirmPress = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    VelorixUtils.performSuccessHaptic(view)
                    val safeTeamName = if (isTeamMode) teamNameInput.trim().take(60) else ""
                    val safeTeammates = if (isFullTeam) cleanedTeammates else emptyList()
                    onConfirmJoin(
                        ignInput.trim(),
                        uidInput.trim(),
                        selectedSlot,
                        safeTeamName,
                        effectivePaymentMode,
                        safeTeammates
                    )
                },
                enabled = confirmEnabled,
                interactionSource = confirmPress,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelorixRoyalBlue,
                    contentColor = Color.White
                ),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .velorixPressSpringScale(confirmPress, 0.96f)
                    .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp))
                    .velorixShimmerSweep(
                        enabled = confirmEnabled,
                        sweepColor = Color.White.copy(alpha = 0.24f),
                        durationMs = 2400,
                        pauseMs = 1300
                    )
                    .testTag("confirm_join_tournament_button")
            ) {
                if (isBusy) {
                    VelorixThinkingOrb(
                        state = ThinkingOrbState.WORKING,
                        size = 22.dp,
                        color = Color.White.copy(alpha = 0.82f),
                        accentColor = Color.White
                    )
                } else {
                    AnimatedContent(
                        targetState = selectedSlot to computedFee,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
                        label = "confirm_slot_cta"
                    ) { (slotVal, feeVal) ->
                        Text(
                            text = if (feeVal <= 0.0) {
                                "CONFIRM SLOT #$slotVal • FREE"
                            } else {
                                "CONFIRM SLOT #$slotVal • ${VelorixUtils.formatVt(feeVal)}"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Subtle, non-blocking amber warning banner for VPN / probable emulator / root indicators.
 * Never hard-locks normal phones.
 */
@Composable
fun DeviceIntegrityWarningBanner(
    status: VelorixUtils.DeviceIntegrityStatus,
    compact: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!status.hasWarnings) return
    val isDark = LocalVelorixDarkTheme.current
    val bg = if (isDark) Color(0xFF1E1608) else Color(0xFFFFFBEB)
    val border = if (isDark) Color(0xFFF59E0B).copy(alpha = 0.40f) else Color(0xFFD97706).copy(alpha = 0.35f)
    val accent = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val bodyColor = if (isDark) Color(0xFFE5E7EB) else Color(0xFF451A03)

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_integrity_warning_banner")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 13.dp,
                vertical = if (compact) 9.dp else 11.dp
            ),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Device Security Notice",
                tint = accent,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(if (compact) 16.dp else 18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Fair-Play Security Notice",
                    color = accent,
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                val summary = if (status.warnings.isNotEmpty()) {
                    status.warnings.joinToString(" • ")
                } else {
                    buildList {
                        if (status.isVpnActive) add("Active VPN detected")
                        if (status.isProbableEmulator) add("Emulator environment detected")
                        if (status.isRooted) add("Root indicators detected")
                    }.joinToString(" • ")
                }
                Text(
                    text = "$summary. Disable VPNs or overlays before entering custom rooms to avoid review flags.",
                    color = bodyColor,
                    fontSize = if (compact) 10.5.sp else 11.5.sp,
                    lineHeight = if (compact) 14.5.sp else 16.sp
                )
            }
            if (onDismiss != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("dismiss_device_integrity_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss notice",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/**
 * Confirmation modal for self-leave with exact VT bucket refund breakdown (available up to T-30m).
 */
@Composable
fun LeaveTournamentConfirmModal(
    visible: Boolean,
    tournament: Tournament,
    participant: TournamentParticipant?,
    isBusy: Boolean,
    onConfirmLeave: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val depositRefund = participant?.depositUsed?.coerceAtLeast(0.0) ?: 0.0
    val winningRefund = participant?.winningUsed?.coerceAtLeast(0.0) ?: 0.0
    val bonusRefund = participant?.bonusUsed?.coerceAtLeast(0.0) ?: 0.0
    val trackedSum = depositRefund + winningRefund + bonusRefund
    val totalFee = (participant?.feePaid?.takeIf { it > 0.0 } ?: trackedSum).coerceAtLeast(0.0)
    val fallbackDeposit = if (trackedSum <= 0.0 && totalFee > 0.0) totalFee else depositRefund

    VelorixBitChordModalOverlay(
        visible = visible && participant != null,
        onDismiss = onDismiss
    ) {
        if (participant == null) return@VelorixBitChordModalOverlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_tournament_confirm_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Leave & Refund Slot #${participant.slotNumber}?",
                        color = velorixModalInk(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tournament.title,
                        color = VelorixTextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = velorixModalInk()
                    )
                }
            }

            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(1.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (totalFee <= 0.0) {
                        Text(
                            text = "Free Match — your seat (#${participant.slotNumber}) will be released immediately with 0 VT charged.",
                            color = velorixModalInk(),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    } else {
                        Text(
                            text = "AUTOMATIC VT REFUND BREAKDOWN",
                            color = VelorixMint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Deposit Wallet", color = VelorixTextSecondary, fontSize = 12.5.sp)
                            Text("+${VelorixUtils.formatVt(fallbackDeposit)}", color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Winnings Wallet", color = VelorixTextSecondary, fontSize = 12.5.sp)
                            Text("+${VelorixUtils.formatVt(winningRefund)}", color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bonus Wallet", color = VelorixTextSecondary, fontSize = 12.5.sp)
                            Text("+${VelorixUtils.formatVt(bonusRefund)}", color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(color = velorixModalHairline())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Refunded", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text("+${VelorixUtils.formatVt(totalFee)}", color = VelorixMint, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Text(
                text = "Leaving frees your slot immediately for other players. Rate limit: 10s between join/leave actions.",
                color = VelorixTextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = velorixModalTile(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isBusy, onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Keep Slot", color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onConfirmLeave()
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_leave_tournament_button")
                ) {
                    Text(
                        text = if (isBusy) "Refunding..." else "Leave & Refund",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Component C: VeloRix Player Profile Modal
 * - Darkened blurred backdrop scrim (Color.Black 65%), Dialog 90% width (max 400.dp)
 * - RoundedCornerShape(28.dp), surface #0A0D0E, 1.dp White/8% border, 22.dp padding
 * - Header: @handle + gold #F59E0B verified check + emerald SLOT #N pill + 42.dp circular close
 * - Identity: 84.dp circular avatar with 2.5.dp #38BDF8 Sky Blue ring + Orbitron tnum Matches/Wins/Kills
 * - Tier & Bio: FOUNDER/VERIFIED gold-bordered #1C1608 / #FBBF24 pill + bio text
 * - In-Game Identity Box (#060809): ✨ IN-GAME IDENTITY, IGN + UID (#F59E0B mono) with copy feedback
 */
@Composable
fun PlayerProfilePreviewModal(
    participant: TournamentParticipant?,
    currentUserProfile: UserProfile? = null,
    isCurrentUser: Boolean,
    photoUrl: String?,
    tournament: Tournament? = null,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (participant == null) return

    val context = LocalContext.current
    val view = LocalView.current

    var ignCopied by remember(participant.id) { mutableStateOf(false) }
    var uidCopied by remember(participant.id) { mutableStateOf(false) }

    LaunchedEffect(ignCopied) {
        if (ignCopied) {
            delay(1500L)
            ignCopied = false
        }
    }
    LaunchedEffect(uidCopied) {
        if (uidCopied) {
            delay(1500L)
            uidCopied = false
        }
    }

    val rawUsername = participant.username.ifBlank { participant.inGameName.ifBlank { "player" } }
    val handleText = remember(rawUsername) {
        val clean = rawUsername.trim().lowercase().replace(Regex("\\s+"), "_")
        "@${clean.removePrefix("@")}"
    }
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

    val displayMatches = if (isCurrentUser && currentUserProfile != null) {
        currentUserProfile.matchesPlayed
    } else {
        participant.matchesPlayed
    }
    val displayWins = if (isCurrentUser && currentUserProfile != null) {
        currentUserProfile.totalWins
    } else {
        participant.wins
    }
    val displayKills = if (isCurrentUser && currentUserProfile != null) {
        currentUserProfile.totalKills
    } else {
        participant.kills
    }
    val displayBio = if (isCurrentUser && !currentUserProfile?.bio.isNullOrBlank()) {
        currentUserProfile?.bio.orEmpty()
    } else {
        participant.bio.ifBlank { "Competitive VeloRix arena player • Ready for custom room deployment." }
    }
    val isFounderOrAdmin = isCurrentUser && (
        currentUserProfile?.role.equals("ADMIN", ignoreCase = true) ||
            isAdminEmail(currentUserProfile?.email)
        )
    val tierText = participant.tierLabel.ifBlank {
        if (isFounderOrAdmin) "FOUNDER • REGISTERED_TIER_ID" else "VERIFIED • COMPETITOR_TIER_ID"
    }
    val resolvedAvatar = when {
        isCurrentUser && !photoUrl.isNullOrBlank() -> photoUrl
        participant.avatarUrl.isNotBlank() -> participant.avatarUrl
        else -> null
    }
    val displayIgn = participant.inGameName.ifBlank { participant.username.ifBlank { "Player" } }
    val displayUid = participant.freeFireId.ifBlank { "Not Linked" }

    val isDark = LocalVelorixDarkTheme.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)
    val enterScale = remember { Animatable(0.91f) }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            enterScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 420f))
        }
        enterAlpha.animateTo(1f, tween(240, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur, blurIntensity) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (36 + (38 * blurIntensity)).toInt()
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = radiusPx
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
        val p = enterAlpha.value.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (reduceBlur) 0.74f else 0.36f) * p))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = if (isDark) Color.Black.copy(alpha = if (reduceBlur) 0.96f else 0.91f) else Color(0xFFFDFDFF).copy(alpha = if (reduceBlur) 0.98f else 0.94f),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, velorixModalBorder()),
                shadowElevation = 28.dp,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 400.dp)
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                        alpha = p
                    }
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("player_profile_modal")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header: @handle + gold verified check + emerald SLOT #N pill + 42.dp circular close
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
                                text = handleText,
                                fontFamily = InterFont,
                                color = velorixModalInk(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Verified Player",
                                tint = VelorixArenaAccents.Gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Surface(
                                color = VelorixArenaAccents.Emerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(0.8.dp, VelorixArenaAccents.Emerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "SLOT #${participant.slotNumber}",
                                    fontFamily = OrbitronFont,
                                    color = VelorixArenaAccents.Emerald,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(velorixModalHairline())
                                .border(1.dp, velorixModalBorder(), CircleShape)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    onDismiss()
                                }
                                .testTag("player_profile_close_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Player Profile",
                                tint = velorixModalInk(),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Profile Identity: 84.dp avatar (#38BDF8 2.5.dp ring) + Orbitron tabular stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF15384B), Color(0xFF0E1B24)))
                                )
                                .border(2.5.dp, VelorixArenaAccents.SkyBlue, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!resolvedAvatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = resolvedAvatar,
                                    contentDescription = participant.username,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = initials,
                                    fontFamily = OrbitronFont,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ProfileStatColumn(label = "Matches", value = displayMatches.toString())
                            ProfileStatColumn(label = "Wins", value = displayWins.toString())
                            ProfileStatColumn(label = "Kills", value = displayKills.toString())
                        }
                    }

                    // Tier Pill & Bio
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = velorixModalTile(),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = tierText,
                                fontFamily = OrbitronFont,
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Text(
                            text = displayBio,
                            fontFamily = InterFont,
                            color = velorixModalMuted(),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }

                    val identityCardRadius = VelorixModalContainer.radius(padding = 22.dp, desiredRadius = 18.dp)
                    val identityCardContainer = ConcentricContainer(outerRadius = identityCardRadius, borderWidth = 1.dp)
                    // In-Game Identity Box (#060809)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(identityCardRadius))
                            .background(velorixModalTile())
                            .border(1.dp, velorixModalHairline(), RoundedCornerShape(identityCardRadius))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "✨ IN-GAME IDENTITY",
                            fontFamily = OrbitronFont,
                            color = VelorixArenaAccents.Emerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )

                        // Row 1: IN-GAME NAME (IGN)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "IN-GAME NAME (IGN)",
                                    fontFamily = InterFont,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = displayIgn,
                                    fontFamily = InterFont,
                                    color = velorixModalInk(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(identityCardContainer.shape(padding = 16.dp, desiredRadius = 10.dp))
                                    .background(velorixModalHairline())
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        VelorixUtils.copyToClipboard(context, "In-Game Name", displayIgn)
                                        ignCopied = true
                                        onToast("IGN copied!")
                                    }
                                    .testTag("profile_copy_ign_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (ignCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = "Copy IGN",
                                    tint = if (ignCopied) VelorixArenaAccents.Emerald else Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = velorixModalHairline())

                        // Row 2: IN-GAME UID
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "IN-GAME UID",
                                    fontFamily = InterFont,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = displayUid,
                                    fontFamily = OrbitronFont,
                                    color = VelorixArenaAccents.Gold,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(concentricShape(outerRadius = VelorixModalContainer.radius(22.dp, 18.dp), padding = 16.dp, borderWidth = 1.dp, desiredRadius = 10.dp))
                                    .background(velorixModalHairline())
                                    .clickable(enabled = participant.freeFireId.isNotBlank()) {
                                        VelorixUtils.performTactileTick(view)
                                        VelorixUtils.copyToClipboard(context, "Player UID", participant.freeFireId)
                                        uidCopied = true
                                        onToast("UID ${participant.freeFireId} copied!")
                                    }
                                    .testTag("profile_copy_uid_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uidCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = "Copy UID",
                                    tint = if (uidCopied) VelorixArenaAccents.Emerald else Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    val previewNoShow = tournament != null &&
                        tournament.startTimeMillis > 0L &&
                        VelorixSkewGuard.nowServerMillis() >= tournament.startTimeMillis &&
                        participant.noShow
                    if (previewNoShow) {
                        Surface(
                            color = Color(0xFFEF4444).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFEF4444).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "NO SHOW",
                                color = Color(0xFFEF4444),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (tournament?.isTeamMode == true && (participant.teamName.isNotBlank() || participant.teammates.isNotEmpty())) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(identityCardRadius))
                                .background(velorixModalTile())
                                .border(1.dp, velorixModalHairline(), RoundedCornerShape(identityCardRadius))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = participant.teamName.ifBlank { "Team Roster" },
                                    fontFamily = InterFont,
                                    color = velorixModalInk(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (participant.paymentMode.equals("FULL_TEAM", true)) "FULL TEAM" else "SOLO SEAT",
                                    fontFamily = OrbitronFont,
                                    color = VelorixArenaAccents.Cyan,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            participant.teammates.forEachIndexed { idx, mate ->
                                Text(
                                    text = "M${idx + 2}: ${mate.ign.ifBlank { "Teammate" }} • UID: ${mate.gameUid.ifBlank { "TBD" }}",
                                    fontFamily = InterFont,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontFamily = OrbitronFont,
                color = velorixModalInk(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            fontFamily = InterFont,
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
