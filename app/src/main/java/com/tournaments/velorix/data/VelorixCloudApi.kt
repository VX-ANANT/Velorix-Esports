package com.tournaments.velorix.data

import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Zero-dependency client for Firebase Cloud Functions v2 `onCall` HTTPS endpoints
 * deployed in `asia-south1`. Sends the signed-in user's Firebase ID token so all
 * economy, slot-assignment, streak, withdrawal, and account-deletion logic runs
 * strictly server-side without adding extra Gradle/Maven dependencies.
 */
object VelorixCloudApi {

    private const val REGION = "asia-south1"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    suspend fun callFunction(
        functionName: String,
        payload: JSONObject = JSONObject()
    ): Result<JSONObject> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull()
        if (projectId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Firebase project ID is missing."))
        }

        val idToken = runCatching { user.getIdToken(false).await().token }.getOrNull()
        if (idToken.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Session expired. Please sign in again."))
        }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val endpoint = "https://$REGION-$projectId.cloudfunctions.net/$functionName"
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Authorization", "Bearer $idToken")
                }

                val body = JSONObject().put("data", payload).toString()
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val rawResponse = if (stream != null) {
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                } else ""

                val json = runCatching { JSONObject(rawResponse) }.getOrNull()
                if (code !in 200..299) {
                    val serverMsg = json?.optJSONObject("error")?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: if (code == 404) {
                            "Backend function '$functionName' is not deployed yet (404). Deploy Firebase Functions to activate this action."
                        } else {
                            "Server request failed ($code)."
                        }
                    return@withContext Result.failure(IllegalStateException(serverMsg))
                }

                val resultObj = json?.optJSONObject("result") ?: JSONObject()
                Result.success(resultObj)
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.localizedMessage ?: "Unable to reach Velorix servers. Check your connection.",
                        e
                    )
                )
            } finally {
                connection?.disconnect()
            }
        }
    }
}
