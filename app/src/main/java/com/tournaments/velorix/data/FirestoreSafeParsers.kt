package com.tournaments.velorix.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import java.time.Instant
import java.util.Date

private const val PARSER_TAG = "FirestoreSafeParsers"

/**
 * Defensive Firestore DocumentSnapshot parsers so every document present in the database
 * renders cleanly in the app even when created manually in Firebase Console with missing
 * optional fields, snake_case aliases, ISO strings, or stringified numbers/booleans.
 */
object FirestoreSafeParsers {

    private fun str(snap: DocumentSnapshot, vararg keys: String, default: String = ""): String {
        for (k in keys) {
            val raw = snap.get(k) ?: continue
            val s = raw.toString().trim()
            if (s.isNotEmpty()) return s
        }
        return default
    }

    private fun hasNumeric(snap: DocumentSnapshot, vararg keys: String): Boolean {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Number -> if (raw.toDouble().isFinite()) return true
                is String -> raw.trim().replace(",", "").toDoubleOrNull()?.let {
                    if (it.isFinite()) return true
                }
            }
        }
        return false
    }

    private fun dbl(snap: DocumentSnapshot, vararg keys: String, default: Double = 0.0): Double {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Number -> return VelorixSkewGuard.safeNonNegative(raw.toDouble(), default)
                is String -> raw.trim().replace(",", "").toDoubleOrNull()?.let {
                    return VelorixSkewGuard.safeNonNegative(it, default)
                }
            }
        }
        return default
    }

    private fun intVal(snap: DocumentSnapshot, vararg keys: String, default: Int = 0): Int {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Number -> return raw.toInt()
                is String -> raw.trim().toIntOrNull()?.let { return it }
                    ?: raw.trim().toDoubleOrNull()?.toInt()?.let { return it }
            }
        }
        return default
    }

    private fun intList(snap: DocumentSnapshot, vararg keys: String): List<Int> {
        for (k in keys) {
            val raw = snap.get(k) as? List<*> ?: continue
            val cleaned = raw.mapNotNull { entry ->
                when (entry) {
                    is Number -> entry.toInt()
                    is String -> entry.trim().toIntOrNull()
                    else -> null
                }?.takeIf { it >= 1 }
            }.distinct().sorted()
            return cleaned
        }
        return emptyList()
    }

    private fun longVal(snap: DocumentSnapshot, vararg keys: String, default: Long = 0L): Long {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Number -> return raw.toLong()
                is Timestamp -> return raw.toDate().time
                is String -> {
                    val trimmed = raw.trim()
                    trimmed.toLongOrNull()?.let { return it }
                    runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()?.let { return it }
                }
            }
        }
        return default
    }

    private fun boolVal(snap: DocumentSnapshot, vararg keys: String, default: Boolean = false): Boolean {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Boolean -> return raw
                is Number -> return raw.toInt() != 0
                is String -> when (raw.trim().lowercase()) {
                    "true", "1", "yes" -> return true
                    "false", "0", "no" -> return false
                }
            }
        }
        return default
    }

    private fun ts(snap: DocumentSnapshot, vararg keys: String): Timestamp? {
        for (k in keys) {
            when (val raw = snap.get(k, ServerTimestampBehavior.ESTIMATE)) {
                is Timestamp -> return raw
                is Number -> return Timestamp(Date(raw.toLong()))
                is String -> runCatching { Timestamp(Date.from(Instant.parse(raw.trim()))) }.getOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun confirmedTs(snap: DocumentSnapshot, key: String): Timestamp? {
        return when (val raw = snap.get(key)) {
            is Timestamp -> raw
            is Number -> Timestamp(Date(raw.toLong()))
            is String -> runCatching { Timestamp(Date.from(Instant.parse(raw.trim()))) }.getOrNull()
            else -> null
        }
    }

    private fun strList(snap: DocumentSnapshot, vararg keys: String, default: List<String> = emptyList()): List<String> {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is List<*> -> {
                    val cleaned = raw.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                    if (cleaned.isNotEmpty()) return cleaned
                }
                is String -> {
                    val cleaned = raw.split(',').map { it.trim() }.filter(String::isNotEmpty)
                    if (cleaned.isNotEmpty()) return cleaned
                }
            }
        }
        return default
    }

    private fun parseTeammates(snap: DocumentSnapshot): List<TeamMember> {
        val raw = snap.get("teammates") as? List<*> ?: return emptyList()
        return raw.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val ign = (map["ign"] ?: map["inGameName"] ?: map["name"] ?: "").toString().trim().take(40)
            val gameUid = (map["gameUid"] ?: map["freeFireId"] ?: map["uid"] ?: "").toString().trim().take(32)
            if (ign.isEmpty() && gameUid.isEmpty()) null else TeamMember(ign = ign, gameUid = gameUid)
        }.take(4)
    }

    private fun sampleConfirmedServerTime(snap: DocumentSnapshot, vararg keys: String) {
        if (snap.metadata.hasPendingWrites() || snap.metadata.isFromCache) return
        for (k in keys) {
            val raw = snap.get(k)
            if (raw is Timestamp) {
                VelorixSkewGuard.observeFreshServerTimestamp(raw)
                return
            }
        }
    }

    private fun normalizeTournamentStatus(raw: String): String = when (raw.trim().uppercase()) {
        "DRAFT" -> "DRAFT"
        "DONE", "FINISHED", "SETTLED", "COMPLETED" -> "COMPLETED"
        "VERIFY", "VERIFYING", "VERIFICATION" -> "VERIFICATION"
        "LIVE", "LIVE_SCRIM", "RUNNING", "IN_PROGRESS" -> "LIVE_SCRIM"
        "LOCKED", "LOBBY_LOCKED" -> "LOBBY_LOCKED"
        "CANCEL", "CANCELED", "CANCELLED" -> "CANCELLED"
        else -> "UPCOMING"
    }

    private fun normalizeSpecialTag(raw: String): String = when (raw.trim().uppercase()) {
        "FREE_MATCH", "FREE" -> "FREE_MATCH"
        "MEGA_MATCH", "MEGA" -> "MEGA_MATCH"
        "SPECIAL_MATCH", "SPECIAL" -> "SPECIAL_MATCH"
        else -> "STANDARD"
    }

    private fun normalizeTransactionType(raw: String): String = when (raw.trim().uppercase()) {
        "PRIZE", "WINNINGS", "WINNING", "MATCH_PRIZE", "PRIZE_POOL" -> "PRIZE"
        "REFERRAL", "REFERRAL_BONUS", "REFERRAL_COMMISSION" -> "REFERRAL_BONUS"
        "DEPOSIT", "TOPUP", "ADD_CASH" -> "DEPOSIT"
        "WITHDRAWAL", "WITHDRAW", "PAYOUT" -> "WITHDRAWAL"
        "ENTRY_FEE", "ENTRY", "JOIN_FEE" -> "ENTRY_FEE"
        "REFUND", "MATCH_REFUND" -> "REFUND"
        "DAILY_REWARD", "CHECK_IN", "DAILY_CHECKIN" -> "DAILY_REWARD"
        "TOKEN_CONVERSION", "TOKEN_CONVERT" -> "TOKEN_CONVERSION"
        else -> raw.trim().uppercase().ifBlank { "ENTRY_FEE" }
    }

    private fun normalizeTransactionStatus(raw: String): String = when (raw.trim().uppercase()) {
        "APPROVED", "COMPLETED", "COMPLETE", "SUCCESS", "CREDITED", "PAID", "SETTLED" -> "COMPLETED"
        "PENDING", "PROCESSING", "UTR_SUBMITTED" -> "PENDING"
        "FAILED", "FAIL" -> "FAILED"
        "REJECTED", "DECLINED", "CANCELLED", "CANCELED" -> "REJECTED"
        else -> raw.trim().uppercase().ifBlank { "COMPLETED" }
    }

    private fun normalizeDepositStatus(raw: String): String = when (raw.trim().uppercase()) {
        "APPROVED", "CREDITED", "COMPLETED", "SUCCESS" -> "COMPLETED"
        "CANCELED", "CANCELLED" -> "CANCELLED"
        "REJECTED", "DECLINED" -> "REJECTED"
        "UTR_SUBMITTED" -> "UTR_SUBMITTED"
        "EXPIRED" -> "EXPIRED"
        else -> raw.trim().uppercase().ifBlank { "PENDING" }
    }

    private fun normalizeWithdrawalStatus(raw: String): String = when (raw.trim().uppercase()) {
        "APPROVED", "COMPLETED", "PAID", "SETTLED" -> "PAID"
        "REJECTED", "DECLINED", "FAILED" -> "REJECTED"
        else -> raw.trim().uppercase().ifBlank { "PENDING" }
    }

    private fun normalizeTicketStatus(raw: String): String = when (raw.trim().uppercase()) {
        "IN_REVIEW", "IN REVIEW", "IN-REVIEW", "REVIEWING" -> "IN_REVIEW"
        "RESOLVED", "CLOSED", "COMPLETED" -> "RESOLVED"
        "OPEN", "NEW" -> "OPEN"
        else -> raw.trim().uppercase().ifBlank { "OPEN" }
    }

    private fun normalizeNotificationType(raw: String): String = when (raw.trim().uppercase()) {
        "RESULT", "MATCH_RESULT", "VICTORY", "WINNER" -> "MATCH_RESULT"
        "ROOM", "ROOM_LIVE", "ROOM_REVEAL" -> "ROOM_REVEAL"
        else -> raw.trim().uppercase().ifBlank { "ANNOUNCEMENT" }
    }

    private fun extractSlabPrize(snap: DocumentSnapshot, targetRank: Int): Double {
        val raw = snap.get("prizeSlabs") as? List<*> ?: return 0.0
        for (entry in raw) {
            val map = entry as? Map<*, *> ?: continue
            val rank = when (val r = map["rank"] ?: map["position"]) {
                is Number -> r.toInt()
                is String -> r.trim().toIntOrNull()
                else -> null
            }
            val amount = when (val a = map["amount"] ?: map["prize"] ?: map["value"]) {
                is Number -> a.toDouble()
                is String -> a.trim().replace(",", "").toDoubleOrNull()
                else -> null
            }
            if (rank == targetRank && amount != null) {
                return VelorixSkewGuard.safeNonNegative(amount)
            }
            val label = (map["label"] ?: map["range"] ?: "").toString().trim()
            if (targetRank == 4 && (label.contains("4-10") || label.contains("4–10")) && amount != null) {
                return VelorixSkewGuard.safeNonNegative(amount)
            }
        }
        return 0.0
    }

    fun userProfile(snap: DocumentSnapshot): UserProfile? = runCatching {
        if (!snap.exists()) return null
        sampleConfirmedServerTime(snap, "updatedAt", "createdAt")
        val statusUpper = str(snap, "status").uppercase()
        val suspendedUntil = longVal(snap, "suspendedUntil")
        val isHwidBanned = boolVal(snap, "hwidBanned")
        val isBanned = boolVal(snap, "banned") || statusUpper == "BANNED" || isHwidBanned
        val isSuspended = !isBanned && (
            boolVal(snap, "suspended") ||
                statusUpper == "SUSPENDED" ||
                (suspendedUntil > 0L && suspendedUntil > VelorixSkewGuard.nowServerMillis())
            )
        val parsedBanReason = str(snap, "banReason", "suspendReason")
        val parsedSuspendReason = str(snap, "suspendReason", "banReason")

        // Critical double-count fix: Web Admin `walletBalance` includes `winningBalance`.
        // Prefer explicit deposit/playable/balance buckets; if only `walletBalance` exists, subtract winnings.
        val winningBal = dbl(snap, "winningBalance", "winnings")
        val depositBal = if (hasNumeric(snap, "depositBalance", "playableBalance", "balance")) {
            dbl(snap, "depositBalance", "playableBalance", "balance")
        } else {
            (dbl(snap, "walletBalance") - winningBal).coerceAtLeast(0.0)
        }

        UserProfile(
            id = snap.id,
            username = str(snap, "username", "fullName", "name", default = "Player"),
            email = str(snap, "email"),
            balance = depositBal,
            winningBalance = winningBal,
            bonusBalance = dbl(snap, "bonusBalance", "bonus"),
            tokens = intVal(snap, "tokens", "combatTokens").coerceAtLeast(0),
            loginStreak = intVal(snap, "loginStreak").coerceAtLeast(0),
            lastLoginClaimDate = str(snap, "lastLoginClaimDate"),
            freeFireId = str(snap, "freeFireId", "gameUid", "uid"),
            inGameName = str(snap, "inGameName", "ign"),
            bio = str(snap, "bio"),
            upiId = str(snap, "upiId"),
            referralCode = str(snap, "referralCode"),
            referredBy = str(snap, "referredBy"),
            referralCount = intVal(snap, "referralCount", "activeDownlines").coerceAtLeast(0),
            referralEarnings = dbl(snap, "referralEarnings"),
            matchesPlayed = intVal(snap, "matchesPlayed").coerceAtLeast(0),
            totalKills = intVal(snap, "totalKills", "kills").coerceAtLeast(0),
            totalWins = intVal(snap, "totalWins", "wins").coerceAtLeast(0),
            role = str(snap, "role", default = "PLAYER").uppercase(),
            banned = isBanned,
            banReason = parsedBanReason,
            suspended = isSuspended,
            suspendReason = parsedSuspendReason,
            suspendedUntil = suspendedUntil,
            hwidBanned = isHwidBanned,
            state = str(snap, "state"),
            ageVerified = boolVal(snap, "ageVerified", default = false),
            legalConsentAccepted = boolVal(snap, "legalConsentAccepted", default = false) ||
                longVal(snap, "legalConsentTimestamp") > 0L,
            coolingOffUntil = longVal(snap, "coolingOffUntil"),
            lastProfileUpdateAt = confirmedTs(snap, "lastProfileUpdateAt"),
            lastJoinActionAt = confirmedTs(snap, "lastJoinActionAt"),
            lastJoinTournamentId = str(snap, "lastJoinTournamentId"),
            lastChatAt = confirmedTs(snap, "lastChatAt"),
            lastDepositAt = confirmedTs(snap, "lastDepositAt"),
            lastWithdrawalAt = confirmedTs(snap, "lastWithdrawalAt"),
            lastWithdrawalRequestId = str(snap, "lastWithdrawalRequestId"),
            lastTicketAt = confirmedTs(snap, "lastTicketAt"),
            lastLoginClaimAt = confirmedTs(snap, "lastLoginClaimAt"),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing userProfile/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun tournament(snap: DocumentSnapshot): Tournament? = runCatching {
        if (!snap.exists()) return null
        sampleConfirmedServerTime(snap, "updatedAt", "createdAt")
        val baseBanner = str(snap, "bannerUrl", "banner_url", "imageUrl", "artworkUrl")
        val resolvedBanner = TournamentArtworkResolver.extractFromSnapshot(snap, baseBanner)
        val rawStatus = normalizeTournamentStatus(str(snap, "status", default = "UPCOMING"))
        val maxSlots = intVal(snap, "maxSlots", "max_slots", "totalSlots", default = 48).coerceIn(2, 100)
        val filledSlots = intVal(snap, "filledSlots", "filled_slots", "joinedSlots").coerceIn(0, maxSlots)
        val rank1 = dbl(snap, "rank1Prize", "rank1").let { if (it > 0.0) it else extractSlabPrize(snap, 1) }
        val rank2 = dbl(snap, "rank2Prize", "rank2").let { if (it > 0.0) it else extractSlabPrize(snap, 2) }
        val rank3 = dbl(snap, "rank3Prize", "rank3").let { if (it > 0.0) it else extractSlabPrize(snap, 3) }
        val rank4to10 = dbl(snap, "rank4To10Prize").let { if (it > 0.0) it else extractSlabPrize(snap, 4) }
        Tournament(
            id = snap.id,
            title = str(snap, "title", "name", default = "Velorix Match"),
            game = str(snap, "game", "gameTitle", default = "Free Fire Max"),
            format = str(snap, "format", "mode", default = "Squad"),
            mapType = str(snap, "mapType", "map", default = "Bermuda"),
            perspective = str(snap, "perspective", "division", default = "TPP"),
            entryFee = dbl(snap, "entryFee", "entry_fee", "fee"),
            prizePool = dbl(snap, "prizePool", "prize_pool", "prize"),
            rank1Prize = rank1,
            rank2Prize = rank2,
            rank3Prize = rank3,
            rank4To10Prize = rank4to10,
            killBounty = dbl(snap, "killBounty", "perKill"),
            maxSlots = maxSlots,
            filledSlots = filledSlots,
            takenSlots = intList(snap, "takenSlots"),
            dateTimeStr = str(snap, "dateTimeStr", "schedule", "matchTime"),
            startTimeMillis = longVal(snap, "startTimeMillis", "scheduledAt", "startTime"),
            status = rawStatus,
            specialTag = normalizeSpecialTag(str(snap, "specialTag", "tag", default = "STANDARD")),
            roomPublished = boolVal(snap, "roomPublished", default = false),
            // Security: do NOT populate plaintext room credentials from the public tournament doc;
            // credentials are read strictly from tournaments/{id}/room_credentials/current for paid participants.
            roomId = "",
            roomPassword = "",
            rules = str(snap, "rules", "manualRules", default = "No emulators, no VPN, no teaming. Submit scoreboard within 15 mins."),
            customRuleBadge = str(snap, "customRuleBadge", "tieBreakMode", default = "STANDARD RULES"),
            bannerUrl = resolvedBanner,
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing tournament/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun participant(snap: DocumentSnapshot): TournamentParticipant? = runCatching {
        if (!snap.exists()) return null
        val payStatus = str(snap, "paymentStatus", default = "").uppercase()
        val rawMode = str(snap, "paymentMode", default = "SOLO_SEAT").uppercase()
        val paymentMode = if (rawMode == "FULL_TEAM") "FULL_TEAM" else "SOLO_SEAT"
        val hasExplicitPaid = snap.get("paid") != null
        val isPaid = if (hasExplicitPaid) boolVal(snap, "paid", default = false) else (payStatus == "PAID" || payStatus == "FREE")
        TournamentParticipant(
            id = snap.id,
            userId = str(snap, "userId", default = snap.id),
            username = str(snap, "username", default = "Player"),
            inGameName = str(snap, "inGameName", "ign"),
            freeFireId = str(snap, "freeFireId", "gameUid"),
            slotNumber = intVal(snap, "slotNumber", "slot", default = 1).coerceAtLeast(1),
            kills = intVal(snap, "kills").coerceAtLeast(0),
            rank = intVal(snap, "rank", "position").coerceAtLeast(0),
            prizeWon = dbl(snap, "prizeWon", "prize", "winnings"),
            checkedIn = boolVal(snap, "checkedIn", default = true),
            verified = boolVal(snap, "verified"),
            noShow = boolVal(snap, "noShow", default = false),
            teamName = str(snap, "teamName"),
            paymentMode = paymentMode,
            teammates = parseTeammates(snap),
            tierLabel = str(snap, "tierLabel"),
            bio = str(snap, "bio"),
            matchesPlayed = intVal(snap, "matchesPlayed").coerceAtLeast(0),
            wins = intVal(snap, "wins").coerceAtLeast(0),
            avatarUrl = str(snap, "avatarUrl"),
            paid = isPaid,
            paymentStatus = payStatus,
            feePaid = dbl(snap, "feePaid"),
            depositUsed = dbl(snap, "depositUsed"),
            winningUsed = dbl(snap, "winningUsed"),
            bonusUsed = dbl(snap, "bonusUsed"),
            resultFinalized = boolVal(snap, "resultFinalized"),
            joinedAt = ts(snap, "joinedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing participant/${snap.reference.path}: ${err.message}", err)
    }.getOrNull()

    fun lobbyMessage(snap: DocumentSnapshot): LobbyChatMessage? = runCatching {
        if (!snap.exists()) return null
        LobbyChatMessage(
            id = snap.id,
            userId = str(snap, "userId", "senderId"),
            username = str(snap, "username", "senderName", default = "Player"),
            inGameName = str(snap, "inGameName", "ign", "senderName"),
            slotNumber = intVal(snap, "slotNumber").coerceAtLeast(0),
            channel = str(snap, "channel", default = "ALL").uppercase(),
            text = str(snap, "text", "message"),
            isPinned = boolVal(snap, "isPinned"),
            isSystemBot = boolVal(snap, "isSystemBot"),
            createdAt = ts(snap, "createdAt", "timestamp")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing lobbyMessage/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun transaction(snap: DocumentSnapshot): TransactionRecord? = runCatching {
        if (!snap.exists()) return null
        TransactionRecord(
            id = snap.id,
            userId = str(snap, "userId"),
            type = normalizeTransactionType(str(snap, "type", default = "ENTRY_FEE")),
            amount = dbl(snap, "amount"),
            status = normalizeTransactionStatus(str(snap, "status", default = "COMPLETED")),
            title = str(snap, "title", "detail", "description", default = "Transaction"),
            referenceId = str(snap, "referenceId", "refId", "paymentId", "paymentSessionId"),
            utrNumber = str(snap, "utrNumber", "utr", "fampayReceiptId"),
            createdAt = ts(snap, "createdAt", "timestamp")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing transaction/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun depositOrder(snap: DocumentSnapshot): DepositOrder? = runCatching {
        if (!snap.exists()) return null
        val base = dbl(snap, "baseAmount", "amount")
        val exact = dbl(snap, "exactAmount", "baseAmount", "amount")
        val fee = if (snap.contains("processingFee")) {
            dbl(snap, "processingFee")
        } else if (exact >= base + DEPOSIT_PROCESSING_FEE_INR - 0.01) {
            DEPOSIT_PROCESSING_FEE_INR
        } else {
            0.0
        }
        DepositOrder(
            id = snap.id,
            userId = str(snap, "userId"),
            orderCode = str(snap, "orderCode", "paymentId"),
            baseAmount = base,
            processingFee = fee,
            exactAmount = exact,
            upiId = str(snap, "upiId", default = DEFAULT_UPI_ID),
            status = normalizeDepositStatus(str(snap, "status", default = "PENDING")),
            utrNumber = str(snap, "utrNumber", "utr"),
            createdAt = ts(snap, "createdAt", "openedAt"),
            updatedAt = ts(snap, "updatedAt", "matchedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing depositOrder/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun withdrawal(snap: DocumentSnapshot): WithdrawalRequest? = runCatching {
        if (!snap.exists()) return null
        val amount = dbl(snap, "amount")
        val tax = if (snap.contains("taxAmount")) dbl(snap, "taxAmount") else computeWithdrawalTax(amount)
        val net = if (snap.contains("netPayout")) dbl(snap, "netPayout") else computeWithdrawalNetPayout(amount)
        WithdrawalRequest(
            id = snap.id,
            userId = str(snap, "userId"),
            amount = amount,
            taxAmount = tax,
            netPayout = net,
            upiId = str(snap, "upiId", "payoutReference"),
            status = normalizeWithdrawalStatus(str(snap, "status", default = "PENDING")),
            createdAt = ts(snap, "createdAt", "timestamp"),
            updatedAt = ts(snap, "updatedAt", "timestamp")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing withdrawal/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun supportTicket(snap: DocumentSnapshot): SupportTicket? = runCatching {
        if (!snap.exists()) return null
        SupportTicket(
            id = snap.id,
            userId = str(snap, "userId"),
            ticketCode = str(snap, "ticketCode", default = "VRX"),
            category = str(snap, "category", default = "SUPPORT").uppercase(),
            subject = str(snap, "subject", default = "Support Request"),
            message = str(snap, "message"),
            status = normalizeTicketStatus(str(snap, "status", default = "OPEN")),
            adminReply = str(snap, "adminReply"),
            createdAt = ts(snap, "createdAt", "updatedAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing supportTicket/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun banner(snap: DocumentSnapshot): BannerItem? = runCatching {
        if (!snap.exists()) return null
        BannerItem(
            id = snap.id,
            title = str(snap, "title"),
            subtitle = str(snap, "subtitle", "description", "message"),
            actionLabel = str(snap, "actionLabel", "ctaText", default = "Explore"),
            actionType = str(snap, "actionType", default = "TOURNAMENT").uppercase(),
            imageUrl = str(snap, "imageUrl", "bannerUrl", "image"),
            active = boolVal(snap, "active", default = true),
            createdAt = ts(snap, "createdAt", "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing banner/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun leaderboardEntry(snap: DocumentSnapshot): LeaderboardEntry? = runCatching {
        if (!snap.exists()) return null
        LeaderboardEntry(
            id = snap.id,
            userId = str(snap, "userId", default = snap.id),
            username = str(snap, "username", "name", default = "Player"),
            inGameName = str(snap, "inGameName", "ign"),
            avatarKey = str(snap, "avatarKey", "avatarUrl"),
            game = str(snap, "game", "gameTitle", default = "Free Fire Max"),
            matches = intVal(snap, "matches", "matchesPlayed").coerceAtLeast(0),
            wins = intVal(snap, "wins").coerceAtLeast(0),
            kills = intVal(snap, "kills").coerceAtLeast(0),
            earnings = dbl(snap, "earnings", "totalEarnings", "prizeWon", "winnings"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing leaderboard/${snap.id}: ${err.message}", err)
    }.getOrNull()

    fun systemConfig(snap: DocumentSnapshot): SystemAppConfig = runCatching {
        if (!snap.exists()) return SystemAppConfig()
        sampleConfirmedServerTime(snap, "updatedAt")
        val minVer = intVal(snap, "minAppVersionCode", "minSupportedVersionCode", default = 1)
        val latestVer = intVal(snap, "latestVersionCode", "latestVersion", default = minVer)
        val schemaVer = intVal(snap, "schemaVersion", default = VelorixSkewGuard.SUPPORTED_SCHEMA_VERSION)
        VelorixSkewGuard.evaluateVersionSkew(
            currentVersionCode = com.tournaments.velorix.BuildConfig.VERSION_CODE,
            minSupportedVersionCode = minVer,
            latestVersionCode = latestVer,
            backendSchemaVersion = schemaVer
        )
        val minDep = dbl(snap, "minDeposit", default = 10.0).coerceIn(1.0, 50000.0)
        val maxDep = dbl(snap, "maxDeposit", default = 50000.0).coerceIn(minDep, 50000.0)
        val minWdr = dbl(snap, "minWithdrawal", default = 50.0).coerceIn(50.0, 10000.0)
        val maxWdr = dbl(snap, "maxWithdrawal", default = 10000.0).coerceIn(minWdr, 10000.0)
        SystemAppConfig(
            id = snap.id,
            upiId = str(snap, "upiId", default = DEFAULT_UPI_ID),
            merchantName = str(snap, "merchantName", "upiMerchantName", default = DEFAULT_MERCHANT_NAME),
            maintenanceMode = boolVal(snap, "maintenanceMode", "isMaintenance"),
            maintenanceMessage = str(snap, "maintenanceMessage", default = "Scheduled arena server maintenance in progress."),
            minAppVersionCode = minVer,
            macrodroidEnabled = boolVal(snap, "macrodroidEnabled", default = true),
            supportEmail = str(snap, "supportEmail", default = SUPPORT_EMAIL),
            discordUrl = safeHttpsUrl(str(snap, "discordUrl"), DEFAULT_DISCORD_URL),
            instagramUrl = safeHttpsUrl(str(snap, "instagramUrl"), DEFAULT_INSTAGRAM_URL),
            xUrl = safeHttpsUrl(str(snap, "xUrl"), DEFAULT_X_URL),
            githubUrl = safeHttpsUrl(str(snap, "githubUrl"), DEFAULT_GITHUB_URL),
            telegramUrl = safeHttpsUrl(str(snap, "telegramUrl")),
            whatsappUrl = safeHttpsUrl(str(snap, "whatsappUrl")),
            youtubeUrl = safeHttpsUrl(str(snap, "youtubeUrl")),
            patreonUrl = safeHttpsUrl(str(snap, "patreonUrl"), DEFAULT_PATREON_URL),
            termsUrl = safeHttpsUrl(str(snap, "termsUrl")),
            privacyUrl = safeHttpsUrl(str(snap, "privacyUrl")),
            minDeposit = minDep,
            maxDeposit = maxDep,
            minWithdrawal = minWdr,
            maxWithdrawal = maxWdr,
            bonusCapRatio = dbl(snap, "bonusCapRatio", default = 0.20).coerceIn(0.0, 0.20),
            dailyCheckInTokens = longVal(snap, "dailyCheckInTokens", default = 10L).coerceAtLeast(0L),
            tokensPerBonusVt = longVal(snap, "tokensPerBonusVt", default = 10L).coerceAtLeast(1L),
            restrictedStates = strList(snap, "restrictedStates", default = RESTRICTED_STATES),
            depositsEnabled = boolVal(snap, "depositsEnabled", default = true),
            withdrawalsEnabled = boolVal(snap, "withdrawalsEnabled", default = true),
            referralsEnabled = boolVal(snap, "referralsEnabled", default = true),
            hourlyInvitesEnabled = boolVal(snap, "hourlyInvitesEnabled", default = true),
            promoCodesEnabled = boolVal(snap, "promoCodesEnabled", default = false),
            aiSentinelEnabled = boolVal(snap, "aiSentinelEnabled", default = false),
            updatedAt = ts(snap, "updatedAt")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing systemConfig/${snap.id}: ${err.message}", err)
    }.getOrElse { SystemAppConfig() }

    fun notificationItem(snap: DocumentSnapshot): NotificationItem? = runCatching {
        if (!snap.exists()) return null
        val title = str(snap, "title")
        val body = str(snap, "body", "message")
        if (title.isEmpty() && body.isEmpty()) return null
        val tournamentId = str(snap, "tournamentId", "targetId")
        val rawRoute = str(snap, "actionRoute", "deepLinkRoute", "route")
        val normalizedRoute = when {
            rawRoute.isNotEmpty() && !rawRoute.contains(":") && tournamentId.isNotEmpty() && rawRoute == tournamentId ->
                "TOURNAMENT:$tournamentId"
            rawRoute.isNotEmpty() -> rawRoute
            tournamentId.isNotEmpty() -> "TOURNAMENT:$tournamentId"
            else -> "HOME"
        }
        NotificationItem(
            id = snap.id,
            userId = str(snap, "userId", "targetUserId"),
            isBroadcast = boolVal(snap, "isBroadcast"),
            title = title.ifBlank { "Velorix Update" },
            body = body,
            type = normalizeNotificationType(str(snap, "type", default = "ANNOUNCEMENT")),
            actionRoute = normalizedRoute,
            createdAt = ts(snap, "createdAt", "timestamp")
        )
    }.onFailure { err ->
        Log.w(PARSER_TAG, "Failed parsing notificationItem/${snap.id}: ${err.message}", err)
    }.getOrNull()
}
