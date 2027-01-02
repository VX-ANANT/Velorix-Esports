package com.tournaments.velorix

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.tournaments.velorix.data.VelorixCrashReporter
import com.tournaments.velorix.data.VelorixNotificationHelper
import com.tournaments.velorix.fcm.VelorixFcmManager
import com.tournaments.velorix.ui.components.WinnerCelebrationDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import com.tournaments.velorix.ui.components.ios.Ios26LiquidGlassAlert
import com.tournaments.velorix.ui.components.ios.IosAlertAction
import com.tournaments.velorix.ui.components.ios.IosAlertActionRole
import com.tournaments.velorix.ui.components.ios.IosDynamicIslandPill
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.tournaments.velorix.audio.VelorixSfx
import com.tournaments.velorix.audio.VelorixSoundEngine
import com.tournaments.velorix.data.isAdminEmail
import com.tournaments.velorix.data.AdminPushController
import com.tournaments.velorix.data.AdminPushPriority
import com.tournaments.velorix.data.SituationPreviewType
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.VelorixRepository
import com.tournaments.velorix.data.attemptSilentGoogleSignIn
import com.tournaments.velorix.data.configureAppCheck
import com.tournaments.velorix.data.interactiveGoogleSignIn
import com.tournaments.velorix.data.registerWithEmailPassword
import com.tournaments.velorix.data.safeGoogleSignOut
import com.tournaments.velorix.data.sendPasswordReset
import com.tournaments.velorix.data.signInWithEmailPassword
import com.tournaments.velorix.ui.components.AccountAlertModal
import com.tournaments.velorix.ui.components.AccountSanctionCardOverlay
import com.tournaments.velorix.ui.components.AdminFloatingBanner
import com.tournaments.velorix.ui.components.BitChordAccountPopup
import com.tournaments.velorix.ui.components.InAppAlertData
import com.tournaments.velorix.ui.components.InAppNotificationOverlay
import com.tournaments.velorix.ui.components.LeaderboardSheet
import com.tournaments.velorix.ui.components.LegalAndAboutDialog
import com.tournaments.velorix.ui.components.MaintenanceModeOverlay
import com.tournaments.velorix.ui.components.UpdateAvailableDialog
import com.tournaments.velorix.ui.components.LiquidGlassBottomBar
import com.tournaments.velorix.ui.components.LiveMatchMiniPlayerBar
import com.tournaments.velorix.ui.components.MissionsDirectiveModal
import com.tournaments.velorix.ui.components.NotificationCenterDialog
import com.tournaments.velorix.ui.components.RealtimeSyncActiveModal
import com.tournaments.velorix.ui.components.UpiPaymentQrDialog
import com.tournaments.velorix.ui.components.VelorixGenesisGiftOverlay
import com.tournaments.velorix.ui.components.VelorixNavigationRail
import com.tournaments.velorix.ui.components.VelorixPaperConfettiLayer
import com.tournaments.velorix.ui.components.VelorixSplashScreen
import com.tournaments.velorix.ui.components.VelorixTab
import com.tournaments.velorix.ui.components.VelorixTransactionReceiptDialog
import com.tournaments.velorix.ui.components.WalletBalanceQuickModal
import com.tournaments.velorix.ui.screens.AiSupportSheetDialog
import com.tournaments.velorix.ui.screens.AuthScreen
import com.tournaments.velorix.ui.screens.DeveloperInfoBitChordModal
import com.tournaments.velorix.ui.screens.HomeScreen
import com.tournaments.velorix.ui.screens.OnboardingScreen
import com.tournaments.velorix.ui.screens.ProfileAndTicketsScreen
import com.tournaments.velorix.ui.screens.SituationGateOverlay
import com.tournaments.velorix.ui.screens.TournamentDetailsScreen
import com.tournaments.velorix.ui.screens.TournamentsScreen
import com.tournaments.velorix.ui.screens.WalletScreen
import com.tournaments.velorix.ui.screens.markDailyPopupSeen
import com.tournaments.velorix.ui.screens.shouldShowDailyPopup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.tournaments.velorix.ui.components.LocalAppBackdrop
import com.tournaments.velorix.ui.components.LocalVelorixDisableBlendEffects
import com.tournaments.velorix.ui.components.LocalVelorixGlassBlurIntensity
import com.tournaments.velorix.ui.components.LocalVelorixGlassPerformance
import com.tournaments.velorix.ui.components.LocalVelorixHazeState
import com.tournaments.velorix.ui.components.LocalVelorixLiquidGlassEnabled
import com.tournaments.velorix.ui.components.LocalVelorixProgressiveBlur
import com.tournaments.velorix.ui.components.LocalVelorixReduceAnimation
import com.tournaments.velorix.ui.components.LocalVelorixReduceDynamicBlur
import com.tournaments.velorix.ui.components.VelorixBottomFadeScrim
import com.tournaments.velorix.ui.components.VelorixBrandToastPill
import com.tournaments.velorix.ui.components.VelorixFloatingBarsTapGuard
import com.tournaments.velorix.ui.components.VelorixTopFadeScrim
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.tournaments.velorix.ui.components.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.tournaments.velorix.ui.components.isGlassSupported
import com.tournaments.velorix.ui.components.velorixFocusBlurModifier
import com.tournaments.velorix.ui.components.velorixHorizontalCutoutInsets
import com.tournaments.velorix.ui.components.velorixPushSlideTransition
import com.tournaments.velorix.ui.motion.VeloRixMotion
import com.tournaments.velorix.ui.performance.DisplayRefreshRates
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixTheme
import com.tournaments.velorix.viewmodel.VelorixViewModel
import com.tournaments.velorix.widget.VelorixHyperOsWidgetProvider
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Capture uncaught crashes locally so test builds without ADB can report the exact error on next launch
        VelorixCrashReporter.install(this)

        // Configure Firebase App Check with launch intent BEFORE any UI or Firebase calls
        configureAppCheck(this, intent)
        VelorixNotificationHelper.ensureChannels(this)
        pendingDeepLinkRoute = extractRouteFromIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val prefs = remember { getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
            var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "DARK") ?: "DARK") }

            VelorixTheme(themeMode = themeMode) {
                val isDark = LocalVelorixDarkTheme.current
                LaunchedEffect(isDark) {
                    if (isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.BLACK
                            ),
                            navigationBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.BLACK
                            )
                        )
                    }
                }

                VelorixRootApp(
                    themeMode = themeMode,
                    pendingDeepLinkRoute = pendingDeepLinkRoute,
                    onDeepLinkConsumed = { pendingDeepLinkRoute = null },
                    onChangeThemeMode = { mode ->
                        themeMode = mode
                        prefs.edit().putString("theme_mode", mode).apply()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRouteFromIntent(intent)?.let { pendingDeepLinkRoute = it }
    }

    private fun extractRouteFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val allowedSimpleRoutes = setOf(
            "HOME", "MATCHES", "TOURNAMENTS", "WALLET", "PROFILE", "SUPPORT", "TICKETS", "NOTIFICATIONS"
        )
        val safeIdRegex = Regex("^[A-Za-z0-9_-]{1,64}$")

        fun sanitizeRoute(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val clean = raw.trim().filterNot { it.isISOControl() }.take(100)
            val upper = clean.uppercase()
            if (upper in allowedSimpleRoutes) return upper
            if (upper.startsWith("TOURNAMENT:")) {
                val id = clean.substringAfter(':').trim()
                return if (safeIdRegex.matches(id)) "TOURNAMENT:$id" else null
            }
            if (upper.startsWith("RESULT:")) {
                val id = clean.substringAfter(':').trim()
                return if (safeIdRegex.matches(id)) "RESULT:$id" else null
            }
            return null
        }

        val fromExtra = intent.getStringExtra("velorix_route")
            ?: intent.getStringExtra("actionRoute")
        sanitizeRoute(fromExtra)?.let { return it }

        val data = intent.data ?: return null
        if (data.scheme.equals("velorixtournaments", ignoreCase = true)) {
            val host = data.host.orEmpty().trim()
            val path = data.lastPathSegment.orEmpty().trim()
            if (host.equals("tournament", ignoreCase = true) && safeIdRegex.matches(path)) {
                return "TOURNAMENT:$path"
            }
            if (host.equals("result", ignoreCase = true) && safeIdRegex.matches(path)) {
                return "RESULT:$path"
            }
            return sanitizeRoute(host)
        }
        return null
    }

    override fun onResume() {
        super.onResume()
        enforcePeakDisplayRefreshRate()
    }

    /**
     * BitChord `DisplayRefreshRates` integration: honors the user's High performance mode
     * and selected 60 Hz / 90 Hz / 120 Hz target refresh rate from Settings -> Performance.
     */
    private fun enforcePeakDisplayRefreshRate() {
        val prefs = getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        val highPerf = prefs.getBoolean(DisplayRefreshRates.PREF_HIGH_PERFORMANCE_MODE, true)
        val targetHz = prefs.getInt(DisplayRefreshRates.PREF_TARGET_REFRESH_RATE_HZ, 120)
        DisplayRefreshRates.apply(this, highPerf, targetHz)
    }
}

