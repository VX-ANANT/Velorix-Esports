package com.tournaments.velorix.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PersistableBundle
import android.provider.CalendarContract
import android.provider.MediaStore
import android.view.HapticFeedbackConstants
import android.view.View
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object VelorixUtils {

    /**
     * Universal Safe Mode UPI URI (Bank-Limit Bypass): omits `am=` so personal @fam / P2P handles
     * never trigger NPCI bank-limit rejections; player enters exact amount in any UPI app.
     */
    fun buildUniversalSafeUpiUri(upiId: String, merchantName: String): String {
        val cleanPa = upiId.trim().ifBlank { DEFAULT_UPI_ID }
        val cleanPn = URLEncoder.encode(merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME }, "UTF-8")
        return "upi://pay?pa=$cleanPa&pn=$cleanPn&cu=INR"
    }

    /**
     * Pre-filled P2P-safe UPI URI: omits merchant-only parameters (mc, tr, tid, mode, orgid, sign)
     * while pre-filling the payable amount.
     */
    fun buildP2pSafeUpiUri(
        upiId: String,
        merchantName: String,
        exactAmount: Double,
        orderCode: String = ""
    ): String {
        val cleanPa = upiId.trim().ifBlank { DEFAULT_UPI_ID }
        val cleanPn = URLEncoder.encode(merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME }, "UTF-8")
        val amountStr = String.format(Locale.US, "%.2f", exactAmount)
        val cleanNote = orderCode.trim().take(32)
        val noteParam = if (cleanNote.isNotEmpty()) {
            "&tn=${URLEncoder.encode(cleanNote, "UTF-8")}"
        } else {
            ""
        }
        return "upi://pay?pa=$cleanPa&pn=$cleanPn&am=$amountStr&cu=INR$noteParam"
    }

    /**
     * Generates a unique payable amount with fractional paise (`base + 0.01..0.99`)
     * so simultaneous UPI deposit orders do not collide while staying strictly within
     * `[baseAmount, baseAmount + 1.0)` required by Firestore rules.
     */
    fun generateUniqueExactAmount(baseAmount: Double): Double {
        val safeBase = kotlin.math.round(baseAmount.coerceAtLeast(1.0) * 100.0) / 100.0
        val currentPaise = kotlin.math.round((safeBase - kotlin.math.floor(safeBase)) * 100.0)
            .toInt()
            .coerceIn(0, 99)
        val extraPaise = if (currentPaise == 0) {
            Random.nextInt(1, 100)
        } else {
            val maxExtra = 99 - currentPaise
            if (maxExtra >= 1) Random.nextInt(1, maxExtra + 1) else 0
        }
        return kotlin.math.round((safeBase + extraPaise / 100.0) * 100.0) / 100.0
    }

    fun generateOrderCode(): String = "VRX-${Random.nextInt(1000000, 9999999)}"

    fun generateTicketCode(): String = "VRX-${Random.nextInt(1000, 9999)}"

    fun generateReferralCode(uid: String): String {
        val clean = uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }.padEnd(8, '7')
        return "VRX-${clean.substring(0, 4)}-${clean.substring(4, 8)}"
    }

    /**
     * Deterministically derives a 16-digit virtual Velorix Card number (4 groups of 4) from player UID.
     */
    fun deriveCardGroups(freeFireId: String, uid: String): List<String> {
        val digitsFromFf = freeFireId.filter(Char::isDigit)
        val hashSeed = abs((uid + freeFireId).hashCode().toLong())
        val raw = buildString {
            append(digitsFromFf.take(8))
            var cur = hashSeed + 5587450199313207L
            while (length < 16) {
                cur = (cur * 6364136223846793005L + 1442695040888963407L) ushr 16
                append(abs(cur % 10))
            }
        }.take(16)
        return listOf(
            raw.substring(0, 4),
            raw.substring(4, 8),
            raw.substring(8, 12),
            raw.substring(12, 16)
        )
    }

    fun deriveCardCvv(uid: String): String {
        val v = (abs(uid.hashCode()) % 899) + 100
        return v.toString()
    }

    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    }.format(Date(VelorixSkewGuard.nowServerMillis()))

    fun formatVt(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "VT %.0f", amount)
        } else {
            String.format(Locale.US, "VT %.2f", amount)
        }
    }

    fun formatVtDecimal(amount: Double): String = String.format(Locale.US, "VT %.2f", amount)

    fun formatInr(amount: Double): String = String.format(Locale.US, "₹ %.2f", amount)

    fun formatInrCompact(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "₹%.0f", amount)
        } else {
            String.format(Locale.US, "₹%.2f", amount)
        }
    }

    fun formatDateTime(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun saveQrToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/VeloRix")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String, sensitive: Boolean = false) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, text)
        if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        cm.setPrimaryClip(clip)
    }

    fun tournamentShortCode(tournamentId: String): String {
        val n = (abs(tournamentId.hashCode()) % 89) + 10
        return "#VLX-$n"
    }

    fun addMatchToCalendar(
        context: Context,
        title: String,
        description: String,
        location: String,
        startMillis: Long
    ): Boolean {
        return try {
            val safeStart = if (startMillis > 0L) startMillis else System.currentTimeMillis() + 3_600_000L
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, "VeloRix: $title")
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, safeStart)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, safeStart + 2_700_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(context: Context, subject: String, text: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, subject))
        }
    }

    fun launchUpiApp(context: Context, upiUri: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Pay with UPI"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchSpecificUpiApp(context: Context, upiUri: String, packageName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            launchUpiApp(context, upiUri)
        }
    }

    fun launchEsportsGame(context: Context, gameName: String): Boolean {
        val packages = when {
            gameName.contains("Free Fire", ignoreCase = true) ->
                listOf("com.dts.freefiremax", "com.dts.freefireth")
            gameName.contains("BGMI", ignoreCase = true) ->
                listOf("com.pubg.imobile")
            gameName.contains("COD", ignoreCase = true) ->
                listOf("com.activision.callofduty.shooter")
            else -> listOf("com.dts.freefiremax", "com.pubg.imobile")
        }
        for (pkg in packages) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return true
            }
        }
        return false
    }

    data class DeviceIntegrityStatus(
        val isVpnActive: Boolean = false,
        val isProbableEmulator: Boolean = false,
        val isRooted: Boolean = false,
        val warnings: List<String> = emptyList()
    ) {
        val hasWarnings: Boolean get() = warnings.isNotEmpty()
    }

    fun isVpnActive(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }.getOrDefault(false)

    fun isProbableEmulator(): Boolean = runCatching {
        val fp = Build.FINGERPRINT.lowercase(Locale.US)
        val model = Build.MODEL.lowercase(Locale.US)
        val hw = Build.HARDWARE.lowercase(Locale.US)
        fp.contains("generic") ||
            fp.contains("emulator") ||
            model.contains("sdk_gphone") ||
            model.contains("emulator") ||
            hw.contains("ranchu") ||
            hw.contains("goldfish")
    }.getOrDefault(false)

    /** Lightweight non-blocking root heuristic — returns true only for warning banners, never hard-locks. */
    fun isDeviceRooted(): Boolean = runCatching {
        val buildTags = Build.TAGS.orEmpty()
        if (buildTags.contains("test-keys", ignoreCase = true)) return true
        val suspiciousPaths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su",
            "/sbin/.magisk",
            "/data/adb/magisk",
            "/data/adb/ksu"
        )
        suspiciousPaths.any { path ->
            runCatching { java.io.File(path).exists() }.getOrDefault(false)
        }
    }.getOrDefault(false)

    fun checkDeviceIntegrity(context: Context): DeviceIntegrityStatus {
        val vpn = isVpnActive(context)
        val emulator = isProbableEmulator()
        val rooted = isDeviceRooted()
        val warnings = buildList {
            if (vpn) add("VPN connection detected. Disable VPN during matches to avoid disqualification.")
            if (emulator) add("Emulator environment detected. Official matches require a mobile device.")
            if (rooted) add("Modified/rooted device indicators detected. Playfair checks may flag suspicious sessions.")
        }
        return DeviceIntegrityStatus(
            isVpnActive = vpn,
            isProbableEmulator = emulator,
            isRooted = rooted,
            warnings = warnings
        )
    }

    fun performTactileTick(view: View) {
        val enabled = view.context.applicationContext
            .getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
            .getBoolean("haptics_enabled", true)
        if (enabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun performSuccessHaptic(view: View) {
        val enabled = view.context.applicationContext
            .getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
            .getBoolean("haptics_enabled", true)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /**
     * Copies a zero-permission Android Photo Picker Uri into app-private storage so the
     * user's custom avatar persists reliably across restarts without requiring storage permissions.
     */
    fun copyAvatarUriToInternalStorage(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val targetFile = java.io.File(context.filesDir, "velorix_custom_avatar_${System.currentTimeMillis()}.jpg")
            // Clean previous local avatar files to avoid bloat
            context.filesDir.listFiles { f -> f.name.startsWith("velorix_custom_avatar_") }
                ?.forEach { runCatching { it.delete() } }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(targetFile).toString()
        }.getOrNull()
    }

    fun clearAppCacheKb(context: Context): Long {
        var bytes = 0L
        fun deleteDir(dir: java.io.File?) {
            dir?.listFiles()?.forEach { child ->
                if (child.isDirectory) {
                    deleteDir(child)
                    runCatching { child.delete() }
                } else {
                    bytes += child.length()
                    runCatching { child.delete() }
                }
            }
        }
        deleteDir(context.cacheDir)
        deleteDir(context.externalCacheDir)
        return (bytes / 1024L).coerceAtLeast(1L)
    }
}
