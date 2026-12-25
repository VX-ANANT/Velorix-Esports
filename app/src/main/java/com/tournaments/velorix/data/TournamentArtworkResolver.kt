package com.tournaments.velorix.data

import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Extracts and normalizes tournament artwork URLs from both Firestore documents (supporting
 * common admin field aliases and nested maps) and the project's Firebase Realtime Database
 * (`velorix-tournaments-default-rtdb.asia-southeast1.firebasedatabase.app`) — including the
 * admin panel's Spark-plan `media_banners/tournaments/{sanitizedId}.dataUrl` store.
 */
object TournamentArtworkResolver {

    private const val TAG = "TournamentArtwork"
    private const val RTDB_BASE_URL =
        "https://velorix-tournaments-default-rtdb.asia-southeast1.firebasedatabase.app"
    private const val CACHE_TTL_MS = 15_000L

    private val ARTWORK_KEYS = listOf(
        "dataUrl", "data_url",
        "bannerUrl", "banner_url",
        "artworkUrl", "artwork_url", "artwork",
        "imageUrl", "image_url", "image",
        "thumbnailUrl", "thumbnail_url", "thumbnail",
        "coverUrl", "cover_url", "cover",
        "photoUrl", "photo_url",
        "posterUrl", "poster_url",
        "mediaUrl", "media_url",
        "heroUrl", "hero_url",
        "bgUrl", "bg_url",
        "banner"
    )

    private val NESTED_MAP_KEYS = listOf("media", "artwork", "banner", "image", "cover", "thumbnail", "assets")
    private val NESTED_URL_KEYS = listOf("dataUrl", "data_url", "url", "src", "href", "downloadUrl", "download_url", "bannerUrl", "imageUrl", "artworkUrl")

