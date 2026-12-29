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
        "DONE", "FINISHED", "SETTLED", "COMPLETED" -> "COMPLETED"
        "VERIFY", "VERIFYING", "VERIFICATION" -> "VERIFICATION"
        "LIVE", "LIVE_SCRIM", "RUNNING", "IN_PROGRESS" -> "LIVE_SCRIM"
        "LOCKED", "LOBBY_LOCKED" -> "LOBBY_LOCKED"
        "CANCEL", "CANCELED", "CANCELLED" -> "CANCELLED"
        else -> "UPCOMING"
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
        UserProfile(
            id = snap.id,
            username = str(snap, "username", "fullName", "name", default = "Player"),
            email = str(snap, "email"),
            balance = dbl(snap, "balance", "depositBalance", "playableBalance", "walletBalance"),
            winningBalance = dbl(snap, "winningBalance", "winnings"),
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
            state = str(snap, "state", default = "Maharashtra"),
            ageVerified = boolVal(snap, "ageVerified", default = true),
            legalConsentAccepted = boolVal(snap, "legalConsentAccepted", default = true) ||
                longVal(snap, "legalConsentTimestamp") > 0L,
            coolingOffUntil = longVal(snap, "coolingOffUntil"),
            createdAt = ts(snap, "createdAt"),
            updatedAt = ts(snap, "updatedAt")
        )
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
            dateTimeStr = str(snap, "dateTimeStr", "schedule", "matchTime"),
            startTimeMillis = longVal(snap, "startTimeMillis", "scheduledAt", "startTime"),
            status = rawStatus,
            roomId = str(snap, "roomId", "room_id"),
            roomPassword = str(snap, "roomPassword", "roomPass", "room_password", "password"),
            rules = str(snap, "rules", "manualRules", default = "No emulators, no VPN, no teaming. Submit scoreboard within 15 mins."),
            customRuleBadge = str(snap, "customRuleBadge", "tieBreakMode", default = "STANDARD RULES"),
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
            kills = intVal(snap, "kills").coerceAtLeast(0),
            rank = intVal(snap, "rank", "position").coerceAtLeast(0),
            prizeWon = dbl(snap, "prizeWon", "prize", "winnings"),
            checkedIn = boolVal(snap, "checkedIn"),
            verified = boolVal(snap, "verified"),
            tierLabel = str(snap, "tierLabel"),
            bio = str(snap, "bio"),
            matchesPlayed = intVal(snap, "matchesPlayed").coerceAtLeast(0),
            wins = intVal(snap, "wins").coerceAtLeast(0),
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
    }.getOrNull()

    fun transaction(snap: DocumentSnapshot): TransactionRecord? = runCatching {
        if (!snap.exists()) return null
        TransactionRecord(
            id = snap.id,
            userId = str(snap, "userId"),
            type = str(snap, "type", default = "ENTRY_FEE").uppercase(),
            amount = dbl(snap, "amount"),
            status = str(snap, "status", default = "COMPLETED").uppercase(),
            title = str(snap, "title", "detail", "description", default = "Transaction"),
            referenceId = str(snap, "referenceId", "refId", "paymentId", "paymentSessionId"),
            utrNumber = str(snap, "utrNumber", "utr", "fampayReceiptId"),
            createdAt = ts(snap, "createdAt", "timestamp")
        )
    }.getOrNull()

    fun depositOrder(snap: DocumentSnapshot): DepositOrder? = runCatching {
        if (!snap.exists()) return null
        DepositOrder(
            id = snap.id,
            userId = str(snap, "userId"),
            orderCode = str(snap, "orderCode", "paymentId"),
            baseAmount = dbl(snap, "baseAmount", "amount"),
            exactAmount = dbl(snap, "exactAmount", "baseAmount", "amount"),
            upiId = str(snap, "upiId", default = DEFAULT_UPI_ID),
            status = str(snap, "status", default = "PENDING").uppercase(),
            utrNumber = str(snap, "utrNumber", "utr"),
            createdAt = ts(snap, "createdAt", "openedAt"),
            updatedAt = ts(snap, "updatedAt", "matchedAt")
        )
    }.getOrNull()

    fun withdrawal(snap: DocumentSnapshot): WithdrawalRequest? = runCatching {
        if (!snap.exists()) return null
        WithdrawalRequest(
            id = snap.id,
            userId = str(snap, "userId"),
            amount = dbl(snap, "amount"),
            upiId = str(snap, "upiId", "payoutReference"),
            status = str(snap, "status", default = "PENDING").uppercase(),
            createdAt = ts(snap, "createdAt", "timestamp"),
            updatedAt = ts(snap, "updatedAt", "timestamp")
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
            createdAt = ts(snap, "createdAt", "updatedAt"),
            updatedAt = ts(snap, "updatedAt")
        )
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
    }.getOrNull()

    fun leaderboardEntry(snap: DocumentSnapshot): LeaderboardEntry? = runCatching {
        if (!snap.exists()) return null
        LeaderboardEntry(
            id = snap.id,
            userId = str(snap, "userId", default = snap.id),
            username = str(snap, "username", "name", default = "Player"),
            game = str(snap, "game", "gameTitle", default = "Free Fire Max"),
            wins = intVal(snap, "wins").coerceAtLeast(0),
            kills = intVal(snap, "kills").coerceAtLeast(0),
            earnings = dbl(snap, "earnings", "totalEarnings", "prizeWon", "winnings"),
            updatedAt = ts(snap, "updatedAt")
        )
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
            bonusCapRatio = dbl(snap, "bonusCapRatio", default = 0.20).coerceIn(0.0, 1.0),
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
    }.getOrElse { SystemAppConfig() }

    fun notificationItem(snap: DocumentSnapshot): NotificationItem? = runCatching {
        if (!snap.exists()) return null
        val title = str(snap, "title")
        val body = str(snap, "body", "message")
        if (title.isEmpty() && body.isEmpty()) return null
        val tournamentId = str(snap, "tournamentId")
        val fallbackRoute = if (tournamentId.isNotEmpty()) "TOURNAMENT:$tournamentId" else "HOME"
        NotificationItem(
            id = snap.id,
            userId = str(snap, "userId"),
            isBroadcast = boolVal(snap, "isBroadcast"),
            title = title.ifBlank { "Velorix Update" },
            body = body,
            type = str(snap, "type", default = "ANNOUNCEMENT").uppercase(),
            actionRoute = str(snap, "actionRoute", "deepLinkRoute", "route", default = fallbackRoute),
            createdAt = ts(snap, "createdAt", "timestamp")
        )
    }.getOrNull()
}
