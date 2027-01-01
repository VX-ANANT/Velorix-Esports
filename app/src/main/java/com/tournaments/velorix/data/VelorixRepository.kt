package com.tournaments.velorix.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.tournaments.velorix.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.min

private const val REPO_TAG = "VelorixRepository"
private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,32}$")
private val IST_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
private val ALLOWED_TICKET_CATEGORIES = setOf(
    "SUPPORT", "BAN_APPEAL", "DEPOSIT_DISPUTE", "WITHDRAWAL", "MATCH_DISPUTE"
)
private const val RECENT_LOGIN_MAX_AGE_MS = 4L * 60L * 1000L

class VelorixRepository(context: Context) {

    private val appContext = context.applicationContext
    private val databaseId = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    val rateLimiter = VelorixRateLimiter(appContext)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Please sign in with Google first.")
        return uid
    }

    private fun checkUserRestriction(uSnap: DocumentSnapshot, actionLabel: String) {
        val statusUpper = (uSnap.getString("status") ?: "").trim().uppercase()
        val hwidBanned = uSnap.getBoolean("hwidBanned") == true
        if (uSnap.getBoolean("banned") == true || statusUpper == "BANNED" || hwidBanned) {
            throw IllegalStateException("Your account is restricted from $actionLabel.")
        }
        val nowMs = VelorixSkewGuard.nowServerMillis()
        val suspendedUntil = extractLong(uSnap.get("suspendedUntil"))
        if (uSnap.getBoolean("suspended") == true || statusUpper == "SUSPENDED" || suspendedUntil > nowMs) {
            throw IllegalStateException("Action paused while your account is suspended.")
        }
        val coolingOffUntil = extractLong(uSnap.get("coolingOffUntil"))
        if (coolingOffUntil > nowMs) {
            throw IllegalStateException("Your Voluntary Cooling-Off period is active.")
        }
    }

    private fun extractLong(raw: Any?): Long = when (raw) {
        is Number -> raw.toLong()
        is Timestamp -> raw.toDate().time
        is String -> raw.trim().toLongOrNull() ?: 0L
        else -> 0L
    }

    private fun extractIntSet(raw: Any?): Set<Int> {
        val list = raw as? List<*> ?: return emptySet()
        return list.mapNotNull { entry ->
            when (entry) {
                is Number -> entry.toInt()
                is String -> entry.trim().toIntOrNull()
                else -> null
            }?.takeIf { it >= 1 }
        }.toSet()
    }

    private fun extractTeamSize(format: String): Int {
        val f = format.trim().uppercase()
        return when {
            f.contains("SOLO") || f.contains("1V1") || f.contains("1 V 1") -> 1
            f.contains("DUO") || f.contains("2V2") || f.contains("2 V 2") -> 2
            f.contains("SQUAD") || f.contains("4V4") || f.contains("4 V 4") ||
                f.contains("CLASH") || f.contains("CS") -> 4
            else -> 1
        }
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val baseName = (user.displayName ?: user.email?.substringBefore("@") ?: "Player")
                    .trim().take(40).ifBlank { "Player" }
                val payload = mapOf(
                    "username" to baseName,
                    "email" to (user.email ?: ""),
                    "balance" to 0.0,
                    "winningBalance" to 0.0,
                    "bonusBalance" to 0.0,
                    "tokens" to 0,
                    "loginStreak" to 0,
                    "lastLoginClaimDate" to "",
                    "freeFireId" to "",
                    "inGameName" to baseName,
                    "bio" to "Velorix Competitive Player",
                    "upiId" to "",
                    "referralCode" to VelorixUtils.generateReferralCode(user.uid),
                    "referredBy" to "",
                    "referralCount" to 0,
                    "referralEarnings" to 0.0,
                    "matchesPlayed" to 0,
                    "totalKills" to 0,
                    "totalWins" to 0,
                    "role" to "PLAYER",
                    "banned" to false,
                    "banReason" to "",
                    "suspended" to false,
                    "suspendReason" to "",
                    "suspendedUntil" to 0L,
                    "hwidBanned" to false,
                    // Compliance: never pre-verify state/age/consent before onboarding completes.
                    "state" to "",
                    "ageVerified" to false,
                    "legalConsentAccepted" to false,
                    "coolingOffUntil" to 0L,
                    "lastJoinTournamentId" to "",
                    "lastWithdrawalRequestId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                VelorixSkewGuard.markServerWritePending()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots().map { snap ->
            FirestoreSafeParsers.userProfile(snap)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTournaments(): Flow<List<Tournament>> =
        // Query without server-side orderBy("createdAt") so documents added in Console without createdAt are never silently hidden.
        // Filter out DRAFT tournaments client-side as defense-in-depth alongside Firestore rules.
        db.collection("tournaments")
            .limit(100)
            .snapshots()
            .transformLatest { snap ->
                val parsed = snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.tournament(doc) }
                    .filterNot { it.isDraft }
                    .sortedByDescending {
                        it.createdAt?.toDate()?.time
                            ?: it.updatedAt?.toDate()?.time
                            ?: it.startTimeMillis
                    }
                // Emit immediately so Home UI renders cards right away without waiting for RTDB base64 downloads.
                emit(parsed)
                if (parsed.isNotEmpty()) {
                    val enriched = TournamentArtworkResolver.enrichWithRtdbArtwork(parsed)
                    if (enriched != parsed) {
                        emit(enriched)
                    }
                }
            }

    fun observeParticipants(tournamentId: String): Flow<List<TournamentParticipant>> =
        db.collection("tournaments").document(tournamentId)
            .collection("participants")
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.participant(doc) }
                    .sortedBy { it.slotNumber }
            }

    suspend fun fetchTournamentParticipantsOnce(tournamentId: String): Result<List<TournamentParticipant>> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = tournamentId.trim()
        if (cleanId.isEmpty()) return Result.success(emptyList())
        return try {
            val snap = db.collection("tournaments").document(cleanId)
                .collection("participants")
                .get()
                .await()
            val list = snap.documents
                .mapNotNull { doc -> FirestoreSafeParsers.participant(doc) }
                .sortedBy { it.slotNumber }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tournaments/$cleanId/participants")
            Result.failure(e)
        }
    }

    /**
     * Single `collectionGroup("participants")` snapshot listener for all tournaments joined by `uid`,
     * replacing the old 100-listener `combine` fan-out. Includes safe fallback when index/rule rollout
     * is pending on an existing Spark project.
     */
    fun observeMyParticipations(
        uid: String,
        fallbackTournamentIds: List<String> = emptyList()
    ): Flow<Map<String, TournamentParticipant>> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return flowOf(emptyMap())
        return db.collectionGroup("participants")
            .whereEqualTo("userId", cleanUid)
            .limit(100)
            .snapshots()
            .map { snap ->
                buildMap {
                    snap.documents.forEach { doc ->
                        val tournamentId = doc.reference.parent.parent?.id
                        if (tournamentId.isNullOrBlank()) {
                            Log.w(REPO_TAG, "Skipping orphan participant doc ${doc.reference.path}")
                            return@forEach
                        }
                        FirestoreSafeParsers.participant(doc)?.let { participant ->
                            put(tournamentId, participant)
                        }
                    }
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                Log.w(
                    REPO_TAG,
                    "collectionGroup(participants) fallback triggered (${fsErr?.code}): ${error.message}"
                )
                if (fsErr != null &&
                    (fsErr.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION ||
                        fsErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) &&
                    fallbackTournamentIds.isNotEmpty()
                ) {
                    val cappedIds = fallbackTournamentIds.distinct().take(20)
                    val flows = cappedIds.map { tId ->
                        db.collection("tournaments").document(tId)
                            .collection("participants").document(cleanUid)
                            .snapshots()
                            .map { snap -> tId to FirestoreSafeParsers.participant(snap) }
                    }
                    emitAll(
                        combine(flows) { entries ->
                            buildMap {
                                entries.forEach { (tId, participant) ->
                                    if (participant != null) put(tId, participant)
                                }
                            }
                        }
                    )
                } else {
                    emit(emptyMap())
                }
            }
    }

    fun observeLobbyMessages(tournamentId: String): Flow<List<LobbyChatMessage>> =
        db.collection("tournaments").document(tournamentId)
            .collection("lobby_messages")
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.lobbyMessage(doc) }
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun sendLobbyMessage(
        tournamentId: String,
        profile: UserProfile,
        slotNumber: Int,
        channel: String,
        text: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(480)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Enter a message."))
        if (profile.banned || profile.hwidBanned || profile.suspended || profile.inCoolingOff) {
            return Result.failure(IllegalStateException("Lobby chat is unavailable while your account is restricted."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.CHAT, profile.lastChatAt)
            .onFailure { return Result.failure(it) }

        val safeChannel = when (channel.uppercase()) {
            "SQUAD", "TACTICAL" -> channel.uppercase()
            else -> "ALL"
        }
        val msgRef = db.collection("tournaments").document(tournamentId)
            .collection("lobby_messages").document()
        val userRef = db.collection("users").document(uid)
        return try {
            val batch = db.batch()
            // Never set isPinned or isSystemBot from client.
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "username" to profile.username.take(60),
                    "inGameName" to profile.inGameName.ifBlank { profile.username }.take(40),
                    "slotNumber" to slotNumber.coerceIn(0, 100),
                    "channel" to safeChannel,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "lastChatAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            VelorixSkewGuard.markServerWritePending()
            batch.commit().await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.CHAT)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments/$tournamentId/lobby_messages/${msgRef.id}")
            Result.failure(e)
        }
    }

    @Deprecated("Auto check-in is enabled on join; participant updates are admin-only.")
    @Suppress("UNUSED_PARAMETER")
    suspend fun toggleParticipantCheckIn(tournamentId: String, checkedIn: Boolean): Result<Boolean> {
        return Result.success(true)
    }

    suspend fun checkTournamentRoomCredentials(tournamentId: String): Result<Pair<String, String>> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = tournamentId.trim()
        if (cleanId.isEmpty()) return Result.success("" to "")
        return try {
            // Strictly read from Firestore-rule-protected `room_credentials/current` doc
            // so only paid & joined participants and admins can retrieve room credentials.
            val credSnap = db.collection("tournaments").document(cleanId)
                .collection("room_credentials").document("current")
                .get()
                .await()
            val creds = LiveRoomCredentials.fromSnapshot(cleanId, credSnap)
            if (creds != null && creds.roomId.isNotBlank()) {
                Result.success(creds.roomId to creds.roomPassword)
            } else {
                Result.success("" to "")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "tournaments/$cleanId/room_credentials/current")
            Result.failure(e)
        }
    }

    fun observeTransactions(uid: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.transaction(doc) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeDepositOrders(uid: String): Flow<List<DepositOrder>> =
        db.collection("deposit_orders")
            .whereEqualTo("userId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.depositOrder(doc) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> {
        val personalFlow = db.collection("notifications")
            .whereEqualTo("userId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> FirestoreSafeParsers.notificationItem(doc) }
            }
        val broadcastFlow = db.collection("notifications")
            .whereEqualTo("isBroadcast", true)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> FirestoreSafeParsers.notificationItem(doc) }
            }
        return combine(personalFlow, broadcastFlow) { personal, broadcast ->
            (personal + broadcast)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    fun observeWithdrawals(uid: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawal_requests")
            .whereEqualTo("userId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.withdrawal(doc) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeSupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.supportTicket(doc) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeBanners(): Flow<List<BannerItem>> =
        db.collection("banners")
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.banner(doc) }
                    .filter { it.active }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeLeaderboard(sortBy: LeaderboardSort = LeaderboardSort.EARNINGS): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy(sortBy.fieldName, Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> FirestoreSafeParsers.leaderboardEntry(doc) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(REPO_TAG, "Leaderboard stream warning (${sortBy.fieldName}): ${error.message}", error)
                emit(emptyList())
            }

    fun observeSystemConfig(): Flow<SystemAppConfig> =
        db.collection("system_config").document("global").snapshots().map { snap ->
            FirestoreSafeParsers.systemConfig(snap)
        }

    /**
     * Atomic tournament join with server-aligned slot locking (`tournaments/{id}.takenSlots` via
     * `FieldValue.arrayUnion`), strict 20% bonus cap, auto check-in (`checkedIn = true`),
     * `FULL_TEAM` vs `SOLO_SEAT` billing on Duo/Squad only, and 10s rate limit.
     *
     * Note on `matchesPlayed`: incremented `+1` here and decremented `-1` on `leaveTournament` /
     * admin kick / admin cancel. Web Admin `settleTournament` does NOT increment `matchesPlayed`.
     */
    suspend fun joinTournament(
        tournament: Tournament,
        profile: UserProfile,
        inGameName: String,
        freeFireId: String,
        preferredSlot: Int? = null,
        teamName: String = "",
        paymentMode: String = "SOLO_SEAT",
        teammates: List<TeamMember> = emptyList()
    ): Result<TransactionRecord> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanIgn = inGameName.trim().take(40)
        val cleanGameId = freeFireId.trim().take(32)
        if (cleanIgn.isEmpty()) return Result.failure(IllegalArgumentException("Enter your In-Game Name (IGN)."))
        if (tournament.isDraft) {
            return Result.failure(IllegalStateException("This tournament is not open for registration yet."))
        }
        if (profile.inCoolingOff) {
            return Result.failure(IllegalStateException("Your Voluntary Cooling-Off period is active."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.JOIN_LEAVE, profile.lastJoinActionAt)
            .onFailure { return Result.failure(it) }

        val initialTeamMode = tournament.isTeamMode
        val requestedMode = if (initialTeamMode && paymentMode.equals("FULL_TEAM", ignoreCase = true)) {
            "FULL_TEAM"
        } else {
            "SOLO_SEAT"
        }
        val estimatedFee = tournament.computeEntryFee(requestedMode)
        if (estimatedFee > 0.0) {
            if (profile.state.isBlank()) {
                return Result.failure(IllegalStateException("Please set your State in Profile before joining paid matches."))
            }
            if (profile.inRestrictedState) {
                return Result.failure(IllegalStateException("Paid contests are restricted in ${profile.state} under state law."))
            }
        }

        val tourneyRef = db.collection("tournaments").document(tournament.id)
        val participantsCol = tourneyRef.collection("participants")
        val partRef = participantsCol.document(uid)
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()

        return try {
            // Note: Android Firestore client SDK Transaction.get() only accepts DocumentReference (not Query/CollectionReference).
            // Concurrent slot locking happens INSIDE db.runTransaction via `tournaments/{id}.takenSlots` + `arrayUnion`.
            // We pre-read participants strictly as a legacy seed hint if an older tournament doc lacks `takenSlots`.
            val legacyPreReadSlots = runCatching {
                participantsCol.get().await().documents.mapNotNull { doc ->
                    val raw = doc.get("slotNumber")
                    when (raw) {
                        is Number -> raw.toInt()
                        is String -> raw.trim().toIntOrNull()
                        else -> null
                    }?.takeIf { it >= 1 }
                }.toSet()
            }.onFailure { err ->
                Log.w(REPO_TAG, "Legacy takenSlots pre-read skipped for ${tournament.id}: ${err.message}")
            }.getOrDefault(emptySet())

            val feeResult = db.runTransaction { txn ->
                val tSnap = txn.get(tourneyRef)
                val uSnap = txn.get(userRef)
                val pSnap = txn.get(partRef)

                if (!tSnap.exists()) throw IllegalStateException("Tournament not found.")
                if (!uSnap.exists()) throw IllegalStateException("Player profile not initialized.")
                checkUserRestriction(uSnap, "joining matches")
                if (pSnap.exists()) {
                    throw IllegalStateException("You have already joined this tournament.")
                }

                val status = (tSnap.getString("status") ?: "UPCOMING").trim().uppercase()
                if (status != "UPCOMING") {
                    throw IllegalStateException("Registration for this lobby is closed.")
                }

                val formatStr = tSnap.getString("format") ?: tSnap.getString("mode") ?: tournament.format
                val teamSize = extractTeamSize(formatStr)
                val isTeamMode = teamSize > 1
                val effectivePaymentMode = if (isTeamMode && paymentMode.equals("FULL_TEAM", ignoreCase = true)) {
                    "FULL_TEAM"
                } else {
                    "SOLO_SEAT"
                }
                val cleanTeamName = if (isTeamMode) teamName.trim().take(60) else ""
                val maxTeammates = (teamSize - 1).coerceAtLeast(0)
                val cleanTeammates = if (isTeamMode && effectivePaymentMode == "FULL_TEAM") {
                    teammates.mapNotNull { member ->
                        val mIgn = member.ign.trim().take(40)
                        val mUid = member.gameUid.trim().take(32)
                        if (mIgn.isEmpty()) null else mapOf("ign" to mIgn, "gameUid" to mUid)
                    }.take(maxTeammates)
                } else {
                    emptyList()
                }

                val maxSlots = ((tSnap.get("maxSlots") as? Number)?.toInt() ?: tournament.maxSlots).coerceIn(2, 100)
                val hasTakenSlotsField = tSnap.get("takenSlots") is List<*>
                val txnTakenSlots = extractIntSet(tSnap.get("takenSlots"))
                val currentFilled = ((tSnap.get("filledSlots") as? Number)?.toInt() ?: txnTakenSlots.size).coerceAtLeast(0)
                val takenSlots = if (hasTakenSlotsField && txnTakenSlots.size >= currentFilled) {
                    txnTakenSlots
                } else {
                    txnTakenSlots + legacyPreReadSlots
                }
                if (currentFilled >= maxSlots) {
                    throw IllegalStateException("Lobby is full.")
                }

                val chosenSlot = if (preferredSlot != null && preferredSlot in 1..maxSlots) {
                    if (preferredSlot in takenSlots) {
                        throw IllegalStateException("Slot #$preferredSlot was just taken. Please pick another slot.")
                    }
                    preferredSlot
                } else {
                    (1..maxSlots).firstOrNull { it !in takenSlots }
                        ?: throw IllegalStateException("No open slots remain.")
                }

                val unitFee = round2(VelorixSkewGuard.safeNonNegative((tSnap.get("entryFee") as? Number)?.toDouble() ?: tournament.entryFee))
                val totalFee = if (isTeamMode && effectivePaymentMode == "FULL_TEAM") {
                    round2(unitFee * teamSize)
                } else {
                    unitFee
                }

                if (totalFee > 0.0) {
                    val userState = (uSnap.getString("state") ?: "").trim()
                    if (userState.isBlank()) {
                        throw IllegalStateException("Please set your State in Profile before joining paid matches.")
                    }
                    if (RESTRICTED_STATES.any { it.equals(userState, ignoreCase = true) }) {
                        throw IllegalStateException("Paid contests are restricted in $userState under state law.")
                    }
                }

                val winBal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0))
                val bal = round2(
                    when {
                        uSnap.get("balance") is Number -> VelorixSkewGuard.safeNonNegative((uSnap.get("balance") as Number).toDouble())
                        uSnap.get("depositBalance") is Number -> VelorixSkewGuard.safeNonNegative((uSnap.get("depositBalance") as Number).toDouble())
                        uSnap.get("playableBalance") is Number -> VelorixSkewGuard.safeNonNegative((uSnap.get("playableBalance") as Number).toDouble())
                        else -> 0.0
                    }
                )
                val bonusBal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0))
                val matchesPlayed = ((uSnap.get("matchesPlayed") as? Number)?.toInt() ?: 0).coerceAtLeast(0)

                // Floor to paise so bonusUsed NEVER exceeds 20.00% of totalFee in Firestore rules.
                val maxBonusUse = floor(totalFee * 0.20 * 100.0) / 100.0
                val bonusUsed = round2(min(bonusBal, maxBonusUse))
                var remaining = round2(totalFee - bonusUsed)
                val depositUsed = round2(min(bal, remaining))
                remaining = round2(remaining - depositUsed)
                val winningUsed = round2(min(winBal, remaining))
                remaining = round2(remaining - winningUsed)

                if (remaining > 0.009) {
                    throw IllegalStateException("Insufficient VT balance (${VelorixUtils.formatVt(totalFee)} needed). Add funds in Wallet to join.")
                }

                val nextFilled = currentFilled + 1
                val title = (tSnap.getString("title") ?: tournament.title).take(100)
                val username = (uSnap.getString("username") ?: cleanIgn).take(60)

                txn.update(
                    tourneyRef,
                    mapOf(
                        "filledSlots" to nextFilled,
                        "takenSlots" to FieldValue.arrayUnion(chosenSlot),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    partRef,
                    mapOf(
                        "userId" to uid,
                        "username" to username,
                        "inGameName" to cleanIgn,
                        "freeFireId" to cleanGameId,
                        "slotNumber" to chosenSlot,
                        "kills" to 0,
                        "rank" to 0,
                        "prizeWon" to 0.0,
                        "checkedIn" to true,
                        "verified" to false,
                        "noShow" to false,
                        "teamName" to cleanTeamName,
                        "paymentMode" to effectivePaymentMode,
                        "teammates" to cleanTeammates,
                        "paid" to true,
                        "paymentStatus" to if (totalFee > 0.0) "PAID" else "FREE",
                        "resultFinalized" to false,
                        "feePaid" to totalFee,
                        "depositUsed" to depositUsed,
                        "winningUsed" to winningUsed,
                        "bonusUsed" to bonusUsed,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.update(
                    userRef,
                    mapOf(
                        "balance" to round2((bal - depositUsed).coerceAtLeast(0.0)),
                        "winningBalance" to round2((winBal - winningUsed).coerceAtLeast(0.0)),
                        "bonusBalance" to round2((bonusBal - bonusUsed).coerceAtLeast(0.0)),
                        "matchesPlayed" to matchesPlayed + 1,
                        "inGameName" to cleanIgn,
                        "freeFireId" to cleanGameId,
                        "lastJoinActionAt" to FieldValue.serverTimestamp(),
                        "lastJoinTournamentId" to tournament.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (totalFee > 0.0) {
                    val modeNote = if (effectivePaymentMode == "FULL_TEAM") " (Team)" else ""
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "ENTRY_FEE",
                            "amount" to totalFee,
                            "status" to "COMPLETED",
                            "title" to "Entry$modeNote: $title".take(140),
                            "referenceId" to tournament.id,
                            "utrNumber" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                Triple(totalFee, chosenSlot, effectivePaymentMode)
            }.await()

            rateLimiter.record(uid, VelorixRateLimiter.Action.JOIN_LEAVE)
            VelorixSkewGuard.markServerWritePending()

            val (paidTotal, slotAssigned, modeUsed) = feeResult
            val labelPrefix = when {
                paidTotal <= 0.0 -> "Free Entry"
                modeUsed == "FULL_TEAM" -> "Team Entry (Slot #$slotAssigned)"
                else -> "Entry (Slot #$slotAssigned)"
            }
            Result.success(
                TransactionRecord(
                    id = if (paidTotal > 0.0) txRef.id else "FREE-${tournament.id}",
                    userId = uid,
                    type = "ENTRY_FEE",
                    amount = paidTotal,
                    status = "COMPLETED",
                    title = "$labelPrefix: ${tournament.title.take(90)}",
                    referenceId = tournament.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}/participants/$uid")
            Result.failure(e)
        }
    }

    /**
     * Self-leave with automatic full exact-bucket VT refund (`depositUsed` -> `balance`,
     * `winningUsed` -> `winningBalance`, `bonusUsed` -> `bonusBalance`), allowed up to
     * 30 minutes before `startTimeMillis` while match is `UPCOMING` and room is not published.
     */
    suspend fun leaveTournament(
        tournamentId: String,
        lastJoinActionAt: Timestamp? = null
    ): Result<LeaveRefundSummary> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = tournamentId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Invalid tournament ID."))
        rateLimiter.check(uid, VelorixRateLimiter.Action.JOIN_LEAVE, lastJoinActionAt)
            .onFailure { return Result.failure(it) }

        val tourneyRef = db.collection("tournaments").document(cleanId)
        val partRef = tourneyRef.collection("participants").document(uid)
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            val summary = db.runTransaction { txn ->
                val tSnap = txn.get(tourneyRef)
                val pSnap = txn.get(partRef)
                val uSnap = txn.get(userRef)
                if (!tSnap.exists() || !pSnap.exists()) {
                    throw IllegalStateException("Enrollment record not found.")
                }
                if (!uSnap.exists()) {
                    throw IllegalStateException("Player profile not found.")
                }
                checkUserRestriction(uSnap, "leaving matches")

                val status = (tSnap.getString("status") ?: "UPCOMING").trim().uppercase()
                val roomPublished = tSnap.getBoolean("roomPublished") == true
                if (status != "UPCOMING" || roomPublished) {
                    throw IllegalStateException("Roster locked — cannot leave a locked, live, or completed match.")
                }
                val startTimeMillis = extractLong(tSnap.get("startTimeMillis"))
                val nowMs = VelorixSkewGuard.nowServerMillis()
                if (startTimeMillis > 0L && (startTimeMillis - nowMs) <= Tournament.SELF_LEAVE_LOCK_BEFORE_START_MS) {
                    throw IllegalStateException("Roster locked — refunds closed 30 minutes before match start.")
                }

                val slotNumber = ((pSnap.get("slotNumber") as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                val feePaid = round2(VelorixSkewGuard.safeNonNegative((pSnap.get("feePaid") as? Number)?.toDouble() ?: 0.0))
                var depositRefund = round2(VelorixSkewGuard.safeNonNegative((pSnap.get("depositUsed") as? Number)?.toDouble() ?: 0.0))
                val winningRefund = round2(VelorixSkewGuard.safeNonNegative((pSnap.get("winningUsed") as? Number)?.toDouble() ?: 0.0))
                val bonusRefund = round2(VelorixSkewGuard.safeNonNegative((pSnap.get("bonusUsed") as? Number)?.toDouble() ?: 0.0))

                // Legacy fallback: if bucket split fields were absent on an older doc, refund feePaid to deposit balance.
                if (depositRefund <= 0.0 && winningRefund <= 0.0 && bonusRefund <= 0.0 && feePaid > 0.0) {
                    depositRefund = feePaid
                }
                val totalRefund = round2(depositRefund + winningRefund + bonusRefund)

                val bal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("balance") as? Number)?.toDouble() ?: 0.0))
                val winBal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0))
                val bonusBal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0))
                val matchesPlayed = ((uSnap.get("matchesPlayed") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                val filled = ((tSnap.get("filledSlots") as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                val title = (tSnap.getString("title") ?: "Match").take(100)

                txn.delete(partRef)
                txn.update(
                    tourneyRef,
                    mapOf(
                        "filledSlots" to (filled - 1).coerceAtLeast(0),
                        "takenSlots" to FieldValue.arrayRemove(slotNumber),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.update(
                    userRef,
                    mapOf(
                        "balance" to round2(bal + depositRefund),
                        "winningBalance" to round2(winBal + winningRefund),
                        "bonusBalance" to round2(bonusBal + bonusRefund),
                        "matchesPlayed" to (matchesPlayed - 1).coerceAtLeast(0),
                        "lastJoinActionAt" to FieldValue.serverTimestamp(),
                        "lastJoinTournamentId" to cleanId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (totalRefund > 0.0) {
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "REFUND",
                            "amount" to totalRefund,
                            "status" to "COMPLETED",
                            "title" to "Refund: $title".take(140),
                            "referenceId" to cleanId,
                            "utrNumber" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                LeaveRefundSummary(
                    tournamentId = cleanId,
                    slotNumber = slotNumber,
                    totalRefunded = totalRefund,
                    depositRefunded = depositRefund,
                    winningRefunded = winningRefund,
                    bonusRefunded = bonusRefund
                )
            }.await()

            rateLimiter.record(uid, VelorixRateLimiter.Action.JOIN_LEAVE)
            VelorixSkewGuard.markServerWritePending()
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/$cleanId/participants/$uid")
            Result.failure(e)
        }
    }

    suspend fun createDepositOrder(
        baseAmount: Double,
        config: SystemAppConfig,
        lastDepositAt: Timestamp? = null
    ): Result<DepositOrder> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!baseAmount.isFinite()) {
            return Result.failure(IllegalArgumentException("Invalid deposit amount."))
        }
        val cleanBase = round2(baseAmount)
        if (cleanBase < 10.0 || cleanBase > 50000.0) {
            return Result.failure(IllegalArgumentException("Deposit must be between 10 VT and 50,000 VT."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.DEPOSIT, lastDepositAt)
            .onFailure { return Result.failure(it) }

        val orderRef = db.collection("deposit_orders").document()
        val userRef = db.collection("users").document(uid)
        val processingFee = DEPOSIT_PROCESSING_FEE_INR
        val totalBeforePaise = computeDepositTotalBeforePaise(cleanBase)
        val exactAmount = VelorixUtils.generateUniqueExactAmount(totalBeforePaise)
        if (!exactAmount.isFinite() || exactAmount < cleanBase + processingFee || exactAmount >= cleanBase + processingFee + 1.0) {
            return Result.failure(IllegalStateException("Could not compute a valid payable amount. Please retry."))
        }
        val orderCode = VelorixUtils.generateOrderCode()
        if (!orderCode.matches(Regex("^VRX-[0-9]{5,10}$"))) {
            return Result.failure(IllegalStateException("Could not generate a valid order code. Please retry."))
        }
        val candidateUpi = config.upiId.trim().ifBlank { DEFAULT_UPI_ID }
        val upiId = if (candidateUpi.matches(UPI_REGEX)) candidateUpi else DEFAULT_UPI_ID
        return try {
            val batch = db.batch()
            batch.set(
                orderRef,
                mapOf(
                    "userId" to uid,
                    "orderCode" to orderCode,
                    "baseAmount" to cleanBase,
                    "processingFee" to processingFee,
                    "exactAmount" to exactAmount,
                    "upiId" to upiId,
                    "status" to "PENDING",
                    "utrNumber" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "lastDepositAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            VelorixSkewGuard.markServerWritePending()
            batch.commit().await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.DEPOSIT)
            Result.success(
                DepositOrder(
                    id = orderRef.id,
                    userId = uid,
                    orderCode = orderCode,
                    baseAmount = cleanBase,
                    processingFee = processingFee,
                    exactAmount = exactAmount,
                    upiId = upiId,
                    status = "PENDING"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "deposit_orders/${orderRef.id}")
            Result.failure(e)
        }
    }

    suspend fun submitDepositUtr(orderId: String, utrNumber: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanOrderId = orderId.trim()
        if (cleanOrderId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid deposit order ID."))
        }
        val cleanUtr = utrNumber.trim()
        if (!cleanUtr.matches(Regex("^[0-9]{12}$"))) {
            return Result.failure(IllegalArgumentException("UTR must be an exact 12-digit number."))
        }
        val path = "deposit_orders/$cleanOrderId"
        return try {
            val orderRef = db.collection("deposit_orders").document(cleanOrderId)
            val snap = try { orderRef.get().await() } catch (_: Exception) { null }
            orderRef.update(
                mapOf(
                    "utrNumber" to cleanUtr,
                    "status" to "UTR_SUBMITTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Mirror the 12-digit UTR submission into Support & Request Tickets so both player and Admin
            // can track it through OPEN (Review) -> IN REVIEW -> RESOLVED (Completed) / Reopened.
            try {
                val orderCode = (snap?.getString("orderCode") ?: cleanOrderId.take(10)).take(32)
                val exactAmt = (snap?.get("exactAmount") as? Number)?.toDouble()
                val baseAmt = (snap?.get("baseAmount") as? Number)?.toDouble()
                val amtLabel = exactAmt?.let { VelorixUtils.formatInr(it) } ?: "exact deposit"
                val vtLabel = baseAmt?.let { VelorixUtils.formatVt(it) } ?: "VT"
                val ticketRef = db.collection("support_tickets").document("utr_review_$cleanOrderId")
                val userRef = db.collection("users").document(uid)
                val ticketCode = VelorixUtils.generateTicketCode()
                val batch = db.batch()
                batch.set(
                    ticketRef,
                    mapOf(
                        "userId" to uid,
                        "ticketCode" to ticketCode,
                        "category" to "DEPOSIT_DISPUTE",
                        "subject" to "UTR Review · $orderCode · $cleanUtr".take(120),
                        "message" to "Marked for review: Player submitted 12-digit UTR $cleanUtr for deposit order $orderCode ($amtLabel, credit $vtLabel).".take(1500),
                        "status" to "OPEN",
                        "adminReply" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userRef,
                    mapOf(
                        "lastTicketAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                VelorixSkewGuard.markServerWritePending()
                batch.commit().await()
            } catch (_: Exception) {
                // Non-fatal: the deposit_orders UTR update already succeeded (e.g., if ticket cooldown is active).
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelDepositOrder(orderId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanOrderId = orderId.trim()
        if (cleanOrderId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid deposit order ID."))
        }
        val path = "deposit_orders/$cleanOrderId"
        return try {
            db.collection("deposit_orders").document(cleanOrderId).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkDepositOrderStatus(orderId: String): Result<String> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanOrderId = orderId.trim()
        if (cleanOrderId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid deposit order ID."))
        }
        val path = "deposit_orders/$cleanOrderId"
        return try {
            val snap = db.collection("deposit_orders").document(cleanOrderId).get().await()
            val status = snap.getString("status") ?: "PENDING"
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        amount: Double,
        upiId: String,
        lastWithdrawalAt: Timestamp? = null
    ): Result<TransactionRecord> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanUpi = upiId.trim().take(80)
        val cleanAmt = round2(amount)
        if (cleanAmt < 50.0 || cleanAmt > 10000.0) {
            return Result.failure(IllegalArgumentException("Withdrawals must be between 50 VT and 10,000 VT."))
        }
        if (!cleanUpi.matches(UPI_REGEX)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.WITHDRAWAL, lastWithdrawalAt)
            .onFailure { return Result.failure(it) }

        val userRef = db.collection("users").document(uid)
        val reqRef = db.collection("withdrawal_requests").document()
        val txRef = db.collection("transactions").document()
        val taxAmount = computeWithdrawalTax(cleanAmt)
        val netPayout = computeWithdrawalNetPayout(cleanAmt)
        return try {
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                if (!uSnap.exists()) throw IllegalStateException("Profile not found.")
                checkUserRestriction(uSnap, "withdrawing")
                val winBal = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0))
                if (winBal < cleanAmt) {
                    throw IllegalStateException("Insufficient Winnings Balance (${VelorixUtils.formatVt(winBal)} available).")
                }
                txn.update(
                    userRef,
                    mapOf(
                        "winningBalance" to round2(winBal - cleanAmt),
                        "upiId" to cleanUpi,
                        "lastWithdrawalRequestId" to reqRef.id,
                        "lastWithdrawalAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to cleanAmt,
                        "taxRate" to WITHDRAWAL_TAX_RATE,
                        "taxAmount" to taxAmount,
                        "netPayout" to netPayout,
                        "upiId" to cleanUpi,
                        "status" to "PENDING",
                        "alreadyDebited" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAWAL",
                        "amount" to cleanAmt,
                        "status" to "PENDING",
                        "title" to "UPI Payout to $cleanUpi (Net ₹${String.format(java.util.Locale.US, "%.2f", netPayout)} after 5% fee)",
                        "referenceId" to reqRef.id,
                        "utrNumber" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            rateLimiter.record(uid, VelorixRateLimiter.Action.WITHDRAWAL)
            VelorixSkewGuard.markServerWritePending()

            Result.success(
                TransactionRecord(
                    id = txRef.id,
                    userId = uid,
                    type = "WITHDRAWAL",
                    amount = cleanAmt,
                    status = "PENDING",
                    title = "UPI Payout to $cleanUpi",
                    referenceId = reqRef.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawal_requests/${reqRef.id}")
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginStreak(profile: UserProfile): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = istDateKey(0)
        val yesterday = istDateKey(-1)
        if (!today.matches(IST_DATE_REGEX)) {
            return Result.failure(IllegalStateException("Unable to verify IST date. Please try again."))
        }
        if (profile.lastLoginClaimDate == today) {
            return Result.failure(IllegalStateException("Today's check-in reward is already claimed."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.DAILY_CHECK_IN, profile.lastLoginClaimAt)
            .onFailure { return Result.failure(it) }

        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            val reward = db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                if (!uSnap.exists()) throw IllegalStateException("Player profile not initialized.")
                checkUserRestriction(uSnap, "claiming rewards")
                val lastClaim = (uSnap.getString("lastLoginClaimDate") ?: "").trim()
                if (lastClaim == today) {
                    throw IllegalStateException("Today's check-in reward is already claimed.")
                }
                val lastClaimTs = uSnap.getTimestamp("lastLoginClaimAt")?.toDate()?.time ?: 0L
                val nowMs = VelorixSkewGuard.nowServerMillis()
                if (lastClaimTs > 0L && (nowMs - lastClaimTs) < VelorixRateLimiter.Action.DAILY_CHECK_IN.cooldownMs) {
                    val rem = VelorixRateLimiter.Action.DAILY_CHECK_IN.cooldownMs - (nowMs - lastClaimTs)
                    throw IllegalStateException(VelorixRateLimiter.Action.DAILY_CHECK_IN.friendlyMessage(rem))
                }
                val prevStreak = ((uSnap.get("loginStreak") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                val nextStreak = if (lastClaim == yesterday) (prevStreak + 1).coerceAtMost(365) else 1
                val currTokens = ((uSnap.get("tokens") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                val bonusTokens = 10

                txn.update(
                    userRef,
                    mapOf(
                        "tokens" to currTokens + bonusTokens,
                        "loginStreak" to nextStreak,
                        "lastLoginClaimDate" to today,
                        "lastLoginClaimAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "DAILY_REWARD",
                        "amount" to bonusTokens.toDouble(),
                        "status" to "COMPLETED",
                        "title" to "Daily Check-In (+$bonusTokens Tokens · ${nextStreak}d Streak)",
                        "referenceId" to today,
                        "utrNumber" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                bonusTokens
            }.await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.DAILY_CHECK_IN)
            VelorixSkewGuard.markServerWritePending()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun convertCombatTokens(tokensToConvert: Int): Result<Double> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (tokensToConvert < 10 || tokensToConvert % 10 != 0) {
            return Result.failure(IllegalArgumentException("Convert in multiples of 10 Tokens (10 Tokens = 1 VT Bonus)."))
        }
        val bonusCredit = round2(tokensToConvert / 10.0)
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                if (!uSnap.exists()) throw IllegalStateException("Profile not found.")
                checkUserRestriction(uSnap, "converting tokens")
                val currTokens = ((uSnap.get("tokens") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
                if (currTokens < tokensToConvert) {
                    throw IllegalStateException("Not enough tokens ($currTokens available).")
                }
                val currBonus = round2(VelorixSkewGuard.safeNonNegative((uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0))
                txn.update(
                    userRef,
                    mapOf(
                        "tokens" to currTokens - tokensToConvert,
                        "bonusBalance" to round2(currBonus + bonusCredit),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "TOKEN_CONVERSION",
                        "amount" to bonusCredit,
                        "status" to "COMPLETED",
                        "title" to "Converted $tokensToConvert Tokens -> ${bonusCredit.toInt()} VT Bonus",
                        "referenceId" to "TOK-$tokensToConvert",
                        "utrNumber" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            VelorixSkewGuard.markServerWritePending()
            Result.success(bonusCredit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        username: String,
        inGameName: String,
        freeFireId: String,
        upiId: String,
        bio: String,
        state: String,
        lastProfileUpdateAt: Timestamp? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = username.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Username cannot be blank."))
        val cleanUpi = upiId.trim().take(80)
        if (cleanUpi.isNotEmpty() && !cleanUpi.matches(UPI_REGEX)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi) or leave it blank."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.PROFILE_EDIT, lastProfileUpdateAt)
            .onFailure { return Result.failure(it) }

        return try {
            VelorixSkewGuard.markServerWritePending()
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanName,
                    "inGameName" to inGameName.trim().take(40),
                    "freeFireId" to freeFireId.trim().take(32),
                    "upiId" to cleanUpi,
                    "bio" to bio.trim().take(200),
                    "state" to state.trim().take(60),
                    "lastProfileUpdateAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.PROFILE_EDIT)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun activateCoolingOff(
        hours: Int,
        @Suppress("UNUSED_PARAMETER") lastProfileUpdateAt: Timestamp? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeHours = hours.coerceIn(1, 720)
        val until = VelorixSkewGuard.nowServerMillis() + (safeHours * 3_600_000L)
        return try {
            VelorixSkewGuard.markServerWritePending()
            // Matches `isValidCoolingOffOnlyUpdate`: only `coolingOffUntil` + `updatedAt` so users
            // can also monotonically extend an active cooling-off period without hitting restricted-profile blocks.
            db.collection("users").document(uid).update(
                mapOf(
                    "coolingOffUntil" to until,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(
        category: String,
        subject: String,
        message: String,
        lastTicketAt: Timestamp? = null
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanSubject = subject.trim().take(120)
        val cleanMessage = message.trim().take(1500)
        if (cleanSubject.isBlank() || cleanMessage.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both subject and description."))
        }
        rateLimiter.check(uid, VelorixRateLimiter.Action.TICKET, lastTicketAt)
            .onFailure { return Result.failure(it) }

        val safeCategory = category.trim().uppercase().let {
            if (it in ALLOWED_TICKET_CATEGORIES) it else "SUPPORT"
        }
        val ticketCode = VelorixUtils.generateTicketCode()
        val ref = db.collection("support_tickets").document()
        val userRef = db.collection("users").document(uid)
        return try {
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "ticketCode" to ticketCode,
                    "category" to safeCategory,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "lastTicketAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            VelorixSkewGuard.markServerWritePending()
            batch.commit().await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.TICKET)
            Result.success(ticketCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets/${ref.id}")
            Result.failure(e)
        }
    }

    /**
     * Safe DPDP account deletion:
     * 1. Blocks if any non-zero wallet balance exists.
     * 2. Blocks if any pending withdrawal request exists.
     * 3. Verifies recent authentication BEFORE erasing Firestore `users/{uid}` so
     *    `FirebaseAuthRecentLoginRequiredException` can never leave an orphaned half-deleted account.
     */
    suspend fun deleteAccountData(): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val uSnap = userRef.get().await()
            if (uSnap.exists()) {
                val parsed = FirestoreSafeParsers.userProfile(uSnap)
                if (parsed != null && parsed.totalPlayableVt > 0.01) {
                    return Result.failure(
                        IllegalStateException(
                            "Please withdraw or use your remaining balance (${VelorixUtils.formatVt(parsed.totalPlayableVt)}) before deleting your account."
                        )
                    )
                }
            }
            val pendingWithdrawals = db.collection("withdrawal_requests")
                .whereEqualTo("userId", uid)
                .whereEqualTo("status", "PENDING")
                .limit(1)
                .get()
                .await()
            if (!pendingWithdrawals.isEmpty) {
                return Result.failure(
                    IllegalStateException("Wait for your pending withdrawal request to settle before deleting your account.")
                )
            }

            // Re-auth freshness gate BEFORE deleting Firestore data.
            runCatching { user.reload().await() }
            val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
            val nowMs = System.currentTimeMillis()
            if (lastSignIn <= 0L || (nowMs - lastSignIn) > RECENT_LOGIN_MAX_AGE_MS) {
                return Result.failure(
                    IllegalStateException("For your security, please sign out, sign back in, and retry deleting your account.")
                )
            }

            val privateDocs = runCatching { userRef.collection("private").get().await().documents }
                .onFailure { err -> Log.w(REPO_TAG, "Could not list private docs for $uid: ${err.message}", err) }
                .getOrDefault(emptyList())
            val batch = db.batch()
            privateDocs.forEach { batch.delete(it.reference) }
            batch.delete(userRef)
            batch.commit().await()

            try {
                user.delete().await()
            } catch (authErr: FirebaseAuthRecentLoginRequiredException) {
                Log.e(REPO_TAG, "Auth deletion required recent login after Firestore delete for $uid", authErr)
                return Result.failure(
                    IllegalStateException("Please sign out, sign back in, and contact support to finish Auth deletion.", authErr)
                )
            }
            rateLimiter.clearForUser(uid)
            runCatching { Firebase.auth.signOut() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        username: String,
        inGameName: String,
        freeFireId: String,
        state: String,
        claimWelcomeBonus: Boolean
    ): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = username.trim().take(60).ifBlank { inGameName.trim().take(40).ifBlank { "Player" } }
        val cleanIgn = inGameName.trim().take(40).ifBlank { cleanName }
        val cleanUid = freeFireId.trim().take(32)
        val cleanState = state.trim().take(60)
        if (cleanState.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select your State to continue."))
        }
        return try {
            val userRef = db.collection("users").document(uid)
            VelorixSkewGuard.markServerWritePending()
            userRef.update(
                mapOf(
                    "username" to cleanName,
                    "inGameName" to cleanIgn,
                    "freeFireId" to cleanUid,
                    "state" to cleanState,
                    "ageVerified" to true,
                    "legalConsentAccepted" to true,
                    "lastProfileUpdateAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            rateLimiter.record(uid, VelorixRateLimiter.Action.PROFILE_EDIT)
            val grantedTokens = if (claimWelcomeBonus) {
                val snap = userRef.get().await()
                val existingProfile = FirestoreSafeParsers.userProfile(snap) ?: UserProfile(id = uid)
                claimDailyLoginStreak(existingProfile).getOrDefault(0)
            } else {
                0
            }
            Result.success(grantedTokens)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun round2(n: Double): Double = kotlin.math.round(n * 100.0) / 100.0

    private fun istDateKey(offsetDays: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        }
        return sdf.format(Date(VelorixSkewGuard.nowServerMillis() + offsetDays * 86_400_000L))
    }
}
