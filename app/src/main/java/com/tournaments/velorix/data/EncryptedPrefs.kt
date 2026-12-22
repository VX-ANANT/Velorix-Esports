package com.tournaments.velorix.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Zero-dependency Keystore-backed encrypted preferences matching BitChord's `EncryptedPrefs.kt`
 * role for storing:
 * - LRU `seenBroadcastIds` (capped at 100 entries so broadcasts never re-pop after restart)
 * - `dismissedUpdateVersionCode` (for P4 optional update dismissal once per versionCode)
 */
class EncryptedPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyStore: KeyStore? = runCatching {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }.getOrNull()

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val ks = keyStore ?: return@runCatching null
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        generator.generateKey()
    }.getOrNull()

    private fun encrypt(plain: String): String {
        val key = getOrCreateSecretKey() ?: return plain
        return runCatching {
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + ciphertext.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
            ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrElse { plain }
    }

    private fun decrypt(stored: String?): String? {
        if (stored.isNullOrEmpty()) return null
        if (!stored.startsWith(ENC_PREFIX)) return stored
        val key = getOrCreateSecretKey() ?: return null
        return runCatching {
            val combined = Base64.decode(stored.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen <= 0 || combined.size <= 1 + ivLen) return@runCatching null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    /** Returns LRU-ordered broadcast IDs (oldest first, newest last, capped at 100). */
    fun getSeenBroadcastIds(): Set<String> {
        val raw = decrypt(prefs.getString(KEY_SEEN_BROADCASTS, null)) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptySet())
    }

    /** Marks a broadcast ID as seen using a strict LRU list capped at [MAX_SEEN_BROADCASTS] (100). */
    fun markBroadcastSeen(id: String): Set<String> {
        val clean = id.trim()
        if (clean.isEmpty()) return getSeenBroadcastIds()
        val ordered = mutableListOf<String>()
        val raw = decrypt(prefs.getString(KEY_SEEN_BROADCASTS, null))
        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty() && item != clean) ordered.add(item)
                }
            }
        }
        ordered.add(clean)
        val trimmed = if (ordered.size > MAX_SEEN_BROADCASTS) {
            ordered.takeLast(MAX_SEEN_BROADCASTS)
        } else {
            ordered
        }
        val out = JSONArray()
        trimmed.forEach { out.put(it) }
        prefs.edit().putString(KEY_SEEN_BROADCASTS, encrypt(out.toString())).apply()
        return trimmed.toSet()
    }

    fun getDismissedUpdateVersionCode(): Int {
        val raw = decrypt(prefs.getString(KEY_DISMISSED_UPDATE_CODE, null))
        return raw?.toIntOrNull() ?: 0
    }

    fun setDismissedUpdateVersionCode(versionCode: Int) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE_CODE, encrypt(versionCode.toString())).apply()
    }

    companion object {
        private const val PREFS_NAME = "velorix_encrypted_push_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "velorix_push_prefs_aes_key"
        private const val AES_GCM = "AES/GCM/NoPadding"
        private const val ENC_PREFIX = "enc:"
        private const val KEY_SEEN_BROADCASTS = "seen_broadcast_ids_lru"
        private const val KEY_DISMISSED_UPDATE_CODE = "dismissed_update_version_code"
        const val MAX_SEEN_BROADCASTS = 100
    }
}
