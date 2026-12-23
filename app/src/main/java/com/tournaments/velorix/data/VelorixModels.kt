package com.tournaments.velorix.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "anantisback47@gmail.com"
const val SUPPORT_EMAIL = "service.veloxyra@gmail.com"
const val DEFAULT_UPI_ID = "veloxyra.anant@fam"
const val DEFAULT_MERCHANT_NAME = "Velorix Esports"

val RESTRICTED_STATES = listOf(
    "Assam", "Odisha", "Telangana", "Andhra Pradesh", "Nagaland", "Sikkim"
)

val ALLOWED_INDIAN_STATES = listOf(
    "Maharashtra", "Delhi", "Karnataka", "Uttar Pradesh", "Gujarat", "Rajasthan",
    "West Bengal", "Tamil Nadu", "Madhya Pradesh", "Bihar", "Punjab", "Haryana",
    "Kerala", "Jharkhand", "Chhattisgarh", "Uttarakhand", "Goa", "Himachal Pradesh",
    "Assam", "Odisha", "Telangana", "Andhra Pradesh", "Nagaland", "Sikkim"
)

enum class SituationPreviewType {
    NONE, MAINTENANCE, BANNED, SUSPENDED, FORCE_UPDATE, VPN_BLOCKED
}

enum class TournamentStatus {
    UPCOMING, LOBBY_LOCKED, LIVE_SCRIM, VERIFICATION, COMPLETED, CANCELLED;

    companion object {
        fun safeValueOf(raw: String): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val id: String = "",
    val username: String = "Player",
    val email: String = "",
    val balance: Double = 0.0,
    val winningBalance: Double = 0.0,
    val bonusBalance: Double = 0.0,
    val tokens: Int = 0,
    val loginStreak: Int = 0,
    val lastLoginClaimDate: String = "",
    val freeFireId: String = "",
    val inGameName: String = "",
    val bio: String = "",
    val upiId: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val referralCount: Int = 0,
    val referralEarnings: Double = 0.0,
    val matchesPlayed: Int = 0,
    val totalKills: Int = 0,
    val totalWins: Int = 0,
    val role: String = "PLAYER",
    val banned: Boolean = false,
    val banReason: String = "",
    val suspended: Boolean = false,
    val suspendReason: String = "",
    val state: String = "Maharashtra",
    val ageVerified: Boolean = true,
    val legalConsentAccepted: Boolean = true,
    val coolingOffUntil: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalPlayableVt: Double get() = balance + winningBalance + bonusBalance
    val inRestrictedState: Boolean
        get() = RESTRICTED_STATES.any { it.equals(state, ignoreCase = true) }
    val inCoolingOff: Boolean
        get() = coolingOffUntil > System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    val id: String = "",
    val title: String = "",
    val game: String = "Free Fire Max",
    val format: String = "Squad",
    val mapType: String = "Bermuda",
    val perspective: String = "TPP",
    val entryFee: Double = 0.0,
    val prizePool: Double = 0.0,
    val rank1Prize: Double = 0.0,
    val rank2Prize: Double = 0.0,
    val rank3Prize: Double = 0.0,
    val rank4To10Prize: Double = 0.0,
    val killBounty: Double = 0.0,
    val maxSlots: Int = 48,
    val filledSlots: Int = 0,
    val dateTimeStr: String = "",
    val startTimeMillis: Long = 0L,
    val status: String = "UPCOMING",
    val roomId: String = "",
    val roomPassword: String = "",
    val rules: String = "No emulators, no VPN, no teaming. Submit scoreboard within 15 mins.",
    val customRuleBadge: String = "STANDARD RULES",
    val bannerUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TournamentStatus get() = TournamentStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class TournamentParticipant(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val inGameName: String = "",
    val freeFireId: String = "",
    val slotNumber: Int = 1,
    val kills: Int = 0,
    val rank: Int = 0,
    val prizeWon: Double = 0.0,
    val checkedIn: Boolean = false,
    val verified: Boolean = false,
    val tierLabel: String = "",
    val bio: String = "",
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val avatarUrl: String = "",
    val paid: Boolean = true,
    val paymentStatus: String = "PAID",
    val feePaid: Double = 0.0,
    val resultFinalized: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null
) {
    val isEligibleForRoom: Boolean
        get() = paid &&
            !paymentStatus.equals("REFUNDED", ignoreCase = true) &&
            !paymentStatus.equals("UNPAID", ignoreCase = true) &&
            !paymentStatus.equals("FAILED", ignoreCase = true)

    val hasFinalizedResult: Boolean
        get() = resultFinalized || rank > 0 || prizeWon > 0.0
}

@Keep
@IgnoreExtraProperties
data class LobbyChatMessage(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val inGameName: String = "",
    val slotNumber: Int = 0,
    val channel: String = "ALL",
    val text: String = "",
    val isPinned: Boolean = false,
    val isSystemBot: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    val id: String = "",
    val userId: String = "",
    val type: String = "ENTRY_FEE",
    val amount: Double = 0.0,
    val status: String = "COMPLETED",
    val title: String = "",
    val referenceId: String = "",
    val utrNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isDebit: Boolean get() = type == "ENTRY_FEE" || type == "WITHDRAWAL"
}

@Keep
@IgnoreExtraProperties
data class DepositOrder(
    val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val baseAmount: Double = 0.0,
    val exactAmount: Double = 0.0,
    val upiId: String = DEFAULT_UPI_ID,
    val status: String = "PENDING",
    val utrNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val upiId: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val category: String = "SUPPORT",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BannerItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val actionLabel: String = "Explore",
    val actionType: String = "TOURNAMENT",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val game: String = "Free Fire Max",
    val wins: Int = 0,
    val kills: Int = 0,
    val earnings: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemAppConfig(
    val id: String = "",
    val upiId: String = DEFAULT_UPI_ID,
    val merchantName: String = DEFAULT_MERCHANT_NAME,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled arena server maintenance in progress.",
    val minAppVersionCode: Int = 1,
    val macrodroidEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    val id: String = "",
    val userId: String = "",
    val isBroadcast: Boolean = false,
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val actionRoute: String = "HOME",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SentinelChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val attachmentSummary: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)
