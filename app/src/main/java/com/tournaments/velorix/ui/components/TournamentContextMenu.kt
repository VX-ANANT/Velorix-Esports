package com.tournaments.velorix.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.VelorixUtils
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.launch

/**
 * Exact 1:1 BitChord In-Tournament Action Popup replica:
 * Combines `HeldContextMenu.kt` + `IosMenu.kt` + `SongActionsMenu.kt` + `ContinuousCornerShape.kt`.
 *
 * - Width: `fillMaxWidth(0.72f)`, max `290.dp`, anchored top-right beneath top chrome
 * - Shape: `ContinuousCornerShape(28.dp)`
 * - Surface: translucent tinted glass (`bgBase.copy(alpha = 0.62f)` with live local Haze blur)
 *   or solid `#16161A` when `Reduce dynamic blur` / `Disable blend effects` is ON
 * - Top 3-Icon Quick Action Row: Save Match | Check-In | Share
 * - Grouped 48.dp rows with subtle full-width dividers & spring scale/alpha physics.
 */
@Composable
fun TournamentContextMenu(
    visible: Boolean,
    tournament: Tournament,
    bgBase: Color,
    isSaved: Boolean,
    alreadyJoined: Boolean,
    isCheckedIn: Boolean,
    alertArmed: Boolean,
    shortCode: String,
    localHazeState: HazeState? = null,
    onDismiss: () -> Unit,
    onToggleSave: () -> Unit,
    onCheckInOrJoin: () -> Unit,
    onShare: () -> Unit,
    onPrimaryLobbyAction: () -> Unit,
    onToggleAlert: () -> Unit,
    onCopyCode: () -> Unit,
    onRoomAction: () -> Unit,
    onInviteSquad: () -> Unit,
    onOpenLobbyChat: () -> Unit,
    onOpenPrizePool: () -> Unit,
    onOpenRules: () -> Unit,
    onAddToCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlend = LocalVelorixDisableBlendEffects.current

    var keepMounted by remember { mutableStateOf(visible) }
    val scale = remember { Animatable(if (visible) 1f else 0.88f) }
    val alpha = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible, reduceMotion) {
        if (reduceMotion) {
            keepMounted = visible
            scale.snapTo(if (visible) 1f else 0.88f)
            alpha.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        val menuSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 420f)
        if (visible) {
            keepMounted = true
            launch { scale.animateTo(1f, menuSpring) }
            alpha.animateTo(1f, menuSpring)
        } else if (keepMounted) {
            launch { scale.animateTo(0.88f, menuSpring) }
            alpha.animateTo(0f, menuSpring)
            keepMounted = false
        }
    }

    if (!keepMounted) return

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val p = alpha.value.coerceIn(0f, 1f)
    val menuShape = remember {
        ContinuousCornerShape(
            topStart = CornerSize(28.dp),
            topEnd = CornerSize(28.dp),
            bottomEnd = CornerSize(28.dp),
            bottomStart = CornerSize(28.dp)
        )
    }

    val solidFallback = reduceBlur || disableBlend
    val baseSurfaceColor = if (solidFallback) Color(0xFF16161A) else bgBase.copy(alpha = 0.62f)
    val borderColor = Color.White.copy(alpha = 0.14f)
    val topDivider = Color.White.copy(alpha = 0.10f)
    val groupDivider = Color.White.copy(alpha = 0.08f)

    val containerGlass = when {
        solidFallback -> Modifier
            .clip(menuShape)
            .background(baseSurfaceColor)
            .border(1.dp, borderColor, menuShape)
        localHazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val menuStyle = remember(bgBase, baseSurfaceColor) {
                HazeBlurStyle {
                    backgroundColor(bgBase)
                    blurRadius(24.dp)
                    colorEffects(listOf(HazeColorEffect.tint(baseSurfaceColor)))
                    noiseFactor(0.03f)
                }
            }
            Modifier
                .clip(menuShape)
                .hazeBlur(
                    input = HazeInput.Sources(localHazeState),
                    style = menuStyle
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.03f)
                        )
                    )
                )
                .bitChordInnerBevel()
                .bitChordSpecularRim(menuShape)
        }
        else -> Modifier
            .clip(menuShape)
            .background(bgBase.copy(alpha = 0.86f))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    )
                )
            )
            .border(1.dp, borderColor, menuShape)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f * p))
            .clickable(
                enabled = visible,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                VelorixUtils.performTactileTick(view)
                onDismiss()
            }
            .testTag("tournament_context_menu_scrim")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 58.dp, end = 14.dp, bottom = 24.dp)
                .fillMaxWidth(0.72f)
                .widthIn(max = 290.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.92f, 0.0f)
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = p
                }
                .shadow(
                    elevation = 24.dp,
                    shape = menuShape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.60f)
                )
                .then(containerGlass)
                .clickable(
                    enabled = visible,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume taps inside menu */ }
                .verticalScroll(rememberScrollState())
                .testTag("tournament_context_menu_card")
        ) {
            // Top 3-Icon Quick Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickIconStripItem(
                    icon = if (isSaved) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    label = if (isSaved) "Saved" else "Save Match",
                    accentTint = if (isSaved && !disableBlend) Color(0xFFF59E0B) else Color.White,
                    testTag = "ctx_quick_save",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onToggleSave()
                        onDismiss()
                    }
                )
                QuickIconStripItem(
                    icon = Icons.Rounded.Bolt,
                    label = when {
                        !alreadyJoined -> "Join"
                        isCheckedIn -> "Ready"
                        else -> "Check-In"
                    },
                    accentTint = if (isCheckedIn && !disableBlend) Color(0xFF22C55E) else Color.White,
                    testTag = "ctx_quick_checkin",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onCheckInOrJoin()
                    }
                )
                QuickIconStripItem(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    accentTint = Color.White,
                    testTag = "ctx_quick_share",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onShare()
                    }
                )
            }

            HorizontalDivider(color = topDivider, thickness = 1.dp)

            // Group 1: Lobby Actions
            ContextMenuActionRow(
                icon = Icons.Rounded.ConfirmationNumber,
                title = if (alreadyJoined) "View Match Pass" else "Join Match",
                testTag = "ctx_primary_lobby",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onPrimaryLobbyAction()
                }
            )
            ContextMenuActionRow(
                icon = if (alertArmed) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                title = if (alertArmed) "Mute Match Alert" else "Arm Match Alert",
                testTag = "ctx_toggle_alert",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onToggleAlert()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Rounded.ContentCopy,
                title = "Copy Code",
                subtitle = "#$shortCode",
                testTag = "ctx_copy_code",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onCopyCode()
                }
            )

            HorizontalDivider(color = groupDivider, thickness = 1.dp)

            // Group 2: Room & Squad
            val roomReady = tournament.roomId.isNotBlank()
            ContextMenuActionRow(
                icon = Icons.Rounded.Key,
                title = "Room Credentials",
                subtitle = if (roomReady) "ID: ${tournament.roomId}" else "Unlocks T-15 min before start",
                testTag = "ctx_room_creds",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onRoomAction()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Rounded.GroupAdd,
                title = "Invite Squad",
                testTag = "ctx_invite_squad",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onInviteSquad()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = "Lobby Chat",
                subtitle = "${tournament.game} • ${tournament.filledSlots}/${tournament.maxSlots} players",
                testTag = "ctx_lobby_chat",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onOpenLobbyChat()
                }
            )

            HorizontalDivider(color = groupDivider, thickness = 1.dp)

            // Group 3: Match Info & Rules
            ContextMenuActionRow(
                icon = Icons.Rounded.EmojiEvents,
                title = "Prize Pool",
                subtitle = "₹${tournament.prizePool.toInt()} total pool",
                testTag = "ctx_prize_pool",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onOpenPrizePool()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Rounded.Gavel,
                title = "Rules & Fair Play",
                testTag = "ctx_rules",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onOpenRules()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Add to Calendar",
                testTag = "ctx_calendar",
                onClick = {
                    VelorixUtils.performTactileTick(view)
                    onDismiss()
                    onAddToCalendar()
                }
            )

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun QuickIconStripItem(
    icon: ImageVector,
    label: String,
    accentTint: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(ContinuousCornerShape(CornerSize(16.dp), CornerSize(16.dp), CornerSize(16.dp), CornerSize(16.dp)))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.90f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (subtitle != null) Modifier.padding(vertical = 6.dp) else Modifier.height(48.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (subtitle != null) 4.dp else 0.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
