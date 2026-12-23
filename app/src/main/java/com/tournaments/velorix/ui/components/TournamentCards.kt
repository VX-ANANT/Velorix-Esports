@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import com.tournaments.velorix.R
import com.tournaments.velorix.data.BannerItem
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentArtworkResolver
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixCardBorder
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixKyantGreen
import com.tournaments.velorix.ui.theme.VelorixLightBorder
import com.tournaments.velorix.ui.theme.VelorixSurface
import com.tournaments.velorix.ui.theme.VelorixSurfaceElevated
import com.tournaments.velorix.ui.theme.VelorixTextPrimary
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlin.math.abs

@Composable
fun VelorixAnnouncementCard(
    banner: BannerItem,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalVelorixDarkTheme.current
    var appeared by remember(banner.id) { mutableStateOf(false) }
    LaunchedEffect(banner.id) { appeared = true }

    val animProgress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "banner_intro"
    )

    val cardBg = if (isDark) VelorixSurface else Color.White
    val borderColor = if (isDark) VelorixCardBorder else VelorixLightBorder
    val accent = when (banner.actionType.uppercase()) {
        "WARNING", "ALERT" -> VelorixGold
        "URGENT" -> VelorixCrimson
        "WALLET", "SUCCESS" -> VelorixKyantGreen
        else -> VelorixCyan
    }

    val blurDp = ((1f - animProgress) * 4f).dp

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = animProgress
                val sc = 0.90f + 0.10f * animProgress
                scaleX = sc
                scaleY = sc
                translationY = (1f - animProgress) * 24f
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier)
            .testTag("announcement_banner_${banner.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_inbox_notification),
                    contentDescription = "Announcement",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isDark) VelorixTextPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (banner.subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = banner.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) VelorixTextSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_banner_${banner.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) VelorixSurfaceElevated else Color(0xFFF2F4F7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_untitledui_x_close),
                        contentDescription = "Dismiss Banner",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Component A: VeloRix Arena Feed Card
 * - RoundedCornerShape(24.dp), dynamic extracted bgBase background, 1.dp White/10% border
 * - 176.dp Hero with Coil 2.7 banner loading, cover/uncover 4-stop divider gradient,
 *   Top-Left Game + Mode pill, Top-Right Joined/Live/Open pill, Bottom-Left #VLX(-N) + 18.sp title + clock schedule
 * - 3-column stats strip (Gold PRIZE POOL, White PER KILL, Emerald/White ENTRY)
 * - 6.dp emerald progress bar + ✓ JOINED / JOIN NOW pill CTA
 * - Full SharedTransitionLayout sharedBounds + sharedElement anchors for native container morph
 */
