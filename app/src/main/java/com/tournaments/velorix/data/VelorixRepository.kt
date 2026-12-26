package com.tournaments.velorix.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.tournaments.velorix.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import kotlin.math.min

class VelorixRepository(context: Context) {

    private val databaseId = context.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Please sign in with Google first.")
        return uid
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
                    "state" to "Maharashtra",
                    "ageVerified" to true,
                    "legalConsentAccepted" to true,
                    "coolingOffUntil" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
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
        // Query without server-side orderBy("createdAt") so documents added in Console without createdAt are never silently hidden
        db.collection("tournaments")
            .limit(100)
            .snapshots()
            .transformLatest { snap ->
                val parsed = snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.tournament(doc) }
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

    fun observeMyParticipations(uid: String, tournamentIds: List<String>): Flow<Map<String, TournamentParticipant>> {
        val ids = tournamentIds.distinct().take(100)
        if (ids.isEmpty()) return flowOf(emptyMap())
        val flows = ids.map { tId ->
            db.collection("tournaments").document(tId)
                .collection("participants").document(uid)
                .snapshots()
                .map { snap -> tId to FirestoreSafeParsers.participant(snap) }
        }
        return combine(flows) { entries ->
            buildMap {
                entries.forEach { (tId, participant) ->
                    if (participant != null) put(tId, participant)
                }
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
        val safeChannel = when (channel.uppercase()) {
            "SQUAD", "TACTICAL", "PINNED" -> channel.uppercase()
            else -> "ALL"
        }
        val msgRef = db.collection("tournaments").document(tournamentId)
            .collection("lobby_messages").document()
        return try {
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "username" to profile.username,
                    "inGameName" to profile.inGameName.ifBlank { profile.username },
                    "slotNumber" to slotNumber.coerceAtLeast(0),
                    "channel" to safeChannel,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments/$tournamentId/lobby_messages/${msgRef.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleParticipantCheckIn(tournamentId: String, checkedIn: Boolean): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val partRef = db.collection("tournaments").document(tournamentId)
            .collection("participants").document(uid)
        return try {
            partRef.update(mapOf("checkedIn" to checkedIn)).await()
            Result.success(checkedIn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tournaments/$tournamentId/participants/$uid")
            Result.failure(e)
        }
    }

    suspend fun checkTournamentRoomCredentials(tournamentId: String): Result<Pair<String, String>> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            // Strictly read from Firestore-rule-protected `room_credentials` subcollection
            // so only paid & joined participants and admins can retrieve room credentials.
            val tourneyRef = db.collection("tournaments").document(tournamentId)
            val subCred = tourneyRef.collection("room_credentials").get().await()
                .documents
                .mapNotNull { LiveRoomCredentials.fromSnapshot(tournamentId, it) }
                .maxByOrNull { it.publishedAt }
            if (subCred != null && subCred.roomId.isNotBlank()) {
                Result.success(subCred.roomId to subCred.roomPassword)
            } else {
                Result.success("" to "")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "tournaments/$tournamentId/room_credentials")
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

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        // Query without server-side orderBy("earnings") so manually added docs without earnings are never hidden
        db.collection("leaderboard")
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { doc -> FirestoreSafeParsers.leaderboardEntry(doc) }
                    .sortedByDescending { it.earnings }
            }

    fun observeSystemConfig(): Flow<SystemAppConfig> =
        db.collection("system_config").document("global").snapshots().map { snap ->
            FirestoreSafeParsers.systemConfig(snap)
        }

    suspend fun joinTournament(
        tournament: Tournament,
        profile: UserProfile,
        inGameName: String,
        freeFireId: String,
        preferredSlot: Int? = null
    ): Result<TransactionRecord> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanIgn = inGameName.trim().take(40)
        val cleanGameId = freeFireId.trim().take(32)
        if (cleanIgn.isEmpty()) return Result.failure(IllegalArgumentException("Enter your In-Game Name (IGN)."))
        if (tournament.entryFee > 0.0 && profile.inRestrictedState) {
            return Result.failure(IllegalStateException("Paid contests are restricted in ${profile.state} under state law."))
        }
        if (profile.inCoolingOff) {
            return Result.failure(IllegalStateException("Your Voluntary Cooling-Off period is active."))
        }

        val tourneyRef = db.collection("tournaments").document(tournament.id)
        val participantsCol = tourneyRef.collection("participants")
        val partRef = participantsCol.docSafe(uid)
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        val notifRef = db.collection("notifications").document()

        return try {
            // Pre-read taken slots outside transaction (Firestore client SDK transactions only read DocumentReferences)
            val takenSlots = participantsCol.get().await().documents.mapNotNull { doc ->
                val raw = doc.get("slotNumber")
                when (raw) {
                    is Number -> raw.toInt()
                    is String -> raw.trim().toIntOrNull()
                    else -> null
                }?.takeIf { it >= 1 }
            }.toSet()

            val feeResult = db.runTransaction { txn ->
                val tSnap = txn.get(tourneyRef)
                val uSnap = txn.get(userRef)
                val pSnap = txn.get(partRef)

                if (!tSnap.exists()) throw IllegalStateException("Tournament not found.")
                if (!uSnap.exists()) throw IllegalStateException("Player profile not initialized.")
                if (uSnap.getBoolean("banned") == true) {
                    throw IllegalStateException("Your account is restricted from joining matches.")
                }
                if (uSnap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Joining matches is paused while your account is suspended.")
                }
                if (pSnap.exists()) {
                    throw IllegalStateException("You have already joined this tournament.")
                }

                val status = (tSnap.getString("status") ?: "UPCOMING").uppercase()
                if (status != "UPCOMING") {
                    throw IllegalStateException("Registration for this lobby is closed.")
                }

                val maxSlots = ((tSnap.get("maxSlots") as? Number)?.toInt() ?: tournament.maxSlots).coerceAtLeast(2)
                val currentFilled = ((tSnap.get("filledSlots") as? Number)?.toInt() ?: takenSlots.size).coerceAtLeast(0)
                if (currentFilled >= maxSlots) {
                    throw IllegalStateException("Lobby is full.")
                }

                val chosenSlot = if (preferredSlot != null && preferredSlot in 1..maxSlots && preferredSlot !in takenSlots) {
                    preferredSlot
                } else {
                    (1..maxSlots).firstOrNull { it !in takenSlots }
                        ?: throw IllegalStateException("No open slots remain.")
                }

                val entryFee = round2((tSnap.get("entryFee") as? Number)?.toDouble() ?: tournament.entryFee)
                val bal = round2((uSnap.get("balance") as? Number)?.toDouble() ?: 0.0)
                val winBal = round2((uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0)
                val bonusBal = round2((uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0)
                val matchesPlayed = ((uSnap.get("matchesPlayed") as? Number)?.toInt() ?: 0)

                val maxBonusUse = round2(entryFee * 0.20)
                val bonusUsed = round2(min(bonusBal, maxBonusUse))
                var remaining = round2(entryFee - bonusUsed)
                val depositUsed = round2(min(bal, remaining))
                remaining = round2(remaining - depositUsed)
                val winningUsed = round2(min(winBal, remaining))
                remaining = round2(remaining - winningUsed)

                if (remaining > 0.009) {
                    throw IllegalStateException("Insufficient VT balance. Add funds in Wallet to join.")
                }

                val nextFilled = currentFilled + 1
                val title = (tSnap.getString("title") ?: tournament.title).take(100)
                val username = (uSnap.getString("username") ?: cleanIgn).take(60)

                txn.update(
                    tourneyRef,
                    mapOf(
                        "filledSlots" to nextFilled,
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
                        "checkedIn" to false,
                        "verified" to false,
                        "paid" to true,
                        "paymentStatus" to if (entryFee > 0.0) "PAID" else "FREE",
                        "resultFinalized" to false,
                        "feePaid" to entryFee,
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
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (entryFee > 0.0) {
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "ENTRY_FEE",
                            "amount" to entryFee,
                            "status" to "COMPLETED",
                            "title" to "Entry: $title".take(140),
                            "referenceId" to tournament.id,
                            "utrNumber" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "isBroadcast" to false,
                        "type" to "MATCH_JOINED",
                        "title" to "Slot #$chosenSlot Confirmed",
                        "body" to "You're locked into $title. Room ID & Password unlock exclusively for joined & paid players before start.",
                        "actionRoute" to "TOURNAMENT:${tournament.id}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                entryFee
            }.await()

            Result.success(
                TransactionRecord(
                    id = if (feeResult > 0.0) txRef.id else "FREE-${tournament.id}",
                    userId = uid,
                    type = "ENTRY_FEE",
                    amount = feeResult,
                    status = "COMPLETED",
                    title = if (feeResult > 0.0) "Entry: ${tournament.title.take(100)}" else "Free Entry: ${tournament.title.take(100)}",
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

    suspend fun leaveTournament(tournamentId: String): Result<Double> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = tournamentId.trim()
        val tourneyRef = db.collection("tournaments").document(cleanId)
        val partRef = tourneyRef.collection("participants").document(uid)
        return try {
            val refunded = db.runTransaction { txn ->
                val tSnap = txn.get(tourneyRef)
                val pSnap = txn.get(partRef)
                if (!tSnap.exists() || !pSnap.exists()) throw IllegalStateException("Enrollment record not found.")
                val status = (tSnap.getString("status") ?: "UPCOMING").uppercase()
                if (status != "UPCOMING") throw IllegalStateException("Cannot leave a locked or completed match.")
                val feePaid = round2((pSnap.get("feePaid") as? Number)?.toDouble() ?: 0.0)
                if (feePaid > 0.0) {
                    throw IllegalStateException("Contact Support to request a refund for a paid entry slot.")
                }
                val filled = ((tSnap.get("filledSlots") as? Number)?.toInt() ?: 1).coerceAtLeast(1)
                txn.delete(partRef)
                txn.update(
                    tourneyRef,
                    mapOf(
                        "filledSlots" to (filled - 1).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                0.0
            }.await()
            Result.success(refunded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/$cleanId/participants/$uid")
            Result.failure(e)
        }
    }

    suspend fun createDepositOrder(baseAmount: Double, config: SystemAppConfig): Result<DepositOrder> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (baseAmount < 10.0 || baseAmount > 50000.0) {
            return Result.failure(IllegalArgumentException("Deposit must be between 10 VT and 50,000 VT."))
        }
        val orderRef = db.collection("deposit_orders").document()
        val exactAmount = VelorixUtils.generateUniqueExactAmount(baseAmount)
        val orderCode = VelorixUtils.generateOrderCode()
        val upiId = config.upiId.ifBlank { DEFAULT_UPI_ID }
        return try {
            orderRef.set(
                mapOf(
                    "userId" to uid,
                    "orderCode" to orderCode,
                    "baseAmount" to baseAmount,
                    "exactAmount" to exactAmount,
                    "upiId" to upiId,
                    "status" to "PENDING",
                    "utrNumber" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                DepositOrder(
                    id = orderRef.id,
                    userId = uid,
                    orderCode = orderCode,
                    baseAmount = baseAmount,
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
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanUtr = utrNumber.trim()
        if (!cleanUtr.matches(Regex("^[0-9]{12}$"))) {
            return Result.failure(IllegalArgumentException("UTR must be an exact 12-digit number."))
        }
        val path = "deposit_orders/$orderId"
        return try {
            db.collection("deposit_orders").document(orderId).update(
                mapOf(
                    "utrNumber" to cleanUtr,
                    "status" to "UTR_SUBMITTED",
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

    suspend fun cancelDepositOrder(orderId: String): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "deposit_orders/$orderId"
        return try {
            db.collection("deposit_orders").document(orderId).update(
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
        val path = "deposit_orders/$orderId"
        return try {
            val snap = db.collection("deposit_orders").document(orderId).get().await()
            val status = snap.getString("status") ?: "PENDING"
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(amount: Double, upiId: String): Result<TransactionRecord> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanUpi = upiId.trim().take(80)
        val cleanAmt = round2(amount)
        if (cleanAmt < 50.0 || cleanAmt > 10000.0) {
            return Result.failure(IllegalArgumentException("Withdrawals must be between 50 VT and 10,000 VT."))
        }
        if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)."))
        }

        val userRef = db.collection("users").document(uid)
        val reqRef = db.collection("withdrawal_requests").document()
        val txRef = db.collection("transactions").document()
        return try {
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                if (!uSnap.exists()) throw IllegalStateException("Profile not found.")
                if (uSnap.getBoolean("banned") == true) {
                    throw IllegalStateException("Your account is restricted from withdrawing.")
                }
                if (uSnap.getBoolean("suspended") == true) {
                    throw IllegalStateException("Withdrawals are paused while your account is suspended.")
                }
                val winBal = round2((uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0)
                if (winBal < cleanAmt) {
                    throw IllegalStateException("Insufficient Winnings Balance (${VelorixUtils.formatVt(winBal)} available).")
                }
                txn.update(
                    userRef,
                    mapOf(
                        "winningBalance" to round2(winBal - cleanAmt),
                        "upiId" to cleanUpi,
                        "lastWithdrawalRequestId" to reqRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to cleanAmt,
                        "upiId" to cleanUpi,
                        "status" to "PENDING",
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
                        "title" to "UPI Payout to $cleanUpi",
                        "referenceId" to reqRef.id,
                        "utrNumber" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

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
        if (profile.lastLoginClaimDate == today) {
            return Result.failure(IllegalStateException("Today's check-in reward is already claimed."))
        }

        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            val reward = db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                if (!uSnap.exists()) throw IllegalStateException("Player profile not initialized.")
                val lastClaim = (uSnap.getString("lastLoginClaimDate") ?: "").trim()
                if (lastClaim == today) {
                    throw IllegalStateException("Today's check-in reward is already claimed.")
                }
                val prevStreak = (uSnap.get("loginStreak") as? Number)?.toInt() ?: 0
                val nextStreak = if (lastClaim == yesterday) (prevStreak + 1).coerceAtMost(365) else 1
                val currTokens = (uSnap.get("tokens") as? Number)?.toInt() ?: 0
                val bonusTokens = 10

                txn.update(
                    userRef,
                    mapOf(
                        "tokens" to currTokens + bonusTokens,
                        "loginStreak" to nextStreak,
                        "lastLoginClaimDate" to today,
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
                val currTokens = (uSnap.get("tokens") as? Number)?.toInt() ?: 0
                if (currTokens < tokensToConvert) {
                    throw IllegalStateException("Not enough tokens ($currTokens available).")
                }
                val currBonus = round2((uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0)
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
        state: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = username.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Username cannot be blank."))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanName,
                    "inGameName" to inGameName.trim().take(40),
                    "freeFireId" to freeFireId.trim().take(32),
                    "upiId" to upiId.trim().take(80),
                    "bio" to bio.trim().take(200),
                    "state" to state.trim().take(60),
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

    suspend fun activateCoolingOff(hours: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val until = System.currentTimeMillis() + (hours * 3_600_000L)
        return try {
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

    suspend fun createSupportTicket(category: String, subject: String, message: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanSubject = subject.trim().take(120)
        val cleanMessage = message.trim().take(1500)
        if (cleanSubject.isBlank() || cleanMessage.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both subject and description."))
        }
        val ticketCode = VelorixUtils.generateTicketCode()
        val ref = db.collection("support_tickets").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "ticketCode" to ticketCode,
                    "category" to category,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ticketCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets/${ref.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val privateDocs = runCatching { userRef.collection("private").get().await().documents }.getOrDefault(emptyList())
            val batch = db.batch()
            privateDocs.forEach { batch.delete(it.reference) }
            batch.delete(userRef)
            batch.commit().await()
            runCatching { user.delete().await() }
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
        val cleanState = state.trim().take(60).ifBlank { "Maharashtra" }
        return try {
            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "username" to cleanName,
                    "inGameName" to cleanIgn,
                    "freeFireId" to cleanUid,
                    "state" to cleanState,
                    "ageVerified" to true,
                    "legalConsentAccepted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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

    private fun com.google.firebase.firestore.CollectionReference.docSafe(id: String) = document(id)

    private fun round2(n: Double): Double = kotlin.math.round(n * 100.0) / 100.0

    private fun istDateKey(offsetDays: Int): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        }
        return sdf.format(java.util.Date(VelorixSkewGuard.nowServerMillis() + offsetDays * 86_400_000L))
    }
}
