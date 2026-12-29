package com.tournaments.velorix.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import java.time.Instant

/**
 * Shared cloud schemas for the VeloRix Admin Manual Push System.
 * Maps 1:1 to:
 * 1. `app_config/system_status`
 * 2. `app_config/android_release`
 * 3. `broadcasts/{broadcastId}`
 * 4. `users/{uid}/alerts/{alertId}`
 * 5. `tournaments/{matchId}/room_credentials` (subcollection or map field fallback)
 *
 * All parsers are fully defensive (`runCatching` + flexible JS-to-Kotlin coercion) so a
 * stringified number ("12"), stringified boolean ("true"), Timestamp, or ISO-8601 date
 * written by the Web Admin Panel can NEVER crash the Android client.
 */

@Keep
@IgnoreExtraProperties
data class SystemStatusConfig(
    val maintenanceMode: Boolean = false,
    val title: String = "Scheduled Arena Maintenance",
    val message: String = "VeloRix servers are being upgraded for peak tournament performance. Back shortly.",
    val estimatedResumeAt: Long = 0L,
    val allowAdminBypass: Boolean = true
) {
    companion object {
        fun fromSnapshot(snap: DocumentSnapshot): SystemStatusConfig = runCatching {
            if (!snap.exists()) return SystemStatusConfig()
            SystemStatusConfig(
                maintenanceMode = parseFlexibleBoolean(
                    snap.get("maintenanceMode") ?: snap.get("isMaintenance"),
                    default = false
                ),
                title = parseFlexibleString(snap.get("title"))
                    .ifBlank { "Scheduled Arena Maintenance" },
                message = parseFlexibleString(snap.get("message") ?: snap.get("maintenanceMessage"))
                    .ifBlank { "VeloRix servers are being upgraded for peak tournament performance. Back shortly." },
                estimatedResumeAt = parseFlexibleMillis(snap.get("estimatedResumeAt") ?: snap.get("maintenanceUntil")),
                allowAdminBypass = parseFlexibleBoolean(snap.get("allowAdminBypass"), default = true)
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing system_status/${snap.id}: ${err.message}", err)
        }.getOrElse { SystemStatusConfig() }
    }
}

@Keep
@IgnoreExtraProperties
data class AndroidReleaseConfig(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val isMandatory: Boolean = false,
    val apkDownloadUrl: String = "",
    val apkSizeMb: String = "",
    val sha256Checksum: String = "",
    val releaseTitle: String = "Update Available",
    val changelog: List<String> = emptyList(),
    val pushedAt: Long = 0L
) {
    companion object {
        fun fromSnapshot(snap: DocumentSnapshot): AndroidReleaseConfig = runCatching {
            if (!snap.exists()) return AndroidReleaseConfig()
            val rawChangelog = when (val raw = snap.get("changelog")) {
                is List<*> -> raw.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                is String -> raw.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }.filter { it.isNotEmpty() }
                else -> emptyList()
            }
            AndroidReleaseConfig(
                latestVersionCode = parseFlexibleInt(snap.get("latestVersionCode") ?: snap.get("latestVersion")),
                latestVersionName = parseFlexibleString(snap.get("latestVersionName")),
                minSupportedVersionCode = parseFlexibleInt(snap.get("minSupportedVersionCode")),
                isMandatory = parseFlexibleBoolean(snap.get("isMandatory") ?: snap.get("forceUpdate"), default = false),
                apkDownloadUrl = parseFlexibleString(snap.get("apkDownloadUrl")),
                apkSizeMb = parseFlexibleString(snap.get("apkSizeMb") ?: snap.get("apkSize")),
                sha256Checksum = parseFlexibleString(snap.get("sha256Checksum")),
                releaseTitle = parseFlexibleString(snap.get("releaseTitle")).ifBlank { "New VeloRix Update" },
                changelog = rawChangelog,
                pushedAt = parseFlexibleMillis(snap.get("pushedAt"))
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing android_release/${snap.id}: ${err.message}", err)
        }.getOrElse { AndroidReleaseConfig() }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminBroadcast(
    val id: String = "",
    val targetAudience: String = "ALL_USERS",
    val targetId: String? = null,
    val category: String = "ANNOUNCEMENT",
    val title: String = "",
    val message: String = "",
    val bannerImageUrl: String? = null,
    val deepLinkRoute: String? = null,
    val showFloatingBanner: Boolean = false,
    val createdAt: Long = 0L
) {
    companion object {
        fun fromSnapshot(snap: DocumentSnapshot): AdminBroadcast? = runCatching {
            if (!snap.exists()) return null
            val status = parseFlexibleString(snap.get("status")).uppercase()
            if (status == "DRAFT" || status == "ARCHIVED" || status == "DELETED") return null
            val title = parseFlexibleString(snap.get("title"))
            val message = parseFlexibleString(snap.get("message"))
            if (title.isEmpty() && message.isEmpty()) return null
            val rawAudience = parseFlexibleString(snap.get("targetAudience") ?: snap.get("audience"))
                .uppercase()
                .ifBlank { "ALL_USERS" }
            val audience = when (rawAudience) {
                "ALL", "GLOBAL", "ALL_PLAYERS" -> "ALL_USERS"
                "USER", "PLAYER", "SINGLE_USER" -> "SPECIFIC_USER"
                "MATCH", "LOBBY" -> "TOURNAMENT"
                else -> rawAudience
            }
            val rawTournamentId = parseFlexibleString(snap.get("tournamentId"))
            val resolvedTargetId = parseFlexibleString(snap.get("targetId"))
                .ifBlank {
                    when (audience) {
                        "SPECIFIC_USER" -> parseFlexibleString(snap.get("targetUserId") ?: snap.get("userId"))
                        "TOURNAMENT" -> rawTournamentId
                        else -> ""
                    }
                }
                .takeIf { it.isNotEmpty() }
            val rawRoute = parseFlexibleString(
                snap.get("deepLinkRoute") ?: snap.get("actionRoute") ?: snap.get("route")
            )
            val route = when {
                rawRoute.isNotEmpty() && !rawRoute.contains(":") &&
                    (rawTournamentId.isNotEmpty() && rawRoute == rawTournamentId) ->
                    "TOURNAMENT:$rawTournamentId"
                rawRoute.isNotEmpty() && !rawRoute.contains(":") &&
                    audience == "TOURNAMENT" && resolvedTargetId != null && rawRoute == resolvedTargetId ->
                    "TOURNAMENT:$resolvedTargetId"
                rawRoute.isNotEmpty() -> rawRoute
                rawTournamentId.isNotEmpty() -> "TOURNAMENT:$rawTournamentId"
                audience == "TOURNAMENT" && resolvedTargetId != null -> "TOURNAMENT:$resolvedTargetId"
                else -> ""
            }.takeIf { it.isNotEmpty() }
            AdminBroadcast(
                id = parseFlexibleString(snap.get("id")).ifBlank { snap.id },
                targetAudience = audience,
                targetId = resolvedTargetId,
                category = parseFlexibleString(snap.get("category")).uppercase().ifBlank { "ANNOUNCEMENT" },
                title = title.ifBlank { "VeloRix Broadcast" },
                message = message,
                bannerImageUrl = parseFlexibleString(snap.get("bannerImageUrl")).takeIf { it.isNotEmpty() },
                deepLinkRoute = route,
                showFloatingBanner = parseFlexibleBoolean(snap.get("showFloatingBanner"), default = false),
                createdAt = parseFlexibleMillis(snap.get("createdAt"))
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing broadcast/${snap.id}: ${err.message}", err)
        }.getOrNull()
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccountAlert(
    val id: String = "",
    val severity: String = "INFO",
    val title: String = "",
    val message: String = "",
    val requiresAcknowledgement: Boolean = false,
    val acknowledgedAt: Long? = null
) {
    val normalizedSeverity: String get() = severity.uppercase().trim().ifBlank { "INFO" }
    val isSuspended: Boolean get() = normalizedSeverity == "SUSPENDED"
    val isUnacknowledgedWarning: Boolean
        get() = normalizedSeverity == "WARNING" && acknowledgedAt == null

    companion object {
        fun fromSnapshot(snap: DocumentSnapshot): UserAccountAlert? = runCatching {
            if (!snap.exists()) return null
            val ackMillis = parseFlexibleMillis(snap.get("acknowledgedAt")).takeIf { it > 0L }
            UserAccountAlert(
                id = parseFlexibleString(snap.get("id")).ifBlank { snap.id },
                severity = parseFlexibleString(snap.get("severity")).uppercase().ifBlank { "INFO" },
                title = parseFlexibleString(snap.get("title")).ifBlank { "Account Notice" },
                message = parseFlexibleString(snap.get("message")),
                requiresAcknowledgement = parseFlexibleBoolean(snap.get("requiresAcknowledgement"), default = false),
                acknowledgedAt = ackMillis
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing alert/${snap.id}: ${err.message}", err)
        }.getOrNull()
    }
}

@Keep
@IgnoreExtraProperties
data class LiveRoomCredentials(
    val matchId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val publishedAt: Long = 0L,
    val publishedByAdmin: String = ""
) {
    companion object {
        fun fromSnapshot(matchId: String, snap: DocumentSnapshot): LiveRoomCredentials? = runCatching {
            if (!snap.exists()) return null
            if (parseFlexibleBoolean(snap.get("revoked"), default = false)) return null
            val rId = parseFlexibleString(snap.get("roomId"))
            if (rId.isEmpty()) return null
            LiveRoomCredentials(
                matchId = matchId,
                roomId = rId,
                roomPassword = parseFlexibleString(snap.get("roomPassword") ?: snap.get("roomPass")),
                publishedAt = parseFlexibleMillis(snap.get("publishedAt")),
                publishedByAdmin = parseFlexibleString(snap.get("publishedByAdmin"))
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing room_credentials/$matchId/${snap.id}: ${err.message}", err)
        }.getOrNull()

        fun fromMap(matchId: String, map: Map<*, *>): LiveRoomCredentials? = runCatching {
            if (parseFlexibleBoolean(map["revoked"], default = false)) return null
            val rId = parseFlexibleString(map["roomId"])
            if (rId.isEmpty()) return null
            LiveRoomCredentials(
                matchId = matchId,
                roomId = rId,
                roomPassword = parseFlexibleString(map["roomPassword"] ?: map["roomPass"]),
                publishedAt = parseFlexibleMillis(map["publishedAt"]),
                publishedByAdmin = parseFlexibleString(map["publishedByAdmin"])
            )
        }.onFailure { err ->
            android.util.Log.w("AdminPushModels", "Failed parsing room_credentials map/$matchId: ${err.message}", err)
        }.getOrNull()
    }
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val percent: Int,
        val bytesRead: Long,
        val totalBytes: Long
    ) : ApkDownloadState
    data object Verifying : ApkDownloadState
    data class ReadyToInstall(val apkPath: String, val needsInstallPermission: Boolean) : ApkDownloadState
    data class Failed(val reason: String) : ApkDownloadState
}

/**
 * Floating banner payload supporting P5 (Admin broadcasts) and P6 (Live Room Credentials unlock).
 */
data class AdminFloatingBannerPayload(
    val id: String,
    val category: String,
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val deepLinkRoute: String? = null,
    val bannerImageUrl: String? = null,
    val isRoomLive: Boolean = false,
    val isBroadcast: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

enum class AdminPushPriority {
    NONE,
    P1_MAINTENANCE,
    P2_MANDATORY_UPDATE,
    P3_SUSPENDED,
    P3_WARNING,
    P4_OPTIONAL_UPDATE,
    P5_FLOATING_BANNER,
    P6_ROOM_LIVE_BANNER
}

data class AdminPushUiState(
    val currentVersionCode: Int = 1,
    val currentVersionName: String = "",
    val systemStatus: SystemStatusConfig = SystemStatusConfig(),
    val androidRelease: AndroidReleaseConfig = AndroidReleaseConfig(),
    val isAdmin: Boolean = false,
    val broadcasts: List<AdminBroadcast> = emptyList(),
    val seenBroadcastIds: Set<String> = emptySet(),
    val alerts: List<UserAccountAlert> = emptyList(),
    val roomCredentialsByMatch: Map<String, LiveRoomCredentials> = emptyMap(),
    val activeFloatingBanner: AdminFloatingBannerPayload? = null,
    val dismissedUpdateVersionCode: Int = 0,
    val isCheckingMaintenance: Boolean = false,
    val isAcknowledgingAlert: Boolean = false,
    val apkDownloadState: ApkDownloadState = ApkDownloadState.Idle
) {
    /** P1: Maintenance kill-switch (bypassed ONLY if allowAdminBypass && isAdmin). */
    val showMaintenanceGate: Boolean
        get() = systemStatus.maintenanceMode && !(systemStatus.allowAdminBypass && isAdmin)

    /** P2: Mandatory force-update gate. */
    val showMandatoryUpdate: Boolean
        get() {
            val r = androidRelease
            if (r.latestVersionCode <= 0 && r.minSupportedVersionCode <= 0) return false
            val belowMin = r.minSupportedVersionCode > 0 && currentVersionCode < r.minSupportedVersionCode
            val mandatoryNewer = r.isMandatory && r.latestVersionCode > currentVersionCode
            return belowMin || mandatoryNewer
        }

    /** P3: Active account suspension alert (also locks Join & Withdraw buttons). */
    val activeSuspensionAlert: UserAccountAlert?
        get() = alerts.firstOrNull { it.isSuspended }

    val isAccountSuspended: Boolean
        get() = activeSuspensionAlert != null

    /** P3: Active unacknowledged WARNING alert requiring user acknowledgement. */
    val activeWarningAlert: UserAccountAlert?
        get() = alerts.firstOrNull { it.isUnacknowledgedWarning }

    /** P4: Optional dismissible update (once per latestVersionCode). */
    val showOptionalUpdate: Boolean
        get() {
            val r = androidRelease
            return r.latestVersionCode > currentVersionCode &&
                !showMandatoryUpdate &&
                dismissedUpdateVersionCode < r.latestVersionCode
        }

    /** Strict single highest-priority gate active right now (P1 blocks P2 blocks P3 ...). */
    val activePriority: AdminPushPriority
        get() = when {
            showMaintenanceGate -> AdminPushPriority.P1_MAINTENANCE
            showMandatoryUpdate -> AdminPushPriority.P2_MANDATORY_UPDATE
            activeSuspensionAlert != null -> AdminPushPriority.P3_SUSPENDED
            activeWarningAlert != null -> AdminPushPriority.P3_WARNING
            showOptionalUpdate -> AdminPushPriority.P4_OPTIONAL_UPDATE
            activeFloatingBanner?.isRoomLive == true -> AdminPushPriority.P6_ROOM_LIVE_BANNER
            activeFloatingBanner != null -> AdminPushPriority.P5_FLOATING_BANNER
            else -> AdminPushPriority.NONE
        }
}

private fun parseFlexibleString(raw: Any?): String = when (raw) {
    null -> ""
    is String -> raw.trim()
    else -> raw.toString().trim()
}

private fun parseFlexibleInt(raw: Any?, default: Int = 0): Int = when (raw) {
    is Number -> raw.toInt()
    is String -> raw.trim().toIntOrNull() ?: raw.trim().toDoubleOrNull()?.toInt() ?: default
    else -> default
}

private fun parseFlexibleBoolean(raw: Any?, default: Boolean = false): Boolean = when (raw) {
    is Boolean -> raw
    is Number -> raw.toInt() != 0
    is String -> when (raw.trim().lowercase()) {
        "true", "1", "yes" -> true
        "false", "0", "no" -> false
        else -> default
    }
    else -> default
}

private fun parseFlexibleMillis(raw: Any?): Long = when (raw) {
    is Number -> raw.toLong()
    is Timestamp -> raw.toDate().time
    is String -> {
        val trimmed = raw.trim()
        trimmed.toLongOrNull()
            ?: runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
            ?: 0L
    }
    else -> 0L
}