@Composable
fun TournamentArenaCard(
    tournament: Tournament,
    isJoined: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = rememberTournamentThemeTokens(tournament)

    val isLive = tournament.status.equals("LIVE", ignoreCase = true) ||
        tournament.status.equals("LIVE_SCRIM", ignoreCase = true) ||
        tournament.roomId.isNotBlank()
    val isCompleted = tournament.status.equals("COMPLETED", ignoreCase = true)
    val shortCode = remember(tournament.id) {
        val n = (abs(tournament.id.hashCode()) % 89) + 10
        "VLX-$n"
    }
    val topMetaBadge = remember(tournament.format, tournament.game, tournament.killBounty, tournament.customRuleBadge) {
        val primaryMode = tournament.format.replace('_', ' ').trim().uppercase()
            .ifBlank { tournament.game.trim().uppercase() }
            .ifBlank { "FREE FIRE INDIA" }
        val secondary = when {
            tournament.killBounty > 0.0 -> "${VelorixUtils.formatVt(tournament.killBounty)} PER KILL"
            tournament.customRuleBadge.isNotBlank() -> tournament.customRuleBadge.trim().uppercase()
            else -> "STANDARD RULES"
        }
        "$primaryMode • $secondary"
    }
    val artworkModel = remember(tournament.bannerUrl) {
        TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
    }
    val scheduleText = remember(tournament.dateTimeStr, tournament.startTimeMillis) {
        tournament.dateTimeStr.ifBlank {
            if (tournament.startTimeMillis > 0L) VelorixUtils.formatDateTime(tournament.startTimeMillis)
            else "Soon"
        }
    }
    val fillRatio = if (tournament.maxSlots > 0) {
        (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val remaining = (tournament.maxSlots - tournament.filledSlots).coerceAtLeast(0)

    val shape = remember { ContinuousCornerShape(24.dp) }
    val pillShape = remember { CircleShape }
    val idBadgeShape = remember { RoundedCornerShape(9.dp) }
    val heroBackdrop = rememberLayerBackdrop()

    val containerSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "card_container_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                },
                clipInOverlayDuringTransition = OverlayClip(shape)
            )
        }
    } else {
        Modifier
    }

    val thumbSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "thumb_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val idPillSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "id_pill_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "title_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    val statsSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                sharedContentState = rememberSharedContentState(key = "stats_${tournament.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 380f)
                }
            )
        }
    } else {
        Modifier
    }

    Surface(
        color = tokens.bgBase,
        shape = shape,
        border = BorderStroke(0.8.dp, tokens.panelBorder),
        modifier = modifier
            .fillMaxWidth()
            .then(containerSharedModifier)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to tokens.bgBase,
                            0.55f to tokens.bgBase,
                            1.00f to tokens.bgDeep
                        )
                    )
                )
        ) {
            // Full-Bleed Artwork Hero with atmospheric bottom fade into dynamic bgBase
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(heroBackdrop)
                        .then(thumbSharedModifier)
                ) {
                    if (artworkModel != null) {
                        CoverPlaceholder(
                            cornerRadius = 0.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        AsyncImage(
                            model = remember(artworkModel) {
                                ImageRequest.Builder(context)
                                    .data(artworkModel)
                                    .allowHardware(false)
                                    .crossfade(true)
                                    .build()
                            },
                            contentDescription = tournament.title,
                            contentScale = ContentScale.Crop,
                            error = painterResource(R.drawable.img_mobile_hero_community),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_mobile_hero_community),
                            contentDescription = tournament.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Smooth multi-stop fade blending the bottom artwork seamlessly into card surface
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Black.copy(alpha = 0.30f),
                                        0.32f to Color.Transparent,
                                        0.58f to tokens.bgBase.copy(alpha = 0.56f),
                                        0.84f to tokens.bgBase.copy(alpha = 0.90f),
                                        1.00f to tokens.bgBase
                                    )
                                )
                            )
                    )
                }

                // Top Row: Frosted Translucent Mode/Kill Pill + Status Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0x5212181E),
                        shape = pillShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = topMetaBadge,
                            fontFamily = InterFont,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.45.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    val statusColor = when {
                        isJoined -> VelorixArenaAccents.Emerald
                        isLive -> VelorixArenaAccents.Emerald
                        isCompleted -> Color(0xFF94A3B8)
                        else -> VelorixArenaAccents.Emerald
                    }
                    val statusLabel = when {
                        isJoined && tournament.roomId.isNotBlank() -> "IN • LIVE"
                        isJoined -> "JOINED"
                        tournament.roomId.isNotBlank() -> "ROOM"
                        isLive -> "LIVE"
                        isCompleted -> "DONE"
                        else -> "OPEN"
                    }

                    Surface(
                        color = if (isJoined) Color(0x88072B1E) else Color(0x5212181E),
                        shape = pillShape,
                        border = BorderStroke(
                            1.dp,
                            if (isJoined) VelorixArenaAccents.Emerald.copy(alpha = 0.48f)
                            else Color.White.copy(alpha = 0.22f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.5.dp)
                                    .velorixAmbientPulse(
                                        enabled = isLive || (isJoined && tournament.roomId.isNotBlank()),
                                        minAlpha = 0.45f,
                                        maxAlpha = 1f,
                                        minScale = 0.90f,
                                        maxScale = 1.24f,
                                        durationMs = 1100
                                    )
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusLabel,
                                fontFamily = InterFont,
                                color = if (isJoined) VelorixArenaAccents.Emerald else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                // Bottom Overlay inside Hero: Palette-Tinted #VLX Badge + Bold Title + Schedule Row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Surface(
                            color = tokens.accentTint.copy(alpha = if (tokens.isLight) 0.90f else 0.62f),
                            shape = idBadgeShape,
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f)),
                            modifier = Modifier.then(idPillSharedModifier)
                        ) {
                            Text(
                                text = "#$shortCode",
                                fontFamily = InterFont,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.25.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
                            )
                        }

                        Text(
                            text = tournament.title,
                            fontFamily = OrbitronFont,
                            color = tokens.textPrimary,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(titleSharedModifier)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$scheduleText • ${tournament.mapType} (${tournament.perspective})",
                            fontFamily = InterFont,
                            color = tokens.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Hairline Divider separating hero from stats
            HorizontalDivider(
                thickness = 0.5.dp,
                color = tokens.dividerColor,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            val goldValueColor = if (tokens.isLight) Color(0xFFB45309) else VelorixArenaAccents.Gold
            val emeraldValueColor = if (tokens.isLight) Color(0xFF059669) else VelorixArenaAccents.Emerald

            // 3-Column Stats Row with Vertical Hairline Dividers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .then(statsSharedModifier),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PRIZE POOL",
                        fontFamily = InterFont,
                        color = tokens.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = VelorixUtils.formatVt(tournament.prizePool),
                        fontFamily = OrbitronFont,
                        color = goldValueColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(30.dp)
                        .background(tokens.dividerColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PER KILL",
                        fontFamily = InterFont,
                        color = tokens.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = VelorixUtils.formatVt(tournament.killBounty),
                        fontFamily = OrbitronFont,
                        color = tokens.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(30.dp)
                        .background(tokens.dividerColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isFree = tournament.entryFee <= 0.0
                    Text(
                        text = "ENTRY",
                        fontFamily = InterFont,
                        color = tokens.textSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = if (isFree) "FREE" else VelorixUtils.formatVt(tournament.entryFee),
                        fontFamily = OrbitronFont,
                        color = if (isFree) emeraldValueColor else tokens.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // Hairline Divider separating stats from footer
            HorizontalDivider(
                thickness = 0.5.dp,
                color = tokens.dividerColor,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            // Bottom Footer: Player Slots + Accent Progress Bar on Left, Big Pill JOIN → CTA on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${tournament.filledSlots}/${tournament.maxSlots} Players",
                            fontFamily = InterFont,
                            color = tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isCompleted -> "Settled"
                                remaining == 0 -> "Full"
                                else -> "$remaining left"
                            },
                            fontFamily = InterFont,
                            color = if (remaining <= 4 && !isCompleted) goldValueColor else tokens.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    var barArmed by remember(tournament.id) { mutableStateOf(false) }
                    LaunchedEffect(tournament.id) { barArmed = true }
                    val animatedFillRatio by animateFloatAsState(
                        targetValue = if (barArmed) fillRatio.coerceAtLeast(0.035f) else 0f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 220f),
                        label = "card_slot_fill_${tournament.id}"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (tokens.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFillRatio)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            tokens.accentTint,
                                            if (tokens.isLight) tokens.accentTint.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                    }
                }

                when {
                    isCompleted -> {
                        Surface(
                            color = tokens.chipBg,
                            shape = pillShape,
                            border = BorderStroke(1.dp, tokens.panelBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = "LEDGER",
                                    fontFamily = OrbitronFont,
                                    color = tokens.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    isJoined -> {
                        Surface(
                            color = emeraldValueColor.copy(alpha = 0.15f),
                            shape = pillShape,
                            border = BorderStroke(1.dp, emeraldValueColor.copy(alpha = 0.50f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = emeraldValueColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "JOINED",
                                    fontFamily = OrbitronFont,
                                    color = emeraldValueColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                    }
                    else -> {
                        val ctaBg = if (tokens.isLight) Color(0xFF0F172A) else Color.White
                        val ctaInk = if (tokens.isLight) Color.White else Color(0xFF09090B)
                        Surface(
                            color = ctaBg,
                            shape = pillShape,
                            modifier = Modifier
                                .height(46.dp)
                                .clip(pillShape)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 22.dp)
                            ) {
                                Text(
                                    text = if (remaining == 0) "Lobby" else "Join",
                                    fontFamily = InterFont,
                                    color = ctaInk,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = ctaInk,
                                    modifier = Modifier.size(16.dp)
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
fun StatusChip(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

/**
 * Native iOS / BitChord peeking artwork card for the Home "Featured" horizontal carousel.
 * Keeps scrim typography always white-on-dark over artwork regardless of app Light/Dark mode.
 */
@Composable
fun FeaturedTournamentPeekCard(
    tournament: Tournament,
    isJoined: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val artworkModel = remember(tournament.bannerUrl) {
        TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
    }
    val shortCode = remember(tournament.id) {
        val n = (abs(tournament.id.hashCode()) % 89) + 10
        "VLX-$n"
    }
    val isLive = tournament.status.equals("LIVE", ignoreCase = true) ||
        tournament.status.equals("LIVE_SCRIM", ignoreCase = true)
    val isCompleted = tournament.status.equals("COMPLETED", ignoreCase = true)
    val remaining = (tournament.maxSlots - tournament.filledSlots).coerceAtLeast(0)
    val badgeText = when {
        isJoined -> "JOINED"
        isLive -> "LIVE"
        isCompleted -> "ENDED"
        remaining == 0 -> "FULL"
        else -> "OPEN"
    }
    val badgeColor = when {
        isJoined -> Color(0xFF30D158)
        isLive -> Color(0xFFFF453A)
        isCompleted || remaining == 0 -> Color(0xFF98989F)
        else -> Color(0xFF0A84FF)
    }
    val feeLabel = if (tournament.entryFee <= 0.0) "Free" else VelorixUtils.formatVt(tournament.entryFee)
    val cardShape = remember { ContinuousCornerShape(22.dp) }

    Box(
        modifier = modifier
            .width(268.dp)
            .height(172.dp)
            .clip(cardShape)
            .background(Color(0xFF1C1C1E))
            .clickable(onClick = onClick)
            .testTag("featured_tournament_card_${tournament.id}")
    ) {
        if (artworkModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkModel)
                    .crossfade(220)
                    .allowHardware(true)
                    .build(),
                contentDescription = tournament.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1C2B4A), Color(0xFF0B111E))
                        )
                    )
            )
        }

        // Clean bottom scrim for crisp artwork contrast (no nested boxes)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.20f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.86f)
                    )
                )
        )

        // Subtle inner hairline to frame edge-to-edge art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), cardShape)
        )

        // Top badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = CircleShape,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                    )
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.44f),
                shape = CircleShape
            ) {
                Text(
                    text = shortCode,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Bottom artwork typography
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = tournament.title,
                color = Color.White,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${VelorixUtils.formatVt(tournament.prizePool)} Prize · $feeLabel Entry · $remaining left",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Borderless compact row modeled after BitChord "Recents" and iOS Settings/Music rows.
 * Square 56.dp art + crisp title + single muted metadata line + compact trailing action pill.
 */
@Composable
fun CompactTournamentRow(
    tournament: Tournament,
    isJoined: Boolean = false,
    showDivider: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalVelorixDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
    val surfaceMuted = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val artBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val blueTint = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val blueText = if (isDark) Color(0xFF409CFF) else Color(0xFF007AFF)
    val greenTint = if (isDark) Color(0xFF30D158) else Color(0xFF248A3D)

    val artworkModel = remember(tournament.bannerUrl) {
        TournamentArtworkResolver.toCoilImageModel(tournament.bannerUrl)
    }
    val remaining = (tournament.maxSlots - tournament.filledSlots).coerceAtLeast(0)
    val isCompleted = tournament.status.equals("COMPLETED", ignoreCase = true)
    val formatLabel = remember(tournament.format, tournament.game) {
        tournament.format.replace('_', ' ').trim()
            .ifBlank { tournament.game.trim() }
            .ifBlank { "Tournament" }
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    }
    val feeLabel = if (tournament.entryFee <= 0.0) "Free" else VelorixUtils.formatVt(tournament.entryFee)
    val metaLine = remember(formatLabel, tournament.prizePool, remaining, isCompleted) {
        if (isCompleted) {
            "$formatLabel · ${VelorixUtils.formatVt(tournament.prizePool)} · Ended"
        } else {
            "$formatLabel · ${VelorixUtils.formatVt(tournament.prizePool)} · $remaining left"
        }
    }
    val artShape = remember { ContinuousCornerShape(13.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(artShape)
                    .background(surfaceMuted)
                    .border(0.5.dp, artBorder, artShape),
                contentAlignment = Alignment.Center
            ) {
                if (artworkModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(artworkModel)
                            .crossfade(180)
                            .allowHardware(true)
                            .build(),
                        contentDescription = tournament.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = tournament.game.take(2).uppercase().ifBlank { "VX" },
                        color = textPrimary.copy(alpha = 0.72f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tournament.title,
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaLine,
                    color = textSecondary,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                isJoined -> {
                    Surface(
                        color = greenTint.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Joined",
                            color = greenTint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                isCompleted -> {
                    Surface(
                        color = surfaceMuted,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Results",
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                remaining == 0 -> {
                    Surface(
                        color = surfaceMuted,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Full",
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        color = blueTint.copy(alpha = if (isDark) 0.16f else 0.12f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = feeLabel,
                            color = blueText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 69.dp),
                thickness = 0.5.dp,
                color = dividerColor
            )
        }
    }
}
