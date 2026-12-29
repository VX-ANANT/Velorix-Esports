package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.LobbyChatMessage
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.concentricRadius
import com.tournaments.velorix.ui.theme.concentricShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Component B — Tab 2 (LOBBY CHAT): Upgraded Tactical HUD Obsidian-Glass Module.
 */
@Composable
fun LobbyChatHudCard(
    tournament: Tournament,
    myParticipant: TournamentParticipant?,
    currentUserId: String?,
    participantsCount: Int,
    messages: List<LobbyChatMessage>,
    onSendMessage: (slotNumber: Int, channel: String, text: String) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    isAccountSuspended: Boolean = false
) {
    val view = LocalView.current
    var chatFilter by remember { mutableStateOf("ALL") }
    var chatDraft by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var composerFocused by remember { mutableStateOf(false) }
    var localCooldownLeftSec by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(localCooldownLeftSec) {
        if (localCooldownLeftSec > 0) {
            kotlinx.coroutines.delay(1_000L)
            localCooldownLeftSec -= 1
        }
    }

    // Per-message local interactive quick-reaction toggles ("msgId:🔥" -> reacted)
    val reactedChips = remember { mutableStateMapOf<String, Boolean>() }

    val pulseTransition = rememberInfiniteTransition(label = "hud_online_pulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_live_dot_alpha"
    )

    val channels = remember {
        listOf(
            "ALL" to "All",
            "SQUAD" to "Squad",
            "TACTICAL" to "Tactical",
            "PINNED" to "Pinned"
        )
    }

    val filteredMessages = remember(messages, chatFilter, searchQuery) {
        messages.filter { msg ->
            val channelOk = when (chatFilter) {
                "ALL" -> true
                "PINNED" -> msg.isPinned || msg.channel.equals("PINNED", ignoreCase = true) || msg.isSystemBot
                else -> msg.channel.equals(chatFilter, ignoreCase = true)
            }
            val searchOk = searchQuery.isBlank() ||
                msg.text.contains(searchQuery, ignoreCase = true) ||
                msg.inGameName.contains(searchQuery, ignoreCase = true) ||
                msg.username.contains(searchQuery, ignoreCase = true)
            channelOk && searchOk
        }
    }

    val showBotCard = (chatFilter == "ALL" || chatFilter == "PINNED") &&
        (searchQuery.isBlank() || "velorix lobby bot room id rules".contains(searchQuery, ignoreCase = true))

    val outerContainer = remember { ConcentricContainer(outerRadius = 24.dp, borderWidth = 1.dp) }
    val outerShape = remember { RoundedCornerShape(24.dp) }
    val innerControlShape = remember { outerContainer.shape(padding = 16.dp, desiredRadius = 14.dp) }
    val innerFeedRadius = remember { outerContainer.radius(padding = 16.dp, desiredRadius = 20.dp) }
    val innerFeedShape = remember { RoundedCornerShape(innerFeedRadius) }
    val innerComposerShape = remember { outerContainer.shape(padding = 16.dp, desiredRadius = 18.dp) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(Color(0xEB070D10))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF06B6D4).copy(alpha = 0.08f),
                        Color(0xFF10B981).copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(40f, 40f),
                    radius = 650f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), outerShape)
            .padding(16.dp)
            .testTag("lobby_chat_hud_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(innerControlShape)
                            .background(Color(0xFF0E1B20))
                            .border(
                                1.dp,
                                Color(0xFF06B6D4).copy(alpha = 0.35f),
                                innerControlShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_untitledui_message_chat_circle),
                            contentDescription = "Lobby Chat HUD",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MATCH LOBBY CHAT",
                                fontFamily = OrbitronFont,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = VelorixArenaAccents.Emerald.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(0.8.dp, VelorixArenaAccents.Emerald.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(VelorixArenaAccents.Emerald.copy(alpha = liveDotAlpha))
                                    )
                                    Text(
                                        text = "${participantsCount.coerceAtLeast(1)} Online",
                                        fontFamily = InterFont,
                                        color = VelorixArenaAccents.Emerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (myParticipant != null) {
                                "Chat Unlocked • Slot #${myParticipant.slotNumber}"
                            } else {
                                "Live Match Feed • Join to tag Slot"
                            },
                            fontFamily = InterFont,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                }

                // Expandable Search Button (48.dp touch target around 38.dp visual)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (searchExpanded) Color(0xFF0E1B20) else Color.White.copy(alpha = 0.06f))
                        .border(
                            1.dp,
                            if (searchExpanded) Color(0xFF06B6D4).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                            CircleShape
                        )
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        }
                        .testTag("lobby_chat_search_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (searchExpanded) "Close chat search" else "Search lobby chat",
                        tint = if (searchExpanded) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expandable Search Input
            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerControlShape)
                        .background(Color(0xFF081215))
                        .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.35f), innerControlShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Filter by player, slot, or keyword...",
                                fontFamily = InterFont,
                                color = Color(0xFF64748B),
                                fontSize = 12.5.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = InterFont,
                                color = Color.White,
                                fontSize = 12.5.sp
                            ),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lobby_chat_search_input")
                        )
                    }
                }
            }

            // Channel Filter Row: All | Squad | Tactical | Pinned
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                channels.forEach { (key, label) ->
                    val selected = chatFilter == key
                    val bg by animateColorAsState(
                        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.06f),
                        animationSpec = tween(180),
                        label = "chat_pill_bg_$key"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Color(0xFF09090B) else Color(0xFF94A3B8),
                        animationSpec = tween(180),
                        label = "chat_pill_fg_$key"
                    )
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.White else Color.White.copy(alpha = 0.10f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                chatFilter = key
                            }
                            .testTag("chat_filter_${key.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontFamily = InterFont,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.5.dp)
                        )
                    }
                }
            }

            // Inner Scrollable Feed Box (#05090B 85%)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(innerFeedShape)
                    .background(Color(0xD905090B))
                    .border(1.dp, Color.White.copy(alpha = 0.06f), innerFeedShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hairline-Flanked "Today" Divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color.White.copy(alpha = 0.08f)
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "Today",
                            fontFamily = InterFont,
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color.White.copy(alpha = 0.08f)
                    )
                }

                // Official VeloRix Lobby Bot Announcement Card (Pinned in All / Pinned)
                if (showBotCard) {
                    VeloRixLobbyBotCard(
                        tournament = tournament,
                        participantCount = participantsCount,
                        outerFeedRadius = innerFeedRadius
                    )
                }

                if (filteredMessages.isEmpty() && !showBotCard) {
                    VelorixInteractiveEmptyState(
                        variant = VelorixEmptyVariant.LOBBY_CHAT,
                        title = "No messages in ${chatFilter.lowercase().replaceFirstChar { it.uppercase() }} yet",
                        subtitle = "Coordinate drop zones, tag @squadmates, or post a tactical callout.",
                        compact = true,
                        showContainer = false
                    )
                } else {
                    filteredMessages.forEach { msg ->
                        val isMine = msg.userId == currentUserId && currentUserId != null
                        val fireKey = "${msg.id}_fire"
                        val targetKey = "${msg.id}_target"
                        HudPlayerMessageBubble(
                            message = msg,
                            isMine = isMine,
                            outerFeedRadius = innerFeedRadius,
                            fireReacted = reactedChips[fireKey] == true,
                            targetReacted = reactedChips[targetKey] == true,
                            onToggleFire = {
                                VelorixUtils.performTactileTick(view)
                                reactedChips[fireKey] = !(reactedChips[fireKey] ?: false)
                            },
                            onToggleTarget = {
                                VelorixUtils.performTactileTick(view)
                                reactedChips[targetKey] = !(reactedChips[targetKey] ?: false)
                            }
                        )
                    }
                }
            }

            // Composer Dock: Channel Micro-Bar + 0/280 Monospace Counter + Focus-Glowing Box + 40.dp Gradient Send Button
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val activeChannelLabel = when (chatFilter) {
                    "SQUAD" -> "#Squad"
                    "TACTICAL" -> "#Tactical"
                    "PINNED" -> "#Pinned"
                    else -> "#All"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Channel: $activeChannelLabel",
                        fontFamily = InterFont,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${chatDraft.length}/280",
                        fontFamily = InterFont,
                        color = if (chatDraft.length >= 260) VelorixArenaAccents.Gold else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val composerBorder by animateColorAsState(
                    targetValue = if (composerFocused) {
                        Color(0xFF06B6D4).copy(alpha = 0.55f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    },
                    animationSpec = tween(180),
                    label = "composer_border_glow"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerComposerShape)
                        .background(Color(0xFF081215))
                        .border(1.dp, composerBorder, innerComposerShape)
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (chatDraft.isEmpty()) {
                            Text(
                                text = "Send tactical callout or @mention...",
                                fontFamily = InterFont,
                                color = Color(0xFF64748B),
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it.take(280) },
                            singleLine = false,
                            maxLines = 3,
                            textStyle = TextStyle(
                                fontFamily = InterFont,
                                color = Color.White,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            cursorBrush = SolidColor(Color(0xFF10B981)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { composerFocused = it.isFocused }
                                .testTag("lobby_chat_input")
                        )
                    }

                    val canSend = chatDraft.isNotBlank() && localCooldownLeftSec == 0 && !isAccountSuspended && myParticipant != null
                    val sendBrush = if (canSend) {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF10B981), Color(0xFF06B6D4))
                        )
                    } else {
                        SolidColor(Color.White.copy(alpha = 0.08f))
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(sendBrush)
                            .clickable(enabled = canSend) {
                                val clean = chatDraft.trim()
                                if (clean.isNotEmpty()) {
                                    VelorixUtils.performTactileTick(view)
                                    val channelToSend = if (chatFilter == "PINNED") "ALL" else chatFilter
                                    onSendMessage(myParticipant?.slotNumber ?: 0, channelToSend, clean)
                                    chatDraft = ""
                                    localCooldownLeftSec = 5
                                }
                            }
                            .testTag("lobby_chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (localCooldownLeftSec > 0) {
                            Text(
                                text = "${localCooldownLeftSec}s",
                                fontFamily = OrbitronFont,
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Lobby Message",
                                tint = if (canSend) Color(0xFF05090B) else Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                val helperNote = when {
                    !errorMessage.isNullOrBlank() -> errorMessage
                    isAccountSuspended -> "Chat is disabled while your account is suspended."
                    myParticipant == null -> "Join this match to send lobby messages."
                    localCooldownLeftSec > 0 -> "Slow mode active — wait ${localCooldownLeftSec}s before sending again."
                    else -> null
                }
                if (helperNote != null) {
                    Text(
                        text = helperNote,
                        fontFamily = InterFont,
                        color = if (!errorMessage.isNullOrBlank() || isAccountSuspended) Color(0xFFF59E0B) else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .testTag("lobby_chat_cooldown_note")
                    )
                }
            }
        }
    }
}

