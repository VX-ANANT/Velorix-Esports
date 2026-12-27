package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tournaments.velorix.R
import com.tournaments.velorix.data.AdminBroadcast
import com.tournaments.velorix.data.BannerItem
import com.tournaments.velorix.data.NotificationItem
import com.tournaments.velorix.data.SUPPORT_EMAIL
import com.tournaments.velorix.data.SupportTicket
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.concentricShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAlertTime(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(millis))
}

data class InAppAlertData(
    val id: String,
    val title: String,
    val body: String,
    val actionLabel: String = "View",
    val actionRoute: String = "HOME"
)

/**
 * DESIGN.md Section 4.4: Minimal Dark Glass In-App Notification Popup
 * Surface: #10131A @ 96% alpha, 1.dp White @ 12% border, RoundedCornerShape(18.dp).
 */
@Composable
fun InAppNotificationOverlay(
    alert: InAppAlertData?,
    onAction: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        alert?.let { item ->
            Surface(
                color = Color(0xFF10131A).copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("in_app_notification_popup")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_untitledui_bell),
                            contentDescription = "Alert",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.body,
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = concentricShape(outerRadius = 18.dp, padding = 12.dp, borderWidth = 1.dp),
                        modifier = Modifier
                            .clickable {
                                onAction(item.actionRoute)
                                onDismiss()
                            }
                            .testTag("notification_popup_action")
                    ) {
                        Text(
                            text = item.actionLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss Alert",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Debounced Connectivity Status Banner (shown only after genuine 2.5s offline confirmation).
 */
@Composable
fun ConnectivityStatusBanner(
    isOffline: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isOffline,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Surface(
            color = Color(0xFF1A0A10).copy(alpha = 0.96f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offline_connectivity_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = "Offline",
                    tint = VelorixCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Offline — Reconnecting to Velorix Live Arena...",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

private data class UnifiedAlertItem(
    val id: String,
    val badge: String,
    val badgeColor: Color,
    val title: String,
    val body: String,
    val timestamp: String,
    val route: String,
    val isUnread: Boolean = true
)

/**
 * Live ScrollFade Notification Center reading strictly real Firestore feeds:
 * - Admin Manual Push `/broadcasts` (Crimson / Indigo / Magenta / Neutral tints)
 * - Targeted & Broadcast `/notifications`
 * - Live Unlocked Room IDs from `/tournaments`
 * - Active `/banners` announcements
 * - Replied `/support_tickets`
 */
@Composable
fun NotificationCenterDialog(
    notifications: List<NotificationItem>,
    tournaments: List<Tournament>,
    banners: List<BannerItem>,
    tickets: List<SupportTicket>,
    adminBroadcasts: List<AdminBroadcast> = emptyList(),
    seenBroadcastIds: Set<String> = emptySet(),
    dismissedAlertIds: Set<String> = emptySet(),
    onDismissAlerts: (Set<String>) -> Unit = {},
    onMarkBroadcastSeen: (String) -> Unit = {},
    onMarkAllBroadcastsSeen: () -> Unit = {},
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    var allMarkedRead by remember { mutableStateOf(false) }

    val unifiedItems = remember(notifications, tournaments, banners, tickets, adminBroadcasts, seenBroadcastIds, dismissedAlertIds, selectedFilter) {
        val list = mutableListOf<UnifiedAlertItem>()
        adminBroadcasts.forEach { bc ->
            val tint = when (bc.category.uppercase()) {
                "OFFICIAL_ALERT", "URGENT" -> VelorixCrimson
                "ANNOUNCEMENT", "MATCH_UPDATE" -> Color(0xFF6366F1) // Indigo
                "PROMO", "PRIZE" -> Color(0xFFD946EF) // Magenta
                else -> Color(0xFF94A3B8) // Neutral
            }
            list.add(
                UnifiedAlertItem(
                    id = "broadcast_${bc.id}",
                    badge = bc.category.replace("_", " "),
                    badgeColor = tint,
                    title = bc.title,
                    body = bc.message,
                    timestamp = formatAlertTime(bc.createdAt.takeIf { it > 0L }),
                    route = bc.deepLinkRoute?.takeIf { it.isNotBlank() } ?: "HOME",
                    isUnread = bc.id !in seenBroadcastIds
                )
            )
        }
        notifications.forEach { n ->
            val color = when (n.type.uppercase()) {
                "ROOM_REVEAL" -> VelorixEmerald
                "WALLET" -> VelorixGold
                "SYSTEM" -> VelorixCrimson
                else -> VelorixCyan
            }
            list.add(
                UnifiedAlertItem(
                    id = "notif_${n.id}",
                    badge = n.type.replace("_", " "),
                    badgeColor = color,
                    title = n.title.ifBlank { "Velorix Update" },
                    body = n.body,
                    timestamp = formatAlertTime(n.createdAt?.toDate()?.time),
                    route = n.actionRoute.ifBlank { "HOME" }
                )
            )
        }
        tournaments.filter { it.roomId.isNotBlank() && it.status != "COMPLETED" && it.status != "CANCELLED" }
            .forEach { t ->
                list.add(
                    UnifiedAlertItem(
                        id = "room_${t.id}",
                        badge = "ESPORTS ARENA",
                        badgeColor = VelorixCrimson,
                        title = "${t.title} — Room Unlocked",
                        body = "Room ID ${t.roomId} is live! Tap to open Match Pass & launch ${t.game}.",
                        timestamp = t.dateTimeStr.ifBlank { "Live Now" },
                        route = "TOURNAMENT:${t.id}"
                    )
                )
            }
        banners.forEach { b ->
            list.add(
                UnifiedAlertItem(
                    id = "banner_${b.id}",
                    badge = "ANNOUNCEMENT",
                    badgeColor = VelorixCyan,
                    title = b.title,
                    body = b.subtitle,
                    timestamp = formatAlertTime(b.createdAt?.toDate()?.time),
                    route = b.actionType.ifBlank { "HOME" }
                )
            )
        }
        tickets.filter { it.adminReply.isNotBlank() }.forEach { tk ->
            list.add(
                UnifiedAlertItem(
                    id = "ticket_${tk.id}",
                    badge = "SUPPORT REPLY",
                    badgeColor = VelorixGold,
                    title = "${tk.ticketCode}: ${tk.subject}",
                    body = tk.adminReply,
                    timestamp = formatAlertTime(tk.updatedAt?.toDate()?.time),
                    route = "PROFILE"
                )
            )
        }
        list.filter { it.id !in dismissedAlertIds }.filter { item ->
            when (selectedFilter) {
                1 -> item.badge.contains("ANNOUNCEMENT", true) || item.badge.contains("REMINDER", true) || item.badge.contains("SUPPORT", true)
                2 -> item.badge.contains("ARENA", true) || item.badge.contains("ROOM", true) || item.badge.contains("MATCH", true)
                else -> true
            }
        }
    }

    val isDark = com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme.current
    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = bg,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .statusBarsPadding()
                .testTag("notification_center_dialog")
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                // Top Bar matching 01:58
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "NOTIFICATION CENTER",
                                fontFamily = OrbitronFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Text(
                                text = "Real-time arena alerts & official updates",
                                fontSize = 11.sp,
                                color = textMuted
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                allMarkedRead = true
                                onMarkAllBroadcastsSeen()
                                onToast("All notifications marked as read")
                            },
                            modifier = Modifier.testTag("notif_mark_all_read")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_check_circle),
                                contentDescription = "Mark all read",
                                tint = textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onDismissAlerts(unifiedItems.map { it.id }.toSet())
                                onMarkAllBroadcastsSeen()
                                onToast("Notification inbox cleared")
                            },
                            modifier = Modifier.testTag("notif_clear_all")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_trash),
                                contentDescription = "Clear all",
                                tint = VelorixCrimson,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Filter Pills Row: All Alerts | Reminders | Match Results
                val filters = listOf("All Alerts", "Reminders", "Match Results")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEachIndexed { idx, label ->
                        val active = selectedFilter == idx
                        Surface(
                            color = if (active) (if (isDark) Color.White else Color.Black) else cardBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) Color.Transparent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { selectedFilter = idx }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) (if (isDark) Color.Black else Color.White) else textMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (unifiedItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        VelorixInteractiveEmptyState(
                            variant = VelorixEmptyVariant.INBOX_ALERTS,
                            title = "You're all caught up",
                            subtitle = "T-15 Room ID drops, deposit credits, and arena announcements appear here live.",
                            showContainer = false
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .velorixScrollFade(edgeColor = bg),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(unifiedItems, key = { it.id }) { alert ->
                            Surface(
                                color = cardBg,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (!allMarkedRead && alert.badgeColor == VelorixCrimson) {
                                        VelorixCrimson.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (alert.id.startsWith("broadcast_")) {
                                            onMarkBroadcastSeen(alert.id.removePrefix("broadcast_"))
                                        }
                                        onNavigate(alert.route)
                                        onDismiss()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(alert.badgeColor.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_untitledui_bell),
                                                    contentDescription = null,
                                                    tint = alert.badgeColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = alert.badge.uppercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp,
                                                color = alert.badgeColor
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = alert.timestamp,
                                                fontSize = 10.sp,
                                                color = textMuted
                                            )
                                            if (!allMarkedRead && alert.isUnread) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(alert.badgeColor)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        if (alert.id.startsWith("broadcast_")) {
                                                            onMarkBroadcastSeen(alert.id.removePrefix("broadcast_"))
                                                        }
                                                        onDismissAlerts(setOf(alert.id))
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Dismiss",
                                                    tint = textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = alert.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = alert.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textMuted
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

private data class OpenSourceAttribution(
    val name: String,
    val version: String,
    val license: String,
    val copyright: String,
    val purpose: String
)

private val VELORIX_OPEN_SOURCE_NOTICES = listOf(
    OpenSourceAttribution(
        name = "AndroidX, Jetpack Compose & Material 3",
        version = "Compose BOM 2026.12.00 • Core 1.18.0",
        license = "Apache-2.0",
        copyright = "Copyright © The Android Open Source Project (Google LLC)",
        purpose = "Declarative Compose UI, Material Design 3 components, Activity, Lifecycle, and Credentials."
    ),
    OpenSourceAttribution(
        name = "Kotlin, Coroutines & Serialization",
        version = "Kotlin 2.5.0 • Coroutines 1.10.2 • JSON 1.13.0",
        license = "Apache-2.0",
        copyright = "Copyright © JetBrains s.r.o. & Kotlin Contributors",
        purpose = "Core language runtime, structured asynchronous coroutines, Flow pipelines, and JSON serialization."
    ),
    OpenSourceAttribution(
        name = "Firebase Android SDKs & Google Identity",
        version = "Firebase BoM 35.3.0 • GoogleID 1.2.1",
        license = "Apache-2.0",
        copyright = "Copyright © Google LLC",
        purpose = "Cloud Firestore live sync, Firebase Auth, Firebase AI Logic, App Check, and Google Sign-In."
    ),
    OpenSourceAttribution(
        name = "Chris Banes Haze",
        version = "dev.chrisbanes.haze 2.3.0",
        license = "Apache-2.0",
        copyright = "Copyright © Chris Banes",
        purpose = "Hardware-accelerated real-time backdrop blur and modular frosted/glass materials."
    ),
    OpenSourceAttribution(
        name = "Coil 3 Compose",
        version = "io.coil-kt.coil3:coil-compose 3.7.0",
        license = "Apache-2.0",
        copyright = "Copyright © Coil Contributors",
        purpose = "Asynchronous image loading and caching for tournament banners and player avatars."
    ),
    OpenSourceAttribution(
        name = "ZXing Core",
        version = "com.google.zxing:core 3.5.3",
        license = "Apache-2.0",
        copyright = "Copyright © ZXing Authors",
        purpose = "On-device QR code matrix generation for exact-paise UPI wallet deposits."
    ),
    OpenSourceAttribution(
        name = "Kyant0 Backdrop & BitChord Liquid Glass",
        version = "Optical Dock Design Reference",
        license = "Apache-2.0 / MIT",
        copyright = "Copyright © Kyant0 & BitChord Contributors",
        purpose = "Liquid glass floating dock optical physics and tactile toggle/slider inspiration."
    ),
    OpenSourceAttribution(
        name = "GFF Devanagari & Iconsax Iconography",
        version = "Bundled Typography & Vector Assets",
        license = "Third-Party Attribution",
        copyright = "Copyright © GFF Design System, Iconsax & Untitled UI",
        purpose = "Bundled display typography and linear/bold vector iconography."
    )
)

/**
 * In-App Legal, Compliance, License & Open-Source Policy Viewer
 * Tabs: 0=Privacy, 1=Terms & PROG, 2=Fair Play, 3=Refunds, 4=License & EULA, 5=Open-Source, 6=About.
 */
@Composable
fun LegalAndAboutDialog(
    initialTabIndex: Int = 0,
    onDismiss: () -> Unit
) {
    var tabIndex by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, 6)) }
    val tabs = listOf(
        "Privacy (DPDP)",
        "Terms & PROG",
        "Fair Play",
        "Refunds",
        "License & EULA",
        "Open-Source",
        "About"
    )

    val sectionBody = when (tabIndex) {
        0 -> """
            VELORIX PRIVACY POLICY (INDIA DPDP ACT 2023)
            Copyright © 2026 Anant Singh (VX-Anant / VeloRix Esports)
            
            1. Data Collected: We store only your Google Auth identity (UID, email, display name), esports identifiers (IGN, Free Fire/BGMI UID), payout UPI VPA, state of residence, and immutable VT ledger transactions.
            2. Purpose Limitation: Data is strictly used for tournament slot allocation, anti-cheat verification, UPI reconciliation, and prize settlements. We never sell personal data to third parties.
            3. Your Statutory Rights:
               • Right to Access & Portability: Export your full JSON profile & ledger anytime via Profile -> Export JSON.
               • Right to Erasure: Permanently delete your profile directly from Profile -> Request Account Erasure.
            4. Grievance Officer: Anant Singh (VX-Anant) — $SUPPORT_EMAIL (Response within 48 hours).
        """.trimIndent()

        1 -> """
            TERMS OF SERVICE & PROG ACT 2025 COMPLIANCE
            Copyright © 2026 Anant Singh (VX-Anant / VeloRix Esports)
            
            1. 18+ Skill-Based Esports: Participation in paid VeloRix tournaments is strictly restricted to Indian residents aged 18 years and older.
            2. Restricted States: Paid entry competitions are automatically disabled for players residing in Assam, Odisha, Telangana, Andhra Pradesh, Nagaland, and Sikkim in compliance with applicable state statutes.
            3. Voluntary Cooling-Off: Players may activate a 24-hour voluntary cooling-off pause at any time from Profile -> Responsible Gaming.
            4. Wallet & VT Escrow: 1 VT = ₹1 INR equivalent utility unit. Bonus VT covers up to 20% of tournament entry fees; only verified Winnings VT may be withdrawn to UPI (₹50 – ₹10,000).
        """.trimIndent()

        2 -> """
            FAIR PLAY & ANTI-CHEAT ZERO-TOLERANCE POLICY
            
            1. Mobile-Only Arena: PC emulators (BlueStacks, LDPlayer, GameLoop, etc.), rooted overlays, scripts, wallhacks, aimbots, and GFX memory injectors are strictly prohibited.
            2. Zero-VPN Mandate: Active VPNs, proxies, or GPS spoofers trigger an automatic Fair Play Shield warning and disqualify match prizes.
            3. Lobby Integrity: No cross-squad teaming, intentional feeding, or room-credential leaking. Room ID & Password unlock strictly at T-15 minutes for verified slot holders only.
            4. Disputes & Appeals: Submit scoreboard screenshots via Gemini Support Sentinel or raise a VRX Match Dispute / Ban Appeal ticket within 15 minutes of match completion.
        """.trimIndent()

        3 -> """
            REFUND & CANCELLATION POLICY
            
            1. Cancelled Lobbies: If a tournament is cancelled by VeloRix due to server outages or insufficient participants, 100% of your entry fee is refunded to your Deposit/Bonus VT wallets automatically.
            2. Player No-Show: Failure to enter the custom room before match start using the T-15 Room ID & Password is not eligible for a refund once the lobby locks.
            3. UPI Deposit Reconciliation: Deposits with exact paise matching credit automatically. If a UPI transfer fails to credit within 10 minutes, submit the 12-digit UTR number in Wallet -> Pending Orders or contact $SUPPORT_EMAIL.
        """.trimIndent()

        4 -> """
            PROPRIETARY SOFTWARE LICENSE & END-USER LICENSE AGREEMENT (EULA)
            Copyright © 2026 Anant Singh (VX-Anant / VeloRix Esports). All Rights Reserved.
            
            1. Proprietary Ownership: All VeloRix source code, compiled APK builds, UI designs, sound effects, brand names ("VeloRix", "VX-ANANT"), logos, icons, banners, and visual assets are exclusive proprietary property of Anant Singh (VX-Anant / VeloRix Esports). No open-source license is granted over VeloRix code or brand assets.
            2. Limited APK License Grant (GitHub Releases): Official unmodified VeloRix APK builds distributed via GitHub Releases are licensed (not sold) strictly for your personal, non-commercial participation on the VeloRix Esports Platform.
            3. Strict Prohibitions: You may NOT reverse-engineer, decompile, disassemble, patch, re-sign, tamper with, inject hooks (Frida/Xposed), bypass App Check or T-15 room credential locks, extract proprietary assets, or redistribute/resell the APK without prior written permission.
            4. Third-Party Marks: Garena Free Fire, Free Fire MAX, and BGMI are trademarks of their respective owners. VeloRix is an independent tournament platform.
            5. Governing Law & Contact: Governed by the laws of the Republic of India. Licensing & security inquiries: $SUPPORT_EMAIL.
        """.trimIndent()

        5 -> ""

        else -> """
            VELORIX ESPORTS CHAMPIONSHIP PLATFORM
            Version: V1-0.0-Dev (Proprietary Commercial Edition)
            Package: com.tournaments.velorix
            Copyright © 2026 Anant Singh (VX-Anant / VeloRix Esports). All Rights Reserved.
            
            Engineered for Pure Cybernetic Minimalism:
            • Pure AMOLED Black (#000000) & Adaptive Light/Dark/System M3 Engine
            • BitChord Dual-Island Liquid Glass Navigation Dock (Haze GPU Blur)
            • Live Firestore Named-DB Sync & Atomic Escrow Transactions
            • 24x7 Gemini Support Sentinel (Firebase AI Logic + Vision Scoreboard Verification)
            • HyperOS Home Screen Live Match Radar Widget
            • Procedural Low-Latency Studio SFX Engine
            
            Official Support & Legal: $SUPPORT_EMAIL
        """.trimIndent()
    }

    VelorixBitChordDialog(
        onDismiss = onDismiss,
        fillHeightFraction = 0.80f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("legal_about_dialog")
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_legal_gavel),
                            contentDescription = "Legal",
                            tint = VelorixEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "LEGAL, LICENSE & NOTICES",
                            fontFamily = OrbitronFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = tabIndex == idx
                        Surface(
                            color = if (selected) VelorixCrimson else MaterialTheme.colorScheme.surfaceVariant,
                            shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp),
                            border = BorderStroke(1.dp, if (selected) VelorixCrimson else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clickable { tabIndex = idx }
                                .testTag("legal_tab_$idx")
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                val legalBodyRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding, desiredRadius = 14.dp)
                val legalBodyContainer = ConcentricContainer(outerRadius = legalBodyRadius, borderWidth = 0.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(legalBodyRadius))
                        .background(velorixModalTile())
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    if (tabIndex == 5) {
                        Text(
                            text = "THIRD-PARTY OPEN-SOURCE NOTICES",
                            fontFamily = OrbitronFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "VeloRix Tournaments is proprietary software (All Rights Reserved), and gratefully incorporates the following open-source libraries, SDKs, and creative assets under their respective licenses:",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            VELORIX_OPEN_SOURCE_NOTICES.forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = legalBodyContainer.shape(padding = 14.dp, desiredRadius = 12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.name,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                color = VelorixEmerald.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, VelorixEmerald.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = item.license,
                                                    color = VelorixEmerald,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${item.version} • ${item.copyright}",
                                            fontSize = 10.5.sp,
                                            color = VelorixCyan
                                        )
                                        Text(
                                            text = item.purpose,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Apache License 2.0 & MIT License Notice:\nComponents licensed under Apache License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0) and MIT License are provided \"AS IS\" without warranties or conditions of any kind. Full license texts are reproduced in THIRD_PARTY_NOTICES.md in the official VeloRix repository.",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (tabIndex == 6) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.developer_pfp),
                                    contentDescription = "Velorix Founder",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(1.2.dp, VelorixCyan.copy(alpha = 0.6f), CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "VeloRix Esports",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Proprietary • All Rights Reserved",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VelorixGold
                                    )
                                }
                                Image(
                                    painter = painterResource(R.drawable.velorix_logo_image),
                                    contentDescription = "Velorix Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Text(
                            text = sectionBody,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (tabIndex == 6) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_gdp_full_logo),
                                    contentDescription = "Google Developer Program",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.height(22.dp)
                                )
                                Image(
                                    painter = painterResource(R.drawable.img_powered_by_android),
                                    contentDescription = "Powered by Android",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.height(34.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = VelorixCrimson, contentColor = Color.White),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Understood", fontWeight = FontWeight.Bold)
                }
        }
    }
}
