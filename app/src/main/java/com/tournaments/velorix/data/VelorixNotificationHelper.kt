package com.tournaments.velorix.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tournaments.velorix.MainActivity
import com.tournaments.velorix.R

/**
 * Native Android system tray notification manager for Velorix.
 * Creates a high-importance channel matching the Cloud Functions FCM payload
 * (`channelId = "velorix_room_unlocks"`) and posts alerts ONLY for matches
 * the current player has actually joined.
 */
object VelorixNotificationHelper {

    const val CHANNEL_ROOM_UNLOCKS = "velorix_room_unlocks"
    const val CHANNEL_GENERAL = "velorix_updates"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val roomChannel = NotificationChannel(
            CHANNEL_ROOM_UNLOCKS,
            "Room ID & Password Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant alerts when Room ID and Password unlock for matches you joined."
            enableVibration(true)
            enableLights(true)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_GENERAL,
            "Match & Account Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Slot confirmations, bracket locks, and wallet settlement updates."
        }

        manager.createNotificationChannel(roomChannel)
        manager.createNotificationChannel(updatesChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun postJoinedRoomUnlocked(
        context: Context,
        tournamentId: String,
        title: String,
        roomId: String,
        roomPassword: String
    ) {
        if (tournamentId.isBlank() || roomId.isBlank()) return
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("velorix_route", "TOURNAMENT:$tournamentId")
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(
            context,
            tournamentId.hashCode(),
            launchIntent,
            pendingFlags
        )

        val passLabel = roomPassword.ifBlank { "Open" }
        val body = "Room ID $roomId · Pass $passLabel — tap to open your Match Pass."
        val notification = NotificationCompat.Builder(context, CHANNEL_ROOM_UNLOCKS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Room Live · $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("room_$tournamentId").hashCode(), notification)
        }
    }
}
