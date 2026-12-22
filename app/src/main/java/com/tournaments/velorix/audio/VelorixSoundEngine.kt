package com.tournaments.velorix.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.tournaments.velorix.R
import java.util.concurrent.ConcurrentHashMap

enum class VelorixSfx(val rawResId: Int) {
    JOIN_GROOVE(R.raw.sfx_billie_groove),
    ROOM_STAB(R.raw.sfx_smooth_stab),
    DEPOSIT_POWER(R.raw.sfx_beatit_power),
    COPY_SNAP(R.raw.sfx_bad_snap),
    ALERT_CHIME(R.raw.sfx_thriller_chime)
}

/**
 * Low-latency SoundPool engine backed by the 5 authentic Velorix studio WAV files
 * bundled in res/raw/, honoring the user's `sfx_enabled` preference.
 */
object VelorixSoundEngine {

    @Volatile
    private var soundPool: SoundPool? = null
    private val sampleIds = ConcurrentHashMap<VelorixSfx, Int>()
    private val loadedSampleIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingPlays = ConcurrentHashMap.newKeySet<Int>()

    fun isEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("sfx_enabled", true)
    }

    fun getGain(context: Context): Float {
        val prefs = context.applicationContext.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        return prefs.getFloat("sfx_gain", 1.0f).coerceIn(0f, 1f)
    }

    fun setGain(context: Context, gain: Float) {
        val prefs = context.applicationContext.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        prefs.edit().putFloat("sfx_gain", gain.coerceIn(0f, 1f)).apply()
    }

    fun isHapticsEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("haptics_enabled", true)
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
    }

    @Synchronized
    private fun ensureInitialized(context: Context): SoundPool? {
        soundPool?.let { return it }
        return runCatching {
            val appCtx = context.applicationContext
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { sp, sampleId, status ->
                if (status == 0) {
                    loadedSampleIds.add(sampleId)
                    if (pendingPlays.remove(sampleId)) {
                        val vol = getGain(appCtx)
                        runCatching { sp.play(sampleId, vol, vol, 1, 0, 1.0f) }
                    }
                }
            }
            VelorixSfx.entries.forEach { sfx ->
                val id = pool.load(appCtx, sfx.rawResId, 1)
                if (id > 0) sampleIds[sfx] = id
            }
            soundPool = pool
            pool
        }.getOrNull()
    }

    fun play(context: Context, sfx: VelorixSfx, ignoreToggle: Boolean = false) {
        if (!ignoreToggle && !isEnabled(context)) return
        val vol = getGain(context).coerceAtLeast(if (ignoreToggle) 0.5f else 0f)
        if (vol <= 0.01f) return
        runCatching {
            val pool = ensureInitialized(context) ?: return
            val id = sampleIds[sfx] ?: return
            if (loadedSampleIds.contains(id)) {
                pool.play(id, vol, vol, 1, 0, 1.0f)
            } else {
                pendingPlays.add(id)
            }
        }
    }
}
