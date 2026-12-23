package com.tournaments.velorix.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import java.time.Instant
import java.util.Date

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

    private fun dbl(snap: DocumentSnapshot, vararg keys: String, default: Double = 0.0): Double {
        for (k in keys) {
            when (val raw = snap.get(k)) {
                is Number -> return raw.toDouble()
                is String -> raw.trim().replace(",", "").toDoubleOrNull()?.let { return it }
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

    fun userProfile(snap: DocumentSnapshot): UserProfile? = runCatching {
        if (!snap.exists()) return null
        UserProfile(
            id = snap.id,
            username = str(snap, "username", "name", default = "Player"),
            email = str(snap, "email"),
            balance = dbl(snap, "balance", "depositBalance"),
            winningBalance = dbl(snap, "winningBalance", "winnings"),
            bonusBalance = dbl(snap, "bonusBalance", "bonus"),
            tokens = intVal(snap, "tokens", "combatTokens"),
            loginStreak = intVal(snap, "loginStreak"),
            lastLoginClaimDate = str(snap, "lastLoginClaimDate"),
            freeFireId = str(snap, "freeFireId", "gameUid", "uid"),
            inGameName = str(snap, "inGameName", "ign"),
            bio = str(snap, "bio"),
            upiId = str(snap, "upiId"),
            referralCode = str(snap, "referralCode"),
            referredBy = str(snap, "referredBy"),
            referralCount = intVal(snap, "referralCount"),
            referralEarnings = dbl(snap, "referralEarnings"),
            matchesPlayed = intVal(snap, "matchesPlayed"),
            totalKills = intVal(snap, "totalKills"),
            totalWins = intVal(snap, "totalWins"),
            role = str(snap, "role", default = "PLAYER").uppercase(),
            banned = boolVal(snap, "banned"),
            banReason = str(snap, "banReason"),
            suspended = boolVal(snap, "suspended"),
            suspendReason = str(snap, "suspendReason"),
            state = str(snap, "state", default = "Maharashtra"),
            ageVerified = boolVal(snap, "ageVerified", default = true),
            legalConsentAccepted = boolVal(snap, "legalConsentAccepted", default = true),
            coolingOffUntil = longVal(snap, "coolingOffUntil"),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrNull()

    fun tournament(snap: DocumentSnapshot): Tournament? = runCatching {
        if (!snap.exists()) return null
        val baseBanner = str(snap, "bannerUrl", "banner_url", "imageUrl", "artworkUrl")
        val resolvedBanner = TournamentArtworkResolver.extractFromSnapshot(snap, baseBanner)
        val rawStatus = str(snap, "status", default = "UPCOMING").uppercase()
        Tournament(
            id = snap.id,
            title = str(snap, "title", "name", default = "Velorix Match"),
            game = str(snap, "game", default = "Free Fire Max"),
            format = str(snap, "format", "mode", default = "Squad"),
            mapType = str(snap, "mapType", "map", default = "Bermuda"),
            perspective = str(snap, "perspective", default = "TPP"),
            entryFee = dbl(snap, "entryFee", "entry_fee", "fee"),
            prizePool = dbl(snap, "prizePool", "prize_pool", "prize"),
            rank1Prize = dbl(snap, "rank1Prize", "rank1"),
            rank2Prize = dbl(snap, "rank2Prize", "rank2"),
            rank3Prize = dbl(snap, "rank3Prize", "rank3"),
            rank4To10Prize = dbl(snap, "rank4To10Prize"),
            killBounty = dbl(snap, "killBounty", "perKill"),
            maxSlots = intVal(snap, "maxSlots", "max_slots", "totalSlots", default = 48).coerceAtLeast(2),
            filledSlots = intVal(snap, "filledSlots", "filled_slots", "joinedSlots").coerceAtLeast(0),
            dateTimeStr = str(snap, "dateTimeStr", "schedule", "matchTime"),
            startTimeMillis = longVal(snap, "startTimeMillis", "startTime"),
            status = rawStatus,
            roomId = str(snap, "roomId", "room_id"),
            roomPassword = str(snap, "roomPassword", "room_password", "password"),
            rules = str(snap, "rules", default = "No emulators, no VPN, no teaming. Submit scoreboard within 15 mins."),
            customRuleBadge = str(snap, "customRuleBadge", default = "STANDARD RULES"),
            bannerUrl = resolvedBanner,
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrNull()

    fun participant(snap: DocumentSnapshot): TournamentParticipant? = runCatching {
        if (!snap.exists()) return null
        val payStatus = str(snap, "paymentStatus", default = "PAID").uppercase()
        TournamentParticipant(
            id = snap.id,
            userId = str(snap, "userId", default = snap.id),
            username = str(snap, "username", default = "Player"),
            inGameName = str(snap, "inGameName", "ign"),
            freeFireId = str(snap, "freeFireId", "gameUid"),
            slotNumber = intVal(snap, "slotNumber", "slot", default = 1).coerceAtLeast(1),
            kills = intVal(snap, "kills"),
            rank = intVal(snap, "rank", "position"),
            prizeWon = dbl(snap, "prizeWon", "prize", "winnings"),
            checkedIn = boolVal(snap, "checkedIn"),
            verified = boolVal(snap, "verified"),
            tierLabel = str(snap, "tierLabel"),
            bio = str(snap, "bio"),
            matchesPlayed = intVal(snap, "matchesPlayed"),
            wins = intVal(snap, "wins"),
            avatarUrl = str(snap, "avatarUrl"),
            paid = boolVal(snap, "paid", default = true),
            paymentStatus = payStatus,
            feePaid = dbl(snap, "feePaid"),
            resultFinalized = boolVal(snap, "resultFinalized"),
            joinedAt = ts(snap, "joinedAt")
        )
    }.getOrNull()

    fun lobbyMessage(snap: DocumentSnapshot): LobbyChatMessage? = runCatching {
        if (!snap.exists()) return null
        LobbyChatMessage(
            id = snap.id,
            userId = str(snap, "userId"),
            username = str(snap, "username", default = "Player"),
            inGameName = str(snap, "inGameName", "ign"),
            slotNumber = intVal(snap, "slotNumber"),
            channel = str(snap, "channel", default = "ALL").uppercase(),
            text = str(snap, "text", "message"),
            isPinned = boolVal(snap, "isPinned"),
            isSystemBot = boolVal(snap, "isSystemBot"),
            createdAt = ts(snap, "createdAt")
        )
    }.getOrNull()

    fun transaction(snap: DocumentSnapshot): TransactionRecord? = runCatching {
        if (!snap.exists()) return null
        TransactionRecord(
            id = snap.id,
            userId = str(snap, "userId"),
            type = str(snap, "type", default = "ENTRY_FEE").uppercase(),
            amount = dbl(snap, "amount"),
            status = str(snap, "status", default = "COMPLETED").uppercase(),
            title = str(snap, "title", "description", default = "Transaction"),
            referenceId = str(snap, "referenceId", "refId"),
            utrNumber = str(snap, "utrNumber", "utr"),
            createdAt = ts(snap, "createdAt")
        )
    }.getOrNull()

    fun depositOrder(snap: DocumentSnapshot): DepositOrder? = runCatching {
        if (!snap.exists()) return null
        DepositOrder(
            id = snap.id,
            userId = str(snap, "userId"),
            orderCode = str(snap, "orderCode"),
            baseAmount = dbl(snap, "baseAmount", "amount"),
            exactAmount = dbl(snap, "exactAmount", "baseAmount", "amount"),
            upiId = str(snap, "upiId", default = DEFAULT_UPI_ID),
            status = str(snap, "status", default = "PENDING").uppercase(),
            utrNumber = str(snap, "utrNumber", "utr"),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrNull()

    fun withdrawal(snap: DocumentSnapshot): WithdrawalRequest? = runCatching {
        if (!snap.exists()) return null
        WithdrawalRequest(
            id = snap.id,
            userId = str(snap, "userId"),
            amount = dbl(snap, "amount"),
            upiId = str(snap, "upiId"),
            status = str(snap, "status", default = "PENDING").uppercase(),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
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
            status = str(snap, "status", default = "OPEN").uppercase(),
            adminReply = str(snap, "adminReply"),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrNull()

    fun banner(snap: DocumentSnapshot): BannerItem? = runCatching {
        if (!snap.exists()) return null
        BannerItem(
            id = snap.id,
            title = str(snap, "title"),
            subtitle = str(snap, "subtitle", "message"),
            actionLabel = str(snap, "actionLabel", default = "Explore"),
            actionType = str(snap, "actionType", default = "TOURNAMENT").uppercase(),
            active = boolVal(snap, "active", default = true),
            createdAt = ts(snap, "createdAt")
        )
    }.getOrNull()

    fun leaderboardEntry(snap: DocumentSnapshot): LeaderboardEntry? = runCatching {
        if (!snap.exists()) return null
        LeaderboardEntry(
            id = snap.id,
            userId = str(snap, "userId", default = snap.id),
            username = str(snap, "username", "name", default = "Player"),
            game = str(snap, "game", default = "Free Fire Max"),
            wins = intVal(snap, "wins"),
            kills = intVal(snap, "kills"),
            earnings = dbl(snap, "earnings", "prizeWon"),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrNull()

    fun systemConfig(snap: DocumentSnapshot): SystemAppConfig = runCatching {
        if (!snap.exists()) return SystemAppConfig()
        SystemAppConfig(
            id = snap.id,
            upiId = str(snap, "upiId", default = DEFAULT_UPI_ID),
            merchantName = str(snap, "merchantName", default = DEFAULT_MERCHANT_NAME),
            maintenanceMode = boolVal(snap, "maintenanceMode"),
            maintenanceMessage = str(snap, "maintenanceMessage", default = "Scheduled arena server maintenance in progress."),
            minAppVersionCode = intVal(snap, "minAppVersionCode", default = 1),
            macrodroidEnabled = boolVal(snap, "macrodroidEnabled", default = true),
            updatedAt = ts(snap, "updatedAt")
        )
    }.getOrElse { SystemAppConfig() }

    fun notificationItem(snap: DocumentSnapshot): NotificationItem? = runCatching {
        if (!snap.exists()) return null
        val title = str(snap, "title")
        val body = str(snap, "body", "message")
        if (title.isEmpty() && body.isEmpty()) return null
        NotificationItem(
            id = snap.id,
            userId = str(snap, "userId"),
            isBroadcast = boolVal(snap, "isBroadcast"),
            title = title.ifBlank { "Velorix Update" },
            body = body,
            type = str(snap, "type", default = "ANNOUNCEMENT").uppercase(),
            actionRoute = str(snap, "actionRoute", "route", default = "HOME"),
            createdAt = ts(snap, "createdAt")
        )
    }.getOrNull()
}
