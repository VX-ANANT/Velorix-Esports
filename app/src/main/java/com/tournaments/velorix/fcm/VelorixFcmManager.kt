package com.tournaments.velorix.fcm

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.tournaments.velorix.BuildConfig
import com.tournaments.velorix.R
import kotlinx.coroutines.tasks.await

/**
 * Manages FCM registration tokens (`users/{uid}/private/fcm_tokens`) and topic subscriptions:
 * - `velorix_all_players`: new tournaments & global announcements
 * - `velorix_hourly_invites`: attractive hourly play invitations (respects user toggle)
 */
object VelorixFcmManager {

    private const val TAG = "VelorixFcmManager"
    const val PREFS_NAME = "velorix_prefs"
    const val PREF_HOURLY_INVITES = "hourly_invites_enabled"
    const val PREF_ROOM_ALERTS = "room_alerts_enabled"
    const val PREF_LAST_TOKEN = "last_fcm_token"

    const val TOPIC_ALL_PLAYERS = "velorix_all_players"
    const val TOPIC_HOURLY_INVITES = "velorix_hourly_invites"

    fun isHourlyInvitesEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(PREF_HOURLY_INVITES, true)

    fun isRoomAlertsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(PREF_ROOM_ALERTS, true)

    suspend fun syncTokenAndTopics(context: Context, uid: String) {
        val appContext = context.applicationContext
        val messaging = FirebaseMessaging.getInstance()

        // Topic subscriptions keep hourly invites & new tournament alerts fast and scalable
        runCatching { messaging.subscribeToTopic(TOPIC_ALL_PLAYERS).await() }
            .onFailure { Log.w(TAG, "Topic subscribe failed ($TOPIC_ALL_PLAYERS): ${it.message}", it) }

        if (isHourlyInvitesEnabled(appContext)) {
            VelorixHourlyInviteScheduler.scheduleIfEnabled(appContext)
            runCatching { messaging.subscribeToTopic(TOPIC_HOURLY_INVITES).await() }
                .onFailure { Log.w(TAG, "Topic subscribe failed ($TOPIC_HOURLY_INVITES): ${it.message}", it) }
        } else {
            VelorixHourlyInviteScheduler.cancel(appContext)
            runCatching { messaging.unsubscribeFromTopic(TOPIC_HOURLY_INVITES).await() }
                .onFailure { Log.w(TAG, "Topic unsubscribe failed ($TOPIC_HOURLY_INVITES): ${it.message}", it) }
        }

        val token = runCatching { messaging.token.await() }
            .onFailure { Log.w(TAG, "FCM token fetch failed: ${it.message}", it) }
            .getOrNull()
        if (!token.isNullOrBlank()) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(PREF_LAST_TOKEN, token).apply()
            saveTokenToFirestore(appContext, uid, token)
        }
    }

    fun setHourlyInvitesEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(PREF_HOURLY_INVITES, enabled).apply()
        val messaging = FirebaseMessaging.getInstance()
        if (enabled) {
            VelorixHourlyInviteScheduler.scheduleIfEnabled(appContext)
            messaging.subscribeToTopic(TOPIC_HOURLY_INVITES)
                .addOnFailureListener { Log.w(TAG, "Hourly topic subscribe failed: ${it.message}", it) }
        } else {
            VelorixHourlyInviteScheduler.cancel(appContext)
            messaging.unsubscribeFromTopic(TOPIC_HOURLY_INVITES)
                .addOnFailureListener { Log.w(TAG, "Hourly topic unsubscribe failed: ${it.message}", it) }
        }
    }

    fun setRoomAlertsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(PREF_ROOM_ALERTS, enabled).apply()
    }

    fun saveTokenIfSignedIn(context: Context, token: String) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(PREF_LAST_TOKEN, token).apply()
        val uid = Firebase.auth.currentUser?.uid ?: return
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        db.collection("users").document(uid)
            .collection("private").document("fcm_tokens")
            .set(
                mapOf(
                    "tokens" to FieldValue.arrayUnion(token),
                    "platform" to "android",
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            .addOnFailureListener { Log.w(TAG, "Token refresh sync warning: ${it.message}", it) }
    }

    private suspend fun saveTokenToFirestore(context: Context, uid: String, token: String) {
        runCatching {
            val databaseId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            db.collection("users").document(uid)
                .collection("private").document("fcm_tokens")
                .set(
                    mapOf(
                        "tokens" to FieldValue.arrayUnion(token),
                        "platform" to "android",
                        "appVersion" to BuildConfig.VERSION_NAME,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                .await()
        }.onFailure {
            Log.w(TAG, "Failed saving FCM token to Firestore: ${it.message}", it)
        }
    }

    suspend fun unregisterOnSignOut(context: Context, uid: String) {
        val appContext = context.applicationContext
        val lastToken = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_LAST_TOKEN, null)
            ?: runCatching { FirebaseMessaging.getInstance().token.await() }
                .onFailure { Log.w(TAG, "Sign-out token fetch failed: ${it.message}", it) }
                .getOrNull()

        if (!lastToken.isNullOrBlank() && uid.isNotBlank()) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                db.collection("users").document(uid)
                    .collection("private").document("fcm_tokens")
                    .update(
                        mapOf(
                            "tokens" to FieldValue.arrayRemove(lastToken),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }.onFailure {
                Log.w(TAG, "Sign-out token prune warning: ${it.message}", it)
            }
        }
    }
}
