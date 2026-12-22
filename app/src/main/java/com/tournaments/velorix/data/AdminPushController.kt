package com.tournaments.velorix.data

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.tournaments.velorix.BuildConfig
import com.tournaments.velorix.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "AdminPushController"
private const val FLOATING_BANNER_DURATION_MS = 5_000L

/**
 * Single application-scoped real-time listener & conflict priority engine for
 * VeloRix Tournaments' Admin Manual Push System.
 *
 * Strictly read-only on:
 * - `app_config/system_status`
 * - `app_config/android_release`
 * - `broadcasts/{broadcastId}` (ALL_USERS, SPECIFIC_USER, TOURNAMENT)
 * - `tournaments/{matchId}/room_credentials` (+ fallback reading tournament doc fields)
 *
 * The ONLY write performed by this client is `acknowledgedAt = FieldValue.serverTimestamp()`
 * on the authenticated user's own `users/{uid}/alerts/{alertId}` document.
 */
class AdminPushController(context: Context) {

    private val appContext = context.applicationContext
    private val databaseId = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    private val encryptedPrefs = EncryptedPrefs(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        AdminPushUiState(
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
            seenBroadcastIds = encryptedPrefs.getSeenBroadcastIds(),
            dismissedUpdateVersionCode = encryptedPrefs.getDismissedUpdateVersionCode()
        )
    )
    val uiState: StateFlow<AdminPushUiState> = _uiState.asStateFlow()

    private val _roomUnlockEvents = MutableSharedFlow<LiveRoomCredentials>(extraBufferCapacity = 4)
    val roomUnlockEvents: SharedFlow<LiveRoomCredentials> = _roomUnlockEvents.asSharedFlow()

    private var activeUid: String? = null
    private var currentlyViewingMatchId: String? = null
    private var joinedMatchIdsSnapshot: Set<String> = emptySet()
    private var allUsersBroadcasts: List<AdminBroadcast> = emptyList()
    private var userBroadcasts: List<AdminBroadcast> = emptyList()
    private var tournamentBroadcastsByChunk: Map<Int, List<AdminBroadcast>> = emptyMap()
    private val knownRoomCreds: MutableSet<String> = mutableSetOf()
    private var roomCredsSeededForMatches: MutableSet<String> = mutableSetOf()

    private var coreRegistrations: MutableList<ListenerRegistration> = mutableListOf()
    private var tournamentBroadcastRegs: MutableList<ListenerRegistration> = mutableListOf()
    private var roomCredRegs: MutableMap<String, ListenerRegistration> = mutableMapOf()

    private var bannerAutoDismissJob: kotlinx.coroutines.Job? = null
    private val broadcastBannerQueue: ArrayDeque<AdminFloatingBannerPayload> = ArrayDeque()

