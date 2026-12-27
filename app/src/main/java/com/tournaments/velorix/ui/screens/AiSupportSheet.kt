package com.tournaments.velorix.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tournaments.velorix.R
import com.tournaments.velorix.data.GeminiModelOption
import com.tournaments.velorix.data.SentinelChatMessage
import com.tournaments.velorix.data.SupportTicket
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.VelorixBitChordModalOverlay
import com.tournaments.velorix.ui.components.VelorixModalContainer
import com.tournaments.velorix.ui.components.VelorixModalContentPadding
import com.tournaments.velorix.ui.components.velorixModalBorder
import com.tournaments.velorix.ui.components.velorixModalCtaBg
import com.tournaments.velorix.ui.components.velorixModalCtaInk
import com.tournaments.velorix.ui.components.velorixModalHairline
import com.tournaments.velorix.ui.components.velorixModalInk
import com.tournaments.velorix.ui.components.velorixModalTile
import com.tournaments.velorix.ui.components.VelorixDropdownOrigin
import com.tournaments.velorix.ui.components.VelorixLiquidToggle
import com.tournaments.velorix.ui.components.VelorixMenuDropdown
import com.tournaments.velorix.ui.components.VelorixTextStateSwap
import com.tournaments.velorix.ui.theme.VelorixAmber
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextPrimary
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.concentricShape
import com.tournaments.velorix.viewmodel.GeminiChatSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class GeminiStarterPromptSpec(
    val text: String,
    val iconColor: Color,
    val iconKind: String,
    val opensReportModal: Boolean = false
)

private val GEMINI_STARTER_PROMPT_SPECS = listOf(
    GeminiStarterPromptSpec(
        text = "Report a problem to Admin panel",
        iconColor = Color(0xFFEF4444),
        iconKind = "warning",
        opensReportModal = true
    ),
    GeminiStarterPromptSpec(
        text = "Link Free Fire UID & verify stats",
        iconColor = Color(0xFF60A5FA),
        iconKind = "sparkle"
    ),
    GeminiStarterPromptSpec(
        text = "How do I get Room ID & Password?",
        iconColor = Color(0xFFFACC15),
        iconKind = "trophy"
    ),
    GeminiStarterPromptSpec(
        text = "How to withdraw tournament prizes?",
        iconColor = Color(0xFF22C55E),
        iconKind = "wallet"
    ),
    GeminiStarterPromptSpec(
        text = "Verify my payment transaction receipt",
        iconColor = Color(0xFFA78BFA),
        iconKind = "receipt"
    )
)

/**
 * Full-Screen Gemini AI Assistant & Support Hub — 1:1 faithful to the original VeloRix app.
 */
