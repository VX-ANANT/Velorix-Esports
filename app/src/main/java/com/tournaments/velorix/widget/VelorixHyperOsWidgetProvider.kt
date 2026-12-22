package com.tournaments.velorix.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.tournaments.velorix.MainActivity
import com.tournaments.velorix.R
import com.tournaments.velorix.data.Tournament
import com.tournaments.velorix.data.VelorixUtils
import org.json.JSONArray
import org.json.JSONObject

/**
 * Live Velorix HyperOS Match Radar Widget matching authentic widget_hyperos_match_card.xml.
 * Synced directly from active Firestore tournaments via SharedPreferences cache.
 */
class VelorixHyperOsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_CYCLE_MATCH = "com.tournaments.velorix.ACTION_CYCLE_WIDGET_MATCH"
        const val ACTION_REFRESH_WIDGET = "com.tournaments.velorix.ACTION_REFRESH_WIDGET"
        const val ACTION_LAUNCH_GAME = "com.tournaments.velorix.ACTION_LAUNCH_GAME"
        private const val EXTRA_GAME_NAME = "extra_game_name"
        private const val PREFS_NAME = "velorix_hyperos_widget_cache"
        private const val KEY_MATCHES_JSON = "cached_matches_json"
        private const val KEY_CURRENT_INDEX = "current_match_index"

        fun syncMatchesToWidget(context: Context, tournaments: List<Tournament>) {
            val active = tournaments
                .filter { it.status != "CANCELLED" && it.status != "COMPLETED" }
                .ifEmpty { tournaments.take(5) }
                .take(8)

            val arr = JSONArray()
            active.forEach { t ->
                arr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("game", t.game)
                        put("format", t.format)
                        put("mapType", t.mapType)
                        put("status", t.status)
                        put("prizePool", t.prizePool)
                        put("killBounty", t.killBounty)
                        put("entryFee", t.entryFee)
                        put("filledSlots", t.filledSlots)
                        put("maxSlots", t.maxSlots)
                        put("roomId", t.roomId)
                        put("roomPassword", t.roomPassword)
                    }
                )
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_MATCHES_JSON, arr.toString()).apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VelorixHyperOsWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                ids.forEach { id -> updateSingleWidget(context, manager, id) }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_MATCHES_JSON, "[]") ?: "[]"
            val arr = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
            val count = arr.length()

            val views = RemoteViews(context.packageName, R.layout.widget_hyperos_match_card)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                widgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)
            views.setOnClickPendingIntent(R.id.widget_action_btn, openAppPi)

            // Cycle match button
            val cycleIntent = Intent(context, VelorixHyperOsWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_MATCH
            }
            val cyclePi = PendingIntent.getBroadcast(
                context,
                widgetId + 1000,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_cycle_btn, cyclePi)

            // Refresh button
            val refreshIntent = Intent(context, VelorixHyperOsWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                widgetId + 2000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

            if (count == 0) {
                views.setTextViewText(R.id.widget_brand_tag, "VELORIX • RADAR")
                views.setTextViewText(R.id.widget_status_badge, "● STANDBY")
                views.setTextColor(R.id.widget_status_badge, Color.parseColor("#FF94A3B8"))
                views.setInt(R.id.widget_status_badge, "setBackgroundResource", R.drawable.bg_hyperos_widget_badge)
                views.setTextViewText(R.id.widget_cycle_btn, "0/0")
                views.setTextViewText(R.id.widget_match_title, "Velorix Esports Arena")
                views.setTextViewText(R.id.widget_match_subtitle, "FREE FIRE MAX • BGMI • CODM")
                views.setTextViewText(R.id.widget_metric_1_val, "LIVE RADAR")
                views.setTextViewText(R.id.widget_metric_2_val, "1 VT = ₹1")
                views.setTextViewText(R.id.widget_metric_3_val, "OPEN")
                views.setTextViewText(R.id.widget_room_creds, "OPEN APP TO SYNC LIVE LOBBIES")
                views.setViewVisibility(R.id.widget_launch_game_btn, View.GONE)
                views.setTextViewText(R.id.widget_action_btn, "OPEN")
            } else {
                val idx = prefs.getInt(KEY_CURRENT_INDEX, 0).mod(count)
                val obj = arr.getJSONObject(idx)
                val title = obj.optString("title", "Velorix Championship")
                val game = obj.optString("game", "Free Fire Max")
                val format = obj.optString("format", "Squad")
                val mapType = obj.optString("mapType", "Bermuda")
                val status = obj.optString("status", "UPCOMING")
                val prizePool = obj.optDouble("prizePool", 0.0)
                val killBounty = obj.optDouble("killBounty", 0.0)
                val entryFee = obj.optDouble("entryFee", 0.0)
                val filledSlots = obj.optInt("filledSlots", 0)
                val maxSlots = obj.optInt("maxSlots", 48)
                val roomId = obj.optString("roomId", "")
                val roomPass = obj.optString("roomPassword", "")
                val hasRoom = roomId.isNotBlank()

                views.setTextViewText(R.id.widget_brand_tag, "VELORIX • RADAR")
                views.setTextViewText(R.id.widget_cycle_btn, "${idx + 1}/$count ▸")
                views.setTextViewText(R.id.widget_match_title, title)
                views.setTextViewText(R.id.widget_match_subtitle, "${game.uppercase()} • ${format.uppercase()} • $mapType")
                views.setTextViewText(R.id.widget_metric_1_val, "PRIZE VT ${prizePool.toInt()}")
                views.setTextViewText(
                    R.id.widget_metric_2_val,
                    if (killBounty > 0) "KILL VT ${killBounty.toInt()}" else "RANK PRIZE"
                )
                views.setTextViewText(
                    R.id.widget_metric_3_val,
                    if (entryFee <= 0.0) "FREE" else "ENTRY VT ${entryFee.toInt()}"
                )

                if (hasRoom || status == "LIVE_SCRIM" || status == "LIVE") {
                    views.setTextViewText(R.id.widget_status_badge, "● ROOM LIVE")
                    views.setTextColor(R.id.widget_status_badge, Color.parseColor("#FF34D399"))
                    views.setInt(R.id.widget_status_badge, "setBackgroundResource", R.drawable.bg_hyperos_widget_badge_live)
                } else {
                    views.setTextViewText(R.id.widget_status_badge, "● ${status.replace("_", " ")}")
                    views.setTextColor(R.id.widget_status_badge, Color.parseColor("#FFFBBF24"))
                    views.setInt(R.id.widget_status_badge, "setBackgroundResource", R.drawable.bg_hyperos_widget_badge)
                }

                if (hasRoom) {
                    views.setTextViewText(R.id.widget_room_creds, "ID: $roomId • PASS: ${roomPass.ifBlank { "OPEN" }}")
                    views.setViewVisibility(R.id.widget_launch_game_btn, View.VISIBLE)
                    views.setTextViewText(R.id.widget_action_btn, "PASS")

                    val launchIntent = Intent(context, VelorixHyperOsWidgetProvider::class.java).apply {
                        action = ACTION_LAUNCH_GAME
                        putExtra(EXTRA_GAME_NAME, game)
                    }
                    val launchPi = PendingIntent.getBroadcast(
                        context,
                        widgetId + 3000,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_launch_game_btn, launchPi)
                } else {
                    views.setTextViewText(R.id.widget_room_creds, "SLOTS $filledSlots/$maxSlots • TAP TO JOIN")
                    views.setViewVisibility(R.id.widget_launch_game_btn, View.GONE)
                    views.setTextViewText(R.id.widget_action_btn, "JOIN")
                }
            }

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, VelorixHyperOsWidgetProvider::class.java))
        when (intent.action) {
            ACTION_CYCLE_MATCH -> {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val next = prefs.getInt(KEY_CURRENT_INDEX, 0) + 1
                prefs.edit().putInt(KEY_CURRENT_INDEX, next).apply()
                ids.forEach { updateSingleWidget(context, manager, it) }
            }
            ACTION_REFRESH_WIDGET -> {
                ids.forEach { updateSingleWidget(context, manager, it) }
            }
            ACTION_LAUNCH_GAME -> {
                val game = intent.getStringExtra(EXTRA_GAME_NAME) ?: "Free Fire Max"
                if (!VelorixUtils.launchEsportsGame(context, game)) {
                    val fallback = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(fallback)
                }
            }
        }
    }
}
