package com.tournaments.velorix.fcm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

/**
 * Handles inline interactive actions from FCM notifications (e.g. 1-tap Mute Invites).
 */
class VelorixNotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MUTE_HOURLY_INVITES = "com.tournaments.velorix.ACTION_MUTE_HOURLY_INVITES"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MUTE_HOURLY_INVITES) {
            VelorixFcmManager.setHourlyInvitesEnabled(context, false)
            val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
            if (notifId != -1) {
                NotificationManagerCompat.from(context).cancel(notifId)
            }
            Toast.makeText(context, "Hourly play invites muted. Re-enable in Settings.", Toast.LENGTH_SHORT).show()
        }
    }
}
