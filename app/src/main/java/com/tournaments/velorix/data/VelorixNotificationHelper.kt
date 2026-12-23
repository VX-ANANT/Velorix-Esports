package com.tournaments.velorix.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tournaments.velorix.MainActivity
import com.tournaments.velorix.R
import com.tournaments.velorix.fcm.VelorixNotificationActionReceiver
import java.net.HttpURLConnection
import java.net.URL

/**
 * Native Android system tray notification manager for Velorix.
 * Creates three channels matching Cloud Functions FCM payloads:
 * - `velorix_room_unlocks` (HIGH): Room ID/Password (joined & paid only) + Winner Results + Urgent alerts
 * - `velorix_arena_invites` (HIGH): Hourly interactive invites & new tournament openings
 * - `velorix_updates` (DEFAULT): Deposits, withdrawals, support replies & general updates
 */
object VelorixNotificationHelper {

    const val CHANNEL_ROOM_UNLOCKS = "velorix_room_unlocks"
    const val CHANNEL_ARENA_INVITES = "velorix_arena_invites"
    const val CHANNEL_GENERAL = "velorix_updates"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val roomChannel = NotificationChannel(
            CHANNEL_ROOM_UNLOCKS,
            "Room ID, Winner & Urgent Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant alerts when Room ID & Password unlock (joined & paid players only), match results finalize, or priority account notices arrive."
            enableVibration(true)
            enableLights(true)
        }

        val invitesChannel = NotificationChannel(
            CHANNEL_ARENA_INVITES,
            "Hourly Arena Invites & Challenges",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hourly interactive invites showcasing open prize pools, slots, and daily rewards."
            enableVibration(true)
            enableLights(true)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_GENERAL,
            "Wallet, Support & Account Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Deposit verifications, withdrawal settlements, ticket replies, and bracket updates."
        }

        manager.createNotificationChannel(roomChannel)
        manager.createNotificationChannel(invitesChannel)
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
        val passLabel = roomPassword.ifBlank { "Open" }
        val body = "Room ID $roomId · Pass $passLabel — tap to open your Match Pass."
        postInteractiveNotification(
            context = context,
            notificationId = ("room_$tournamentId").hashCode(),
            channelId = CHANNEL_ROOM_UNLOCKS,
            title = "Room Live · $title",
            body = body,
            actionRoute = "TOURNAMENT:$tournamentId",
            actionLabel = "Open Lobby",
            imageUrl = null,
            includeMuteInvitesAction = false
        )
    }

    fun postInteractiveNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        actionRoute: String = "HOME",
        actionLabel: String = "Open",
        imageUrl: String? = null,
        includeMuteInvitesAction: Boolean = false
    ) {
        if (title.isBlank() && body.isBlank()) return
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val safeChannel = when (channelId) {
            CHANNEL_ROOM_UNLOCKS, CHANNEL_ARENA_INVITES, CHANNEL_GENERAL -> channelId
            else -> CHANNEL_ARENA_INVITES
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("velorix_route", actionRoute)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            pendingFlags
        )

        val bannerBitmap = if (!imageUrl.isNullOrBlank() && imageUrl.startsWith("https://")) {
            fetchBitmapSafely(imageUrl)
        } else {
            null
        }

        val builder = NotificationCompat.Builder(context, safeChannel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Velorix Esports" })
            .setContentText(body)
            .setPriority(
                if (safeChannel == CHANNEL_GENERAL) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setColor(0xFF0EA5E9.toInt())
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (bannerBitmap != null) {
            builder.setLargeIcon(bannerBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bannerBitmap)
                    .setBigContentTitle(title.ifBlank { "Velorix Esports" })
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        if (actionLabel.isNotBlank()) {
            val actionPendingIntent = PendingIntent.getActivity(
                context,
                notificationId + 17,
                launchIntent,
                pendingFlags
            )
            builder.addAction(0, actionLabel.take(24), actionPendingIntent)
        }

        if (includeMuteInvitesAction) {
            val muteIntent = Intent(context, VelorixNotificationActionReceiver::class.java).apply {
                action = VelorixNotificationActionReceiver.ACTION_MUTE_HOURLY_INVITES
                putExtra(VelorixNotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val mutePendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 31,
                muteIntent,
                pendingFlags
            )
            builder.addAction(0, "Mute Invites", mutePendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    private fun fetchBitmapSafely(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 4_000
                doInput = true
            }
            if (conn!!.responseCode in 200..299) {
                conn!!.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } else {
                null
            }
        }.getOrNull().also {
            runCatching { conn?.disconnect() }
        }
    }
}
