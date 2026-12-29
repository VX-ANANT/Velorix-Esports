package com.tournaments.velorix.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Timestamp
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil

class VelorixRateLimitException(
    val action: VelorixRateLimiter.Action,
    val retryAfterMs: Long,
    message: String
) : IllegalStateException(message)

/**
 * Client-side per-UID cooldown throttler mirroring the locked Firestore Spark-plan
 * `request.time` rate-limit rules so players see immediate, friendly cooldown messages
 * instead of raw `PERMISSION_DENIED` errors.
 */
class VelorixRateLimiter(context: Context) {

    enum class Action(
        val key: String,
        val cooldownMs: Long,
        private val actionVerb: String
    ) {
        CHAT("chat", 5_000L, "sending another message"),
        TICKET("ticket", 300_000L, "submitting another ticket or report"),
        DEPOSIT("deposit", 600_000L, "creating another deposit order"),
        WITHDRAWAL("withdrawal", 600_000L, "requesting another withdrawal"),
        PROFILE_EDIT("profile_edit", 30_000L, "updating your profile again"),
        JOIN_LEAVE("join_leave", 10_000L, "joining or leaving a match"),
        DAILY_CHECK_IN("daily_check_in", 72_000_000L, "claiming your next daily check-in");

        fun friendlyMessage(remainingMs: Long): String {
            val formatted = formatDuration(remainingMs)
            return if (this == DAILY_CHECK_IN) {
                "Daily check-in already claimed. Please wait $formatted."
            } else {
                "Please wait $formatted before $actionVerb."
            }
        }
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val inMemory = ConcurrentHashMap<String, Long>()

    private fun prefKey(uid: String, action: Action): String = "${uid.trim()}:${action.key}"

    private fun readLastMillis(uid: String, action: Action): Long {
        val k = prefKey(uid, action)
        val mem = inMemory[k] ?: 0L
        val stored = prefs.getLong(k, 0L)
        return maxOf(mem, stored)
    }

    /**
     * Remaining cooldown in milliseconds (0L if action is permitted now).
     * Combines the persisted local timestamp with the server-confirmed `last*At` field
     * from `UserProfile` so cooldowns remain accurate across app reinstalls or devices.
     */
    fun remainingCooldownMs(
        uid: String,
        action: Action,
        serverLastAt: Timestamp? = null,
        nowMs: Long = VelorixSkewGuard.nowServerMillis()
    ): Long {
        val localLast = readLastMillis(uid, action)
        val serverLast = serverLastAt?.toDate()?.time ?: 0L
        val effectiveLast = maxOf(localLast, serverLast)
        if (effectiveLast <= 0L) return 0L
        val elapsed = nowMs - effectiveLast
        return if (elapsed in 0L until action.cooldownMs) {
            action.cooldownMs - elapsed
        } else {
            0L
        }
    }

    /** Returns `Result.failure(VelorixRateLimitException)` if still inside cooldown. */
    fun check(
        uid: String,
        action: Action,
        serverLastAt: Timestamp? = null,
        nowMs: Long = VelorixSkewGuard.nowServerMillis()
    ): Result<Unit> {
        val remaining = remainingCooldownMs(uid, action, serverLastAt, nowMs)
        return if (remaining > 0L) {
            Result.failure(
                VelorixRateLimitException(
                    action = action,
                    retryAfterMs = remaining,
                    message = action.friendlyMessage(remaining)
                )
            )
        } else {
            Result.success(Unit)
        }
    }

    /** Call ONLY after a Firestore write succeeds so failed validations don't lock the user out. */
    fun record(
        uid: String,
        action: Action,
        atMs: Long = VelorixSkewGuard.nowServerMillis()
    ) {
        val k = prefKey(uid, action)
        inMemory[k] = atMs
        prefs.edit().putLong(k, atMs).apply()
    }

    /** Clears stored cooldown timestamps for a signed-out/deleted account. */
    fun clearForUser(uid: String) {
        val prefix = "${uid.trim()}:"
        inMemory.keys.filter { it.startsWith(prefix) }.forEach { inMemory.remove(it) }
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "velorix_rate_limiter"

        internal fun formatDuration(remainingMs: Long): String {
            val totalSeconds = ceil(remainingMs.coerceAtLeast(1L) / 1000.0).toLong().coerceAtLeast(1L)
            return when {
                totalSeconds < 60L -> "${totalSeconds}s"
                totalSeconds < 3600L -> {
                    val mins = totalSeconds / 60L
                    val secs = totalSeconds % 60L
                    if (secs == 0L) "${mins}m" else "${mins}m ${secs}s"
                }
                else -> {
                    val hrs = totalSeconds / 3600L
                    val mins = (totalSeconds % 3600L) / 60L
                    if (mins == 0L) "${hrs}h" else "${hrs}h ${mins}m"
                }
            }
        }
    }
}
