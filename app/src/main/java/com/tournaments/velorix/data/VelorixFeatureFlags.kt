package com.tournaments.velorix.data

/**
 * Compile-time feature flags to keep v1.0 launch focused on rock-solid,
 * end-to-end functional flows while keeping beta extras cleanly recoverable.
 */
object VelorixFeatureFlags {
    /** Hide unfinished promo voucher, invite-code stub, and beta AI button in v1.0. */
    const val ENABLE_BETA_EXTRAS: Boolean = false
}