@Composable
fun AiSupportSheetDialog(
    profile: UserProfile? = null,
    photoUrl: String? = null,
    avatarSelection: String? = null,
    messages: List<SentinelChatMessage>,
    chatSessions: List<GeminiChatSession> = emptyList(),
    selectedModel: GeminiModelOption = GeminiModelOption.HYDROGEN_4,
    tickets: List<SupportTicket> = emptyList(),
    isTicketBusy: Boolean = false,
    streamingText: String?,
    isLoading: Boolean,
    errorText: String?,
    onSelectModel: (GeminiModelOption) -> Unit = {},
    onStartNewChat: () -> Unit = {},
    onClearCurrentChat: () -> Unit = {},
    onLoadSession: (String) -> Unit = {},
    onWipeHistory: () -> Unit = {},
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit = { _, _, _ -> },
    onSendMessage: (String, Bitmap?, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showReportModal by remember { mutableStateOf(false) }
    var showTicketsModal by remember { mutableStateOf(false) }
    var freshChatOnReopen by remember {
        mutableStateOf(prefs.getBoolean("gemini_fresh_chat_on_reopen", false))
    }
    var preferenceNote by remember {
        mutableStateOf(prefs.getString("gemini_style_note", "") ?: "")
    }
    var localBannerNotice by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val displayName = remember(profile) {
        profile?.email?.substringBefore("@")?.ifBlank {
            profile.username.ifBlank { profile.inGameName.ifBlank { "Player" } }
        } ?: profile?.username?.ifBlank { "Player" } ?: "Player"
    }
    val contactEmail = profile?.email.orEmpty()
    val ffUidDisplay = profile?.freeFireId?.ifBlank { "Unlinked" } ?: "Unlinked"
    val balanceInrText = VelorixUtils.formatInr(profile?.totalPlayableVt ?: 0.0)

    LaunchedEffect(localBannerNotice) {
        if (localBannerNotice != null) {
            delay(2_600L)
            localBannerNotice = null
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        val maxDim = 1024
                        val scale = minOf(1f, maxDim.toFloat() / maxOf(info.size.width, info.size.height))
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                attachedBitmap = bmp
            } catch (_: Exception) {
                attachedBitmap = null
                localBannerNotice = "Could not load selected image."
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                input = if (input.isBlank()) spoken else "${input.trim()} $spoken"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            when {
                showSettingsModal -> showSettingsModal = false
                showReportModal -> showReportModal = false
                showTicketsModal -> showTicketsModal = false
                drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
                else -> onDismiss()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040507))
                .testTag("gemini_sentinel_dialog")
        ) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.62f),
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color(0xFF0C0D10),
                        drawerContentColor = Color.White,
                        drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                        modifier = Modifier.width(308.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            // Drawer Header: Gemini logo + title + RLS Isolated per User | X
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_gemini_brand),
                                        contentDescription = "Gemini AI",
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Gemini AI",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFF22C55E),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "RLS Isolated per User",
                                                color = Color(0xFF22C55E),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            coroutineScope.launch { drawerState.close() }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close menu",
                                        tint = Color(0xFFB4BAC6),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            // Full-width outlined New chat pill
                            Surface(
                                color = Color(0xFF14161B),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        onStartNewChat()
                                        coroutineScope.launch { drawerState.close() }
                                    }
                                    .testTag("gemini_drawer_new_chat")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "New chat",
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            Text(
                                text = "Your Isolated Sessions",
                                color = Color(0xFF8B93A1),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )

                            // Middle Sessions Area
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                if (chatSessions.isEmpty()) {
                                    Text(
                                        text = "No chats for this account",
                                        color = Color(0xFF6C7380),
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        chatSessions.forEach { session ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 12.dp))
                                                    .clickable {
                                                        VelorixUtils.performTactileTick(view)
                                                        onLoadSession(session.id)
                                                        coroutineScope.launch { drawerState.close() }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFF8B93A1),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = session.title,
                                                    color = Color(0xFFE5E7EB),
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // My Support Tickets bar
                            Surface(
                                color = Color(0xFF141720),
                                shape = concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp),
                                border = BorderStroke(1.dp, Color(0xFF28344B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        coroutineScope.launch {
                                            drawerState.close()
                                            showTicketsModal = true
                                        }
                                    }
                                    .testTag("gemini_drawer_tickets_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_target),
                                        contentDescription = "My Support Tickets",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "My Support Tickets",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color(0xFF8B93A1),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Submit Manual Report amber bar
                            Surface(
                                color = Color(0xFF251A09),
                                shape = concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp),
                                border = BorderStroke(1.dp, Color(0xFF6B4B16)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        coroutineScope.launch {
                                            drawerState.close()
                                            showReportModal = true
                                        }
                                    }
                                    .testTag("gemini_drawer_report_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = "Submit Manual Report",
                                        tint = Color(0xFFFACC15),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        text = "Submit Manual Report",
                                        color = Color(0xFFF3E2B3),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Spacer(Modifier.height(14.dp))

                            // Fresh Chat on Reopen Toggle Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Fresh Chat on Reopen",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Opens New Chat on exit • Keeps sidebar history",
                                        color = Color(0xFF7B8391),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                VelorixLiquidToggle(
                                    checked = freshChatOnReopen,
                                    onCheckedChange = { enabled ->
                                        freshChatOnReopen = enabled
                                        prefs.edit().putBoolean("gemini_fresh_chat_on_reopen", enabled).apply()
                                    }
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            // Wipe Account History crimson bar
                            Surface(
                                color = Color(0xFF281016),
                                shape = concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp),
                                border = BorderStroke(1.dp, Color(0xFF6B2230)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(concentricShape(outerRadius = 26.dp, padding = 18.dp, desiredRadius = 16.dp))
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        onWipeHistory()
                                        localBannerNotice = "All chat & search history cleared!"
                                        coroutineScope.launch { drawerState.close() }
                                    }
                                    .testTag("gemini_drawer_wipe_history_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = "Wipe Account History",
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Wipe Account History",
                                        color = Color(0xFFFECACA),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Footer Player Row (no boxy wrapper, matches orig_gemini_drawer.jpg)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF93C5FD)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayName.take(1).uppercase(),
                                        color = Color(0xFF0A0C10),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = displayName,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            painter = painterResource(R.drawable.ic_untitledui_check_circle),
                                            contentDescription = "Verified",
                                            tint = Color(0xFF60A5FA),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = "FF UID: $ffUidDisplay • $balanceInrText",
                                        color = Color(0xFF22C55E),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            coroutineScope.launch {
                                                drawerState.close()
                                                showSettingsModal = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Gemini settings",
                                        tint = Color(0xFF9CA3AF),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            ) {
                // Main Full-Screen Gemini AI Canvas with authentic sapphire bottom atmospheric wash
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF040507))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1D2F73).copy(alpha = 0.56f),
                                    Color(0xFF0F1B4A).copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.55f, size.height * 0.94f),
                                radius = size.maxDimension * 0.62f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF0D2B4C).copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.14f),
                                radius = size.maxDimension * 0.45f
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        // 1. Minimal Bare Top Bar matching orig_report_modal.jpg & orig_gemini_chat.jpg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Two-bar minimal hamburger
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        coroutineScope.launch { drawerState.open() }
                                    }
                                    .testTag("gemini_open_drawer_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(19.dp)
                                            .height(1.8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(19.dp)
                                            .height(1.8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }

                            Spacer(Modifier.width(4.dp))

                            // Bare model selector text + chevron (NO chunky pill border!)
                            Box(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            showModelMenu = true
                                        }
                                        .padding(horizontal = 6.dp, vertical = 8.dp)
                                        .testTag("gemini_model_selector_pill"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    VelorixTextStateSwap(
                                        text = selectedModel.displayName,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose model",
                                        tint = Color(0xFFB4BAC6),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                VelorixMenuDropdown(
                                    expanded = showModelMenu,
                                    onDismissRequest = { showModelMenu = false },
                                    origin = VelorixDropdownOrigin.TopCenter,
                                    alignment = Alignment.TopCenter,
                                    offset = androidx.compose.ui.unit.IntOffset(0, 12)
                                ) {
                                    Surface(
                                        color = Color(0xFF101219),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                        shadowElevation = 14.dp,
                                        modifier = Modifier.widthIn(min = 220.dp, max = 280.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                            GeminiModelOption.entries.forEach { option ->
                                                val isChosen = option == selectedModel
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            onSelectModel(option)
                                                            showModelMenu = false
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = option.displayName,
                                                            color = Color.White,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = option.subtitle,
                                                            color = VelorixTextSecondary,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                    if (isChosen) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Selected",
                                                            tint = VelorixCyan,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Bare cyan tickets tag
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        showTicketsModal = true
                                    }
                                    .testTag("gemini_top_tickets_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_target),
                                    contentDescription = "My Support Tickets",
                                    tint = Color(0xFF2DD4BF),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Bare coral warning triangle -> Submit Official Report
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        showReportModal = true
                                    }
                                    .testTag("gemini_top_report_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = "Submit Official Report",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Trash icon
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        onClearCurrentChat()
                                        localBannerNotice = "Search & chat cleared"
                                    }
                                    .testTag("gemini_top_clear_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear chat",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // + New chat icon
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        onStartNewChat()
                                    }
                                    .testTag("gemini_top_new_chat_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New chat",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Close X icon
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        onDismiss()
                                    }
                                    .testTag("gemini_top_close_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Gemini AI",
                                    tint = Color(0xFFB4BAC6),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // 2. Hero Centered Empty State OR Active Chat Feed
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (messages.isEmpty() && !isLoading && streamingText.isNullOrEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_gemini_brand),
                                        contentDescription = "Gemini",
                                        modifier = Modifier.size(62.dp)
                                    )

                                    Spacer(Modifier.height(22.dp))

                                    Text(
                                        text = "What's next, $displayName?",
                                        color = Color.White,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Normal,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(Modifier.height(28.dp))

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        GEMINI_STARTER_PROMPT_SPECS.forEachIndexed { idx, spec ->
                                            Surface(
                                                color = Color.White.copy(alpha = 0.025f),
                                                shape = RoundedCornerShape(18.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 54.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .clickable(enabled = !isLoading) {
                                                        VelorixUtils.performTactileTick(view)
                                                        if (spec.opensReportModal) {
                                                            showReportModal = true
                                                        } else {
                                                            onSendMessage(spec.text, null, preferenceNote)
                                                        }
                                                    }
                                                    .testTag("gemini_starter_prompt_$idx")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    when (spec.iconKind) {
                                                        "warning" -> Icon(
                                                            imageVector = Icons.Rounded.Warning,
                                                            contentDescription = null,
                                                            tint = spec.iconColor,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                        "sparkle" -> Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = spec.iconColor,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                        "trophy" -> Icon(
                                                            painter = painterResource(R.drawable.ic_untitledui_trophy),
                                                            contentDescription = null,
                                                            tint = spec.iconColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        "wallet" -> Icon(
                                                            painter = painterResource(R.drawable.ic_custom_wallet),
                                                            contentDescription = null,
                                                            tint = spec.iconColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        else -> Icon(
                                                            painter = painterResource(R.drawable.ic_refund_receipt),
                                                            contentDescription = null,
                                                            tint = spec.iconColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = spec.text,
                                                        color = Color(0xFFE5E7EB),
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(18.dp))
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(messages, key = { it.id }) { msg ->
                                            ChatBubble(msg.fromUser, msg.text, msg.attachmentSummary)
                                        }
                                        if (!streamingText.isNullOrEmpty()) {
                                            item {
                                                ChatBubble(fromUser = false, text = streamingText, attachment = null)
                                            }
                                        } else if (isLoading) {
                                            item {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(8.dp)
                                                ) {
                                                    com.tournaments.velorix.ui.components.VelorixThinkingOrb(
                                                        state = com.tournaments.velorix.ui.components.ThinkingOrbState.SOLVING,
                                                        size = 20.dp,
                                                        color = VelorixCyan.copy(alpha = 0.72f),
                                                        accentColor = VelorixCyan
                                                    )
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = "${selectedModel.displayName} is thinking...",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = VelorixCyan
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            "Check Room ID timing",
                                            "How to submit 12-digit UTR?",
                                            "File a support ticket"
                                        ).forEach { chip ->
                                            Surface(
                                                color = Color.White.copy(alpha = 0.04f),
                                                shape = RoundedCornerShape(99.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable(enabled = !isLoading) {
                                                        if (chip == "File a support ticket") {
                                                            showReportModal = true
                                                        } else {
                                                            onSendMessage(chip, null, preferenceNote)
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = chip,
                                                    fontSize = 11.5.sp,
                                                    color = Color(0xFFD1D5DB),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!errorText.isNullOrBlank()) {
                                Surface(
                                    color = Color(0xCC3B111B),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = errorText,
                                        color = Color(0xFFFECACA),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        // 3. Minimal Translucent Floating Composer Pill matching orig_report_modal.jpg
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (attachedBitmap != null) {
                                Surface(
                                    color = Color(0xFF0A2420),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, VelorixEmerald.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Screenshot attached",
                                            fontSize = 11.5.sp,
                                            color = VelorixEmerald
                                        )
                                        Text(
                                            text = "Remove",
                                            fontSize = 11.5.sp,
                                            color = VelorixCrimson,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { attachedBitmap = null }
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = Color(0xFF1A1D27).copy(alpha = 0.86f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("sentinel_attach_image_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Attach Screenshot",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (input.isEmpty()) {
                                            Text(
                                                text = "Ask Gemini",
                                                color = Color(0xFF8B93A1),
                                                fontSize = 15.sp
                                            )
                                        }
                                        BasicTextField(
                                            value = input,
                                            onValueChange = { input = it },
                                            maxLines = 4,
                                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                            cursorBrush = SolidColor(VelorixCyan),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sentinel_chat_input")
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                VelorixUtils.performTactileTick(view)
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(
                                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                                    )
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Gemini Support")
                                                }
                                                try {
                                                    speechLauncher.launch(intent)
                                                } catch (_: Exception) {
                                                    localBannerNotice = "Voice input unavailable on this device."
                                                }
                                            }
                                            .testTag("sentinel_voice_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Voice prompt",
                                            tint = Color(0xFFD0D5DD),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (input.isNotBlank() || attachedBitmap != null) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (!isLoading) Color.White else Color(0xFF282C38))
                                                .clickable(enabled = !isLoading) {
                                                    val prompt = input
                                                    val img = attachedBitmap
                                                    input = ""
                                                    attachedBitmap = null
                                                    onSendMessage(prompt, img, preferenceNote)
                                                }
                                                .testTag("sentinel_send_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send prompt",
                                                tint = Color(0xFF09090B),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF242D4E))
                                                .clickable {
                                                    VelorixUtils.performTactileTick(view)
                                                    showSettingsModal = true
                                                }
                                                .testTag("gemini_settings_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Gemini AI Settings",
                                                tint = Color(0xFFD6DCFA),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom subtle pill notice matching orig_report_modal.jpg ("Search & chat cleared")
            AnimatedVisibility(
                visible = !localBannerNotice.isNullOrBlank(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 82.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    color = Color(0xEE181A20),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.velorix_logo_image),
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(concentricShape(outerRadius = 16.dp, padding = 10.dp, borderWidth = 1.dp, desiredRadius = 6.dp))
                        )
                        Text(
                            text = localBannerNotice.orEmpty(),
                            color = Color(0xFFD1D5DB),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            GeminiAiSettingsModal(
                visible = showSettingsModal,
                selectedModel = selectedModel,
                freshChatOnReopen = freshChatOnReopen,
                currentPreferenceNote = preferenceNote,
                onToggleFreshChat = { enabled ->
                    freshChatOnReopen = enabled
                    prefs.edit().putBoolean("gemini_fresh_chat_on_reopen", enabled).apply()
                },
                onSavePreferenceNote = { note ->
                    preferenceNote = note
                    prefs.edit().putString("gemini_style_note", note).apply()
                    localBannerNotice = "Gemini AI settings saved"
                    showSettingsModal = false
                },
                onDismiss = { showSettingsModal = false }
            )

            ReportRequestBitChordModal(
                visible = showReportModal,
                isBusy = isTicketBusy,
                contactEmail = contactEmail,
                onSubmitTicket = { cat, sub, msg ->
                    onSubmitTicket(cat, sub, msg)
                    localBannerNotice = "Report submitted to Admin Panel"
                },
                onDismiss = { showReportModal = false }
            )

            MyTicketsBitChordModal(
                visible = showTicketsModal,
                tickets = tickets,
                onNewTicket = { showReportModal = true },
                onDismiss = { showTicketsModal = false }
            )
        }
    }
}

@Composable
private fun GeminiAiSettingsModal(
    visible: Boolean,
    selectedModel: GeminiModelOption,
    freshChatOnReopen: Boolean,
    currentPreferenceNote: String,
    onToggleFreshChat: (Boolean) -> Unit,
    onSavePreferenceNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var noteDraft by remember(visible, currentPreferenceNote) { mutableStateOf(currentPreferenceNote) }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gemini_ai_settings_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp))
                        .background(velorixModalTile())
                        .border(1.dp, velorixModalBorder(), VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Gemini AI Settings",
                        tint = velorixModalInk(),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gemini AI Settings", color = velorixModalInk(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Assistant preferences & model status", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VelorixTextSecondary, modifier = Modifier.size(18.dp))
                }
            }

            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(1.dp, velorixModalBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedModel.displayName,
                            color = velorixModalInk(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "App Check secured stream active",
                            color = Color(0xFF22C55E),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(1.dp, velorixModalBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fresh Chat on Reopen", color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Opens New Chat on exit • Keeps sidebar history", color = VelorixTextSecondary, fontSize = 11.sp)
                    }
                    VelorixLiquidToggle(
                        checked = freshChatOnReopen,
                        onCheckedChange = onToggleFreshChat
                    )
                }
            }

            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it.take(180) },
                label = { Text("Response Style Note (Optional)") },
                placeholder = { Text("e.g. Reply in Hinglish bullet points", fontSize = 12.sp) },
                maxLines = 3,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VelorixRoyalBlueBright,
                    unfocusedBorderColor = velorixModalBorder(),
                    focusedTextColor = velorixModalInk(),
                    unfocusedTextColor = velorixModalInk(),
                    focusedContainerColor = velorixModalTile(),
                    unfocusedContainerColor = velorixModalTile()
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_style_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { noteDraft = "" },
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = velorixModalInk()),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Reset", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onSavePreferenceNote(noteDraft.trim()) },
                    colors = ButtonDefaults.buttonColors(containerColor = velorixModalCtaBg(), contentColor = velorixModalCtaInk()),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("gemini_settings_save_button")
                ) {
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(fromUser: Boolean, text: String, attachment: String?) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (fromUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (fromUser) Color(0xFF1A1D24) else Color.White.copy(alpha = 0.05f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (fromUser) velorixModalBorder() else velorixModalHairline()
            ),
            modifier = Modifier.fillMaxWidth(if (fromUser) 0.80f else 0.90f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (!fromUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_gemini_brand),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Gemini",
                            color = Color(0xFFD1D5DB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (!attachment.isNullOrBlank()) {
                    Text(attachment, fontSize = 10.5.sp, color = Color(0xFF22C55E), fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VelorixTextPrimary,
                    lineHeight = 20.sp
                )
            }
        }
    }
}
