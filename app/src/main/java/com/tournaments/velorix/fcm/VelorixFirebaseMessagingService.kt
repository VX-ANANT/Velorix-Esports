package com.tournaments.velorix.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tournaments.velorix.data.VelorixNotificationHelper

/**
 * Receives FCM messages (hourly interactive play invites, room unlocks strictly for
 * joined & paid players, winner celebrations, wallet settlements, broadcasts & alerts)
 * and renders rich interactive Android notifications with deep links and action buttons.
 */
class VelorixFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        VelorixFcmManager.saveTokenIfSignedIn(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val rawType = data["type"]?.uppercase().orEmpty()
        val type = when (rawType) {
            "RESULT", "VICTORY", "WINNER" -> "MATCH_RESULT"
            else -> rawType
        }

        // Respect per-category player notification toggles
        if (type == "HOURLY_INVITE" && !VelorixFcmManager.isHourlyInvitesEnabled(applicationContext)) {
            return
        }
        if ((type == "ROOM_REVEAL" || type == "LOBBY_LOCKED") && !VelorixFcmManager.isRoomAlertsEnabled(applicationContext)) {
            return
        }

        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.title
            ?: "Velorix Esports"
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.body
            ?: "Open VeloRix to check live matches & updates."
        val tournamentId = data["tournamentId"]?.trim().orEmpty()
        val rawRoute = data["actionRoute"]?.trim().orEmpty()
        val actionRoute = when {
            rawRoute.isNotBlank() && !rawRoute.contains(":") && tournamentId.isNotBlank() && rawRoute == tournamentId ->
                "TOURNAMENT:$tournamentId"
            rawRoute.isNotBlank() -> rawRoute
            tournamentId.isNotBlank() -> "TOURNAMENT:$tournamentId"
            else -> "HOME"
        }
        val actionLabel = data["actionLabel"]?.takeIf { it.isNotBlank() } ?: when (type) {
            "ROOM_REVEAL" -> "Open Lobby"
            "MATCH_RESULT" -> "View Victory Card"
            "HOURLY_INVITE", "NEW_TOURNAMENT" -> "Play Now"
            "WALLET" -> "Open Wallet"
            "TICKET_UPDATE" -> "Open Support"
            else -> "Open"
        }
        val channelId = data["channelId"]?.takeIf { it.isNotBlank() } ?: when (type) {
            "ROOM_REVEAL", "LOBBY_LOCKED", "MATCH_RESULT", "ACCOUNT_ALERT" -> VelorixNotificationHelper.CHANNEL_ROOM_UNLOCKS
            "HOURLY_INVITE", "NEW_TOURNAMENT" -> VelorixNotificationHelper.CHANNEL_ARENA_INVITES
            else -> VelorixNotificationHelper.CHANNEL_GENERAL
        }
        val imageUrl = data["imageUrl"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.imageUrl?.toString()
        val showMuteAction = type == "HOURLY_INVITE" || data["secondaryAction"] == "MUTE_INVITES"
        val notifId = when {
            type == "ROOM_REVEAL" && !data["tournamentId"].isNullOrBlank() -> ("room_${data["tournamentId"]}").hashCode()
            type == "MATCH_RESULT" && !data["tournamentId"].isNullOrBlank() -> ("result_${data["tournamentId"]}").hashCode()
            type == "HOURLY_INVITE" -> "velorix_hourly_invite".hashCode()
            else -> (message.messageId ?: "$title$body${System.currentTimeMillis()}").hashCode()
        }

        VelorixNotificationHelper.postInteractiveNotification(
            context = applicationContext,
            notificationId = notifId,
            channelId = channelId,
            title = title,
            body = body,
            actionRoute = actionRoute,
            actionLabel = actionLabel,
            imageUrl = imageUrl,
            includeMuteInvitesAction = showMuteAction
        )
    }
}
