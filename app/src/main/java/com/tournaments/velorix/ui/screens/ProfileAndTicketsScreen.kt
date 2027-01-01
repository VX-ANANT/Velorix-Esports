package com.tournaments.velorix.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.tournaments.velorix.ui.components.rememberProfileEssencePalette
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixFocusBlurModifier
import com.tournaments.velorix.ui.components.velorixPushSlideTransition
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import com.tournaments.velorix.ui.components.ios.Ios26LiquidGlassAlert
import com.tournaments.velorix.ui.components.ios.IosAlertAction
import com.tournaments.velorix.ui.components.ios.IosAlertActionRole
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.isAdminEmail
import com.tournaments.velorix.data.SituationPreviewType
import com.tournaments.velorix.data.SupportTicket
import com.tournaments.velorix.data.SystemAppConfig
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.VelorixBeamCard
import com.tournaments.velorix.ui.components.VelorixBeamColorVariant
import com.tournaments.velorix.ui.components.VelorixEtherFabricAmbientBackground
import com.tournaments.velorix.ui.components.VelorixNotificationBadge
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.concentricShape
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextPrimary
import com.tournaments.velorix.ui.theme.VelorixTextSecondary

private enum class ProfileSubPage {
    MAIN, ABOUT, SETTINGS, HISTORY
}

