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
            val tourneyRef = db.collection("tournaments").document(tournamentId)
            val subCred = runCatching {
                tourneyRef.collection("room_credentials").get().await()
                    .documents
                    .mapNotNull { LiveRoomCredentials.fromSnapshot(tournamentId, it) }
                    .maxByOrNull { it.publishedAt }
            }.getOrNull()
            if (subCred != null && subCred.roomId.isNotBlank()) {
                return Result.success(subCred.roomId to subCred.roomPassword)
            }
            val snap = tourneyRef.get().await()
            val rId = snap.getString("roomId").orEmpty()
            val rPass = snap.getString("roomPassword").orEmpty()
            Result.success(rId to rPass)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "tournaments/$tournamentId")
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
        if (profile.inRestrictedState) {
            return Result.failure(IllegalStateException("Paid contests are restricted in ${profile.state} under state law."))
        }
        if (profile.inCoolingOff) {
            return Result.failure(IllegalStateException("Your Voluntary Cooling-Off period is active."))
        }

        val tourneyRef = db.collection("tournaments").document(tournament.id)
        val partRef = tourneyRef.collection("participants").document(uid)
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()

        return try {
            val existingSnap = tourneyRef.collection("participants").get().await()
            val takenSlots = existingSnap.documents.mapNotNull {
                (it.get("slotNumber") as? Number)?.toInt()
            }.toSet()

            var createdTx: TransactionRecord? = null
            db.runTransaction { txn ->
                val tSnap = txn.get(tourneyRef)
                val uSnap = txn.get(userRef)
                val pSnap = txn.get(partRef)

                if (!tSnap.exists()) throw IllegalStateException("Tournament not found.")
                if (uSnap.getBoolean("banned") == true) throw IllegalStateException("Your account is restricted from joining matches.")
                if (uSnap.getBoolean("suspended") == true) throw IllegalStateException("Joining matches is locked while your account is suspended.")
                if (pSnap.exists()) throw IllegalStateException("You have already joined this tournament.")

                val maxSlots = (tSnap.get("maxSlots") as? Number)?.toInt() ?: 48
                val filledSlots = (tSnap.get("filledSlots") as? Number)?.toInt() ?: 0
                if (filledSlots >= maxSlots) throw IllegalStateException("Lobby is full.")

                val fee = (tSnap.get("entryFee") as? Number)?.toDouble() ?: 0.0
                val bal = (uSnap.get("balance") as? Number)?.toDouble() ?: 0.0
                val winBal = (uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0
                val bonusBal = (uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0
                val matchesPlayed = (uSnap.get("matchesPlayed") as? Number)?.toInt() ?: 0

                // Bonus balance covers up to 20% of tournament entry fee (verified policy)
                val maxBonusUse = fee * 0.20
                val bonusUsed = min(bonusBal, maxBonusUse)
                var remaining = fee - bonusUsed
                val depositUsed = min(bal, remaining)
                remaining -= depositUsed
                val winningUsed = min(winBal, remaining)
                remaining -= winningUsed

                if (remaining > 0.009) {
                    throw IllegalStateException("Insufficient VT balance. Add funds in Wallet to join.")
                }

                val nextFilledCount = filledSlots + 1
                val chosenSlot = when {
                    preferredSlot != null && preferredSlot in 1..maxSlots && preferredSlot !in takenSlots -> preferredSlot
                    else -> (1..maxSlots).firstOrNull { it !in takenSlots } ?: nextFilledCount.coerceAtMost(maxSlots)
                }

                txn.update(
                    tourneyRef,
                    mapOf("filledSlots" to nextFilledCount, "updatedAt" to FieldValue.serverTimestamp())
                )
                txn.set(
                    partRef,
                    mapOf(
                        "userId" to uid,
                        "username" to profile.username,
                        "inGameName" to cleanIgn,
                        "freeFireId" to cleanGameId,
                        "slotNumber" to chosenSlot,
                        "kills" to 0,
                        "rank" to 0,
                        "prizeWon" to 0.0,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.update(
                    userRef,
                    mapOf(
                        "balance" to (bal - depositUsed).coerceAtLeast(0.0),
                        "winningBalance" to (winBal - winningUsed).coerceAtLeast(0.0),
                        "bonusBalance" to (bonusBal - bonusUsed).coerceAtLeast(0.0),
                        "matchesPlayed" to (matchesPlayed + 1),
                        "inGameName" to cleanIgn,
                        "freeFireId" to cleanGameId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (fee > 0.0) {
                    val txTitle = "Entry: ${tournament.title.take(100)}"
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "ENTRY_FEE",
                            "amount" to fee,
                            "status" to "COMPLETED",
                            "title" to txTitle,
                            "referenceId" to tournament.id,
                            "utrNumber" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    createdTx = TransactionRecord(
                        id = txRef.id,
                        userId = uid,
                        type = "ENTRY_FEE",
                        amount = fee,
                        status = "COMPLETED",
                        title = txTitle,
                        referenceId = tournament.id
                    )
                }
            }.await()
            Result.success(
                createdTx ?: TransactionRecord(
                    id = "FREE-${tournament.id}",
                    userId = uid,
                    type = "ENTRY_FEE",
                    amount = 0.0,
                    status = "COMPLETED",
                    title = "Free Entry: ${tournament.title}",
                    referenceId = tournament.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}")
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
        val cleanUpi = upiId.trim()
        if (amount < 50.0 || amount > 10000.0) {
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
                if (uSnap.getBoolean("banned") == true) throw IllegalStateException("Your account is restricted from withdrawing.")
                if (uSnap.getBoolean("suspended") == true) throw IllegalStateException("Withdrawals are locked while your account is suspended.")
                val winBal = (uSnap.get("winningBalance") as? Number)?.toDouble() ?: 0.0
                if (winBal < amount) {
                    throw IllegalStateException("Insufficient Winnings Balance (${VelorixUtils.formatVt(winBal)} available).")
                }
                txn.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (winBal - amount),
                        "upiId" to cleanUpi,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to amount,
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
                        "amount" to amount,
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
                    amount = amount,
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
        val today = VelorixUtils.todayDateKey()
        if (profile.lastLoginClaimDate == today) {
            return Result.failure(IllegalStateException("Today's Genesis streak reward is already claimed!"))
        }
        val nextStreak = (profile.loginStreak + 1).coerceAtMost(365)
        val rewardTokens = 10
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                val currTokens = (uSnap.get("tokens") as? Number)?.toInt() ?: 0
                txn.update(
                    userRef,
                    mapOf(
                        "tokens" to (currTokens + rewardTokens),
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
                        "amount" to rewardTokens.toDouble(),
                        "status" to "COMPLETED",
                        "title" to "Daily Check-In Bonus (+$rewardTokens Tokens | Streak: $nextStreak Days)",
                        "referenceId" to today,
                        "utrNumber" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(rewardTokens)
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
        val bonusCredit = tokensToConvert / 10.0
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                val currTokens = (uSnap.get("tokens") as? Number)?.toInt() ?: 0
                val currBonus = (uSnap.get("bonusBalance") as? Number)?.toDouble() ?: 0.0
                if (currTokens < tokensToConvert) {
                    throw IllegalStateException("Not enough Combat Tokens.")
                }
                txn.update(
                    userRef,
                    mapOf(
                        "tokens" to (currTokens - tokensToConvert),
                        "bonusBalance" to (currBonus + bonusCredit),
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
                        "title" to "Converted $tokensToConvert Tokens -> ${"%.1f".format(bonusCredit)} VT (Rate: 10 Tokens = 1 VT)",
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
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).delete().await()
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
        val userRef = db.collection("users").document(uid)
        val txRef = db.collection("transactions").document()
        return try {
            var grantedTokens = 0
            db.runTransaction { txn ->
                val uSnap = txn.get(userRef)
                val currTokens = (uSnap.get("tokens") as? Number)?.toInt() ?: 0
                val currStreak = (uSnap.get("loginStreak") as? Number)?.toInt() ?: 0
                val award = if (claimWelcomeBonus && currTokens == 0 && currStreak == 0) 10 else 0
                grantedTokens = award
                txn.update(
                    userRef,
                    mapOf(
                        "username" to cleanName,
                        "inGameName" to cleanIgn,
                        "freeFireId" to cleanUid,
                        "state" to cleanState,
                        "ageVerified" to true,
                        "legalConsentAccepted" to true,
                        "tokens" to (currTokens + award),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (award > 0) {
                    txn.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "DAILY_REWARD",
                            "amount" to award.toDouble(),
                            "status" to "COMPLETED",
                            "title" to "Welcome Bonus (+$award Combat Tokens)",
                            "referenceId" to "ONBOARD-$uid",
                            "utrNumber" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(grantedTokens)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }
}
