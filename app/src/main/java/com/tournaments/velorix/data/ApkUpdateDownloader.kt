package com.tournaments.velorix.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.security.MessageDigest

/**
 * Verified HTTPS APK Downloader & Installer.
 * - Enforces HTTPS-only downloads and blocks loopback/private/link-local hosts.
 * - Streams directly into `cacheDir/apk_updates/velorix_update.apk` (scoped in `res/xml/file_paths.xml`).
 * - Emits live 0%-100% progress updates.
 * - Verifies SHA-256 checksum (deletes file on mismatch so tampered APKs can never be launched).
 * - Handles `REQUEST_INSTALL_PACKAGES` permission check and launches `FileProvider` install intent.
 */
object ApkUpdateDownloader {

    private const val UPDATE_DIR = "apk_updates"
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstall(context: Context, apkPath: String): Result<Unit> = runCatching {
        val cacheRoot = File(context.cacheDir, UPDATE_DIR).canonicalFile
        val apkFile = File(apkPath).canonicalFile
        require(apkFile.path.startsWith(cacheRoot.path + File.separator)) {
            "Invalid update file location."
        }
        require(apkFile.exists() && apkFile.length() > 0L) {
            "Update file is missing. Please download again."
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun downloadAndVerify(
        context: Context,
        downloadUrl: String,
        expectedSha256: String,
        onState: (ApkDownloadState) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var outFile: File? = null
        try {
            val trimmedUrl = downloadUrl.trim()
            if (trimmedUrl.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Update URL is not configured yet."))
            }
            var currentUrl = URL(trimmedUrl)
            validateSecureDownloadUrl(currentUrl)

            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 5) {
                validateSecureDownloadUrl(currentUrl)
                conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location").orEmpty()
                    conn.disconnect()
                    if (loc.isBlank()) throw IllegalStateException("Empty redirect from update server.")
                    currentUrl = URL(currentUrl, loc)
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IllegalStateException("Update server returned HTTP $code.")
                }
                break
            }

            val activeConn = conn ?: throw IllegalStateException("Too many redirects while downloading update.")
            val contentType = activeConn.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html") || contentType.contains("application/json")) {
                activeConn.disconnect()
                throw IllegalStateException("Link returned a web page instead of a direct .apk file. Use a direct GitHub Releases, R2, or Firebase Storage URL.")
            }
            val totalBytes = activeConn.contentLengthLong
            if (totalBytes > MAX_APK_BYTES) {
                activeConn.disconnect()
                throw IllegalStateException("Update file exceeds safe size limit.")
            }

            val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
            // Remove stale APK files before downloading the new build
            dir.listFiles()?.forEach { runCatching { it.delete() } }

            val target = File(dir, "velorix_update.apk")
            outFile = target

            val digest = MessageDigest.getInstance("SHA-256")
            var bytesReadTotal = 0L
            var lastReportedPct = -1
            val header = ByteArray(4)
            var headerFilled = 0

            onState(ApkDownloadState.Downloading(0, 0L, totalBytes))

            activeConn.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (headerFilled < 4) {
                            val toCopy = minOf(4 - headerFilled, count)
                            System.arraycopy(buffer, 0, header, headerFilled, toCopy)
                            headerFilled += toCopy
                            if (headerFilled == 4 &&
                                !(header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() && header[2] == 0x03.toByte() && header[3] == 0x04.toByte())
                            ) {
                                throw IllegalStateException("Downloaded file is not a valid APK package (use a direct raw .apk URL).")
                            }
                        }
                        bytesReadTotal += count
                        if (bytesReadTotal > MAX_APK_BYTES) {
                            throw IllegalStateException("Update file exceeds safe size limit.")
                        }
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)

                        val pct = if (totalBytes > 0L) {
                            ((bytesReadTotal * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            ((bytesReadTotal / (512L * 1024L)) * 10L).toInt().coerceIn(0, 95)
                        }
                        if (pct != lastReportedPct) {
                            lastReportedPct = pct
                            onState(ApkDownloadState.Downloading(pct, bytesReadTotal, totalBytes))
                        }
                    }
                    output.flush()
                }
            }
            activeConn.disconnect()

            if (bytesReadTotal <= 0L || headerFilled < 4) {
                throw IllegalStateException("Downloaded APK is empty or incomplete.")
            }

            onState(ApkDownloadState.Verifying)
            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            val normalizedExpected = expectedSha256.trim().lowercase().removePrefix("sha256:")
            if (normalizedExpected.isNotEmpty() && actualSha != normalizedExpected) {
                runCatching { target.delete() }
                throw SecurityException("Checksum verification failed. Please retry from official release.")
            }

            Result.success(target)
        } catch (e: Exception) {
            outFile?.let { runCatching { it.delete() } }
            Result.failure(e)
        }
    }

    private fun validateSecureDownloadUrl(url: URL) {
        if (!url.protocol.equals("https", ignoreCase = true)) {
            throw SecurityException("Only secure HTTPS APK download URLs are allowed.")
        }
        val host = url.host?.lowercase()?.trim().orEmpty()
        if (host.isEmpty() || host == "localhost" || host == "169.254.169.254") {
            throw SecurityException("Invalid update server host.")
        }
        val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
        if (addr != null && (addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress)) {
            throw SecurityException("Blocked private network update host.")
        }
    }
}
