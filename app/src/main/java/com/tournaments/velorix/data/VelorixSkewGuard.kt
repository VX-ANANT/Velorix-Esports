package com.tournaments.velorix.data

import com.google.firebase.Timestamp
import kotlin.math.abs

/**
 * Frontend <-> Backend Skew Protection:
 * - Server clock offset tracking so phones with skewed local clocks still compute accurate
 *   IST Daily Check-In dates and T-15 Room Vault countdowns.
 * - Schema / app-version compatibility checks (`minSupportedVersionCode` / `schemaVersion`).
 * - Finite numeric & slot-count integrity guards against stale or partial admin edits.
 */
object VelorixSkewGuard {

    /** Client schema version written & expected by this Android build. */
    const val SUPPORTED_SCHEMA_VERSION = 1

    /** Ignore implausible server clock deltas (> 7 days) so corrupt docs can never poison time. */
    private const val MAX_TRUSTED_OFFSET_MS = 7L * 24L * 60L * 60L * 1000L

    @Volatile
    private var serverClockOffsetMs: Long = 0L

    @Volatile
    private var lastServerSampleMs: Long = 0L

    @Volatile
    var lastVersionSkewLabel: String = "Synced (v$SUPPORTED_SCHEMA_VERSION)"
        private set

    /**
     * Records a confirmed server timestamp (only call when `!snap.metadata.hasPendingWrites()`
     * and the timestamp is fresh within the last 2 minutes) to estimate `serverNow - localNow`.
     */
    fun observeFreshServerTimestamp(serverTs: Timestamp?) {
        val serverMs = serverTs?.toDate()?.time ?: return
        val localMs = System.currentTimeMillis()
        val delta = serverMs - localMs
        // Only trust deltas from recent writes (prevents historical doc timestamps from biasing clock)
        if (abs(delta) in 0L..MAX_TRUSTED_OFFSET_MS && abs(delta) < 15 * 60 * 1000L) {
            if (lastServerSampleMs == 0L || abs(delta - serverClockOffsetMs) < 120_000L) {
                serverClockOffsetMs = delta
                lastServerSampleMs = localMs
            }
        }
    }

    /** Server-aligned epoch millis (falls back to device clock if no server sample yet). */
    fun nowServerMillis(): Long = System.currentTimeMillis() + serverClockOffsetMs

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