    private val GOOGLE_DRIVE_FILE_REGEX = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""")
    private val GOOGLE_DRIVE_ID_REGEX = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")

    private val rtdbByIdCache = ConcurrentHashMap<String, String>()
    private val rtdbByTitleCache = ConcurrentHashMap<String, String>()
    private val rtdbMutex = Mutex()
    @Volatile
    private var lastRtdbSyncMs = 0L

    /** Non-sensitive 1-line summary surfaced in Realtime Sync modal for device debugging. */
    @Volatile
    var lastDiagnosticStatus: String = "Waiting for sync"
        private set

    /** Clears cached RTDB artwork entries so the next sync re-fetches immediately. */
    fun invalidateCache() {
        lastRtdbSyncMs = 0L
        rtdbByIdCache.clear()
        rtdbByTitleCache.clear()
    }

    /** Matches the admin panel's RTDB media key sanitizer (`media_banners/tournaments/{key}`). */
    fun sanitizeMediaKey(raw: String): String =
        raw.trim()
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(96)
            .ifEmpty { "asset" }

    /**
     * Checks `parsedBannerUrl` first, then inspects the raw Firestore snapshot for common
     * field aliases and nested media objects.
     */
    fun extractFromSnapshot(doc: DocumentSnapshot, parsedBannerUrl: String): String {
        normalizeArtworkUrl(parsedBannerUrl).takeIf { it.isNotEmpty() }?.let { return it }

        val data = doc.data ?: return ""
        return extractFromMap(data)
    }

    private fun extractFromMap(map: Map<*, *>): String {
        for (key in ARTWORK_KEYS) {
            val raw = map[key]
            if (raw is String) {
                normalizeArtworkUrl(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        // Fallback: scan any key containing artwork/banner/thumb/cover/image/poster/dataurl
        for ((k, v) in map) {
            val keyLower = (k as? String)?.lowercase(Locale.ROOT) ?: continue
            if (v is String && (
                    keyLower.contains("banner") ||
                        keyLower.contains("artwork") ||
                        keyLower.contains("thumb") ||
                        keyLower.contains("cover") ||
                        keyLower.contains("poster") ||
                        keyLower.contains("image") ||
                        keyLower.contains("dataurl")
                    )
            ) {
                normalizeArtworkUrl(v).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        // Nested maps
        for (parentKey in NESTED_MAP_KEYS) {
            val nested = map[parentKey] as? Map<*, *> ?: continue
            for (urlKey in NESTED_URL_KEYS) {
                val raw = nested[urlKey] as? String ?: continue
                normalizeArtworkUrl(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        return ""
    }

    /**
     * Normalizes raw artwork strings into loadable HTTPS URLs or preserves valid `data:image/...` URIs.
     */
    fun normalizeArtworkUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var s = raw.trim().trim('"', '\'')
        if (s.isEmpty() || s.equals("null", ignoreCase = true) || s.equals("none", ignoreCase = true)) {
            return ""
        }
        if (s.startsWith("data:image/", ignoreCase = true)) {
            return s
        }
        if (s.startsWith("//")) {
            s = "https:$s"
        }
        if (s.startsWith("http://", ignoreCase = true)) {
            s = "https://" + s.substring(7)
        }
        // Convert Google Drive viewer links into direct image URLs
        if (s.contains("drive.google.com", ignoreCase = true)) {
            val fileId = GOOGLE_DRIVE_FILE_REGEX.find(s)?.groupValues?.getOrNull(1)
                ?: GOOGLE_DRIVE_ID_REGEX.find(s)?.groupValues?.getOrNull(1)
            if (!fileId.isNullOrBlank()) {
                return "https://drive.google.com/uc?export=view&id=$fileId"
            }
        }
        return if (s.startsWith("https://", ignoreCase = true)) s else ""
    }

    private val decodedDataUriCache = ConcurrentHashMap<String, ByteArray>()

    /**
     * Converts a normalized artwork string into a Coil 3-friendly model.
     * Inline base64 data URIs are decoded once and cached in memory as stable [ByteArray]
     * instances so Coil hits its memory cache instead of re-decoding on every screen open.
     */
    fun toCoilImageModel(rawUrl: String): Any? {
        val normalized = normalizeArtworkUrl(rawUrl)
        if (normalized.isEmpty()) return null
        if (normalized.startsWith("data:image/", ignoreCase = true)) {
            val key = "${normalized.length}_${normalized.hashCode()}"
            decodedDataUriCache[key]?.let { return it }
            val commaIdx = normalized.indexOf(',')
            if (commaIdx > 0 && commaIdx + 1 < normalized.length) {
                val base64Part = normalized.substring(commaIdx + 1).trim()
                val decoded = runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
                if (decoded != null) {
                    if (decodedDataUriCache.size > 40) {
                        decodedDataUriCache.clear()
                    }
                    decodedDataUriCache[key] = decoded
                    return decoded
                }
            }
            return null
        }
        return normalized
    }

    /**
     * Fills blank `bannerUrl` values using Firebase Realtime Database (checking the admin
     * panel's `media_banners/tournaments` node first, then legacy nodes).
     */
    suspend fun enrichWithRtdbArtwork(
        tournaments: List<Tournament>,
        forceRefresh: Boolean = false
    ): List<Tournament> {
        if (tournaments.isEmpty()) {
            lastDiagnosticStatus = "No tournaments"
            return tournaments
        }
        val missing = tournaments.filter { normalizeArtworkUrl(it.bannerUrl).isEmpty() }
        if (missing.isEmpty()) {
            lastDiagnosticStatus = "OK · ${tournaments.size}/${tournaments.size} from Firestore"
            return tournaments.map { t ->
                val clean = normalizeArtworkUrl(t.bannerUrl)
                if (clean != t.bannerUrl) t.copy(bannerUrl = clean) else t
            }
        }

        val syncSummary = ensureRtdbCacheFresh(forceRefresh = forceRefresh)

        val perItemLookups = mutableMapOf<String, String>()
        withContext(Dispatchers.IO) {
            val token = getAuthIdToken(forceRefresh = false)
            missing.forEach { t ->
                val cached = lookupCachedRtdb(t)
                if (cached.isNotEmpty()) {
                    perItemLookups[t.id] = cached
                } else if (t.id.isNotBlank()) {
                    // Direct single-node lookup in case top-level list rules disallow collection read
                    val direct = fetchDirectNodeArtwork(t.id, token)
                    if (direct.isNotEmpty()) {
                        cacheById(t.id, direct)
                        perItemLookups[t.id] = direct
                    }
                }
            }
        }

        var matchedCount = 0
        val enriched = tournaments.map { t ->
            val current = normalizeArtworkUrl(t.bannerUrl)
            if (current.isNotEmpty()) {
                matchedCount++
                if (current != t.bannerUrl) t.copy(bannerUrl = current) else t
            } else {
                val resolved = perItemLookups[t.id] ?: lookupCachedRtdb(t)
                if (resolved.isNotEmpty()) {
                    matchedCount++
                    t.copy(bannerUrl = resolved)
                } else {
                    t
                }
            }
        }
        lastDiagnosticStatus = when {
            matchedCount == tournaments.size -> "OK · $matchedCount/${tournaments.size} artwork(s)"
            syncSummary.startsWith("HTTP 401") || syncSummary.startsWith("HTTP 403") ->
                "$syncSummary (publish database.rules.json)"
            syncSummary.isNotBlank() ->
                "$syncSummary · matched $matchedCount/${tournaments.size}"
            else ->
                "Matched $matchedCount/${tournaments.size} · ${rtdbByIdCache.size / 2} cached"
        }
        return enriched
    }

    private fun cacheById(rawId: String, url: String) {
        if (rawId.isBlank() || url.isBlank()) return
        rtdbByIdCache[rawId] = url
        rtdbByIdCache[rawId.lowercase(Locale.ROOT)] = url
        val sanitized = sanitizeMediaKey(rawId)
        rtdbByIdCache[sanitized] = url
        rtdbByIdCache[sanitized.lowercase(Locale.ROOT)] = url
    }

    private fun lookupCachedRtdb(tournament: Tournament): String {
        if (tournament.id.isNotBlank()) {
            val sanitized = sanitizeMediaKey(tournament.id)
            rtdbByIdCache[tournament.id]?.takeIf { it.isNotEmpty() }?.let { return it }
            rtdbByIdCache[tournament.id.lowercase(Locale.ROOT)]?.takeIf { it.isNotEmpty() }?.let { return it }
            rtdbByIdCache[sanitized]?.takeIf { it.isNotEmpty() }?.let { return it }
            rtdbByIdCache[sanitized.lowercase(Locale.ROOT)]?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        val titleKey = normalizeKey(tournament.title)
        if (titleKey.isNotEmpty()) {
            rtdbByTitleCache[titleKey]?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return ""
    }

    private suspend fun ensureRtdbCacheFresh(forceRefresh: Boolean): String {
        val now = System.currentTimeMillis()
        if (!forceRefresh &&
            now - lastRtdbSyncMs < CACHE_TTL_MS &&
            (rtdbByIdCache.isNotEmpty() || rtdbByTitleCache.isNotEmpty())
        ) {
            return ""
        }
        return rtdbMutex.withLock {
            val checkNow = System.currentTimeMillis()
            if (!forceRefresh &&
                checkNow - lastRtdbSyncMs < CACHE_TTL_MS &&
                (rtdbByIdCache.isNotEmpty() || rtdbByTitleCache.isNotEmpty())
            ) {
                return@withLock ""
            }
            var anySuccess = false
            var primaryMediaCode = 0
            var parsedKeys = 0
            var noToken = false
            withContext(Dispatchers.IO) {
                var token = getAuthIdToken(forceRefresh = forceRefresh)
                if (token.isNullOrBlank()) {
                    noToken = true
                }
                val nodes = listOf(
                    "media_banners/tournaments",
                    "tournaments",
                    "tournament_artworks",
                    "tournamentArtworks",
                    "artworks",
                    "banners",
                    "matches"
                )
                for (node in nodes) {
                    var result = httpGetJsonResult("$RTDB_BASE_URL/$node.json", token)
                    if (result.code == 401 && !noToken) {
                        val refreshed = getAuthIdToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != token) {
                            token = refreshed
                            result = httpGetJsonResult("$RTDB_BASE_URL/$node.json", token)
                        }
                    }
                    if (node == "media_banners/tournaments") {
                        primaryMediaCode = result.code
                    }
                    val body = result.body ?: continue
                    anySuccess = true
                    parsedKeys += parseRtdbCollection(body)
                }
            }
            if (anySuccess) {
                lastRtdbSyncMs = System.currentTimeMillis()
            }
            when {
                noToken -> "No auth token"
                primaryMediaCode == 401 -> "HTTP 401 on media_banners"
                primaryMediaCode == 403 -> "HTTP 403 on media_banners"
                primaryMediaCode in 200..299 && parsedKeys == 0 -> "RTDB empty (0 entries)"
                primaryMediaCode in 200..299 -> "RTDB OK · $parsedKeys key(s)"
                primaryMediaCode > 0 -> "HTTP $primaryMediaCode"
                anySuccess -> "RTDB OK · $parsedKeys key(s)"
                else -> "RTDB unreachable"
            }
        }
    }

    private fun fetchDirectNodeArtwork(tournamentId: String, token: String?): String {
        val safeId = java.net.URLEncoder.encode(tournamentId, "UTF-8")
        val sanitizedId = java.net.URLEncoder.encode(sanitizeMediaKey(tournamentId), "UTF-8")
        val paths = linkedSetOf(
            "$RTDB_BASE_URL/media_banners/tournaments/$sanitizedId.json",
            "$RTDB_BASE_URL/media_banners/tournaments/$safeId.json",
            "$RTDB_BASE_URL/tournaments/$safeId.json",
            "$RTDB_BASE_URL/tournament_artworks/$safeId.json",
            "$RTDB_BASE_URL/artworks/$safeId.json",
            "$RTDB_BASE_URL/matches/$safeId.json"
        )
        for (path in paths) {
            val raw = httpGetJsonResult(path, token).body ?: continue
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed == "null") continue
            if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                val url = normalizeArtworkUrl(trimmed.removeSurrounding("\""))
                if (url.isNotEmpty()) return url
            } else if (trimmed.startsWith("{")) {
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: continue
                val url = extractFromJsonObject(obj)
                if (url.isNotEmpty()) return url
            }
        }
        return ""
    }

    private fun parseRtdbCollection(raw: String): Int {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return 0
        var count = 0
        when {
            trimmed.startsWith("{") -> {
                val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return 0
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = root.opt(key)
                    when (value) {
                        is String -> {
                            val url = normalizeArtworkUrl(value)
                            if (url.isNotEmpty()) {
                                cacheById(key, url)
                                count++
                            }
                        }
                        is JSONObject -> {
                            val url = extractFromJsonObject(value)
                            if (url.isNotEmpty()) {
                                cacheById(key, url)
                                count++
                                val innerId = value.optString("id")
                                    .ifBlank { value.optString("tournamentId") }
                                if (innerId.isNotBlank()) {
                                    cacheById(innerId, url)
                                }
                                val title = value.optString("title").ifBlank { value.optString("name") }
                                val titleKey = normalizeKey(title)
                                if (titleKey.isNotEmpty()) {
                                    rtdbByTitleCache[titleKey] = url
                                }
                            }
                        }
                    }
                }
            }
            trimmed.startsWith("[") -> {
                val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return 0
                for (i in 0 until arr.length()) {
                    val value = arr.optJSONObject(i) ?: continue
                    val url = extractFromJsonObject(value)
                    if (url.isEmpty()) continue
                    count++
                    val innerId = value.optString("id")
                        .ifBlank { value.optString("tournamentId") }
                    if (innerId.isNotBlank()) {
                        cacheById(innerId, url)
                    }
                    val title = value.optString("title").ifBlank { value.optString("name") }
                    val titleKey = normalizeKey(title)
                    if (titleKey.isNotEmpty()) {
                        rtdbByTitleCache[titleKey] = url
                    }
                }
            }
        }
        return count
    }

    private fun extractFromJsonObject(obj: JSONObject): String {
        for (key in ARTWORK_KEYS) {
            val raw = obj.opt(key)
            if (raw is String) {
                normalizeArtworkUrl(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val keyLower = key.lowercase(Locale.ROOT)
            val raw = obj.opt(key)
            if (raw is String && (
                    keyLower.contains("banner") ||
                        keyLower.contains("artwork") ||
                        keyLower.contains("thumb") ||
                        keyLower.contains("cover") ||
                        keyLower.contains("poster") ||
                        keyLower.contains("image") ||
                        keyLower.contains("dataurl")
                    )
            ) {
                normalizeArtworkUrl(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        for (parentKey in NESTED_MAP_KEYS) {
            val nested = obj.optJSONObject(parentKey) ?: continue
            for (urlKey in NESTED_URL_KEYS) {
                val raw = nested.optString(urlKey)
                normalizeArtworkUrl(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        return ""
    }

    private suspend fun getAuthIdToken(forceRefresh: Boolean): String? = runCatching {
        Firebase.auth.currentUser?.getIdToken(forceRefresh)?.await()?.token
    }.getOrNull()

    private data class HttpFetchResult(val code: Int, val body: String?)

    private fun httpGetJsonResult(baseUrl: String, idToken: String?): HttpFetchResult {
        val fullUrl = if (!idToken.isNullOrBlank()) "$baseUrl?auth=$idToken" else baseUrl
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn!!.responseCode
            if (code in 200..299) {
                val text = conn!!.inputStream.bufferedReader().use { it.readText() }
                HttpFetchResult(code, text)
            } else {
                Log.w(TAG, "RTDB GET returned HTTP $code for $baseUrl")
                HttpFetchResult(code, null)
            }
        } catch (err: Exception) {
            Log.w(TAG, "RTDB GET failed for $baseUrl: ${err.message}")
            HttpFetchResult(-1, null)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun normalizeKey(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
}
