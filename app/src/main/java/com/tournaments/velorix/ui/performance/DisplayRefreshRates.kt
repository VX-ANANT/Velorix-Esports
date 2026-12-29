package com.tournaments.velorix.ui.performance

import android.app.Activity
import android.os.Build
import android.view.Display
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Hardware display refresh-rate detection & application helper, modelled 1:1 on
 * BitChord's `ui/performance/DisplayRefreshRates.kt`.
 */
object DisplayRefreshRates {

    const val PREF_HIGH_PERFORMANCE_MODE = "high_performance_mode"
    const val PREF_TARGET_REFRESH_RATE_HZ = "target_refresh_rate_hz"

    val defaultRateOptions: List<Int> = listOf(60, 90, 120)

    @Suppress("DEPRECATION")
    private fun activeDisplay(activity: Activity): Display? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            activity.windowManager.defaultDisplay
        }
    }.getOrNull()

    /**
     * Returns rounded refresh rates supported by the display at its current physical resolution.
     */
    fun supportedRates(activity: Activity): List<Int> {
        val display = activeDisplay(activity) ?: return listOf(60)
        val currentMode = display.mode ?: return listOf(60)
        val rates = display.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .map { it.refreshRate.roundToInt() }
            .filter { it >= 50 }
            .distinct()
            .sorted()
        return if (rates.isEmpty()) listOf(60) else rates
    }

    /**
     * Applies the requested refresh rate to the Activity window.
     * - When [highPerformanceMode] is false, requests standard 60 Hz mode to conserve battery.
     * - When [highPerformanceMode] is true, selects the supported mode closest to [targetHz]
     *   (never exceeding it unless the hardware minimum is higher) via `preferredDisplayModeId`
     *   and `preferredRefreshRate` (API 30+).
     */
    fun apply(
        activity: Activity,
        highPerformanceMode: Boolean,
        targetHz: Int
    ): Int {
        val desiredHz = if (highPerformanceMode) targetHz.coerceIn(60, 144) else 60
        runCatching {
            val display = activeDisplay(activity) ?: return desiredHz
            val currentMode = display.mode ?: return desiredHz
            val matchingModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            if (matchingModes.isEmpty()) return desiredHz

            val chosenMode = if (highPerformanceMode) {
                matchingModes.minWithOrNull(
                    compareBy<Display.Mode> { abs(it.refreshRate - desiredHz.toFloat()) }
                        .thenByDescending { it.refreshRate }
                )
            } else {
                matchingModes.minWithOrNull(
                    compareBy<Display.Mode> { abs(it.refreshRate - 60f) }
                        .thenBy { it.refreshRate }
                )
            } ?: return desiredHz

            val window = activity.window ?: return desiredHz
            val params = window.attributes
            var changed = false
            if (params.preferredDisplayModeId != chosenMode.modeId) {
                params.preferredDisplayModeId = chosenMode.modeId
                changed = true
            }
            if (abs(params.preferredRefreshRate - chosenMode.refreshRate) > 0.5f) {
                params.preferredRefreshRate = chosenMode.refreshRate
                changed = true
            }
            if (changed) {
                window.attributes = params
            }
            return chosenMode.refreshRate.roundToInt()
        }
        return desiredHz
    }
}