@Composable
private fun VeloRixLobbyBotCard(
    tournament: Tournament,
    participantCount: Int,
    outerFeedRadius: androidx.compose.ui.unit.Dp = 20.dp
) {
    val unlocked = tournament.roomId.isNotBlank()
    val botCardShape = concentricShape(
        outerRadius = outerFeedRadius,
        padding = 14.dp,
        borderWidth = 1.dp,
        desiredRadius = 14.dp
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(botCardShape)
            .background(Color(0xFF0B1519))
            .border(1.dp, Color(0xFF06B6D4).copy(alpha = 0.25f), botCardShape)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF06B6D4), Color(0xFF10B981))
                    )
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                    Text(
                        text = "VeloRix Lobby Bot",
                        fontFamily = OrbitronFont,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = Color(0xFF06B6D4).copy(alpha = 0.20f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "BOT",
                            fontFamily = InterFont,
                            color = Color(0xFF38BDF8),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "PINNED",
                        fontFamily = InterFont,
                        color = Color(0xFF10B981),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = if (unlocked) {
                    "Room credentials are LIVE in your Match Pass! Auto check-in is active — drop into ${tournament.mapType} (${tournament.format})."
                } else {
                    "$participantCount contenders synced in ${tournament.title}. Custom Room ID & Pass unlock T-15 mins prior to start — no emulators, VPNs, or cross-teaming."
                },
                fontFamily = InterFont,
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun HudPlayerMessageBubble(
    message: LobbyChatMessage,
    isMine: Boolean,
    outerFeedRadius: androidx.compose.ui.unit.Dp = 20.dp,
    fireReacted: Boolean,
    targetReacted: Boolean,
    onToggleFire: () -> Unit,
    onToggleTarget: () -> Unit
) {
    val timeText = remember(message.createdAt) {
        val ms = message.createdAt?.toDate()?.time
        if (ms == null || ms <= 0L) "Just now"
        else SimpleDateFormat("hh:mm a", Locale.US).format(Date(ms))
    }

    val bubbleCorner = concentricRadius(
        outerRadius = outerFeedRadius,
        padding = 14.dp,
        borderWidth = 1.dp,
        desiredRadius = 16.dp
    )
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = bubbleCorner, topEnd = bubbleCorner, bottomStart = bubbleCorner, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = bubbleCorner, topEnd = bubbleCorner, bottomStart = 4.dp, bottomEnd = bubbleCorner)
    }

    val styledText = remember(message.text) {
        buildAnnotatedString {
            val words = message.text.split(" ")
            words.forEachIndexed { index, word ->
                if (word.startsWith("@") && word.length > 1) {
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(word)
                    }
                } else {
                    append(word)
                }
                if (index < words.lastIndex) append(" ")
            }
        }
    }

    Surface(
        color = if (isMine) Color(0xFF0E2126) else Color(0xFF0C1216),
        shape = bubbleShape,
        border = BorderStroke(
            1.dp,
            if (isMine) Color(0xFF06B6D4).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    if (message.slotNumber > 0) {
                        Surface(
                            color = VelorixArenaAccents.Emerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, VelorixArenaAccents.Emerald.copy(alpha = 0.42f))
                        ) {
                            Text(
                                text = "[#${message.slotNumber}]",
                                fontFamily = OrbitronFont,
                                color = VelorixArenaAccents.Emerald,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = message.inGameName.ifBlank { message.username },
                        fontFamily = InterFont,
                        color = if (isMine) Color(0xFF38BDF8) else Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!message.channel.equals("ALL", ignoreCase = true)) {
                        Text(
                            text = "#${message.channel.lowercase()}",
                            fontFamily = InterFont,
                            color = VelorixArenaAccents.Gold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = timeText,
                    fontFamily = InterFont,
                    color = Color(0xFF64748B),
                    fontSize = 10.sp
                )
            }

            Text(
                text = styledText,
                fontFamily = InterFont,
                color = Color(0xFFE2E8F0),
                fontSize = 13.sp,
                lineHeight = 18.5.sp
            )

            // Quick-React Chips (🔥 | 🎯)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickReactChip(
                    emoji = "🔥",
                    count = if (fireReacted) 2 else 1,
                    selected = fireReacted,
                    onClick = onToggleFire
                )
                QuickReactChip(
                    emoji = "🎯",
                    count = if (targetReacted) 1 else 0,
                    selected = targetReacted,
                    onClick = onToggleTarget
                )
            }
        }
    }
}

@Composable
private fun QuickReactChip(
    emoji: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0xFF10B981).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(
            0.8.dp,
            if (selected) Color(0xFF10B981).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 11.sp)
            if (count > 0) {
                Text(
                    text = count.toString(),
                    fontFamily = OrbitronFont,
                    color = if (selected) Color(0xFF10B981) else Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
