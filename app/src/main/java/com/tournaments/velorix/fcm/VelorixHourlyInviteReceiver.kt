package com.tournaments.velorix.fcm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives hourly AlarmManager triggers (and BOOT_COMPLETED) to keep interactive
 * arena invitations firing every 1 hour on the free Firebase Spark plan.
 */
class VelorixHourlyInviteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            VelorixHourlyInviteScheduler.ACTION_FIRE_HOURLY_INVITE -> {
                VelorixHourlyInviteScheduler.fireNow(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                VelorixHourlyInviteScheduler.scheduleIfEnabled(context)
            }
        }
    }
}
