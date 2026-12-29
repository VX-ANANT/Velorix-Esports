package com.tournaments.velorix.data

import android.content.Context
import android.os.Build
import com.tournaments.velorix.BuildConfig
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight local crash log capture so developer/test builds without ADB access
 * can display and copy the exact uncaught exception on the next launch.
 * Release builds store only a sanitized summary (never raw stack traces or sensitive messages).
 */
object VelorixCrashReporter {
    private const val PREFS_NAME = "velorix_crash_report"
    private const val KEY_LAST_CRASH = "last_crash_trace"
    private const val KEY_LAST_CRASH_DEBUG = "last_crash_is_debug"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = if (BuildConfig.DEBUG) {
                    val sw = StringWriter()
                    PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
                    buildString {
                        appendLine("Time: $ts")
                        appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) debug=true")
                        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
                        appendLine("Thread: ${thread.name}")
                        appendLine("---")
                        append(sw.toString().lines().take(28).joinToString("\n"))
                    }
                } else {
                    buildSanitizedSummary(
                        timestamp = ts,
                        errorType = throwable.javaClass.simpleName.ifBlank { "AppError" }
                    )
                }
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, report)
                    .putBoolean(KEY_LAST_CRASH_DEBUG, BuildConfig.DEBUG)
                    .commit()
            } catch (_: Throwable) {
                // Never mask the original crash.
            } finally {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    fun getLastCrash(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LAST_CRASH, null)?.takeIf { it.isNotBlank() } ?: return null
        if (BuildConfig.DEBUG) return raw
        val wasDebug = prefs.getBoolean(KEY_LAST_CRASH_DEBUG, false)
        return if (wasDebug || raw.contains("\n---") || raw.contains("at com.")) {
            buildSanitizedSummary(
                timestamp = raw.lineSequence().firstOrNull { it.startsWith("Time:") }
                    ?.removePrefix("Time:")?.trim().orEmpty(),
                errorType = "UnexpectedError"
            )
        } else {
            raw
        }
    }

    fun getLastCrashSummary(context: Context): String? = getLastCrash(context)

    fun clearLastCrash(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH)
            .remove(KEY_LAST_CRASH_DEBUG)
            .apply()
    }

    private fun buildSanitizedSummary(timestamp: String, errorType: String): String {
        val code = "${BuildConfig.VERSION_CODE}-${errorType.take(24).filter { it.isLetterOrDigit() || it == '_' }}"
        return buildString {
            appendLine("The app closed unexpectedly on the previous session.")
            if (timestamp.isNotBlank()) appendLine("Time: $timestamp")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            append("Reference: VRX-$code")
        }
    }
}
