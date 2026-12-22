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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
            if (!snap.exists()) null
            else runCatching {
                snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = snap.id)
            }.getOrNull()
        }

    fun observeTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap ->
                val parsed = snap.documents.mapNotNull { doc ->
                    runCatching {
                        val base = doc.toObject(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?: return@runCatching null
                        val artworkUrl = TournamentArtworkResolver.extractFromSnapshot(doc, base.bannerUrl)
                        base.copy(id = doc.id, bannerUrl = artworkUrl)
                    }.getOrNull()
                }
                TournamentArtworkResolver.enrichWithRtdbArtwork(parsed)
            }

    fun observeParticipants(tournamentId: String): Flow<List<TournamentParticipant>> =
        db.collection("tournaments").document(tournamentId)
            .collection("participants")
            .orderBy("slotNumber", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(TournamentParticipant::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
            }

    suspend fun fetchTournamentParticipantsOnce(tournamentId: String): Result<List<TournamentParticipant>> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanId = tournamentId.trim()
        if (cleanId.isEmpty()) return Result.success(emptyList())
        return try {
            val snap = db.collection("tournaments").document(cleanId)
                .collection("participants")
                .orderBy("slotNumber", Query.Direction.ASCENDING)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(TournamentParticipant::class.java, ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.getOrNull()
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tournaments/$cleanId/participants")
            Result.failure(e)
        }
    }

    fun observeMyParticipations(uid: String, tournamentIds: List<String>): Flow<Map<String, TournamentParticipant>> {
        val ids = tournamentIds.distinct().take(30)
        if (ids.isEmpty()) return flowOf(emptyMap())
        val flows = ids.map { tId ->
            db.collection("tournaments").document(tId)
                .collection("participants").document(uid)
                .snapshots()
                .map { snap ->
                    tId to if (snap.exists()) {
                        runCatching {
                            snap.toObject(TournamentParticipant::class.java, ServerTimestampBehavior.ESTIMATE)
                                ?.copy(id = snap.id)
                        }.getOrNull()
                    } else null
                }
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
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(LobbyChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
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
            // so only joined participants and admins can retrieve room credentials.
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
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(TransactionRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeDepositOrders(uid: String): Flow<List<DepositOrder>> =
        db.collection("deposit_orders")
            .whereEqualTo("userId", uid)
            .limit(25)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(DepositOrder::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> {
        val personalFlow = db.collection("notifications")
            .whereEqualTo("userId", uid)
            .limit(20)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
            }
        val broadcastFlow = db.collection("notifications")
            .whereEqualTo("isBroadcast", true)
            .limit(20)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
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
            .limit(25)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(WithdrawalRequest::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeSupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", uid)
            .limit(25)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeBanners(): Flow<List<BannerItem>> =
        db.collection("banners")
            .limit(15)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(BannerItem::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }.filter { it.active }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy("earnings", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(LeaderboardEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.getOrNull()
                }
            }

    fun observeSystemConfig(): Flow<SystemAppConfig> =
        db.collection("system_config").document("global").snapshots().map { snap ->
            if (!snap.exists()) SystemAppConfig()
            else runCatching {
                snap.toObject(SystemAppConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = snap.id)
            }.getOrNull() ?: SystemAppConfig()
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

        val payload = JSONObject().apply {
            put("tournamentId", tournament.id)
            put("inGameName", cleanIgn)
            put("freeFireId", cleanGameId)
            if (preferredSlot != null && preferredSlot > 0) {
                put("preferredSlot", preferredSlot)
            }
        }
        return VelorixCloudApi.callFunction("joinTournamentSecure", payload).map { res ->
            val fee = res.optDouble("entryFee", tournament.entryFee)
            val txId = res.optString("transactionId").ifBlank { "FREE-${tournament.id}" }
            TransactionRecord(
                id = txId,
                userId = uid,
                type = "ENTRY_FEE",
                amount = fee,
                status = "COMPLETED",
                title = if (fee > 0.0) "Entry: ${tournament.title.take(100)}" else "Free Entry: ${tournament.title.take(100)}",
                referenceId = tournament.id
            )
        }
    }

    suspend fun leaveTournament(tournamentId: String): Result<Double> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val payload = JSONObject().put("tournamentId", tournamentId.trim())
        return VelorixCloudApi.callFunction("leaveTournamentSecure", payload)
            .map { res -> res.optDouble("refunded", 0.0) }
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
        if (amount < 50.0 || amount > 10000.0) {
            return Result.failure(IllegalArgumentException("Withdrawals must be between 50 VT and 10,000 VT."))
        }
        if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@upi)."))
        }
        val payload = JSONObject()
            .put("amount", amount)
            .put("upiId", cleanUpi)
        return VelorixCloudApi.callFunction("requestWithdrawalSecure", payload).map { res ->
            TransactionRecord(
                id = res.optString("transactionId").ifBlank { "WD-${System.currentTimeMillis()}" },
                userId = uid,
                type = "WITHDRAWAL",
                amount = res.optDouble("amount", amount),
                status = "PENDING",
                title = "UPI Payout to ${res.optString("upiId").ifBlank { cleanUpi }}",
                referenceId = res.optString("requestId")
            )
        }
    }

    suspend fun claimDailyLoginStreak(profile: UserProfile): Result<Int> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val today = VelorixUtils.todayDateKey()
        if (profile.lastLoginClaimDate == today) {
            return Result.failure(IllegalStateException("Today's check-in reward is already claimed."))
        }
        return VelorixCloudApi.callFunction("claimDailyCheckInSecure")
            .map { res -> res.optInt("rewardTokens", 10) }
    }

    suspend fun convertCombatTokens(tokensToConvert: Int): Result<Double> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (tokensToConvert < 10 || tokensToConvert % 10 != 0) {
            return Result.failure(IllegalArgumentException("Convert in multiples of 10 Tokens (10 Tokens = 1 VT Bonus)."))
        }
        val payload = JSONObject().put("tokens", tokensToConvert)
        return VelorixCloudApi.callFunction("convertTokensSecure", payload)
            .map { res -> res.optDouble("bonusCredit", tokensToConvert / 10.0) }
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
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return VelorixCloudApi.callFunction("deleteUserAccountSecure").map {
            runCatching { Firebase.auth.signOut() }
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
            db.collection("users").document(uid).update(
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
                VelorixCloudApi.callFunction("claimDailyCheckInSecure")
                    .getOrNull()
                    ?.optInt("rewardTokens", 0)
                    ?: 0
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
}
