package com.tournaments.velorix.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.tournaments.velorix.audio.VelorixSfx
import com.tournaments.velorix.data.BannerItem
import com.tournaments.velorix.data.DepositOrder
import com.tournaments.velorix.data.GeminiModelOption
import com.tournaments.velorix.data.LeaderboardEntry
import com.tournaments.velorix.data.LeaderboardSort
import com.tournaments.velorix.data.LeaveRefundSummary
import com.tournaments.velorix.data.LobbyChatMessage
import com.tournaments.velorix.data.NotificationItem
import com.tournaments.velorix.data.SentinelChatMessage
import com.tournaments.velorix.data.SupportTicket
import com.tournaments.velorix.data.SystemAppConfig
import com.tournaments.velorix.data.TeamMember
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.TournamentParticipant
import com.tournaments.velorix.data.TransactionRecord
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixGeminiSentinel
import com.tournaments.velorix.data.VelorixRepository
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.data.WithdrawalRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "VelorixViewModel"

data class GeminiChatSession(
    val id: String,
    val title: String,
    val messages: List<SentinelChatMessage>,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

class VelorixViewModel(
    private val uid: String,
    private val repository: VelorixRepository,
    private val sentinel: VelorixGeminiSentinel = VelorixGeminiSentinel()
) : ViewModel() {

    private val _sfxEvents = MutableSharedFlow<VelorixSfx>(extraBufferCapacity = 6)
    val sfxEvents: SharedFlow<VelorixSfx> = _sfxEvents.asSharedFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _confettiCounter = MutableStateFlow(0)
    val confettiCounter: StateFlow<Int> = _confettiCounter.asStateFlow()

    private val _receiptTransaction = MutableStateFlow<TransactionRecord?>(null)
    val receiptTransaction: StateFlow<TransactionRecord?> = _receiptTransaction.asStateFlow()

    private val _activeDepositOrder = MutableStateFlow<DepositOrder?>(null)
    val activeDepositOrder: StateFlow<DepositOrder?> = _activeDepositOrder.asStateFlow()

    private val _dismissedBannerIds = MutableStateFlow<Set<String>>(emptySet())
    val dismissedBannerIds: StateFlow<Set<String>> = _dismissedBannerIds.asStateFlow()

    private val _selectedParticipants = MutableStateFlow<List<TournamentParticipant>>(emptyList())
    val selectedParticipants: StateFlow<List<TournamentParticipant>> = _selectedParticipants.asStateFlow()

    private val _selectedLobbyMessages = MutableStateFlow<List<LobbyChatMessage>>(emptyList())
    val selectedLobbyMessages: StateFlow<List<LobbyChatMessage>> = _selectedLobbyMessages.asStateFlow()

    private val _archiveParticipants = MutableStateFlow<Map<String, List<TournamentParticipant>>>(emptyMap())
    val archiveParticipants: StateFlow<Map<String, List<TournamentParticipant>>> = _archiveParticipants.asStateFlow()

    private val _loadingArchiveIds = MutableStateFlow<Set<String>>(emptySet())
    val loadingArchiveIds: StateFlow<Set<String>> = _loadingArchiveIds.asStateFlow()

    private val _leaderboardSort = MutableStateFlow(LeaderboardSort.EARNINGS)
    val leaderboardSort: StateFlow<LeaderboardSort> = _leaderboardSort.asStateFlow()

    private val _deviceIntegrity = MutableStateFlow(VelorixUtils.DeviceIntegrityStatus())
    val deviceIntegrity: StateFlow<VelorixUtils.DeviceIntegrityStatus> = _deviceIntegrity.asStateFlow()

    private var participantsJob: Job? = null
    private var lobbyMessagesJob: Job? = null
    private val actionMutex = Mutex()
    private var lastUtrSubmitMillis = 0L

    private val _lastCloudSyncMillis = MutableStateFlow(VelorixSkewGuard.nowServerMillis())
    val lastCloudSyncMillis: StateFlow<Long> = _lastCloudSyncMillis.asStateFlow()

    // Sentinel chat state
    private val _selectedGeminiModel = MutableStateFlow(GeminiModelOption.HYDROGEN_4)
    val selectedGeminiModel: StateFlow<GeminiModelOption> = _selectedGeminiModel.asStateFlow()

    private val _chatSessions = MutableStateFlow<List<GeminiChatSession>>(emptyList())
    val chatSessions: StateFlow<List<GeminiChatSession>> = _chatSessions.asStateFlow()

    private var activeSessionId: String = UUID.randomUUID().toString()

    private val _chatMessages = MutableStateFlow<List<SentinelChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<SentinelChatMessage>> = _chatMessages.asStateFlow()

    private val _chatStreamingText = MutableStateFlow<String?>(null)
    val chatStreamingText: StateFlow<String?> = _chatStreamingText.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.safeStateIn(initial: T): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError != null) {
                Log.e(TAG, "Firestore stream error: ${firestoreError.message}", firestoreError)
                _errorBanner.value = firestoreError.localizedMessage ?: "Live sync interrupted."
            } else if (error is CancellationException) {
                throw error
            } else {
                Log.e(TAG, "Unexpected stream error", error)
                _errorBanner.value = error.localizedMessage ?: "Connection error."
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), initial)

    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(uid).safeStateIn(null)

    private val _hasLoadedTournaments = MutableStateFlow(false)
    val hasLoadedTournaments: StateFlow<Boolean> = _hasLoadedTournaments.asStateFlow()

    private val _artworkRefreshTick = MutableStateFlow(0L)

    val tournaments: StateFlow<List<Tournament>> =
        kotlinx.coroutines.flow.combine(
            repository.observeTournaments(),
            _artworkRefreshTick
        ) { list, tick ->
            if (tick > 0L) {
                com.tournaments.velorix.data.TournamentArtworkResolver.enrichWithRtdbArtwork(
                    list,
                    forceRefresh = true
                )
            } else {
                list
            }
        }
            .onEach { _hasLoadedTournaments.value = true }
            .safeStateIn(emptyList())

    // Single collectionGroup("participants") listener instead of 100-listener fan-out.
    val myParticipations: StateFlow<Map<String, TournamentParticipant>> =
        repository.observeMyParticipations(uid)
            .safeStateIn(emptyMap())

    private val _hasLoadedTransactions = MutableStateFlow(false)
    val hasLoadedTransactions: StateFlow<Boolean> = _hasLoadedTransactions.asStateFlow()

    val transactions: StateFlow<List<TransactionRecord>> =
        repository.observeTransactions(uid)
            .onEach { _hasLoadedTransactions.value = true }
            .safeStateIn(emptyList())

    val depositOrders: StateFlow<List<DepositOrder>> =
        repository.observeDepositOrders(uid).safeStateIn(emptyList())

    private val _hasLoadedNotifications = MutableStateFlow(false)
    val hasLoadedNotifications: StateFlow<Boolean> = _hasLoadedNotifications.asStateFlow()

    val notifications: StateFlow<List<NotificationItem>> =
        repository.observeNotifications(uid)
            .onEach { _hasLoadedNotifications.value = true }
            .safeStateIn(emptyList())

    val withdrawals: StateFlow<List<WithdrawalRequest>> =
        repository.observeWithdrawals(uid).safeStateIn(emptyList())

    val supportTickets: StateFlow<List<SupportTicket>> =
        repository.observeSupportTickets(uid).safeStateIn(emptyList())

    val banners: StateFlow<List<BannerItem>> =
        repository.observeBanners().safeStateIn(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val leaderboard: StateFlow<List<LeaderboardEntry>> =
        _leaderboardSort
            .flatMapLatest { sort -> repository.observeLeaderboard(sort) }
            .safeStateIn(emptyList())

    val systemConfig: StateFlow<SystemAppConfig> =
        repository.observeSystemConfig().safeStateIn(SystemAppConfig())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { e ->
                _errorBanner.value = e.localizedMessage ?: "Could not initialize player profile."
            }
        }
    }

    fun setLeaderboardSort(sort: LeaderboardSort) {
        _leaderboardSort.value = sort
    }

    fun refreshDeviceIntegrity(context: Context) {
        _deviceIntegrity.value = VelorixUtils.checkDeviceIntegrity(context.applicationContext)
    }

    fun clearToast() { _toastMessage.value = null }
    fun clearErrorBanner() { _errorBanner.value = null }
    fun showReceipt(tx: TransactionRecord) { _receiptTransaction.value = tx }
    fun dismissReceipt() { _receiptTransaction.value = null }
    fun dismissDepositOrder() { _activeDepositOrder.value = null }
    fun reopenDepositOrder(order: DepositOrder) { _activeDepositOrder.value = order }
    fun dismissBanner(bannerId: String) {
        _dismissedBannerIds.value = _dismissedBannerIds.value + bannerId
    }

    fun watchTournamentParticipants(tournamentId: String?) {
        participantsJob?.cancel()
        lobbyMessagesJob?.cancel()
        if (tournamentId.isNullOrBlank()) {
            _selectedParticipants.value = emptyList()
            _selectedLobbyMessages.value = emptyList()
            return
        }
        participantsJob = viewModelScope.launch {
            repository.observeParticipants(tournamentId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr != null) {
                        _errorBanner.value = fsErr.localizedMessage
                    } else if (error is CancellationException) {
                        throw error
                    }
                }
                .collect { list -> _selectedParticipants.value = list }
        }
        lobbyMessagesJob = viewModelScope.launch {
            repository.observeLobbyMessages(tournamentId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Lobby chat listener interrupted: ${error.localizedMessage}")
                }
                .collect { msgs -> _selectedLobbyMessages.value = msgs }
        }
    }

    fun sendLobbyMessage(tournamentId: String, slotNumber: Int, channel: String, text: String) {
        val profile = userProfile.value ?: return
        viewModelScope.launch {
            repository.sendLobbyMessage(tournamentId, profile, slotNumber, channel, text)
                .onFailure { e ->
                    _toastMessage.value = e.localizedMessage ?: "Unable to send lobby message."
                }
        }
    }

    fun toggleParticipantCheckIn(tournamentId: String, checkedIn: Boolean) {
        viewModelScope.launch {
            repository.toggleParticipantCheckIn(tournamentId, checkedIn)
                .onSuccess { ready ->
                    _toastMessage.value = if (ready) {
                        "Auto check-in confirmed! You are marked READY."
                    } else {
                        "Check-in status cleared."
                    }
                }
                .onFailure { e ->
                    _toastMessage.value = e.localizedMessage ?: "Unable to update check-in."
                }
        }
    }

    fun loadArchiveStandings(tournamentId: String, forceRefresh: Boolean = false) {
        val cleanId = tournamentId.trim()
        if (cleanId.isEmpty()) return
        if (!forceRefresh && _archiveParticipants.value.containsKey(cleanId)) return
        if (_loadingArchiveIds.value.contains(cleanId)) return

        viewModelScope.launch {
            _loadingArchiveIds.value = _loadingArchiveIds.value + cleanId
            repository.fetchTournamentParticipantsOnce(cleanId)
                .onSuccess { list ->
                    _archiveParticipants.value = _archiveParticipants.value + (cleanId to list)
                }
            _loadingArchiveIds.value = _loadingArchiveIds.value - cleanId
        }
    }

    fun syncTournamentHistory() {
        viewModelScope.launch {
            repository.ensureUserProfile()
            com.tournaments.velorix.data.TournamentArtworkResolver.invalidateCache()
            _artworkRefreshTick.value = VelorixSkewGuard.nowServerMillis()
            val cachedIds = _archiveParticipants.value.keys.toList()
            cachedIds.forEach { tId ->
                loadArchiveStandings(tId, forceRefresh = true)
            }
            _lastCloudSyncMillis.value = VelorixSkewGuard.nowServerMillis()
            _toastMessage.value = "Live cloud telemetry synced."
        }
    }

    fun checkRoomCredentialsNow(tournamentId: String) {
        viewModelScope.launch {
            repository.checkTournamentRoomCredentials(tournamentId)
                .onSuccess { (roomId, _) ->
                    if (roomId.isNotBlank()) {
                        _sfxEvents.tryEmit(VelorixSfx.ROOM_STAB)
                        _toastMessage.value = "Room ID $roomId is live! Credentials unlocked."
                    } else {
                        _toastMessage.value = "Checked host broadcast — Room ID not published yet."
                    }
                }
                .onFailure {
                    _toastMessage.value = "Could not sync room status right now."
                }
        }
    }

    fun joinTournament(
        tournament: Tournament,
        ign: String,
        gameId: String,
        preferredSlot: Int? = null,
        teamName: String = "",
        paymentMode: String = "SOLO_SEAT",
        teammates: List<TeamMember> = emptyList()
    ) {
        val profile = userProfile.value ?: return
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.joinTournament(
                    tournament = tournament,
                    profile = profile,
                    inGameName = ign,
                    freeFireId = gameId,
                    preferredSlot = preferredSlot,
                    teamName = teamName,
                    paymentMode = paymentMode,
                    teammates = teammates
                )
                    .onSuccess { tx ->
                        _confettiCounter.value++
                        _sfxEvents.tryEmit(VelorixSfx.JOIN_GROOVE)
                        _receiptTransaction.value = tx
                        _toastMessage.value = "Slot confirmed (auto checked-in) for ${tournament.title}!"
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Failed to join match."
                    }
                _isBusy.value = false
            }
        }
    }

    fun leaveTournament(tournamentId: String, onLeft: ((LeaveRefundSummary) -> Unit)? = null) {
        val profile = userProfile.value
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.leaveTournament(
                    tournamentId = tournamentId,
                    lastJoinActionAt = profile?.lastJoinActionAt
                )
                    .onSuccess { summary ->
                        _toastMessage.value = if (summary.totalRefunded > 0.0) {
                            buildString {
                                append("Left lobby. Refunded ${VelorixUtils.formatVt(summary.totalRefunded)}")
                                val parts = buildList {
                                    if (summary.depositRefunded > 0.0) add("Dep ${VelorixUtils.formatVt(summary.depositRefunded)}")
                                    if (summary.winningRefunded > 0.0) add("Win ${VelorixUtils.formatVt(summary.winningRefunded)}")
                                    if (summary.bonusRefunded > 0.0) add("Bonus ${VelorixUtils.formatVt(summary.bonusRefunded)}")
                                }
                                if (parts.isNotEmpty()) append(" (${parts.joinToString(", ")})")
                            }
                        } else {
                            "Left free lobby. Your slot has been released."
                        }
                        onLeft?.invoke(summary)
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Could not leave match."
                    }
                _isBusy.value = false
            }
        }
    }

    fun startUpiDeposit(baseAmount: Double) {
        val profile = userProfile.value
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.createDepositOrder(baseAmount, systemConfig.value, profile?.lastDepositAt)
                    .onSuccess { order ->
                        _activeDepositOrder.value = order
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Could not create deposit order."
                    }
                _isBusy.value = false
            }
        }
    }

    fun submitUtr(orderId: String, utr: String) {
        val now = VelorixSkewGuard.nowServerMillis()
        if (now - lastUtrSubmitMillis < 30_000L) {
            val waitSec = ((30_000L - (now - lastUtrSubmitMillis)) / 1000L).coerceAtLeast(1L)
            _toastMessage.value = "Please wait ${waitSec}s before resubmitting a UTR."
            return
        }
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.submitDepositUtr(orderId, utr)
                    .onSuccess {
                        lastUtrSubmitMillis = VelorixSkewGuard.nowServerMillis()
                        _activeDepositOrder.value = null
                        _sfxEvents.tryEmit(VelorixSfx.DEPOSIT_POWER)
                        _toastMessage.value = "UTR submitted for instant verification!"
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Invalid UTR."
                    }
                _isBusy.value = false
            }
        }
    }

    fun cancelActiveDeposit(orderId: String) {
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.cancelDepositOrder(orderId)
                _activeDepositOrder.value = null
                _toastMessage.value = "Payment cancelled. No funds were added."
                _isBusy.value = false
            }
        }
    }

    fun checkActiveDepositStatus(orderId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            repository.checkDepositOrderStatus(orderId)
                .onSuccess { status ->
                    if (status.equals("COMPLETED", ignoreCase = true) || status.equals("CREDITED", ignoreCase = true)) {
                        _activeDepositOrder.value = null
                        _confettiCounter.value++
                        _sfxEvents.tryEmit(VelorixSfx.DEPOSIT_POWER)
                        _toastMessage.value = "Payment verified! Funds credited to your wallet."
                    }
                    onResult(status)
                }
                .onFailure {
                    onResult("PENDING")
                }
        }
    }

    fun refreshWallet() {
        viewModelScope.launch {
            repository.ensureUserProfile()
            _toastMessage.value = "Wallet synced with live cloud ledger."
        }
    }

    fun requestWithdrawal(amount: Double, upiId: String) {
        val profile = userProfile.value
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.requestWithdrawal(amount, upiId, profile?.lastWithdrawalAt)
                    .onSuccess { tx ->
                        _receiptTransaction.value = tx
                        _toastMessage.value = "Withdrawal requested via UPI!"
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Withdrawal failed."
                    }
                _isBusy.value = false
            }
        }
    }

    fun claimDailyStreak() {
        val profile = userProfile.value ?: return
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.claimDailyLoginStreak(profile)
                    .onSuccess { reward ->
                        _confettiCounter.value++
                        _sfxEvents.tryEmit(VelorixSfx.DEPOSIT_POWER)
                        _toastMessage.value = "Genesis Streak claimed! +$reward Combat Tokens."
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Unable to claim streak."
                    }
                _isBusy.value = false
            }
        }
    }

    fun convertTokens(tokens: Int) {
        viewModelScope.launch {
            actionMutex.withLock {
                _isBusy.value = true
                repository.convertCombatTokens(tokens)
                    .onSuccess { bonus ->
                        _confettiCounter.value++
                        _sfxEvents.tryEmit(VelorixSfx.DEPOSIT_POWER)
                        _toastMessage.value = "Converted $tokens Tokens to +${bonus.toInt()} VT Bonus!"
                    }
                    .onFailure { e ->
                        _toastMessage.value = e.localizedMessage ?: "Conversion failed."
                    }
                _isBusy.value = false
            }
        }
    }

    fun saveProfile(
        username: String,
        ign: String,
        freeFireId: String,
        upiId: String,
        bio: String,
        state: String
    ) {
        val profile = userProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfileDetails(
                username = username,
                inGameName = ign,
                freeFireId = freeFireId,
                upiId = upiId,
                bio = bio,
                state = state,
                lastProfileUpdateAt = profile?.lastProfileUpdateAt
            )
                .onSuccess { _toastMessage.value = "Profile updated." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed." }
            _isBusy.value = false
        }
    }

    fun setCoolingOff(hours: Int) {
        val profile = userProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            repository.activateCoolingOff(hours, profile?.lastProfileUpdateAt)
                .onSuccess { _toastMessage.value = "Voluntary Cooling-Off enabled for ${hours}h." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed." }
            _isBusy.value = false
        }
    }

    fun submitTicket(category: String, subject: String, message: String) {
        val profile = userProfile.value
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSupportTicket(category, subject, message, profile?.lastTicketAt)
                .onSuccess { code -> _toastMessage.value = "Ticket $code created." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not create ticket." }
            _isBusy.value = false
        }
    }

    fun buildDpdpExportJson(): String {
        val p = userProfile.value
        val root = JSONObject().apply {
            put("exportStandard", "India DPDP Act 2023")
            put("generatedAt", VelorixSkewGuard.nowServerMillis())
            put("uid", uid)
            put("username", p?.username ?: "")
            put("email", p?.email ?: "")
            put("state", p?.state ?: "")
            put("balanceVt", p?.balance ?: 0.0)
            put("winningBalanceVt", p?.winningBalance ?: 0.0)
            put("bonusBalanceVt", p?.bonusBalance ?: 0.0)
            put("combatTokens", p?.tokens ?: 0)
            put("transactionsCount", transactions.value.size)
            put("ticketsCount", supportTickets.value.size)
            val txArr = JSONArray()
            transactions.value.take(25).forEach { tx ->
                txArr.put(JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("amount", tx.amount)
                    put("status", tx.status)
                    put("title", tx.title)
                })
            }
            put("recentTransactions", txArr)
        }
        return root.toString(2)
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteAccountData()
                .onSuccess {
                    _toastMessage.value = "Account data erased under DPDP Act."
                    onDeleted()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Deletion failed." }
            _isBusy.value = false
        }
    }

    fun completeOnboarding(
        username: String,
        ign: String,
        freeFireId: String,
        state: String,
        claimWelcomeBonus: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.completeOnboarding(username, ign, freeFireId, state, claimWelcomeBonus)
                .onSuccess { granted ->
                    if (granted > 0) {
                        _confettiCounter.value++
                        _sfxEvents.tryEmit(VelorixSfx.DEPOSIT_POWER)
                        _toastMessage.value = "Welcome to Velorix! +$granted Combat Tokens credited."
                    } else {
                        _toastMessage.value = "Arena profile ready!"
                    }
                    onDone()
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Could not save profile."
                }
            _isBusy.value = false
        }
    }

    // --- GEMINI AI SENTINEL ---

    fun selectGeminiModel(option: GeminiModelOption) {
        _selectedGeminiModel.value = option
    }

    private fun archiveActiveSessionIfNonEmpty() {
        val current = _chatMessages.value
        val firstUserPrompt = current.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        if (firstUserPrompt.isEmpty()) return
        val summaryTitle = firstUserPrompt.take(44) + if (firstUserPrompt.length > 44) "…" else ""
        val session = GeminiChatSession(
            id = activeSessionId,
            title = summaryTitle,
            messages = current,
            updatedAtMillis = System.currentTimeMillis()
        )
        _chatSessions.value = listOf(session) + _chatSessions.value.filterNot { it.id == activeSessionId }
    }

    fun startNewSentinelChat() {
        archiveActiveSessionIfNonEmpty()
        activeSessionId = UUID.randomUUID().toString()
        _chatMessages.value = emptyList()
        _chatStreamingText.value = null
        _chatError.value = null
    }

    fun clearCurrentSentinelChat() {
        _chatMessages.value = emptyList()
        _chatStreamingText.value = null
        _chatError.value = null
        _toastMessage.value = "Search & chat cleared"
    }

    fun loadSentinelSession(sessionId: String) {
        val target = _chatSessions.value.firstOrNull { it.id == sessionId } ?: return
        archiveActiveSessionIfNonEmpty()
        activeSessionId = target.id
        _chatMessages.value = target.messages
        _chatStreamingText.value = null
        _chatError.value = null
    }

    fun wipeAllSentinelHistory() {
        activeSessionId = UUID.randomUUID().toString()
        _chatSessions.value = emptyList()
        _chatMessages.value = emptyList()
        _chatStreamingText.value = null
        _chatError.value = null
        _toastMessage.value = "All chat & search history cleared!"
    }

    fun sendSentinelMessage(
        prompt: String,
        attachedImage: Bitmap?,
        preferenceNote: String = ""
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty() && attachedImage == null) return
        val effectivePrompt = clean.ifBlank { "Please verify this attached screenshot." }
        val userMsg = SentinelChatMessage(
            id = UUID.randomUUID().toString(),
            fromUser = true,
            text = effectivePrompt,
            attachmentSummary = if (attachedImage != null) "Attached image (${attachedImage.width}x${attachedImage.height})" else null
        )
        val historySnapshot = _chatMessages.value
        _chatMessages.value = historySnapshot + userMsg
        _chatError.value = null
        _isChatLoading.value = true
        _chatStreamingText.value = ""

        val profile = userProfile.value
        val contextSummary = "Player=${profile?.username ?: "Guest"}, State=${profile?.state ?: "Unknown"}, " +
            "DepositVT=${profile?.balance ?: 0.0}, WinningVT=${profile?.winningBalance ?: 0.0}, " +
            "BonusVT=${profile?.bonusBalance ?: 0.0}, Tokens=${profile?.tokens ?: 0}, " +
            "Streak=${profile?.loginStreak ?: 0}, ActiveDeposits=${depositOrders.value.count { it.status == "PENDING" }}"

        viewModelScope.launch {
            try {
                val reply = sentinel.streamReply(
                    history = historySnapshot,
                    userPrompt = effectivePrompt,
                    attachedImage = attachedImage,
                    userContextSummary = contextSummary,
                    selectedModel = _selectedGeminiModel.value,
                    preferenceNote = preferenceNote,
                    onPartialUpdate = { partial -> _chatStreamingText.value = partial }
                )
                val finalReply = reply.ifBlank { "I couldn't generate a response. Please try again." }
                _chatMessages.value = _chatMessages.value + SentinelChatMessage(
                    id = UUID.randomUUID().toString(),
                    fromUser = false,
                    text = finalReply
                )
                archiveActiveSessionIfNonEmpty()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Sentinel timed out", e)
                _chatError.value = "Gemini took too long to respond. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Sentinel error", e)
                _chatError.value = e.localizedMessage ?: "Gemini support request failed."
            } finally {
                _chatStreamingText.value = null
                _isChatLoading.value = false
            }
        }
    }
}
