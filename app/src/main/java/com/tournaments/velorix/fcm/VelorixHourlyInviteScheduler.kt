package com.tournaments.velorix.fcm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.VelorixNotificationHelper
import com.tournaments.velorix.data.VelorixUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/**
 * Zero-cost on-device hourly invite scheduler that works on the FREE Firebase Spark plan
 * (no Blaze plan or Cloud Scheduler required). Fires an attractive, interactive invite
 * notification every 1 hour highlighting live open tournaments cached from Firestore
 * or rotating time-of-day esports invites.
 */
object VelorixHourlyInviteScheduler {

    private const val PREF_CACHED_OPEN_TOURNEYS = "cached_open_tournaments_json"
    private const val PREF_INVITE_INDEX = "hourly_invite_rotation_idx"
    private const val ALARM_REQUEST_CODE = 7071
    const val ACTION_FIRE_HOURLY_INVITE = "com.tournaments.velorix.ACTION_FIRE_HOURLY_INVITE"

    private data class InviteCopy(
        val title: String,
        val body: String,
        val actionLabel: String,
        val actionRoute: String
    )

    private val ROTATING_TEMPLATES = listOf(
        InviteCopy("Ready to Drop In, Champion?", "Fresh scrims & prize lobbies are open right now. Lock your slot before it fills up!", "Play Now", "MATCHES"),
        InviteCopy("Your Next Booyah Starts Now", "Top players are queuing up. Jump in, rack up kills, and climb the leaderboard!", "Browse Matches", "MATCHES"),
        InviteCopy("Daily Combat Tokens Waiting!", "Check in now to grab +10 free tokens and convert them into Bonus VT.", "Claim Bonus", "MISSIONS"),
        InviteCopy("Clutch Time on VeloRix", "Solo, Duo & Squad custom rooms are waiting. Pick your favourite slot number!", "Pick a Slot", "MATCHES"),
        InviteCopy("Prize Pool Action Is Heating Up", "Skill-based arenas with live room unlock alerts for joined & paid players only.", "Join Arena", "MATCHES"),
        InviteCopy("Don't Miss This Hour's Lobby", "One match can change your season rank. Open VeloRix and check who's locked in!", "Open App", "HOME"),
        InviteCopy("Leaderboard Movers Wanted", "Got sharp aim today? Drop into a verified custom match and win your Victory Card!", "Play Match", "MATCHES"),
        InviteCopy("Quick Scrim Break?", "Got 15 minutes? Jump into a fast-action clash for kill bounties & podium VT.", "Enter Lobby", "MATCHES"),
        InviteCopy("Slots Are Filling Fast", "Reserve your seat now before Room ID & Password unlock!", "Grab Slot", "MATCHES"),
        InviteCopy("Level Up Your Esports Passport", "Every kill and podium finish updates your official shareable Victory Card.", "Play Now", "MATCHES"),
        InviteCopy("Fair Play Arena Is Open", "Zero emulators. Zero teaming. Pure skill. Step in and take the crown!", "Compete Now", "MATCHES"),
        InviteCopy("Prime Squad Hours on VeloRix", "Bring your duo or dominate solo in live custom rooms!", "View Rooms", "MATCHES")
    )

    fun cacheOpenTournaments(context: Context, tournaments: List<Tournament>) {
        val open = tournaments
            .filter { it.status.equals("UPCOMING", ignoreCase = true) && it.filledSlots < it.maxSlots }
            .take(12)
        val arr = JSONArray()
        open.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("entryFee", t.entryFee)
                    put("prizePool", t.prizePool)
                    put("maxSlots", t.maxSlots)
                    put("filledSlots", t.filledSlots)
                    put("bannerUrl", t.bannerUrl)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(VelorixFcmManager.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_CACHED_OPEN_TOURNEYS, arr.toString())
            .apply()
    }

    fun scheduleIfEnabled(context: Context) {
        val appContext = context.applicationContext
        if (!VelorixFcmManager.isHourlyInvitesEnabled(appContext)) {
            cancel(appContext)
            return
        }
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = buildAlarmPendingIntent(appContext)
        val triggerAtMillis = System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                AlarmManager.INTERVAL_HOUR,
                pending
            )
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            alarmManager.cancel(buildAlarmPendingIntent(appContext))
        }
    }

    fun fireNow(context: Context) {
        val appContext = context.applicationContext
        if (!VelorixFcmManager.isHourlyInvitesEnabled(appContext)) return
        if (!VelorixNotificationHelper.hasNotificationPermission(appContext)) return

        val prefs = appContext.getSharedPreferences(VelorixFcmManager.PREFS_NAME, Context.MODE_PRIVATE)
        val idx = prefs.getInt(PREF_INVITE_INDEX, 0)
        prefs.edit().putInt(PREF_INVITE_INDEX, (idx + 1) % 240).apply()

        val istHour = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).get(Calendar.HOUR_OF_DAY)
        val timeTag = when (istHour) {
            in 5..11 -> "Morning Warm-Up"
            in 12..16 -> "Afternoon Clash"
            in 17..21 -> "Prime Arena Hours"
            else -> "Late-Night Grind"
        }

        val cachedJson = prefs.getString(PREF_CACHED_OPEN_TOURNEYS, null)
        val openList = runCatching { JSONArray(cachedJson ?: "[]") }.getOrNull()

        if (openList != null && openList.length() > 0) {
            val pick = openList.optJSONObject(idx % openList.length())
            if (pick != null) {
                val id = pick.optString("id")
                val title = pick.optString("title", "Custom Arena").take(54)
                val entryFee = pick.optDouble("entryFee", 0.0)
                val prizePool = pick.optDouble("prizePool", 0.0)
                val maxSlots = pick.optInt("maxSlots", 48).coerceAtLeast(2)
                val filledSlots = pick.optInt("filledSlots", 0).coerceAtLeast(0)
                val left = (maxSlots - filledSlots).coerceAtLeast(0)
                val feeLabel = if (entryFee > 0.0) "Entry ${VelorixUtils.formatVt(entryFee)}" else "FREE Entry"
                val prefix = if (left <= 8) "Final Slots!" else "Live Lobby Open!"
                val bannerUrl = pick.optString("bannerUrl").takeIf { it.startsWith("https://") }

                VelorixNotificationHelper.postInteractiveNotification(
                    context = appContext,
                    notificationId = "velorix_hourly_invite".hashCode(),
                    channelId = VelorixNotificationHelper.CHANNEL_ARENA_INVITES,
                    title = "$prefix $title",
                    body = "$timeTag · Prize ${VelorixUtils.formatVt(prizePool)} · $feeLabel · $left slot${if (left == 1) "" else "s"} left. Tap to play!",
                    actionRoute = if (id.isNotBlank()) "TOURNAMENT:$id" else "MATCHES",
                    actionLabel = "Join Slot",
                    imageUrl = bannerUrl,
                    includeMuteInvitesAction = true
                )
                return
            }
        }

        val tpl = ROTATING_TEMPLATES[idx % ROTATING_TEMPLATES.size]
        VelorixNotificationHelper.postInteractiveNotification(
            context = appContext,
            notificationId = "velorix_hourly_invite".hashCode(),
            channelId = VelorixNotificationHelper.CHANNEL_ARENA_INVITES,
            title = tpl.title,
            body = "$timeTag — ${tpl.body}",
            actionRoute = tpl.actionRoute,
            actionLabel = tpl.actionLabel,
            imageUrl = null,
            includeMuteInvitesAction = true
        )
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, VelorixHourlyInviteReceiver::class.java).apply {
            action = ACTION_FIRE_HOURLY_INVITE
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
