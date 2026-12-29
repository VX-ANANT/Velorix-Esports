package com.tournaments.velorix.ui.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * Centralized 120 Hz interruptible spring physics for VeloRix Tournaments.
 *
 * Rules:
 * - Spatial springs drive position, scale, bounds, corner radius, and sheet drag.
 * - Effects springs drive alpha, scrims, and color crossfades with zero overshoot.
 * - When [reduceMotion] is true, spatial overshoot is downgraded to a critically
 *   damped settle (dampingRatio = 1f) while remaining smoothly interruptible.
 */
object VeloRixMotion {

    /** Snappy spatial spring for pills, toasts, icon presses, and tight transitions (~140ms settle). */
    fun <T> fastSpatial(reduceMotion: Boolean = false): SpringSpec<T> = spring(
        dampingRatio = if (reduceMotion) Spring.DampingRatioNoBouncy else 0.88f,
        stiffness = 1100f
    )

    /** Primary spatial spring for card morphs, navigation slides, and bottom sheets (~200ms settle). */
    fun <T> defaultSpatial(reduceMotion: Boolean = false): SpringSpec<T> = spring(
        dampingRatio = if (reduceMotion) Spring.DampingRatioNoBouncy else 0.90f,
        stiffness = 620f
    )

    /** Zero-overshoot effects spring for alpha fades, scrims, and color crossfades (~110ms settle). */
    fun <T> fastEffects(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1400f
    )

    /** Smooth zero-overshoot effects spring for backdrop depth & larger scrim transitions (~160ms settle). */
    fun <T> defaultEffects(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 700f
    )
}
