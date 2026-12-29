package com.tournaments.velorix.data

import android.os.SystemClock
import com.google.firebase.Timestamp
import kotlin.math.abs

/**
 * Frontend <-> Backend Skew Protection:
 * - Server clock offset tracking anchored to `SystemClock.elapsedRealtime()` so device wall-clock
 *   jumps cannot skew IST Daily Check-In dates, T-15 Room Vault countdowns, T-30 leave locks,
 *   or cooling-off expiry checks.
 * - Schema / app-version compatibility checks (`minSupportedVersionCode` / `schemaVersion`).
 * - Finite numeric & slot-count integrity guards against stale or partial admin edits.
 */
object VelorixSkewGuard {

    /** Client schema version written & expected by this Android build. */
    const val SUPPORTED_SCHEMA_VERSION = 1

    /** Ignore implausible server clock deltas (> 7 days) so corrupt docs can never poison time. */
    private const val MAX_TRUSTED_OFFSET_MS = 7L * 24L * 60L * 60L * 1000L

    /** Passive snapshot reads only seed offset when close to local clock (avoids historical doc bias). */
    private const val PASSIVE_MAX_OFFSET_MS = 15L * 60L * 1000L

    /** Window after a client-initiated server write in which its returned serverTimestamp is trusted. */
    private const val FRESH_WRITE_WINDOW_MS = 30_000L

    @Volatile
    private var serverClockOffsetMs: Long = 0L

    @Volatile
    private var anchoredServerMs: Long = 0L

    @Volatile
    private var anchoredElapsedMs: Long = 0L

    @Volatile
    private var lastWriteInitiatedElapsedMs: Long = 0L

    @Volatile
    private var hasConfirmedWriteAnchor: Boolean = false

    @Volatile
    var lastVersionSkewLabel: String = "Synced (v$SUPPORTED_SCHEMA_VERSION)"
        private set

    private fun monotonicMillis(): Long = try {
        SystemClock.elapsedRealtime()
    } catch (_: Throwable) {
        System.currentTimeMillis()
    }

    /**
     * Marks that the client just submitted a Firestore write carrying `FieldValue.serverTimestamp()`.
     * The next non-cache, non-pending `updatedAt` snapshot received within 30s is treated as a
     * confirmed server clock sample — allowing safe anchoring even when the device clock is off by
     * more than 15 minutes.
     */
    fun markServerWritePending() {
        lastWriteInitiatedElapsedMs = monotonicMillis()
    }

    /**
     * Records a confirmed server timestamp (only call when `!snap.metadata.hasPendingWrites()`
     * and `!snap.metadata.isFromCache`). Anchors against `SystemClock.elapsedRealtime()` so
     * subsequent manual clock changes cannot skew time checks.
     */
    fun observeFreshServerTimestamp(serverTs: Timestamp?, confirmedFromWrite: Boolean = false) {
        val serverMs = serverTs?.toDate()?.time ?: return
        val localWallMs = System.currentTimeMillis()
        val nowElapsed = monotonicMillis()
        val delta = serverMs - localWallMs
        if (abs(delta) > MAX_TRUSTED_OFFSET_MS) return

        val pendingWriteElapsed = lastWriteInitiatedElapsedMs
        val isRecentClientWrite = confirmedFromWrite ||
            (pendingWriteElapsed > 0L && (nowElapsed - pendingWriteElapsed) in 0L..FRESH_WRITE_WINDOW_MS)

        if (isRecentClientWrite) {
            anchoredServerMs = serverMs
            anchoredElapsedMs = nowElapsed
            serverClockOffsetMs = delta
            hasConfirmedWriteAnchor = true
            lastWriteInitiatedElapsedMs = 0L
            return
        }

        // Passive document reads: only accept small deltas or refinements close to an existing anchor
        if (abs(delta) < PASSIVE_MAX_OFFSET_MS) {
            if (!hasConfirmedWriteAnchor) {
                if (anchoredServerMs == 0L || abs(serverMs - nowServerMillis()) < 120_000L) {
                    anchoredServerMs = serverMs
                    anchoredElapsedMs = nowElapsed
                    serverClockOffsetMs = delta
                }
            } else if (abs(serverMs - nowServerMillis()) < 120_000L) {
                anchoredServerMs = serverMs
                anchoredElapsedMs = nowElapsed
                serverClockOffsetMs = delta
            }
        }
    }

    /** True when the server clock offset has been confirmed from a server-generated timestamp. */
    fun hasServerAnchor(): Boolean = anchoredServerMs > 0L && anchoredElapsedMs > 0L

    /** Monotonic server-aligned epoch millis (falls back to device clock before first server sample). */
    fun nowServerMillis(): Long {
        val anchorSrv = anchoredServerMs
        val anchorElp = anchoredElapsedMs
        return if (anchorSrv > 0L && anchorElp > 0L) {
            val elapsedSinceAnchor = (monotonicMillis() - anchorElp).coerceAtLeast(0L)
            anchorSrv + elapsedSinceAnchor
        } else {
            System.currentTimeMillis() + serverClockOffsetMs
        }
    }

    /** Non-negative finite double sanitizer so NaN/Infinity/negative writes never distort balances. */
    fun safeNonNegative(value: Double, default: Double = 0.0): Double =
        if (value.isFinite()) value.coerceAtLeast(0.0) else default

    /** Clamps tournament filledSlots safely against participant count and maxSlots. */
    fun effectiveFilledSlots(reportedFilled: Int, participantsCount: Int, maxSlots: Int): Int {
        val safeMax = maxSlots.coerceAtLeast(1)
        return maxOf(reportedFilled.coerceAtLeast(0), participantsCount.coerceAtLeast(0)).coerceAtMost(safeMax)
    }

    enum class SkewSeverity { OK, SOFT_UPDATE, FORCE_UPDATE, SCHEMA_AHEAD }

    data class VersionSkewStatus(
        val severity: SkewSeverity,
        val summary: String
    )

    fun evaluateVersionSkew(
        currentVersionCode: Int,
        minSupportedVersionCode: Int,
        latestVersionCode: Int,
        backendSchemaVersion: Int = SUPPORTED_SCHEMA_VERSION
    ): VersionSkewStatus {
        val status = when {
            backendSchemaVersion > SUPPORTED_SCHEMA_VERSION -> VersionSkewStatus(
                severity = SkewSeverity.SCHEMA_AHEAD,
                summary = "Backend schema v$backendSchemaVersion > app v$SUPPORTED_SCHEMA_VERSION · update recommended"
            )
            minSupportedVersionCode > 0 && currentVersionCode < minSupportedVersionCode -> VersionSkewStatus(
                severity = SkewSeverity.FORCE_UPDATE,
                summary = "Update required (min v$minSupportedVersionCode, installed v$currentVersionCode)"
            )
            latestVersionCode > currentVersionCode -> VersionSkewStatus(
                severity = SkewSeverity.SOFT_UPDATE,
                summary = "Update available (v$latestVersionCode)"
            )
            else -> {
                val skewSec = serverClockOffsetMs / 1000L
                val clockNote = if (abs(skewSec) >= 5L) "clock ${if (skewSec > 0) "+" else ""}${skewSec}s" else "clock aligned"
                VersionSkewStatus(
                    severity = SkewSeverity.OK,
                    summary = "Synced (schema v$SUPPORTED_SCHEMA_VERSION · $clockNote)"
                )
            }
        }
        lastVersionSkewLabel = status.summary
        return status
    }
}