@Composable
fun ProfileAndTicketsScreen(
    profile: UserProfile?,
    photoUrl: String?,
    avatarSelection: String?,
    tournaments: List<Tournament>,
    myParticipations: Map<String, TournamentParticipant>,
    archiveParticipants: Map<String, List<TournamentParticipant>> = emptyMap(),
    loadingArchiveIds: Set<String> = emptySet(),
    onLoadArchiveStandings: (String) -> Unit = {},
    tickets: List<SupportTicket>,
    systemConfig: SystemAppConfig,
    unreadNotificationsCount: Int,
    themeMode: String,
    isBusy: Boolean,
    onChangeThemeMode: (String) -> Unit,
    onUpdateAvatarSelection: (String?) -> Unit,
    onConvertTokens: (Int) -> Unit,
    onSaveProfile: (username: String, ign: String, gameId: String, upiId: String, bio: String, state: String) -> Unit,
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onSyncHistory: () -> Unit,
    onExportJson: () -> String,
    onOpenLegalTab: (Int) -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
    openSettingsRequest: Boolean = false,
    onSettingsRequestConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val isDark = LocalVelorixDarkTheme.current

    var subPage by remember { mutableStateOf(ProfileSubPage.MAIN) }
    LaunchedEffect(openSettingsRequest) {
        if (openSettingsRequest) {
            subPage = ProfileSubPage.SETTINGS
            onSettingsRequestConsumed()
        }
    }
    var isEditing by remember { mutableStateOf(false) }

    // Modal visibility flags
    var showPassportModal by remember { mutableStateOf(false) }
    var showAvatarModal by remember { mutableStateOf(false) }
    var showDeveloperModal by remember { mutableStateOf(false) }
    var showReportModal by remember { mutableStateOf(false) }
    var showTicketsModal by remember { mutableStateOf(false) }
    var showVoucherModal by remember { mutableStateOf(false) }
    var showLiquidGlassModal by remember { mutableStateOf(false) }
    var showDiagnosticsModal by remember { mutableStateOf(false) }
    var localPreviewGate by remember { mutableStateOf(SituationPreviewType.NONE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Editable profile fields
    var username by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
    var ign by remember(profile?.inGameName) { mutableStateOf(profile?.inGameName ?: "") }
    var gameId by remember(profile?.freeFireId) { mutableStateOf(profile?.freeFireId ?: "") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio?.ifBlank { "Ready to compete" } ?: "Ready to compete") }
    var socialHandle by remember { mutableStateOf(prefs.getString("profile_social_handle", "Instagram") ?: "Instagram") }
    var friendInviteCode by remember { mutableStateOf("") }

    val isCreator = isAdminEmail(profile?.email)
    val completedEnrolled = remember(tournaments, myParticipations) {
        tournaments.filter { it.status.equals("COMPLETED", ignoreCase = true) && myParticipations.containsKey(it.id) }
    }

    val essence = rememberProfileEssencePalette(
        avatarSelection = avatarSelection,
        fallbackPhotoUrl = photoUrl,
        isDark = isDark
    )
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = if (isDark) essence.cardTint else Color.White
    val innerBg = if (isDark) Color(0xFF141720) else Color(0xFFF3F5FA)
    val cardBorder = if (isDark) essence.secondaryPillBorder.copy(alpha = 0.22f) else Color(0xFFE4E7EC)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    val metrics = rememberVelorixDisplayMetrics()
    val statusBarTop = velorixStatusBarTopPadding()

    // Shared concentric shapes for elements nested inside ProfileSectionCard(22.dp, 1.dp, padding = 18.dp)
    val sectionContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.dp) }
    val innerTileRadius = remember(sectionContainer) { sectionContainer.radius(padding = 18.dp, desiredRadius = 16.dp) }
    val innerTileShape = RoundedCornerShape(innerTileRadius)
    val innerRowRadius = remember(sectionContainer) { sectionContainer.radius(padding = 18.dp, desiredRadius = 14.dp) }
    val innerRowShape = RoundedCornerShape(innerRowRadius)
    val innerBtnShape = remember(sectionContainer) { sectionContainer.shape(padding = 18.dp, desiredRadius = 12.dp) }
    val innerNestedContainer = remember(innerTileRadius) { ConcentricContainer(outerRadius = innerTileRadius, borderWidth = 1.dp) }
    val innerNestedCopyShape = remember(innerNestedContainer) { innerNestedContainer.shape(padding = 12.dp, desiredRadius = 10.dp) }
    val innerNestedBtnShape = remember(innerNestedContainer) { innerNestedContainer.shape(padding = 12.dp, desiredRadius = 12.dp) }
    val innerNestedBadgeShape = remember(innerNestedContainer) { innerNestedContainer.shape(padding = 13.dp, desiredRadius = 10.dp) }
    val innerTesterIconShape = remember(innerNestedContainer) { innerNestedContainer.shape(padding = 14.dp, desiredRadius = 11.dp) }
    val innerTesterTagShape = remember(innerNestedContainer) { innerNestedContainer.shape(padding = 14.dp, desiredRadius = 6.dp) }
    val aboutCardIconShape = remember { concentricShape(outerRadius = 20.dp, padding = 15.dp, borderWidth = 1.dp, desiredRadius = 12.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = subPage,
            transitionSpec = {
                val forward = targetState != ProfileSubPage.MAIN
                velorixPushSlideTransition<ProfileSubPage>(direction = if (forward) 1 else -1)
            },
            label = "profile_subpage_push_slide"
        ) { activeSubPage ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(velorixFocusBlurModifier())
            ) {
                when (activeSubPage) {
                    ProfileSubPage.ABOUT -> {
                        AboutVelorixScreen(
                            onBack = { subPage = ProfileSubPage.MAIN },
                            onOpenLegalTab = onOpenLegalTab,
                            onOpenSupport = onOpenSupport,
                            onToast = onToast,
                            systemConfig = systemConfig
                        )
                    }

                    ProfileSubPage.SETTINGS -> {
                        AppSettingsAndInfoScreen(
                            themeMode = themeMode,
                            isCreator = isCreator,
                            onBack = { subPage = ProfileSubPage.MAIN },
                            onChangeThemeMode = onChangeThemeMode,
                            onOpenDeveloperModal = { showDeveloperModal = true },
                            onOpenLiquidGlassModal = { showLiquidGlassModal = true },
                            onOpenSupport = onOpenSupport,
                            onOpenMyTickets = { showTicketsModal = true },
                            onOpenDiagnosticsTester = { showDiagnosticsModal = true },
                            onOpenLegalTab = onOpenLegalTab,
                            onToast = onToast,
                            systemConfig = systemConfig
                        )
                    }

                    ProfileSubPage.HISTORY -> {
                        TournamentHistoryScreen(
                            tournaments = tournaments,
                            myParticipations = myParticipations,
                            archiveParticipants = archiveParticipants,
                            loadingArchiveIds = loadingArchiveIds,
                            onLoadArchiveStandings = onLoadArchiveStandings,
                            onBack = { subPage = ProfileSubPage.MAIN },
                            onSyncHistory = onSyncHistory,
                            onSelectTournament = onSelectTournament
                        )
                    }

                    ProfileSubPage.MAIN -> {
                        val essenceWashBrush = remember(essence.ambientGlow, essence.ambientMid, pageBg) {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to essence.ambientGlow,
                                    0.22f to essence.ambientMid,
                                    0.46f to pageBg,
                                    1.00f to pageBg
                                )
                            )
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(pageBg)
                                .background(essenceWashBrush)
                                .testTag("profile_screen"),
                            contentPadding = PaddingValues(
                                start = metrics.gutter,
                                end = metrics.gutter,
                                top = statusBarTop + 16.dp,
                                bottom = 152.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // ── Top Sticky Header Bar ──────────────────────────────────
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Profile Settings",
                                        color = textPrimary,
                                        fontSize = if (metrics.isCompactPhone) 19.sp else 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        IconButton(
                                            onClick = { showPassportModal = true },
                                            modifier = Modifier.testTag("header_qr_button")
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_qr_code),
                                                contentDescription = "Esports Passport QR",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { subPage = ProfileSubPage.ABOUT },
                                            modifier = Modifier.testTag("header_about_button")
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_user_question),
                                                contentDescription = "About",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { subPage = ProfileSubPage.SETTINGS },
                                            modifier = Modifier.testTag("header_settings_button")
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_untitledui_settings),
                                                contentDescription = "App Settings & Info",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                TextButton(
                                    onClick = {
                                        if (isEditing) {
                                            prefs.edit().putString("profile_social_handle", socialHandle.trim()).apply()
                                            onSaveProfile(
                                                username.trim().ifBlank { profile?.username ?: "Player" },
                                                ign.trim(),
                                                gameId.trim(),
                                                profile?.upiId.orEmpty(),
                                                bio.trim(),
                                                profile?.state?.ifBlank { "Maharashtra" } ?: "Maharashtra"
                                            )
                                            isEditing = false
                                        } else {
                                            isEditing = true
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("header_edit_button")
                                ) {
                                    Text(
                                        text = if (isEditing) "Save" else "Edit",
                                        color = if (isEditing) essence.accentBright else textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // ── Hero Avatar & Identity Block ───────────────────────────
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clickable { showAvatarModal = true }
                                    .testTag("profile_avatar_hero")
                            ) {
                                ProfileAvatarImage(
                                    avatarSelection = avatarSelection,
                                    fallbackPhotoUrl = photoUrl,
                                    size = 90.dp,
                                    borderColor = essence.avatarRing
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(essence.secondaryPillBg)
                                        .border(1.5.dp, pageBg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Change Avatar",
                                        tint = if (isDark) Color.White else essence.accentBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Surface(
                                color = essence.secondaryPillBg,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, essence.secondaryPillBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showAvatarModal = true }
                                    .testTag("change_profile_picture_pill")
                            ) {
                                Text(
                                    text = "Change Profile Picture",
                                    color = if (isDark) Color.White else essence.accentBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = profile?.username?.ifBlank { "Player" } ?: "Player",
                                color = textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = profile?.email?.ifBlank { "Verified Competitor" } ?: "Verified Competitor",
                                color = essence.accentBright.copy(alpha = if (isDark) 0.88f else 0.92f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(Modifier.height(18.dp))

                            // YouTube-style tonal primary pill tinted by extracted profile picture essence
                            Button(
                                onClick = { showPassportModal = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = essence.primaryPillBg,
                                    contentColor = essence.primaryPillContent
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .height(48.dp)
                                    .testTag("open_esports_passport_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_qr_code),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Esports Passport & QR Check-In",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // ── Card 1: App Rewards & Token Converter ──────────────────
                    item {
                        val totalVt = profile?.totalPlayableVt ?: 0.0
                        val tokens = profile?.tokens ?: 0
                        val streak = profile?.loginStreak ?: 0
                        val levelProgress = (tokens % 100) / 100f
                        val streakDaysMod = if (streak == 0) 0 else ((streak - 1) % 7) + 1
                        val streakProgress = (streakDaysMod / 7f).coerceIn(0.04f, 1f)
                        val canConvert = tokens >= 10 && !isBusy

                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("App Rewards & Token Converter", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Earn Tokens via Daily Rewards and convert 10 Tokens = 1 VT.",
                                color = textMuted,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Wallet Balance", color = textMuted, fontSize = 11.5.sp)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = VelorixUtils.formatVt(totalVt),
                                        color = textPrimary,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Token Balance", color = textMuted, fontSize = 11.5.sp)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "$tokens Tokens",
                                        color = essence.accentBright,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Exchange Rate", color = textMuted, fontSize = 11.sp)
                                    Text("10 Tokens = 1 VT Token", color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = {
                                        if (tokens >= 10) {
                                            onConvertTokens((tokens / 10) * 10)
                                        } else {
                                            onToast("Collect at least 10 Tokens to convert into VT.")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (canConvert) essence.primaryPillBg else essence.secondaryPillBg,
                                        contentColor = if (canConvert) essence.primaryPillContent else textMuted
                                    ),
                                    shape = innerBtnShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("profile_convert_tokens_button")
                                ) {
                                    Text(
                                        text = if (tokens >= 10) "Convert to VT" else "Need 10+ Tokens",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = cardBorder)

                            // Level Progress
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Level Progress", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(innerBg)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(levelProgress.coerceIn(0.03f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(textPrimary)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(textPrimary.copy(alpha = 0.7f))
                                    )
                                }
                                Text(
                                    text = "${tokens % 100} / 100 Tokens to next Rank Badge",
                                    color = textMuted,
                                    fontSize = 11.5.sp
                                )
                            }

                            // Login Streak
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Login Streak: $streak Days",
                                    color = essence.accentBright,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(innerBg)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (streak == 0) 0.04f else streakProgress)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(essence.accentBright)
                                    )
                                }
                                Text(
                                    text = "$streakDaysMod / 7 Days toward Weekly Bonus",
                                    color = textMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    // ── Card 2: App Appearance & Theme ─────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("App Appearance & Theme", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Customize your visual experience or match automatically with your device theme.",
                                color = textMuted,
                                fontSize = 12.sp
                            )
                            VelorixAppearanceThemeControls(
                                themeMode = themeMode,
                                onChangeThemeMode = onChangeThemeMode
                            )
                        }
                    }

                    // ── Card 3: General Information ────────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("General Information", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isEditing) "Profile edits can be saved once every 30 seconds." else "Your personal details and how we can reach you.",
                                color = if (isEditing) essence.accentBright else textMuted,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(2.dp))

                            ProfileInfoFieldRow(
                                label = "Display Name",
                                value = username,
                                isEditing = isEditing,
                                onValueChange = { username = it.take(40) },
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder
                            )
                            ProfileInfoFieldRow(
                                label = "Phone / Email",
                                value = profile?.email?.ifBlank { "Verified Account" } ?: "Verified Account",
                                isEditing = false,
                                onValueChange = {},
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder
                            )
                            ProfileInfoFieldRow(
                                label = "Social Media",
                                value = socialHandle,
                                isEditing = isEditing,
                                onValueChange = { socialHandle = it.take(40) },
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder
                            )
                            ProfileInfoFieldRow(
                                label = "Bio",
                                value = bio,
                                isEditing = isEditing,
                                onValueChange = { bio = it.take(120) },
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder
                            )
                        }
                    }

                    // ── Card 4: Gaming Identity ────────────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Gaming Identity", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Link your Free Fire UID to participate in competitive tournaments.", color = textMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(2.dp))

                            ProfileInfoFieldRow(
                                label = "Free Fire UID",
                                value = gameId.ifBlank { if (isEditing) "" else "Not Linked" },
                                isEditing = isEditing,
                                onValueChange = { gameId = it.filter { ch -> ch.isDigit() }.take(20) },
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder,
                                isMonospace = true
                            )
                            ProfileInfoFieldRow(
                                label = "In-Game Name",
                                value = ign.ifBlank { if (isEditing) "" else (profile?.username ?: "Player") },
                                isEditing = isEditing,
                                onValueChange = { ign = it.take(40) },
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                borderColor = cardBorder
                            )
                        }
                    }

                    // ── Card 5: Career Statistics ──────────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Career Statistics", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Your overall performance and achievements across all tournaments.", color = textMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CareerCircleStat(
                                    iconRes = R.drawable.ic_untitledui_target,
                                    value = "${profile?.matchesPlayed ?: 0}",
                                    label = "Matches Played",
                                    circleBg = innerBg,
                                    circleBorder = cardBorder,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted
                                )
                                CareerCircleStat(
                                    iconRes = R.drawable.ic_untitledui_trophy,
                                    value = "${profile?.totalWins ?: 0}",
                                    label = "Total Wins",
                                    circleBg = innerBg,
                                    circleBorder = cardBorder,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted
                                )
                                CareerCircleStat(
                                    iconRes = R.drawable.ic_nav_matches_outline,
                                    value = "${profile?.totalKills ?: 0}",
                                    label = "Total Kills",
                                    circleBg = innerBg,
                                    circleBorder = cardBorder,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            Surface(
                                color = innerBg,
                                shape = innerRowShape,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(innerRowShape)
                                    .clickable { onOpenLeaderboard() }
                                    .testTag("profile_open_leaderboard_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_untitledui_trophy),
                                            contentDescription = "Leaderboard",
                                            tint = VelorixGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Arena Leaderboard",
                                                color = textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Top players by earnings, wins & kills",
                                                color = textMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ── Card 6: Tournament History ─────────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Tournament History", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Completed matches with final ranks, leaderboards, and prize payout records.", color = textMuted, fontSize = 12.sp)

                            if (completedEnrolled.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_folder),
                                        contentDescription = null,
                                        tint = textMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "No completed tournament records yet.",
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Join a tournament and finish the match to see your official record here.",
                                        color = textMuted,
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                completedEnrolled.take(2).forEach { m ->
                                    val part = myParticipations[m.id]
                                    Surface(
                                        color = innerBg,
                                        shape = innerRowShape,
                                        border = BorderStroke(1.dp, cardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTournament(m) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(m.title, color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${m.game} • Slot #${part?.slotNumber ?: 1}", color = textMuted, fontSize = 11.5.sp)
                                            }
                                            Text(
                                                text = if ((part?.prizeWon ?: 0.0) > 0) "+${VelorixUtils.formatVt(part!!.prizeWon)}" else "Settled",
                                                color = VelorixEmerald,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { subPage = ProfileSubPage.HISTORY },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color.White else Color(0xFF0F172A),
                                    contentColor = if (isDark) Color.Black else Color.White
                                ),
                                shape = innerRowShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("view_full_tournament_history_button")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_trophy),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "VIEW FULL TOURNAMENT HISTORY & PAYOUTS",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // ── Card 7: Referral & Invite Program ──────────────────────
                    item {
                        val myCode = profile?.referralCode?.ifBlank {
                            VelorixUtils.generateReferralCode(profile.id.ifBlank { "VELORIX" })
                        } ?: "VRX-ANAN-0VW2"

                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Referral & Invite Program", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Invite friends to Velorix and earn 50 Bonus Tokens for every verified referral!", color = textMuted, fontSize = 12.sp)

                            Surface(
                                color = innerBg,
                                shape = innerTileShape,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "YOUR REFERRAL CODE",
                                            color = textMuted,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = myCode,
                                            color = textPrimary,
                                            fontSize = 16.sp,
                                            fontFamily = GffDevanagariFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(innerNestedCopyShape)
                                                .clickable {
                                                    VelorixUtils.copyToClipboard(context, "Referral Code", myCode)
                                                    onToast("Referral code $myCode copied!")
                                                }
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                                .testTag("copy_referral_code_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = textMuted, modifier = Modifier.size(14.dp))
                                            Text("Copy", color = textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Button(
                                            onClick = {
                                                VelorixUtils.shareText(
                                                    context,
                                                    "Join VeloRix Esports!",
                                                    "Join me on VeloRix Esports Tournaments! Use my invite code $myCode to unlock 50 Bonus Tokens."
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDark) Color.White else Color(0xFF0F172A),
                                                contentColor = if (isDark) Color.Black else Color.White
                                            ),
                                            shape = innerNestedBtnShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("share_referral_code_button")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Share", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = textMuted, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                Text(
                                    text = "Share your referral code with friends. When they sign up using your code, you both receive 50 Bonus Tokens!",
                                    color = textMuted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            if (com.tournaments.velorix.data.VelorixFeatureFlags.ENABLE_BETA_EXTRAS) {
                                Text(
                                    text = "HAVE A FRIEND'S INVITE CODE?",
                                    color = textMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = friendInviteCode,
                                        onValueChange = { friendInviteCode = it.uppercase().take(18) },
                                        placeholder = { Text("e.g. VLX7890", color = textMuted, fontSize = 13.sp) },
                                        singleLine = true,
                                        shape = innerRowShape,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = VelorixRoyalBlueBright,
                                            unfocusedBorderColor = cardBorder,
                                            focusedTextColor = textPrimary,
                                            unfocusedTextColor = textPrimary,
                                            focusedContainerColor = innerBg,
                                            unfocusedContainerColor = innerBg
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val clean = friendInviteCode.trim()
                                            if (clean.equals(myCode, ignoreCase = true)) {
                                                onToast("You cannot redeem your own referral code.")
                                            } else if (clean.length < 5) {
                                                onToast("Enter a valid referral code (min 5 characters).")
                                            } else {
                                                friendInviteCode = ""
                                                onToast("Invite codes aren't active in this release yet.")
                                            }
                                        },
                                        enabled = friendInviteCode.trim().isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDark) Color(0xFF232732) else Color(0xFF0F172A),
                                            contentColor = Color.White,
                                            disabledContainerColor = innerBg,
                                            disabledContentColor = textMuted
                                        ),
                                        shape = innerRowShape,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("redeem_friend_code_button")
                                    ) {
                                        Text("Redeem", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    // ── Card 8: Notification Center ────────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Notification Center", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Review all past announcements, match updates, and system notifications.", color = textMuted, fontSize = 12.sp)

                            Surface(
                                color = innerBg,
                                shape = innerTileShape,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenNotifications)
                                    .testTag("profile_view_alert_history_row")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(textPrimary.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_untitledui_bell),
                                            contentDescription = "Notifications",
                                            tint = textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("View Alert History", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            VelorixNotificationBadge(visible = unreadNotificationsCount > 0) {
                                                Surface(
                                                    color = if (isDark) Color.White else Color(0xFF0F172A),
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Text(
                                                        text = "$unreadNotificationsCount New",
                                                        color = if (isDark) Color.Black else Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text("Tap to open full notification inbox", color = textMuted, fontSize = 11.5.sp)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                                }
                            }
                        }
                    }

                    // ── Card 9: Help & Customer Support ────────────────────────
                    item {
                        ProfileSectionCard(cardBg, cardBorder) {
                            Text("Help & Customer Support", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Report match or wallet issues and check your ticket status.", color = textMuted, fontSize = 12.sp)

                            if (com.tournaments.velorix.data.VelorixFeatureFlags.ENABLE_BETA_EXTRAS) {
                                // Launch Gemini Assistant (sleek dark pill in both themes)
                                Surface(
                                    color = Color(0xFF10131A),
                                    shape = innerTileShape,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenSupport)
                                        .testTag("launch_gemini_assistant_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_gemini_brand),
                                            contentDescription = "Gemini AI",
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Launch Gemini Assistant", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                            Text("Instant AI help for rooms, rules & wallet", color = VelorixTextSecondary, fontSize = 11.5.sp)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VelorixTextSecondary)
                                    }
                                }

                                // Redeem Code & Gift Vouchers (clean monochrome row)
                                Surface(
                                    color = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
                                    shape = innerTileShape,
                                    border = BorderStroke(0.5.dp, if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showVoucherModal = true }
                                        .testTag("redeem_code_voucher_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(innerNestedBadgeShape)
                                                .background(if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.CardGiftcard,
                                                contentDescription = null,
                                                tint = if (isDark) Color.White else Color.Black,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Redeem Code & Gift Vouchers",
                                                color = if (isDark) Color.White else Color.Black,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Claim promo rewards from Google Play, UPI & Social Media",
                                                color = textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                                    }
                                }
                            }

                            // Report / Request | My Tickets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = if (isDark) Color(0xFF211014) else Color(0xFFFEF2F2),
                                    shape = innerRowShape,
                                    border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { showReportModal = true }
                                        .testTag("report_request_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_warning_filled),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Report / Request",
                                            color = if (isDark) Color(0xFFFCA5A5) else VelorixCrimson,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    color = innerBg,
                                    shape = innerRowShape,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { showTicketsModal = true }
                                        .testTag("my_tickets_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ConfirmationNumber,
                                            contentDescription = null,
                                            tint = textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = if (tickets.isEmpty()) "My Tickets" else "My Tickets (${tickets.size})",
                                            color = textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── Creator-Only Local Diagnostics & Audio Tester Card ─────
                    // Strictly visible ONLY to creator email; local preview & WAV player only (zero Firestore admin writes!)
                    if (isCreator) {
                        item {
                            ProfileSectionCard(cardBg, cardBorder) {
                                Text("Admin Panel: Situation Controls", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Preview UI gates (Maintenance, Ban, Suspension) & audition MJ Signature Audio Engine.",
                                    color = textMuted,
                                    fontSize = 12.sp
                                )
                                Surface(
                                    color = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
                                    shape = innerTileShape,
                                    border = BorderStroke(0.5.dp, if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDiagnosticsModal = true }
                                        .testTag("open_situation_tester_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(innerTesterIconShape)
                                                .background(if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Tune,
                                                contentDescription = null,
                                                tint = if (isDark) Color.White else Color.Black,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    "System Situation Tester",
                                                    color = if (isDark) Color.White else Color.Black,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Surface(
                                                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                                    shape = innerTesterTagShape
                                                ) {
                                                    Text(
                                                        text = "LIVE UI",
                                                        color = if (isDark) Color.White else Color.Black,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text("Test Ban, Maintenance & Studio Audio", color = textMuted, fontSize = 11.5.sp)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                                    }
                                }
                            }
                        }
                    }

                    // ── Card 10: About & Lead Architect Cards (Sleek Dark Cards matching 00:51 & 02:30) ──
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = Color(0xFF10131A),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { subPage = ProfileSubPage.ABOUT }
                                    .testTag("profile_about_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(aboutCardIconShape)
                                            .background(Color.White.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_user_question),
                                            contentDescription = "About",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("About", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        Text("App info and licenses", color = VelorixTextSecondary, fontSize = 12.sp)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VelorixTextSecondary)
                                }
                            }

                            Surface(
                                color = Color(0xFF10131A),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDeveloperModal = true }
                                    .testTag("profile_developer_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.developer_pfp),
                                        contentDescription = "Lead Architect & Developer",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(1.2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Text("Lead Architect & Developer", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                            Surface(
                                                color = VelorixRoyalBlue.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "VX-ANANT",
                                                    color = Color(0xFF93C5FD),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Source code, Guild, X, IG, support & socials",
                                            color = VelorixTextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VelorixTextSecondary)
                                }
                            }
                        }
                    }

                    // ── Card 11: Danger Zone (Crimson Bordered Card matching 00:54 & 02:30) ──
                    item {
                        Surface(
                            color = if (isDark) Color(0xFF13080C) else Color(0xFFFFF5F6),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column {
                                    Text("Danger Zone", color = VelorixCrimson, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(2.dp))
                                    Text("Irreversible actions related to your account security.", color = textMuted, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        VelorixUtils.copyToClipboard(context, "Velorix DPDP Export", onExportJson())
                                        onToast("DPDP Act 2023 JSON data export copied!")
                                    },
                                    border = BorderStroke(1.dp, cardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textPrimary),
                                    shape = innerRowShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("dpdp_export_button")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("EXPORT ACCOUNT DATA", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                                }

                                OutlinedButton(
                                    onClick = onSignOut,
                                    border = BorderStroke(1.dp, cardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textPrimary),
                                    shape = innerRowShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("LOGOUT OF THIS DEVICE", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                                }

                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VelorixCrimson),
                                    shape = innerRowShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("delete_account_button")
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_trash),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("DELETE ACCOUNT", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                                }
                            }
                        }
                    }

                    // ── Sovereign Compliance Footer ────────────────────────────
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = VelorixCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "SOVEREIGN SKILL CITADEL // INDIA DPDP ACT 2023",
                                    color = VelorixCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Text(
                                text = "All tournaments are strictly 18+ games of skill. Play responsibly.",
                                color = textMuted,
                                fontSize = 10.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            }
            }
        }

        // ── BitChord Frosted Glass Modals ─────────────────────────────────────
        EsportsPassportQrModal(
            visible = showPassportModal,
            profile = profile,
            onToast = onToast,
            onDismiss = { showPassportModal = false }
        )

        ChooseAvatarBitChordModal(
            visible = showAvatarModal,
            currentSelection = avatarSelection,
            fallbackPhotoUrl = photoUrl,
            onSaveAvatar = { chosen ->
                onUpdateAvatarSelection(chosen)
                onToast("Profile avatar updated!")
            },
            onToast = onToast,
            onDismiss = { showAvatarModal = false }
        )

        DeveloperInfoBitChordModal(
            visible = showDeveloperModal,
            onToast = onToast,
            onDismiss = { showDeveloperModal = false },
            systemConfig = systemConfig
        )

        ReportRequestBitChordModal(
            visible = showReportModal,
            isBusy = isBusy,
            onSubmitTicket = onSubmitTicket,
            onDismiss = { showReportModal = false }
        )

        MyTicketsBitChordModal(
            visible = showTicketsModal,
            tickets = tickets,
            onNewTicket = { showReportModal = true },
            onDismiss = { showTicketsModal = false }
        )

        RedeemVoucherBitChordModal(
            visible = showVoucherModal,
            onRedeemCode = { _ ->
                onToast("Promo codes aren't active in this release yet.")
            },
            onDismiss = { showVoucherModal = false }
        )

        LiquidGlassSettingsBitChordModal(
            visible = showLiquidGlassModal,
            onToast = onToast,
            onDismiss = { showLiquidGlassModal = false }
        )

        LocalDiagnosticsAudioTesterModal(
            visible = showDiagnosticsModal,
            isMaintenanceLive = systemConfig.maintenanceMode,
            isBannedLive = profile?.banned == true,
            isSuspendedLive = profile?.suspended == true,
            onPreviewSituation = { localPreviewGate = it },
            onToast = onToast,
            onDismiss = { showDiagnosticsModal = false }
        )

        if (localPreviewGate != SituationPreviewType.NONE) {
            SituationGateOverlay(
                type = localPreviewGate,
                reason = "Local UI preview active. Tap Dismiss below to return.",
                primaryButtonLabel = "Dismiss",
                profile = profile,
                avatarSelection = avatarSelection,
                fallbackPhotoUrl = photoUrl,
                onSignOut = { localPreviewGate = SituationPreviewType.NONE }
            )
        }
    }

    Ios26LiquidGlassAlert(
        visible = showDeleteConfirm,
        title = "Delete VeloRix Account?",
        message = "This permanently erases your VeloRix profile data and signs you out in accordance with the India DPDP Act 2023.",
        actions = listOf(
            IosAlertAction(
                label = "Cancel",
                role = IosAlertActionRole.DEFAULT,
                onClick = { showDeleteConfirm = false }
            ),
            IosAlertAction(
                label = "Delete",
                role = IosAlertActionRole.DESTRUCTIVE,
                onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }
            )
        ),
        onDismissRequest = { showDeleteConfirm = false }
    )
}

@Composable
private fun ProfileSectionCard(
    containerColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ProfileInfoFieldRow(
    label: String,
    value: String,
    isEditing: Boolean,
    onValueChange: (String) -> Unit,
    textPrimary: Color,
    textMuted: Color,
    borderColor: Color,
    isMonospace: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = textMuted, fontSize = 11.5.sp)
        if (isEditing) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                shape = concentricShape(outerRadius = 22.dp, padding = 18.dp, borderWidth = 1.dp, desiredRadius = 12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VelorixRoyalBlueBright,
                    unfocusedBorderColor = borderColor,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = value.ifBlank { "—" },
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = GffDevanagariFont,
                letterSpacing = if (isMonospace) 0.5.sp else 0.sp
            )
        }
    }
}

@Composable
private fun CareerCircleStat(
    iconRes: Int,
    value: String,
    label: String,
    circleBg: Color,
    circleBorder: Color,
    textPrimary: Color,
    textMuted: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(1.dp, circleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = value,
            color = textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = textMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
fun SituationGateOverlay(
    type: SituationPreviewType,
    reason: String,
    primaryButtonLabel: String = "Sign Out",
    profile: UserProfile? = null,
    avatarSelection: String? = null,
    fallbackPhotoUrl: String? = null,
    suspendedUntilMillis: Long = profile?.suspendedUntil ?: 0L,
    hwidBanned: Boolean = profile?.hwidBanned == true,
    onSignOut: () -> Unit
) {
    if (type == SituationPreviewType.BANNED || type == SituationPreviewType.SUSPENDED) {
        val isPerm = type == SituationPreviewType.BANNED
        val resolvedUntil = if (!isPerm && suspendedUntilMillis <= 0L && primaryButtonLabel != "Sign Out") {
            System.currentTimeMillis() + (6L * 86_400_000L) + (23L * 3_600_000L) + (41L * 60_000L)
        } else {
            suspendedUntilMillis
        }
        com.tournaments.velorix.ui.components.AccountSanctionCardOverlay(
            isPermanent = isPerm,
            reason = reason,
            profile = profile,
            avatarSelection = avatarSelection,
            fallbackPhotoUrl = fallbackPhotoUrl,
            suspendedUntilMillis = resolvedUntil,
            hwidBanned = hwidBanned,
            confirmLabel = if (primaryButtonLabel.equals("Sign Out", ignoreCase = true)) "CONFIRM" else primaryButtonLabel.uppercase(),
            onConfirmSignOut = onSignOut
        )
        return
    }

    val (title, defaultMessage) = when (type) {
        SituationPreviewType.MAINTENANCE -> "Scheduled Arena Maintenance" to "Velorix Esports is upgrading tournament servers. Please check back shortly."
        SituationPreviewType.FORCE_UPDATE -> "Update Required" to "A newer VeloRix build is available to keep matches fair and synced."
        SituationPreviewType.VPN_BLOCKED -> "VPN Connection Detected" to "Please disable active VPN or proxy tunnels to access competitive lobbies."
        else -> "Arena Notice" to ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("situation_gate_overlay"),
        contentAlignment = Alignment.Center
    ) {
        VelorixEtherFabricAmbientBackground(forceDark = true)
        VelorixBeamCard(
            colorVariant = VelorixBeamColorVariant.SUNSET,
            cornerRadius = 24.dp,
            containerColor = Color(0xEB14151A),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_warning_filled),
                    contentDescription = title,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, color = VelorixTextPrimary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reason.ifBlank { defaultMessage },
                    style = MaterialTheme.typography.bodyMedium,
                    color = VelorixTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = VelorixIndigo, contentColor = Color.White),
                    shape = concentricShape(outerRadius = 24.dp, padding = 24.dp, borderWidth = 1.5.dp, desiredRadius = 14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(primaryButtonLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