@Composable
private fun rememberDebouncedOfflineState(): Boolean {
    val context = LocalContext.current
    var rawConnected by remember { mutableStateOf(isDeviceOnline(context)) }
    var showOfflineBanner by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                rawConnected = true
            }

            override fun onLost(network: Network) {
                rawConnected = isDeviceOnline(context)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                rawConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { cm?.unregisterNetworkCallback(callback) }
        }
    }

    LaunchedEffect(rawConnected) {
        if (rawConnected) {
            showOfflineBanner = false
        } else {
            // 2.5s debounce prevents false offline flicker during Wi-Fi <-> 5G handoff
            delay(2500L)
            if (!rawConnected) {
                showOfflineBanner = true
            }
        }
    }
    return showOfflineBanner
}

private fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
private fun VelorixRootApp(
    themeMode: String,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onChangeThemeMode: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }
    var showAuthLegalDialog by remember { mutableStateOf(false) }
    var lastCrashReport by remember { mutableStateOf(VelorixCrashReporter.getLastCrash(context)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptSilentGoogleSignIn(context)
        }
    }

    Crossfade(targetState = showSplash, label = "splash_crossfade") { isSplashing ->
        if (isSplashing) {
            VelorixSplashScreen(onFinished = { showSplash = false })
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    infoMessage = authInfo,
                    onEmailSignInClick = { idInput, pwdInput, isRegister ->
                        scope.launch {
                            authLoading = true
                            authError = null
                            authInfo = null
                            val result = if (isRegister) {
                                registerWithEmailPassword(idInput, pwdInput)
                            } else {
                                signInWithEmailPassword(idInput, pwdInput)
                            }
                            result.onFailure { err ->
                                authError = err.localizedMessage ?: "Authentication failed."
                            }
                            authLoading = false
                        }
                    },
                    onForgotPasswordClick = { emailInput ->
                        scope.launch {
                            authLoading = true
                            authError = null
                            authInfo = null
                            sendPasswordReset(emailInput)
                                .onSuccess { authInfo = "Password reset link sent to your email." }
                                .onFailure { err -> authError = err.localizedMessage ?: "Unable to reset password." }
                            authLoading = false
                        }
                    },
                    onGoogleSignInClick = {
                        scope.launch {
                            authLoading = true
                            authError = null
                            authInfo = null
                            interactiveGoogleSignIn(context)
                                .onFailure { err ->
                                    authError = if (err is GetCredentialCancellationException) {
                                        "Sign-in was cancelled. Tap Sign in with Google to try again."
                                    } else {
                                        err.localizedMessage ?: "Google Sign-In failed."
                                    }
                                }
                            authLoading = false
                        }
                    },
                    onOpenLegalClick = { showAuthLegalDialog = true }
                )
                if (showAuthLegalDialog) {
                    LegalAndAboutDialog(onDismiss = { showAuthLegalDialog = false })
                }
            } else {
                key(user.uid) {
                    VelorixAuthenticatedShell(
                        uid = user.uid,
                        photoUrl = user.photoUrl?.toString(),
                        themeMode = themeMode,
                        pendingDeepLinkRoute = pendingDeepLinkRoute,
                        onDeepLinkConsumed = onDeepLinkConsumed,
                        onChangeThemeMode = onChangeThemeMode,
                        onSignOut = {
                            scope.launch {
                                VelorixFcmManager.unregisterOnSignOut(context, user.uid)
                                safeGoogleSignOut(context)
                            }
                        }
                    )
                }
            }
        }
    }

    lastCrashReport?.let { trace ->
        val isDebugBuild = BuildConfig.DEBUG
        val refCode = remember(trace) {
            val hash = kotlin.math.abs(trace.hashCode()).toString(16).uppercase().padStart(6, '0').take(6)
            "VRX-$hash"
        }
        val displayBody = if (isDebugBuild) {
            "A debug crash trace was captured on the previous launch."
        } else {
            "VeloRix recovered from an unexpected interruption on the previous launch. No match slots or wallet funds were altered.\n\nIf this happens again, share reference code $refCode with support."
        }
        Ios26LiquidGlassAlert(
            visible = true,
            title = if (isDebugBuild) "Previous Crash Log" else "Recovered From Error",
            message = displayBody,
            onDismissRequest = {
                VelorixCrashReporter.clearLastCrash(context)
                lastCrashReport = null
            },
            content = if (isDebugBuild) {
                {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = trace,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            } else null,
            actions = listOf(
                IosAlertAction(
                    label = "Dismiss",
                    role = IosAlertActionRole.DEFAULT,
                    onClick = {
                        VelorixCrashReporter.clearLastCrash(context)
                        lastCrashReport = null
                    }
                ),
                IosAlertAction(
                    label = if (isDebugBuild) "Copy Log" else "Copy Ref",
                    role = IosAlertActionRole.PRIMARY,
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clipText = if (isDebugBuild) trace else "VeloRix Error Ref: $refCode (v${BuildConfig.VERSION_NAME})"
                        cm?.setPrimaryClip(ClipData.newPlainText(if (isDebugBuild) "Velorix Crash Log" else "Velorix Error Ref", clipText))
                    }
                )
            )
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun VelorixAuthenticatedShell(
    uid: String,
    photoUrl: String?,
    themeMode: String,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onChangeThemeMode: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val repository = remember(context.applicationContext) { VelorixRepository(context.applicationContext) }
    val vm: VelorixViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer { VelorixViewModel(uid = uid, repository = repository) }
        }
    )

    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val tournaments by vm.tournaments.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val hasLoadedTournaments by vm.hasLoadedTournaments.collectAsStateWithLifecycle()
    val hasLoadedTransactions by vm.hasLoadedTransactions.collectAsStateWithLifecycle()
    val depositOrders by vm.depositOrders.collectAsStateWithLifecycle()
    val hasLoadedNotifications by vm.hasLoadedNotifications.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val withdrawals by vm.withdrawals.collectAsStateWithLifecycle()
    val tickets by vm.supportTickets.collectAsStateWithLifecycle()
    val banners by vm.banners.collectAsStateWithLifecycle()
    val dismissedBannerIds by vm.dismissedBannerIds.collectAsStateWithLifecycle()
    val systemConfig by vm.systemConfig.collectAsStateWithLifecycle()
    val participants by vm.selectedParticipants.collectAsStateWithLifecycle()
    val myParticipations by vm.myParticipations.collectAsStateWithLifecycle()
    val lobbyMessages by vm.selectedLobbyMessages.collectAsStateWithLifecycle()
    val archiveParticipants by vm.archiveParticipants.collectAsStateWithLifecycle()
    val loadingArchiveIds by vm.loadingArchiveIds.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val errorBanner by vm.errorBanner.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val confettiCounter by vm.confettiCounter.collectAsStateWithLifecycle()
    val receiptTx by vm.receiptTransaction.collectAsStateWithLifecycle()
    val activeDepositOrder by vm.activeDepositOrder.collectAsStateWithLifecycle()

    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val leaderboardSort by vm.leaderboardSort.collectAsStateWithLifecycle()
    val deviceIntegrity by vm.deviceIntegrity.collectAsStateWithLifecycle()
    val lastCloudSyncMillis by vm.lastCloudSyncMillis.collectAsStateWithLifecycle()
    val selectedGeminiModel by vm.selectedGeminiModel.collectAsStateWithLifecycle()
    val chatSessions by vm.chatSessions.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val chatStreaming by vm.chatStreamingText.collectAsStateWithLifecycle()
    val isChatLoading by vm.isChatLoading.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()

    // Single application-scoped Real-Time Admin Push Controller (P1-P6 priority engine)
    val adminPushController = remember(context.applicationContext) {
        AdminPushController(context.applicationContext)
    }
    val adminPushState by adminPushController.uiState.collectAsStateWithLifecycle()
    val authEmail = remember(uid) { Firebase.auth.currentUser?.email }
    val isCurrentUserAdmin = remember(profile?.role, profile?.email, authEmail) {
        profile?.role.equals("ADMIN", ignoreCase = true) ||
            isAdminEmail(profile?.email) ||
            isAdminEmail(authEmail)
    }
    val joinedMatchIds = remember(myParticipations) {
        myParticipations.filterValues { it.isEligibleForRoom }.keys
    }

    DisposableEffect(adminPushController, uid) {
        adminPushController.start(uid, isCurrentUserAdmin)
        onDispose {
            adminPushController.dispose()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, adminPushController) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                adminPushController.refreshInstallPermissionState()
                vm.refreshDeviceIntegrity(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isCurrentUserAdmin) {
        adminPushController.updateIsAdmin(isCurrentUserAdmin)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Register FCM token & topic subscriptions on every sign-in and prompt POST_NOTIFICATIONS once
    LaunchedEffect(uid) {
        vm.refreshDeviceIntegrity(context)
        VelorixFcmManager.syncTokenAndTopics(context, uid)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !VelorixNotificationHelper.hasNotificationPermission(context) &&
            !prefs.getBoolean("notif_perm_prompted_$uid", false)
        ) {
            prefs.edit().putBoolean("notif_perm_prompted_$uid", true).apply()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(joinedMatchIds) {
        adminPushController.syncJoinedMatches(joinedMatchIds)
    }

    // Play room-unlock SFX and post native Android tray notification strictly for joined & paid matches
    LaunchedEffect(adminPushController) {
        adminPushController.roomUnlockEvents.collect { creds ->
            if (prefs.getBoolean("room_alerts_enabled", true) && creds.matchId in joinedMatchIds) {
                VelorixSoundEngine.play(context, VelorixSfx.ROOM_STAB)
                val matchTitle = tournaments.firstOrNull { it.id == creds.matchId }?.title
                    ?.ifBlank { "Tournament Match" } ?: "Tournament Match"
                VelorixNotificationHelper.postJoinedRoomUnlocked(
                    context = context,
                    tournamentId = creds.matchId,
                    title = matchTitle,
                    roomId = creds.roomId,
                    roomPassword = creds.roomPassword
                )
            }
        }
    }

    // STRICT JOINED & PAID-ONLY GATE: read Room ID & Password ONLY from room_credentials/current (never parent doc).
    val effectiveTournaments = remember(tournaments, adminPushState.roomCredentialsByMatch, joinedMatchIds, isCurrentUserAdmin) {
        tournaments.map { t ->
            val canSeeRoom = isCurrentUserAdmin || t.id in joinedMatchIds
            val live = if (canSeeRoom) adminPushState.roomCredentialsByMatch[t.id] else null
            if (live != null && live.roomId.isNotBlank()) {
                t.copy(roomId = live.roomId, roomPassword = live.roomPassword)
            } else if (t.roomId.isNotBlank() || t.roomPassword.isNotBlank()) {
                t.copy(roomId = "", roomPassword = "")
            } else {
                t
            }
        }
    }
    val isAccountSuspended = adminPushState.isAccountSuspended || profile?.suspended == true

    val isOffline = rememberDebouncedOfflineState()

    var currentTab by remember { mutableStateOf(VelorixTab.HOME) }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }
    var showSentinel by remember { mutableStateOf(false) }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showLeaderboardSheet by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var legalDialogTab by remember { mutableStateOf(0) }
    var showGenesisGift by remember { mutableStateOf(false) }
    var showSyncStatusModal by remember { mutableStateOf(false) }
    var showWalletQuickModal by remember { mutableStateOf(false) }
    var showAccountPopup by remember { mutableStateOf(false) }
    var pendingOpenSettings by remember { mutableStateOf(false) }
    var showMissionsDirective by remember { mutableStateOf(false) }
    var avatarSelection by remember(uid) {
        mutableStateOf(prefs.getString("custom_avatar_selection_$uid", null))
    }
    var activePopupAlert by remember { mutableStateOf<InAppAlertData?>(null) }
    val seenNotifPrefsKey = "seen_popup_notification_ids_$uid"
    var seenNotificationIds by remember(uid) {
        mutableStateOf(prefs.getStringSet(seenNotifPrefsKey, emptySet())?.toSet() ?: emptySet())
    }
    var knownUnlockedRoomIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var notificationsInitialized by remember(uid) { mutableStateOf(false) }
    var roomsInitialized by remember { mutableStateOf(false) }
    var onboardingDismissed by remember(uid) {
        mutableStateOf(prefs.getBoolean("onboarding_done_$uid", false))
    }
    // Show Developer & Community info popup once per local calendar day (YYYY-MM-DD) on first open
    var showDailyFirstOpenPopup by remember { mutableStateOf(shouldShowDailyPopup(context)) }

    val openGeminiSentinel: () -> Unit = {
        if (prefs.getBoolean("gemini_fresh_chat_on_reopen", false)) {
            vm.startNewSentinelChat()
        }
        showSentinel = true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var brandToastMessage by remember { mutableStateOf<String?>(null) }
    val showUiToast: (String) -> Unit = { msg ->
        brandToastMessage = msg
    }

    LaunchedEffect(brandToastMessage) {
        if (!brandToastMessage.isNullOrBlank()) {
            delay(2_200L)
            brandToastMessage = null
        }
    }

    // Play signature studio SFX events emitted by ViewModel
    LaunchedEffect(vm) {
        vm.sfxEvents.collect { sfx ->
            VelorixSoundEngine.play(context, sfx)
        }
    }

    // Keep HyperOS Radar Widget and free hourly invite cache live whenever Firestore tournaments update
    LaunchedEffect(effectiveTournaments) {
        VelorixHyperOsWidgetProvider.syncMatchesToWidget(context.applicationContext, effectiveTournaments)
        com.tournaments.velorix.fcm.VelorixHourlyInviteScheduler.cacheOpenTournaments(
            context.applicationContext,
            effectiveTournaments
        )

        val currentUnlocked = effectiveTournaments
            .filter { it.roomId.isNotBlank() && it.status != "COMPLETED" && it.status != "CANCELLED" }
            .map { it.id }
            .toSet()

        if (!roomsInitialized) {
            knownUnlockedRoomIds = currentUnlocked
            roomsInitialized = true
        } else {
            val newlyUnlockedId = (currentUnlocked - knownUnlockedRoomIds).firstOrNull()
            knownUnlockedRoomIds = currentUnlocked
            if (
                newlyUnlockedId != null &&
                newlyUnlockedId !in adminPushState.roomCredentialsByMatch &&
                prefs.getBoolean("room_alerts_enabled", true)
            ) {
                val match = effectiveTournaments.firstOrNull { it.id == newlyUnlockedId }
                if (match != null) {
                    VelorixSoundEngine.play(context, VelorixSfx.ROOM_STAB)
                    activePopupAlert = InAppAlertData(
                        id = "room_${match.id}",
                        title = "Room Unlocked • ${match.title}",
                        body = "Room ID ${match.roomId} is live! Tap View to copy credentials.",
                        actionLabel = "View",
                        actionRoute = "TOURNAMENT:${match.id}"
                    )
                }
            }
        }
    }

    // Trigger Minimal Dark Glass popup ONLY for genuinely new live Firestore notifications (never replay historical alerts on app open)
    LaunchedEffect(notifications, hasLoadedNotifications) {
        if (!hasLoadedNotifications) return@LaunchedEffect
        val currentIds = notifications.map { it.id }.toSet()
        if (!notificationsInitialized) {
            val merged = (seenNotificationIds + currentIds)
            seenNotificationIds = merged
            notificationsInitialized = true
            prefs.edit().putStringSet(seenNotifPrefsKey, merged).apply()
        } else {
            val nowMs = System.currentTimeMillis()
            val freshCutoffMs = nowMs - (5 * 60_000L)
            val newest = notifications.firstOrNull { item ->
                if (item.id in seenNotificationIds) return@firstOrNull false
                val ts = item.createdAt?.toDate()?.time
                ts == null || ts >= freshCutoffMs
            }
            val merged = seenNotificationIds + currentIds
            if (merged != seenNotificationIds) {
                seenNotificationIds = merged
                prefs.edit().putStringSet(seenNotifPrefsKey, merged).apply()
            }
            if (newest != null) {
                VelorixSoundEngine.play(context, VelorixSfx.ALERT_CHIME)
                activePopupAlert = InAppAlertData(
                    id = newest.id,
                    title = newest.title.ifBlank { "Velorix Alert" },
                    body = newest.body,
                    actionLabel = "Open",
                    actionRoute = newest.actionRoute.ifBlank { "HOME" }
                )
            }
        }
    }

    // Auto-dismiss Minimal Dark Glass notification popup after 6 seconds
    LaunchedEffect(activePopupAlert?.id) {
        if (activePopupAlert != null) {
            delay(6_000L)
            activePopupAlert = null
        }
    }

    LaunchedEffect(selectedTournamentId) {
        vm.watchTournamentParticipants(selectedTournamentId)
        adminPushController.setCurrentlyViewingMatchId(selectedTournamentId)
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            brandToastMessage = it
            vm.clearToast()
        }
    }

    LaunchedEffect(errorBanner) {
        errorBanner?.let {
            brandToastMessage = it
            vm.clearErrorBanner()
        }
    }

    var activeWinnerMatchId by remember { mutableStateOf<String?>(null) }
    val celebratedResultPrefKey = "celebrated_result_ids_$uid"
    var celebratedResultIds by remember(uid) {
        mutableStateOf(prefs.getStringSet(celebratedResultPrefKey, emptySet())?.toSet().orEmpty())
    }
    val markResultCelebrated: (String) -> Unit = { matchId ->
        if (matchId.isNotBlank() && matchId !in celebratedResultIds) {
            val merged = (celebratedResultIds + matchId).toList().takeLast(200).toSet()
            celebratedResultIds = merged
            prefs.edit().putStringSet(celebratedResultPrefKey, merged).apply()
        }
    }

    // Automatically display Winner Celebration Victory Card when host finalizes a player's rank/prize
    LaunchedEffect(myParticipations, effectiveTournaments, celebratedResultIds) {
        if (activeWinnerMatchId != null) return@LaunchedEffect
        val uncelebrated = myParticipations.entries
            .filter { (tId, part) ->
                part.hasFinalizedResult &&
                    (part.rank in 1..10 || part.prizeWon > 0.0) &&
                    tId !in celebratedResultIds &&
                    effectiveTournaments.any { it.id == tId }
            }
            .sortedWith(compareByDescending<Map.Entry<String, com.tournaments.velorix.data.TournamentParticipant>> { it.value.prizeWon }.thenBy { if (it.value.rank > 0) it.value.rank else 999 })
            .firstOrNull()
        if (uncelebrated != null) {
            markResultCelebrated(uncelebrated.key)
            activeWinnerMatchId = uncelebrated.key
            VelorixSoundEngine.play(context, VelorixSfx.DEPOSIT_POWER)
        }
    }

    val handleRouteNavigation: (String) -> Unit = { route ->
        when {
            route.startsWith("RESULT:") -> {
                val targetId = route.removePrefix("RESULT:").trim()
                if (targetId.isNotBlank() && myParticipations.containsKey(targetId)) {
                    activeWinnerMatchId = targetId
                } else if (targetId.isNotBlank()) {
                    selectedTournamentId = targetId
                }
            }
            route.startsWith("TOURNAMENT:") -> {
                selectedTournamentId = route.removePrefix("TOURNAMENT:").trim()
            }
            route.equals("MISSIONS", ignoreCase = true) -> {
                selectedTournamentId = null
                currentTab = VelorixTab.HOME
                showMissionsDirective = true
            }
            route.equals("WALLET", ignoreCase = true) -> {
                selectedTournamentId = null
                currentTab = VelorixTab.WALLET
            }
            route.equals("MATCHES", ignoreCase = true) || route.equals("TOURNAMENT", ignoreCase = true) -> {
                selectedTournamentId = null
                currentTab = VelorixTab.MATCHES
            }
            route.equals("PROFILE", ignoreCase = true) -> {
                selectedTournamentId = null
                currentTab = VelorixTab.PROFILE
            }
            route.equals("SUPPORT", ignoreCase = true) -> {
                openGeminiSentinel()
            }
            else -> {
                selectedTournamentId = null
                currentTab = VelorixTab.HOME
            }
        }
    }

    LaunchedEffect(pendingDeepLinkRoute, effectiveTournaments.size) {
        val route = pendingDeepLinkRoute?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (route.startsWith("RESULT:") && myParticipations.isEmpty() && effectiveTournaments.isEmpty()) {
            return@LaunchedEffect
        }
        handleRouteNavigation(route)
        onDeepLinkConsumed()
    }

    // Auto-close non-support popups/dialogs when a blocking P1-P3 admin gate activates
    LaunchedEffect(adminPushState.activePriority) {
        when (adminPushState.activePriority) {
            AdminPushPriority.P1_MAINTENANCE,
            AdminPushPriority.P2_MANDATORY_UPDATE,
            AdminPushPriority.P3_SUSPENDED,
            AdminPushPriority.P3_WARNING -> {
                showNotificationCenter = false
                showLegalDialog = false
                showAccountPopup = false
                showSyncStatusModal = false
                showWalletQuickModal = false
                showMissionsDirective = false
                showGenesisGift = false
                showDailyFirstOpenPopup = false
                vm.dismissReceipt()
                if (
                    adminPushState.activePriority == AdminPushPriority.P1_MAINTENANCE ||
                    adminPushState.activePriority == AdminPushPriority.P2_MANDATORY_UPDATE
                ) {
                    showSentinel = false
                }
            }
            else -> Unit
        }
    }

    // Keep banned/suspended players strictly on the Auth page with the exact 1:1 sanction card until they log out.
    val isBannedGate = profile?.banned == true
    val isSuspendedGate = !isBannedGate && (
        profile?.suspended == true ||
            adminPushState.activeSuspensionAlert != null
        )
    if (isBannedGate || isSuspendedGate) {
        val alertReason = adminPushState.activeSuspensionAlert?.message.orEmpty()
        val effectiveReason = if (isBannedGate) {
            profile?.banReason?.ifBlank { alertReason }.orEmpty()
        } else {
            profile?.suspendReason?.ifBlank {
                profile?.banReason?.ifBlank { alertReason }.orEmpty()
            }.orEmpty()
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AuthScreen(
                isLoading = false,
                errorMessage = null,
                onGoogleSignInClick = {}
            )
            AccountSanctionCardOverlay(
                isPermanent = isBannedGate,
                reason = effectiveReason,
                profile = profile,
                avatarSelection = avatarSelection,
                fallbackPhotoUrl = photoUrl,
                suspendedUntilMillis = profile?.suspendedUntil ?: 0L,
                hwidBanned = profile?.hwidBanned == true,
                supportEmail = systemConfig.supportEmail.ifBlank { com.tournaments.velorix.data.SUPPORT_EMAIL },
                onConfirmSignOut = onSignOut
            )
        }
        return
    }

    // Legacy system_config maintenance gate (Admin Push P1-P3 overlays render inside CompositionLocalProvider below!)
    if (systemConfig.maintenanceMode && !adminPushState.systemStatus.maintenanceMode) {
        SituationGateOverlay(
            type = SituationPreviewType.MAINTENANCE,
            reason = systemConfig.maintenanceMessage,
            onSignOut = onSignOut
        )
        return
    }

    val hasBlockingAdminGate = adminPushState.activePriority == AdminPushPriority.P1_MAINTENANCE ||
        adminPushState.activePriority == AdminPushPriority.P2_MANDATORY_UPDATE ||
        adminPushState.activePriority == AdminPushPriority.P3_SUSPENDED ||
        adminPushState.activePriority == AdminPushPriority.P3_WARNING

    // Frictionless 1-Step Onboarding for first-time players (deferred while P1-P3 admin gates are active)
    val shouldShowOnboarding = !hasBlockingAdminGate &&
        !onboardingDismissed &&
        profile != null &&
        profile!!.matchesPlayed == 0 &&
        profile!!.freeFireId.isBlank() &&
        profile!!.loginStreak == 0

    if (shouldShowOnboarding) {
        OnboardingScreen(
            profile = profile,
            themeMode = themeMode,
            isBusy = isBusy,
            onChangeThemeMode = onChangeThemeMode,
            onOpenLegal = { showLegalDialog = true },
            onComplete = { username, ign, gameUid, state ->
                vm.completeOnboarding(
                    username = username,
                    ign = ign,
                    freeFireId = gameUid,
                    state = state,
                    claimWelcomeBonus = true
                ) {
                    prefs.edit().putBoolean("onboarding_done_$uid", true).apply()
                    onboardingDismissed = true
                }
            },
            onSkip = {
                prefs.edit().putBoolean("onboarding_done_$uid", true).apply()
                onboardingDismissed = true
            }
        )
        if (showLegalDialog) {
            LegalAndAboutDialog(onDismiss = { showLegalDialog = false })
        }
        return
    }

    val selectedTournament: Tournament? = effectiveTournaments.firstOrNull { it.id == selectedTournamentId }
    val liveMiniMatch: Tournament? = remember(effectiveTournaments) {
        effectiveTournaments.firstOrNull { it.roomId.isNotBlank() && it.status != "COMPLETED" && it.status != "CANCELLED" }
    }
    val readInboxPrefKey = "read_inbox_keys_$uid"
    val dismissedInboxPrefKey = "dismissed_inbox_ids_$uid"
    var readInboxKeys by remember(uid) {
        mutableStateOf(prefs.getStringSet(readInboxPrefKey, emptySet())?.toSet().orEmpty())
    }
    var dismissedAlertIds by remember(uid) {
        mutableStateOf(prefs.getStringSet(dismissedInboxPrefKey, emptySet())?.toSet().orEmpty())
    }
    val persistDismissedAlerts: (Set<String>) -> Unit = { newIds ->
        if (newIds.isNotEmpty()) {
            val merged = (dismissedAlertIds + newIds).toList().takeLast(300).toSet()
            dismissedAlertIds = merged
            prefs.edit().putStringSet(dismissedInboxPrefKey, merged).apply()
        }
    }
    val currentInboxKeys = remember(notifications, effectiveTournaments, tickets, dismissedAlertIds) {
        buildSet {
            notifications.forEach { if ("notif_${it.id}" !in dismissedAlertIds) add("n:${it.id}") }
            effectiveTournaments
                .filter { it.roomId.isNotBlank() && it.status != "COMPLETED" && it.status != "CANCELLED" }
                .forEach { if ("room_${it.id}" !in dismissedAlertIds) add("r:${it.id}") }
            tickets
                .filter { it.adminReply.isNotBlank() }
                .forEach { if ("ticket_${it.id}" !in dismissedAlertIds) add("t:${it.id}:${it.adminReply.hashCode()}") }
        }
    }
    val markInboxRead: () -> Unit = {
        val merged = (readInboxKeys + currentInboxKeys).toList().takeLast(200).toSet()
        readInboxKeys = merged
        prefs.edit().putStringSet(readInboxPrefKey, merged).apply()
    }
    val unreadBadgeCount = remember(currentInboxKeys, readInboxKeys, adminPushState.broadcasts, adminPushState.seenBroadcastIds, dismissedAlertIds) {
        currentInboxKeys.count { it !in readInboxKeys } +
            adminPushState.broadcasts.count { it.id !in adminPushState.seenBroadcastIds && "broadcast_${it.id}" !in dismissedAlertIds }
    }

    val hazeState = remember { HazeState() }
    val homeListState = rememberLazyListState()
    var liquidGlassEnabled by remember { mutableStateOf(prefs.getBoolean("liquid_glass_enabled", true)) }
    var glassPerformance by remember { mutableStateOf(prefs.getBoolean("liquid_glass_performance", false)) }
    var reduceDynamicBlur by remember { mutableStateOf(prefs.getBoolean("reduce_dynamic_blur", false)) }
    var glassBlurIntensity by remember { mutableFloatStateOf(prefs.getFloat("liquid_glass_blur", 1f)) }
    var reduceAnimation by remember { mutableStateOf(prefs.getBoolean("reduce_animation", false)) }
    var disableBlendEffects by remember { mutableStateOf(prefs.getBoolean("disable_blend_effects", false)) }
    var progressiveBlur by remember { mutableStateOf(prefs.getBoolean("progressive_blur", true)) }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "liquid_glass_enabled" -> liquidGlassEnabled = sp.getBoolean(key, true)
                "liquid_glass_performance" -> glassPerformance = sp.getBoolean(key, false)
                "reduce_dynamic_blur" -> reduceDynamicBlur = sp.getBoolean(key, false)
                "liquid_glass_blur" -> glassBlurIntensity = sp.getFloat(key, 1f)
                "reduce_animation" -> reduceAnimation = sp.getBoolean(key, false)
                "disable_blend_effects" -> disableBlendEffects = sp.getBoolean(key, false)
                "progressive_blur" -> progressiveBlur = sp.getBoolean(key, true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val windowBackground = MaterialTheme.colorScheme.background
    val paintBackdrop: ContentDrawScope.() -> Unit = remember(windowBackground) {
        {
            drawRect(windowBackground)
            drawContent()
        }
    }
    val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)
    val navBarScroll = rememberFloatingTabBarScrollConnection()
    val useBitChordBottomBar = isGlassSupported() && liquidGlassEnabled && !reduceDynamicBlur
    val recordAppBackdrop = isGlassSupported() && !reduceDynamicBlur && (liquidGlassEnabled || progressiveBlur)

    LaunchedEffect(currentTab) {
        navBarScroll.expand()
    }

    val systemReducedMotion = remember(context) {
        com.tournaments.velorix.ui.components.isVelorixReducedMotionEnabled(context)
    }
    val effectiveReduceMotion = reduceAnimation || systemReducedMotion

    CompositionLocalProvider(
        LocalVelorixHazeState provides hazeState,
        LocalAppBackdrop provides appBackdrop,
        LocalVelorixLiquidGlassEnabled provides liquidGlassEnabled,
        LocalVelorixGlassPerformance provides glassPerformance,
        LocalVelorixReduceDynamicBlur provides reduceDynamicBlur,
        LocalVelorixGlassBlurIntensity provides glassBlurIntensity,
        LocalVelorixReduceAnimation provides effectiveReduceMotion,
        LocalVelorixDisableBlendEffects provides disableBlendEffects,
        LocalVelorixProgressiveBlur provides progressiveBlur
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (useRail) 16.dp else 94.dp)
                    )
                }
            ) { _ ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(velorixHorizontalCutoutInsets())
                ) {
                    if (useRail) {
                        VelorixNavigationRail(
                            currentTab = currentTab,
                            onSelectTab = {
                                selectedTournamentId = null
                                currentTab = it
                            }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        var nonHomeScrollPx by remember(currentTab) { mutableFloatStateOf(0f) }
                        val homeTopScrollFactor by remember(homeListState) {
                            derivedStateOf {
                                val raw = if (homeListState.firstVisibleItemIndex > 0) 1f
                                else (homeListState.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
                                kotlin.math.round(raw * 20f) / 20f
                            }
                        }
                        val activeTopBlurFactor by remember(currentTab) {
                            derivedStateOf {
                                if (currentTab == VelorixTab.HOME) homeTopScrollFactor
                                else kotlin.math.round((nonHomeScrollPx / 120f).coerceIn(0f, 1f) * 20f) / 20f
                            }
                        }
                        val smoothTopBlurFactor by animateFloatAsState(
                            targetValue = activeTopBlurFactor,
                            animationSpec = VeloRixMotion.fastEffects(),
                            label = "top_blur_scroll_factor"
                        )
                        val topBlurScrollTracker = remember(currentTab) {
                            object : NestedScrollConnection {
                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    if (currentTab != VelorixTab.HOME) {
                                        nonHomeScrollPx = (nonHomeScrollPx - consumed.y).coerceAtLeast(0f)
                                    }
                                    return Offset.Zero
                                }
                            }
                        }

                        // Main Live Screen Content Layer captured by BitChord LayerBackdrop + Haze
                        // Pause outer backdrop/haze recording while TournamentDetailsScreen is active
                        // (it manages its own detailBackdrop/detailHazeState; double-recording stutters on open).
                        val captureOuterBackdrop = recordAppBackdrop && selectedTournament == null
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(navBarScroll)
                                .nestedScroll(topBlurScrollTracker)
                                .then(if (captureOuterBackdrop) Modifier.layerBackdrop(appBackdrop) else Modifier)
                                .then(if (selectedTournament == null) Modifier.hazeSource(state = hazeState) else Modifier)
                        ) {
                            val targetTournament = selectedTournament
                            if (targetTournament != null) {
                                TournamentDetailsScreen(
                                    tournament = targetTournament,
                                    profile = profile,
                                    photoUrl = photoUrl,
                                    participants = participants,
                                    lobbyMessages = lobbyMessages,
                                    isBusy = isBusy,
                                    sharedTransitionScope = null,
                                    animatedVisibilityScope = null,
                                    onBack = {
                                        if (selectedTournamentId == targetTournament.id) {
                                            selectedTournamentId = null
                                        }
                                    },
                                    onJoin = { ign, gid, slot, teamName, paymentMode, teammates ->
                                        vm.joinTournament(
                                            tournament = targetTournament,
                                            ign = ign,
                                            gameId = gid,
                                            preferredSlot = slot,
                                            teamName = teamName,
                                            paymentMode = paymentMode,
                                            teammates = teammates
                                        )
                                    },
                                    onLeave = {
                                        vm.leaveTournament(targetTournament.id)
                                    },
                                    onSendLobbyMessage = { slot, ch, txt -> vm.sendLobbyMessage(targetTournament.id, slot, ch, txt) },
                                    onCheckRoomNow = { vm.checkRoomCredentialsNow(targetTournament.id) },
                                    isAccountSuspended = isAccountSuspended,
                                    deviceIntegrity = deviceIntegrity,
                                    onTriggerAlertBanner = { alert -> activePopupAlert = alert },
                                    onToast = showUiToast
                                )
                            } else {
                                        AnimatedContent(
                                            targetState = currentTab,
                                            transitionSpec = {
                                                val order = listOf(
                                                    VelorixTab.HOME,
                                                    VelorixTab.MATCHES,
                                                    VelorixTab.WALLET,
                                                    VelorixTab.PROFILE
                                                )
                                                val fromIdx = order.indexOf(initialState).coerceAtLeast(0)
                                                val toIdx = order.indexOf(targetState).coerceAtLeast(0)
                                                velorixPushSlideTransition<VelorixTab>(
                                                    direction = if (toIdx >= fromIdx) 1 else -1
                                                )
                                            },
                                            label = "velorix_tab_push_slide"
                                        ) { activeTab ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(velorixFocusBlurModifier())
                                            ) {
                                                when (activeTab) {
                                                    VelorixTab.HOME -> HomeScreen(
                                                        profile = profile,
                                                        photoUrl = photoUrl,
                                                        avatarSelection = avatarSelection,
                                                        hasLiveMatchBar = liveMiniMatch != null,
                                                        tournaments = effectiveTournaments,
                                                        hasLoadedTournaments = hasLoadedTournaments,
                                                        myParticipations = myParticipations,
                                                        banners = banners,
                                                        dismissedBannerIds = dismissedBannerIds,
                                                        unreadNotificationsCount = unreadBadgeCount,
                                                        isBusy = isBusy,
                                                        isOffline = isOffline,
                                                        listState = homeListState,
                                                        sharedTransitionScope = null,
                                                        animatedVisibilityScope = null,
                                                        onOpenWallet = { currentTab = VelorixTab.WALLET },
                                                        onOpenAccountMenu = { showAccountPopup = true },
                                                        onOpenWalletQuickPopup = { showWalletQuickModal = true },
                                                        onOpenSyncStatus = { showSyncStatusModal = true },
                                                        onOpenNotifications = { showNotificationCenter = true },
                                                        onOpenSupport = openGeminiSentinel,
                                                        onOpenMatches = { currentTab = VelorixTab.MATCHES },
                                                        onSelectTournament = { selectedTournamentId = it.id },
                                                        onClaimDailyStreak = { vm.claimDailyStreak() },
                                                        onDismissBanner = { vm.dismissBanner(it) },
                                                        onOpenGenesisGift = { showGenesisGift = true },
                                                        onOpenMissionsDirective = { showMissionsDirective = true },
                                                        onOpenLeaderboard = { showLeaderboardSheet = true },
                                                        deviceIntegrity = deviceIntegrity,
                                                        onRefresh = {
                                                            vm.syncTournamentHistory()
                                                            vm.refreshDeviceIntegrity(context)
                                                        },
                                                        onToast = showUiToast
                                                    )

                                                    VelorixTab.MATCHES -> TournamentsScreen(
                                                        tournaments = effectiveTournaments,
                                                        hasLoadedTournaments = hasLoadedTournaments,
                                                        myParticipations = myParticipations,
                                                        archiveParticipants = archiveParticipants,
                                                        loadingArchiveIds = loadingArchiveIds,
                                                        onLoadArchiveStandings = { vm.loadArchiveStandings(it) },
                                                        onSelectTournament = { selectedTournamentId = it.id },
                                                        onToggleCheckIn = { _, _ -> },
                                                        onNavigateHome = { currentTab = VelorixTab.HOME },
                                                        onSyncHistory = { vm.syncTournamentHistory() },
                                                        onOpenLeaderboard = { showLeaderboardSheet = true },
                                                        onToast = showUiToast
                                                    )

                                                    VelorixTab.WALLET -> WalletScreen(
                                                        profile = profile,
                                                        transactions = transactions,
                                                        hasLoadedTransactions = hasLoadedTransactions,
                                                        depositOrders = depositOrders,
                                                        withdrawals = withdrawals,
                                                        isBusy = isBusy,
                                                        onStartDeposit = { vm.startUpiDeposit(it) },
                                                        onReopenDeposit = { vm.reopenDepositOrder(it) },
                                                        onRequestWithdrawal = { amt, upi -> vm.requestWithdrawal(amt, upi) },
                                                        onConvertTokens = { vm.convertTokens(it) },
                                                        onOpenReceipt = { vm.showReceipt(it) },
                                                        onRefreshWallet = { vm.refreshWallet() },
                                                        isAccountSuspended = isAccountSuspended,
                                                        onToast = showUiToast
                                                    )

                                                    VelorixTab.PROFILE -> ProfileAndTicketsScreen(
                                                        profile = profile,
                                                        photoUrl = photoUrl,
                                                        avatarSelection = avatarSelection,
                                                        tournaments = effectiveTournaments,
                                                        myParticipations = myParticipations,
                                                        archiveParticipants = archiveParticipants,
                                                        loadingArchiveIds = loadingArchiveIds,
                                                        onLoadArchiveStandings = { vm.loadArchiveStandings(it) },
                                                        tickets = tickets,
                                                        systemConfig = systemConfig,
                                                        unreadNotificationsCount = unreadBadgeCount,
                                                        themeMode = themeMode,
                                                        isBusy = isBusy,
                                                        onChangeThemeMode = onChangeThemeMode,
                                                        onUpdateAvatarSelection = { chosen ->
                                                            avatarSelection = chosen
                                                            if (chosen.isNullOrBlank()) {
                                                                prefs.edit().remove("custom_avatar_selection_$uid").apply()
                                                            } else {
                                                                prefs.edit().putString("custom_avatar_selection_$uid", chosen).apply()
                                                            }
                                                        },
                                                        onConvertTokens = { vm.convertTokens(it) },
                                                        onSaveProfile = { u, i, g, upi, b, st -> vm.saveProfile(u, i, g, upi, b, st) },
                                                        onSubmitTicket = { c, s, m -> vm.submitTicket(c, s, m) },
                                                        onOpenNotifications = { showNotificationCenter = true },
                                                        onOpenSupport = openGeminiSentinel,
                                                        onSelectTournament = { selectedTournamentId = it.id },
                                                        onSyncHistory = { vm.syncTournamentHistory() },
                                                        onExportJson = { vm.buildDpdpExportJson() },
                                                        onOpenLegalTab = { tabIdx ->
                                                            legalDialogTab = tabIdx
                                                            showLegalDialog = true
                                                        },
                                                        onOpenLeaderboard = { showLeaderboardSheet = true },
                                                        onDeleteAccount = { vm.deleteAccount(onSignOut) },
                                                        onSignOut = onSignOut,
                                                        onToast = showUiToast,
                                                        openSettingsRequest = pendingOpenSettings,
                                                        onSettingsRequestConsumed = { pendingOpenSettings = false }
                                                    )
                                                }
                                            }
                                        }
                            }
                        }

                        if (selectedTournament == null) {
                            VelorixTopFadeScrim(
                                pageColor = MaterialTheme.colorScheme.background,
                                scrollFactor = smoothTopBlurFactor,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }

                        val showBottomFloatingDock = !useRail && selectedTournament == null
                        val showLiveMiniBar = liveMiniMatch != null && selectedTournament == null
                        var bottomBarsHeightPx by remember { mutableIntStateOf(0) }

                        if (showBottomFloatingDock || showLiveMiniBar) {
                            VelorixBottomFadeScrim(
                                withLiveMatchBar = showLiveMiniBar,
                                pageColor = MaterialTheme.colorScheme.background,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                            VelorixFloatingBarsTapGuard(
                                barsHeight = { bottomBarsHeightPx },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        // Bottom Overlay Stack: Live Match Pass Accessory + BitChord Dual-Island Liquid Glass Dock
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { bottomBarsHeightPx = it.height }
                        ) {
                            if (selectedTournament == null && liveMiniMatch != null && !useBitChordBottomBar) {
                                LiveMatchMiniPlayerBar(
                                    tournament = liveMiniMatch,
                                    onOpenDetails = { selectedTournamentId = liveMiniMatch.id },
                                    onToast = showUiToast,
                                    applyBottomInsets = !showBottomFloatingDock
                                )
                            }
                            if (showBottomFloatingDock) {
                                LiquidGlassBottomBar(
                                    currentTab = currentTab,
                                    onSelectTab = { currentTab = it },
                                    profilePhotoUrl = photoUrl,
                                    avatarSelection = avatarSelection,
                                    scrollConnection = navBarScroll,
                                    liveMatch = liveMiniMatch,
                                    onOpenLiveMatch = liveMiniMatch?.let { m -> { selectedTournamentId = m.id } },
                                    onToast = showUiToast
                                )
                            }
                        }

                        // Authentic VeloRix Floating Dark Brand Toast Pill
                        VelorixBrandToastPill(
                            message = brandToastMessage,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    bottom = when {
                                        selectedTournament != null -> 94.dp
                                        useRail -> 24.dp
                                        else -> 98.dp
                                    }
                                )
                        )

                        // BitChord Liquid Glass top-anchored "Switch account" popup
                        // Mounted directly under LocalAppBackdrop so Kyant0 optical refraction
                        // bends & blurs live feed artwork behind the card edges!
                        BitChordAccountPopup(
                            visible = showAccountPopup,
                            profile = profile,
                            photoUrl = photoUrl,
                            avatarSelection = avatarSelection,
                            onManageProfile = { currentTab = VelorixTab.PROFILE },
                            onOpenQuickWallet = { showWalletQuickModal = true },
                            onOpenSettings = {
                                pendingOpenSettings = true
                                currentTab = VelorixTab.PROFILE
                            },
                            onSwitchAccount = {
                                showUiToast("Signing out to switch Google account...")
                                onSignOut()
                            },
                            onSignOut = onSignOut,
                            onDismiss = { showAccountPopup = false }
                        )
                    }
                }
            }

            // Top Overlay Stack: iOS Dynamic Island Offline Pill + Minimal Dark Glass In-App Notification Popup
            IosDynamicIslandPill(
                visible = isOffline && adminPushState.activePriority == AdminPushPriority.NONE,
                title = "No Internet Connection",
                subtitle = "Showing cached schedule until back online",
                accentColor = Color(0xFFF59E0B),
                icon = Icons.Rounded.WifiOff,
                autoDismissMs = 0L,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            InAppNotificationOverlay(
                alert = if (adminPushState.activePriority == AdminPushPriority.NONE) activePopupAlert else null,
                onAction = handleRouteNavigation,
                onDismiss = { activePopupAlert = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // P5 (Admin Broadcast Banner) & P6 (Live Room Credentials Unlocked Emerald Banner)
            AdminFloatingBanner(
                banner = if (
                    adminPushState.activePriority == AdminPushPriority.P5_FLOATING_BANNER ||
                    adminPushState.activePriority == AdminPushPriority.P6_ROOM_LIVE_BANNER
                ) adminPushState.activeFloatingBanner else null,
                onTap = { payload ->
                    payload.deepLinkRoute?.takeIf { it.isNotBlank() }?.let(handleRouteNavigation)
                    adminPushController.dismissFloatingBanner()
                },
                onDismiss = { adminPushController.dismissFloatingBanner() },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // P4 — Optional App Update (dismissible once per latestVersionCode)
            UpdateAvailableDialog(
                visible = adminPushState.activePriority == AdminPushPriority.P4_OPTIONAL_UPDATE,
                release = adminPushState.androidRelease,
                currentVersionName = adminPushState.currentVersionName,
                isMandatory = false,
                downloadState = adminPushState.apkDownloadState,
                onUpdateNow = { adminPushController.startApkDownload(adminPushState.androidRelease) },
                onInstallReady = {
                    adminPushController.launchPendingApkInstall().onFailure { err ->
                        showUiToast(err.localizedMessage ?: "Allow install permission to update.")
                    }
                },
                onLater = { adminPushController.dismissOptionalUpdate(adminPushState.androidRelease.latestVersionCode) }
            )

            // P3 — Account WARNING (acknowledgement-gated; P3_SUSPENDED renders as 1:1 card over AuthScreen)
            AccountAlertModal(
                alert = if (adminPushState.activePriority == AdminPushPriority.P3_WARNING) {
                    adminPushState.activeWarningAlert
                } else {
                    null
                },
                isAcknowledging = adminPushState.isAcknowledgingAlert,
                onAcknowledge = { alertId ->
                    adminPushController.acknowledgeWarningAlert(alertId) { result ->
                        result.onSuccess { showUiToast("Acknowledgement recorded.") }
                            .onFailure { showUiToast("Could not sync acknowledgement. Retry.") }
                    }
                },
                onContactSupport = {
                    openGeminiSentinel()
                }
            )

            // P2 — Mandatory Force-Update (blocks P3-P6, non-dismissible)
            UpdateAvailableDialog(
                visible = adminPushState.activePriority == AdminPushPriority.P2_MANDATORY_UPDATE,
                release = adminPushState.androidRelease,
                currentVersionName = adminPushState.currentVersionName,
                isMandatory = true,
                downloadState = adminPushState.apkDownloadState,
                onUpdateNow = { adminPushController.startApkDownload(adminPushState.androidRelease) },
                onInstallReady = {
                    adminPushController.launchPendingApkInstall().onFailure { err ->
                        showUiToast(err.localizedMessage ?: "Allow install permission to update.")
                    }
                },
                onLater = {}
            )

            // P1 — Maintenance Kill-Switch (highest priority, auto-dismisses with fadeOut + scaleOut)
            MaintenanceModeOverlay(
                visible = adminPushState.showMaintenanceGate,
                status = adminPushState.systemStatus,
                isChecking = adminPushState.isCheckingMaintenance,
                onCheckStatus = {
                    adminPushController.checkMaintenanceStatusNow { stillDown ->
                        if (!stillDown) showUiToast("Servers are back online!")
                        else showUiToast("Maintenance is still active.")
                    }
                }
            )

            // Instant UPI Auto-Pay BitChord Frosted Sheet (rendered inside root Haze hierarchy!)
            activeDepositOrder?.let { order ->
                UpiPaymentQrDialog(
                    order = order,
                    config = systemConfig,
                    isBusy = isBusy,
                    onSubmitUtr = { utr -> vm.submitUtr(order.id, utr) },
                    onCheckStatus = { id, cb -> vm.checkActiveDepositStatus(id, cb) },
                    onCancelOrder = { id -> vm.cancelActiveDeposit(id) },
                    onToast = showUiToast,
                    onDismiss = { vm.dismissDepositOrder() }
                )
            }

            VelorixPaperConfettiLayer(triggerCount = confettiCounter)
        }

        // Live ScrollFade Notification Center Dialog
        if (showNotificationCenter) {
            NotificationCenterDialog(
                notifications = notifications,
                tournaments = effectiveTournaments,
                banners = banners,
                tickets = tickets,
                adminBroadcasts = adminPushState.broadcasts,
                seenBroadcastIds = adminPushState.seenBroadcastIds,
                dismissedAlertIds = dismissedAlertIds,
                onDismissAlerts = persistDismissedAlerts,
                onMarkBroadcastSeen = { adminPushController.markBroadcastSeen(it) },
                onMarkAllBroadcastsSeen = { adminPushController.markAllBroadcastsSeen() },
                onNavigate = handleRouteNavigation,
                onToast = showUiToast,
                onDismiss = {
                    markInboxRead()
                    adminPushController.markAllBroadcastsSeen()
                    showNotificationCenter = false
                }
            )
        }

        // Legal, Fair Play & About Velorix Hub Dialog
        if (showLegalDialog) {
            LegalAndAboutDialog(
                initialTabIndex = legalDialogTab,
                onDismiss = { showLegalDialog = false }
            )
        }

        // Thermal Receipt Printer Dialog
        receiptTx?.let { tx ->
            VelorixTransactionReceiptDialog(
                tx = tx,
                onDismiss = { vm.dismissReceipt() }
            )
        }

        // 24x7 Gemini AI Assistant & Support Hub (01:43 - 02:59)
        if (showSentinel) {
            AiSupportSheetDialog(
                profile = profile,
                photoUrl = photoUrl,
                avatarSelection = avatarSelection,
                messages = chatMessages,
                chatSessions = chatSessions,
                selectedModel = selectedGeminiModel,
                tickets = tickets,
                isTicketBusy = isBusy,
                streamingText = chatStreaming,
                isLoading = isChatLoading,
                errorText = chatError,
                onSelectModel = { vm.selectGeminiModel(it) },
                onStartNewChat = { vm.startNewSentinelChat() },
                onClearCurrentChat = { vm.clearCurrentSentinelChat() },
                onLoadSession = { vm.loadSentinelSession(it) },
                onWipeHistory = { vm.wipeAllSentinelHistory() },
                onSubmitTicket = { cat, sub, msg -> vm.submitTicket(cat, sub, msg) },
                onSendMessage = { prompt, img, prefNote -> vm.sendSentinelMessage(prompt, img, prefNote) },
                onDismiss = { showSentinel = false }
            )
        }

        // Realtime Cloud Sync Modal (00:01 - 00:05)
        RealtimeSyncActiveModal(
            visible = showSyncStatusModal,
            isOffline = isOffline,
            lastSyncMillis = lastCloudSyncMillis,
            tournamentsCount = tournaments.size,
            onForceRefresh = {
                vm.syncTournamentHistory()
                vm.refreshWallet()
            },
            onDismiss = { showSyncStatusModal = false }
        )

        // Quick Wallet Balance Modal (00:09 - 00:24)
        WalletBalanceQuickModal(
            visible = showWalletQuickModal,
            profile = profile,
            onNavigateWallet = { currentTab = VelorixTab.WALLET },
            onDismiss = { showWalletQuickModal = false }
        )

        // Missions Directive Frosted Sheet (00:46 - 01:00)
        MissionsDirectiveModal(
            visible = showMissionsDirective,
            profile = profile,
            isBusy = isBusy,
            onClaimDailyStreak = { vm.claimDailyStreak() },
            onOpenMatches = { currentTab = VelorixTab.MATCHES },
            onOpenWallet = { currentTab = VelorixTab.WALLET },
            onToast = showUiToast,
            onDismiss = { showMissionsDirective = false }
        )

        // Vel-X-yra Genesis Pre-Register Drop Vault Overlay
        if (showGenesisGift) {
            VelorixGenesisGiftOverlay(
                playerName = profile?.inGameName?.ifBlank { profile?.username ?: "Champion" } ?: "Champion",
                alreadyClaimed = (profile?.loginStreak ?: 0) > 0,
                onClaimReward = { vm.claimDailyStreak() },
                onDismiss = { showGenesisGift = false }
            )
        }

        // Daily First-Open VeloRix Developer & Community Popup (shown once per YYYY-MM-DD)
        DeveloperInfoBitChordModal(
            visible = showDailyFirstOpenPopup,
            onToast = showUiToast,
            onDismiss = {
                markDailyPopupSeen(context)
                showDailyFirstOpenPopup = false
            },
            systemConfig = systemConfig
        )

        // Automatic Winner Celebration & Shareable Victory Poster Dialog
        val winnerMatch = activeWinnerMatchId?.let { mId -> effectiveTournaments.firstOrNull { it.id == mId } }
        val winnerPart = activeWinnerMatchId?.let { mId -> myParticipations[mId] }
        if (winnerMatch != null && winnerPart != null) {
            WinnerCelebrationDialog(
                tournament = winnerMatch,
                participant = winnerPart,
                onOpenWallet = {
                    selectedTournamentId = null
                    currentTab = VelorixTab.WALLET
                },
                onToast = showUiToast,
                onDismiss = {
                    markResultCelebrated(winnerMatch.id)
                    activeWinnerMatchId = null
                }
            )
        }

        // Read-Only Public Arena Leaderboard Sheet (Earnings / Wins / Kills — zero PII)
        LeaderboardSheet(
            visible = showLeaderboardSheet,
            entries = leaderboard,
            selectedSort = leaderboardSort,
            onSelectSort = { vm.setLeaderboardSort(it) },
            onDismiss = { showLeaderboardSheet = false }
        )
    }
}