    /**
     * Attaches real-time Firestore snapshot listeners for the signed-in user.
     * Safe to call repeatedly as `isAdmin` updates.
     */
    fun start(uid: String, isAdmin: Boolean) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            stop()
            return
        }
        _uiState.update { it.copy(isAdmin = isAdmin) }
        if (activeUid == cleanUid && coreRegistrations.isNotEmpty()) return

        stop()
        activeUid = cleanUid
        _uiState.update {
            it.copy(
                isAdmin = isAdmin,
                seenBroadcastIds = encryptedPrefs.getSeenBroadcastIds(),
                dismissedUpdateVersionCode = encryptedPrefs.getDismissedUpdateVersionCode()
            )
        }

        // 1. P1 — Maintenance Kill-Switch (`app_config/system_status`)
        coreRegistrations.add(
            db.collection("app_config").document("system_status")
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "system_status listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val status = if (snap != null) SystemStatusConfig.fromSnapshot(snap) else SystemStatusConfig()
                    _uiState.update { it.copy(systemStatus = status) }
                }
        )

        // 2. P2 / P4 — Android Release Gate (`app_config/android_release`)
        coreRegistrations.add(
            db.collection("app_config").document("android_release")
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "android_release listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val release = if (snap != null) AndroidReleaseConfig.fromSnapshot(snap) else AndroidReleaseConfig()
                    _uiState.update { it.copy(androidRelease = release) }
                }
        )

        // 3. P5 — Manual Broadcasts (ALL_USERS & SPECIFIC_USER)
        coreRegistrations.add(
            db.collection("broadcasts")
                .whereEqualTo("targetAudience", "ALL_USERS")
                .limit(30)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "broadcasts(ALL_USERS) listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    allUsersBroadcasts = snap?.documents?.mapNotNull { AdminBroadcast.fromSnapshot(it) } ?: emptyList()
                    rebuildBroadcasts()
                }
        )

        coreRegistrations.add(
            db.collection("broadcasts")
                .whereEqualTo("targetAudience", "SPECIFIC_USER")
                .whereEqualTo("targetId", cleanUid)
                .limit(30)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "broadcasts(SPECIFIC_USER) listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    userBroadcasts = snap?.documents?.mapNotNull { AdminBroadcast.fromSnapshot(it) } ?: emptyList()
                    rebuildBroadcasts()
                }
        )

        // 4. P3 — Targeted Account Alerts (`users/{uid}/alerts`)
        coreRegistrations.add(
            db.collection("users").document(cleanUid).collection("alerts")
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "user alerts listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val parsed = snap?.documents?.mapNotNull { UserAccountAlert.fromSnapshot(it) } ?: emptyList()
                    _uiState.update { it.copy(alerts = parsed) }
                }
        )
    }

    /** Updates whether the current user is an admin (for P1 allowAdminBypass). */
    fun updateIsAdmin(isAdmin: Boolean) {
        _uiState.update { it.copy(isAdmin = isAdmin) }
    }

    /** Tracks the tournament detail screen currently visible so P6 only drops banner when outside. */
    fun setCurrentlyViewingMatchId(matchId: String?) {
        currentlyViewingMatchId = matchId
    }

    /**
     * Synchronizes TOURNAMENT-targeted broadcasts and live `tournaments/{matchId}/room_credentials`
     * listeners with the player's joined match IDs.
     */
    fun syncJoinedMatches(joinedMatchIds: Set<String>) {
        val uid = activeUid ?: return
        val normalized = joinedMatchIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (normalized == joinedMatchIdsSnapshot) return
        joinedMatchIdsSnapshot = normalized

        // Re-wire TOURNAMENT broadcast chunk listeners (max 10 IDs per `whereIn` query)
        tournamentBroadcastRegs.forEach { it.remove() }
        tournamentBroadcastRegs.clear()
        tournamentBroadcastsByChunk = emptyMap()

        val chunks = normalized.toList().take(30).chunked(10)
        chunks.forEachIndexed { idx, chunk ->
            val reg = db.collection("broadcasts")
                .whereEqualTo("targetAudience", "TOURNAMENT")
                .whereIn("targetId", chunk)
                .limit(20)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "broadcasts(TOURNAMENT#$idx) listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { AdminBroadcast.fromSnapshot(it) } ?: emptyList()
                    tournamentBroadcastsByChunk = tournamentBroadcastsByChunk + (idx to list)
                    rebuildBroadcasts()
                }
            tournamentBroadcastRegs.add(reg)
        }
        if (chunks.isEmpty()) rebuildBroadcasts()

        // Re-wire room_credentials subcollection listeners per joined match
        val stale = roomCredRegs.keys - normalized
        stale.forEach { matchId ->
            roomCredRegs.remove(matchId)?.remove()
            roomCredsSeededForMatches.remove(matchId)
        }

        val added = normalized - roomCredRegs.keys
        added.forEach { matchId ->
            val reg = db.collection("tournaments").document(matchId)
                .collection("room_credentials")
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.w(TAG, "room_credentials($matchId) listener error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val newest = snap?.documents
                        ?.mapNotNull { LiveRoomCredentials.fromSnapshot(matchId, it) }
                        ?.maxByOrNull { it.publishedAt }

                    val seeded = roomCredsSeededForMatches.contains(matchId)
                    roomCredsSeededForMatches.add(matchId)

                    if (newest != null) {
                        handleLiveRoomCredentials(newest, notifyIfNew = seeded, uid = uid)
                    } else {
                        _uiState.update { state ->
                            if (matchId !in state.roomCredentialsByMatch) state
                            else state.copy(roomCredentialsByMatch = state.roomCredentialsByMatch - matchId)
                        }
                    }
                }
            roomCredRegs[matchId] = reg
        }
    }

    /**
     * Also ingests room credentials written directly on `tournaments/{matchId}` (`roomId` / `roomPassword`)
     * so both document-field and subcollection Admin Panel writers unlock instantaneously.
     */
    fun syncFallbackTournamentRoomFields(tournaments: List<Tournament>, joinedMatchIds: Set<String>) {
        val currentMap = _uiState.value.roomCredentialsByMatch.toMutableMap()
        var changed = false
        for (t in tournaments) {
            if (t.id !in joinedMatchIds) continue
            if (t.roomId.isNotBlank() && t.status != "COMPLETED" && t.status != "CANCELLED") {
                val existing = currentMap[t.id]
                if (existing == null || (existing.roomId != t.roomId && existing.publishedAt == 0L)) {
                    val creds = LiveRoomCredentials(
                        matchId = t.id,
                        roomId = t.roomId,
                        roomPassword = t.roomPassword,
                        publishedAt = existing?.publishedAt ?: 0L
                    )
                    currentMap[t.id] = creds
                    changed = true
                    val key = "${t.id}:${t.roomId}:${t.roomPassword}"
                    if (knownRoomCreds.isNotEmpty() && key !in knownRoomCreds) {
                        knownRoomCreds.add(key)
                        maybeShowRoomLiveBanner(creds)
                    } else {
                        knownRoomCreds.add(key)
                    }
                }
            }
        }
        if (changed) {
            _uiState.update { it.copy(roomCredentialsByMatch = currentMap) }
        }
    }

    private fun handleLiveRoomCredentials(creds: LiveRoomCredentials, notifyIfNew: Boolean, @Suppress("UNUSED_PARAMETER") uid: String) {
        val key = "${creds.matchId}:${creds.roomId}:${creds.roomPassword}"
        val isBrandNew = knownRoomCreds.add(key)
        _uiState.update { state ->
            state.copy(roomCredentialsByMatch = state.roomCredentialsByMatch + (creds.matchId to creds))
        }
        if (notifyIfNew && isBrandNew) {
            _roomUnlockEvents.tryEmit(creds)
            maybeShowRoomLiveBanner(creds)
        }
    }

    private fun maybeShowRoomLiveBanner(creds: LiveRoomCredentials) {
        // Only drop floating banner if user is on another screen
        if (currentlyViewingMatchId == creds.matchId) return
        val shortCode = creds.matchId.takeLast(6).uppercase()
        enqueueFloatingBanner(
            AdminFloatingBannerPayload(
                id = "room_live_${creds.matchId}_${creds.roomId}",
                category = "ROOM_LIVE",
                title = "Room ID Live • Match #$shortCode",
                message = "Credentials unlocked — tap to join the custom lobby.",
                actionLabel = "OPEN LOBBY",
                deepLinkRoute = "TOURNAMENT:${creds.matchId}",
                isRoomLive = true,
                isBroadcast = false
            )
        )
    }

    private fun rebuildBroadcasts() {
        val merged = (allUsersBroadcasts + userBroadcasts + tournamentBroadcastsByChunk.values.flatten())
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt }

        val seen = _uiState.value.seenBroadcastIds
        _uiState.update { it.copy(broadcasts = merged) }

        // Enqueue newest unseen floating banner broadcast (respecting targetAudience)
        val uid = activeUid
        val nextBanner = merged.firstOrNull { bc ->
            bc.showFloatingBanner &&
                bc.id !in seen &&
                matchesAudience(bc, uid, joinedMatchIdsSnapshot)
        }
        if (nextBanner != null && _uiState.value.activeFloatingBanner?.id != nextBanner.id) {
            enqueueFloatingBanner(
                AdminFloatingBannerPayload(
                    id = nextBanner.id,
                    category = nextBanner.category,
                    title = nextBanner.title,
                    message = nextBanner.message,
                    actionLabel = if (!nextBanner.deepLinkRoute.isNullOrBlank()) "Open" else null,
                    deepLinkRoute = nextBanner.deepLinkRoute,
                    bannerImageUrl = nextBanner.bannerImageUrl,
                    isRoomLive = false,
                    isBroadcast = true,
                    createdAt = nextBanner.createdAt
                )
            )
        }
    }

    private fun matchesAudience(bc: AdminBroadcast, uid: String?, joinedIds: Set<String>): Boolean =
        when (bc.targetAudience) {
            "ALL_USERS" -> true
            "SPECIFIC_USER" -> uid != null && bc.targetId == uid
            "TOURNAMENT" -> bc.targetId != null && bc.targetId in joinedIds
            else -> false
        }

    private fun enqueueFloatingBanner(payload: AdminFloatingBannerPayload) {
        val current = _uiState.value.activeFloatingBanner
        if (current?.id == payload.id) return
        if (current == null) {
            showBannerNow(payload)
        } else {
            if (broadcastBannerQueue.none { it.id == payload.id }) {
                broadcastBannerQueue.addLast(payload)
            }
        }
    }

    private fun showBannerNow(payload: AdminFloatingBannerPayload) {
        if (payload.isBroadcast) {
            val updatedSeen = encryptedPrefs.markBroadcastSeen(payload.id)
            _uiState.update { it.copy(activeFloatingBanner = payload, seenBroadcastIds = updatedSeen) }
        } else {
            _uiState.update { it.copy(activeFloatingBanner = payload) }
        }
        bannerAutoDismissJob?.cancel()
        bannerAutoDismissJob = scope.launch {
            delay(FLOATING_BANNER_DURATION_MS)
            dismissFloatingBanner()
        }
    }

    fun dismissFloatingBanner() {
        bannerAutoDismissJob?.cancel()
        val next = broadcastBannerQueue.removeFirstOrNull()
        if (next != null) {
            showBannerNow(next)
        } else {
            _uiState.update { it.copy(activeFloatingBanner = null) }
        }
    }

    fun markBroadcastSeen(id: String) {
        val updatedSeen = encryptedPrefs.markBroadcastSeen(id)
        _uiState.update { it.copy(seenBroadcastIds = updatedSeen) }
    }

    fun markAllBroadcastsSeen() {
        var latestSeen = _uiState.value.seenBroadcastIds
        _uiState.value.broadcasts.forEach { bc ->
            if (bc.id !in latestSeen) {
                latestSeen = encryptedPrefs.markBroadcastSeen(bc.id)
            }
        }
        _uiState.update { it.copy(seenBroadcastIds = latestSeen) }
    }

    /** P1: Explicit server fetch for the "Check Status" button on the Maintenance gate. */
    fun checkMaintenanceStatusNow(onResult: ((Boolean) -> Unit)? = null) {
        if (_uiState.value.isCheckingMaintenance) return
        scope.launch {
            _uiState.update { it.copy(isCheckingMaintenance = true) }
            try {
                val snap = db.collection("app_config").document("system_status")
                    .get(Source.SERVER)
                    .await()
                val status = SystemStatusConfig.fromSnapshot(snap)
                _uiState.update { it.copy(systemStatus = status) }
                onResult?.invoke(status.maintenanceMode)
            } catch (e: Exception) {
                Log.w(TAG, "Manual maintenance check failed: ${e.message}")
                onResult?.invoke(_uiState.value.systemStatus.maintenanceMode)
            } finally {
                _uiState.update { it.copy(isCheckingMaintenance = false) }
            }
        }
    }

    /** P4: Dismiss optional update once per latestVersionCode (persisted in EncryptedPrefs). */
    fun dismissOptionalUpdate(versionCode: Int) {
        encryptedPrefs.setDismissedUpdateVersionCode(versionCode)
        _uiState.update {
            it.copy(
                dismissedUpdateVersionCode = versionCode,
                apkDownloadState = ApkDownloadState.Idle
            )
        }
    }

    /** P3: ONLY allowed client write — writes `acknowledgedAt = serverTimestamp()` on own alert. */
    fun acknowledgeWarningAlert(alertId: String, onDone: (Result<Unit>) -> Unit = {}) {
        val uid = activeUid ?: return
        if (_uiState.value.isAcknowledgingAlert) return
        scope.launch {
            _uiState.update { it.copy(isAcknowledgingAlert = true) }
            val result = try {
                db.collection("users").document(uid)
                    .collection("alerts").document(alertId)
                    .update(mapOf("acknowledgedAt" to FieldValue.serverTimestamp()))
                    .await()
                Result.success(Unit)
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "users/$uid/alerts/$alertId")
                Result.failure(e)
            } finally {
                _uiState.update { it.copy(isAcknowledgingAlert = false) }
            }
            onDone(result)
        }
    }

    /** P2 / P4: Streams APK, verifies SHA-256, checks install permission, and launches installer. */
    fun startApkDownload(release: AndroidReleaseConfig) {
        val current = _uiState.value.apkDownloadState
        if (current is ApkDownloadState.Downloading || current is ApkDownloadState.Verifying) return
        scope.launch {
            _uiState.update { it.copy(apkDownloadState = ApkDownloadState.Downloading(0, 0L, -1L)) }
            val result = ApkUpdateDownloader.downloadAndVerify(
                context = appContext,
                downloadUrl = release.apkDownloadUrl,
                expectedSha256 = release.sha256Checksum
            ) { progressState ->
                _uiState.update { it.copy(apkDownloadState = progressState) }
            }
            result.onSuccess { file ->
                val canInstall = ApkUpdateDownloader.canRequestPackageInstalls(appContext)
                _uiState.update {
                    it.copy(
                        apkDownloadState = ApkDownloadState.ReadyToInstall(
                            apkPath = file.absolutePath,
                            needsInstallPermission = !canInstall
                        )
                    )
                }
                if (canInstall) {
                    ApkUpdateDownloader.launchApkInstall(appContext, file.absolutePath)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(apkDownloadState = ApkDownloadState.Failed(err.localizedMessage ?: "Download failed."))
                }
            }
        }
    }

    fun launchPendingApkInstall(): Result<Unit> {
        val state = _uiState.value.apkDownloadState
        if (state !is ApkDownloadState.ReadyToInstall) {
            return Result.failure(IllegalStateException("No update package ready."))
        }
        if (!ApkUpdateDownloader.canRequestPackageInstalls(appContext)) {
            ApkUpdateDownloader.openInstallPermissionSettings(appContext)
            return Result.failure(IllegalStateException("Allow install permission to finish updating."))
        }
        _uiState.update { it.copy(apkDownloadState = state.copy(needsInstallPermission = false)) }
        return ApkUpdateDownloader.launchApkInstall(appContext, state.apkPath)
    }

    fun refreshInstallPermissionState() {
        val state = _uiState.value.apkDownloadState
        if (state is ApkDownloadState.ReadyToInstall) {
            val canInstall = ApkUpdateDownloader.canRequestPackageInstalls(appContext)
            if (state.needsInstallPermission == canInstall) {
                _uiState.update {
                    it.copy(apkDownloadState = state.copy(needsInstallPermission = !canInstall))
                }
            }
        }
    }

    fun resetDownloadState() {
        _uiState.update { it.copy(apkDownloadState = ApkDownloadState.Idle) }
    }

    fun stop() {
        bannerAutoDismissJob?.cancel()
        coreRegistrations.forEach { it.remove() }
        coreRegistrations.clear()
        tournamentBroadcastRegs.forEach { it.remove() }
        tournamentBroadcastRegs.clear()
        roomCredRegs.values.forEach { it.remove() }
        roomCredRegs.clear()
        activeUid = null
        joinedMatchIdsSnapshot = emptySet()
        allUsersBroadcasts = emptyList()
        userBroadcasts = emptyList()
        tournamentBroadcastsByChunk = emptyMap()
        roomCredsSeededForMatches.clear()
        knownRoomCreds.clear()
        broadcastBannerQueue.clear()
        _uiState.update {
            AdminPushUiState(
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                seenBroadcastIds = encryptedPrefs.getSeenBroadcastIds(),
                dismissedUpdateVersionCode = encryptedPrefs.getDismissedUpdateVersionCode()
            )
        }
    }

    fun dispose() {
        stop()
        scope.cancel()
    }
}
