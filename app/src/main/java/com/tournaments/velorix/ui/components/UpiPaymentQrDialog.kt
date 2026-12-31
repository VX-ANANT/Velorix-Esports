package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.DepositOrder
import com.tournaments.velorix.data.SystemAppConfig
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.VelorixCoral
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixMint
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class UpiPayMode { SCAN_QR, OPEN_APP }

private enum class VerifyPhase {
    IDLE,
    CHECKING,
    TIMED_OUT,
    SUCCESS,
    FAILED
}

private const val VERIFY_TIMEOUT_SECONDS = 90
private const val SESSION_TTL_SECONDS = 600

private fun formatTimerMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

@Composable
fun UpiPaymentQrDialog(
    order: DepositOrder,
    config: SystemAppConfig,
    isBusy: Boolean,
    onSubmitUtr: (String) -> Unit,
    onCheckStatus: (String, (String) -> Unit) -> Unit = { _, cb -> cb("PENDING") },
    onCancelOrder: (String) -> Unit = {},
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    var payMode by remember(order.id) { mutableStateOf(UpiPayMode.SCAN_QR) }
    var universalSafeMode by remember(order.id) { mutableStateOf(false) }
    var verifyPhase by remember(order.id) { mutableStateOf(VerifyPhase.IDLE) }
    var failureReason by remember(order.id) { mutableStateOf("") }
    var elapsedCheckSec by remember(order.id) { mutableIntStateOf(0) }
    var sessionSecondsLeft by remember(order.id) { mutableIntStateOf(SESSION_TTL_SECONDS) }
    var showAbortConfirm by remember(order.id) { mutableStateOf(false) }
    var showManualUtr by remember(order.id) { mutableStateOf(false) }
    var utrInput by remember(order.id) { mutableStateOf(order.utrNumber) }

    val handleStatusResponse: (String) -> Unit = { rawStatus ->
        val normalized = rawStatus.trim().uppercase(Locale.US)
        when (normalized) {
            "COMPLETED", "APPROVED", "CREDITED" -> {
                verifyPhase = VerifyPhase.SUCCESS
                failureReason = ""
            }
            "REJECTED", "FAILED", "CANCELLED", "EXPIRED" -> {
                verifyPhase = VerifyPhase.FAILED
                failureReason = when (normalized) {
                    "REJECTED" -> "This deposit was rejected by the admin. Submit a valid 12-digit UTR or contact support."
                    "CANCELLED" -> "This deposit order was cancelled."
                    "EXPIRED" -> "This deposit session expired before payment confirmation."
                    else -> "Payment verification failed. Check your UPI app or submit your 12-digit UTR."
                }
            }
        }
    }

    // 10-minute live session timer
    LaunchedEffect(order.id) {
        dismissKeyboard()
        while (sessionSecondsLeft > 0 && verifyPhase != VerifyPhase.SUCCESS && verifyPhase != VerifyPhase.FAILED) {
            delay(1_000L)
            sessionSecondsLeft -= 1
        }
        if (sessionSecondsLeft <= 0 && verifyPhase != VerifyPhase.SUCCESS && verifyPhase != VerifyPhase.FAILED) {
            verifyPhase = VerifyPhase.FAILED
            failureReason = "Session expired before confirmation. If you already paid, enter your 12-digit UTR below."
            showManualUtr = true
        }
    }

    // Bounded live polling (max 90s) when user clicks "I Have Paid • Verify Now"
    LaunchedEffect(order.id, verifyPhase) {
        if (verifyPhase != VerifyPhase.CHECKING) return@LaunchedEffect
        elapsedCheckSec = 0
        while (verifyPhase == VerifyPhase.CHECKING) {
            delay(1_000L)
            elapsedCheckSec += 1
            if (elapsedCheckSec >= VERIFY_TIMEOUT_SECONDS) {
                verifyPhase = VerifyPhase.TIMED_OUT
                showManualUtr = true
                onToast("Not confirmed yet. You can retry or enter your 12-digit UTR.")
                break
            }
            if (elapsedCheckSec % 3 == 0) {
                onCheckStatus(order.id, handleStatusResponse)
            }
        }
    }

    val isCheckingStatus = verifyPhase == VerifyPhase.CHECKING
    val activeUri = remember(order.id, order.upiId, order.exactAmount, order.orderCode, config.merchantName, universalSafeMode) {
        if (universalSafeMode) {
            VelorixUtils.buildUniversalSafeUpiUri(order.upiId, config.merchantName)
        } else {
            VelorixUtils.buildP2pSafeUpiUri(order.upiId, config.merchantName, order.exactAmount, order.orderCode)
        }
    }
    val qrBitmap = remember(activeUri) { VelorixUtils.generateQrBitmap(activeUri, 540) }
    val amountCompact = VelorixUtils.formatInrCompact(order.exactAmount)
    val amountFull = VelorixUtils.formatInr(order.exactAmount)
    val sessionClock = formatTimerMmSs(sessionSecondsLeft)

    VelorixBitChordModalOverlay(
        visible = true,
        onDismiss = {
            dismissKeyboard()
            showAbortConfirm = true
        },
        dismissOnScrimClick = false,
        fillVerticalSheet = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("upi_payment_qr_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 13.dp))
                            .background(velorixModalTile())
                            .border(
                                1.dp,
                                velorixModalBorder(),
                                VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_wallet_receive),
                            contentDescription = "Instant UPI",
                            tint = velorixModalInk(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "INSTANT UPI AUTO-PAY",
                            color = velorixModalInk(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Zero UTR Required • Instant Auto-Verify",
                            color = VelorixTextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        dismissKeyboard()
                        showAbortConfirm = true
                    },
                    modifier = Modifier.testTag("close_upi_dialog_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = VelorixTextSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Payable Amount Card
            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 18.dp),
                border = BorderStroke(1.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PAYABLE AMOUNT",
                        color = VelorixTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = amountFull,
                        color = velorixModalInk(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (order.processingFee > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Credit ${VelorixUtils.formatVt(order.baseAmount)} + ${VelorixUtils.formatInr(order.processingFee)} processing fee",
                            color = Color(0xFFFBBF24),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Total includes flat ₹2.50 fee • Pay exact amount above",
                            color = VelorixTextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DottedAutoVerifySpinner()
                        Text(
                            text = "Auto-Verify Active • Waiting for Payment",
                            color = VelorixMint,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Mode Segmented Switcher (Scan UPI QR | Open UPI App)
            val modeSwitchRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding, desiredRadius = 16.dp)
            Surface(
                color = velorixModalTile(),
                shape = RoundedCornerShape(modeSwitchRadius),
                border = BorderStroke(1.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UpiModeTab(
                        label = "Scan UPI QR",
                        icon = Icons.Rounded.AutoAwesome,
                        selected = payMode == UpiPayMode.SCAN_QR,
                        onClick = {
                            dismissKeyboard()
                            payMode = UpiPayMode.SCAN_QR
                            if (verifyPhase != VerifyPhase.SUCCESS) verifyPhase = VerifyPhase.IDLE
                        },
                        modifier = Modifier.weight(1f)
                    )
                    UpiModeTab(
                        label = "Open UPI App",
                        icon = Icons.Rounded.PhoneAndroid,
                        selected = payMode == UpiPayMode.OPEN_APP,
                        onClick = {
                            dismissKeyboard()
                            payMode = UpiPayMode.OPEN_APP
                            if (verifyPhase != VerifyPhase.SUCCESS) verifyPhase = VerifyPhase.IDLE
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (verifyPhase != VerifyPhase.IDLE) {
                PaymentProcessingTrackerCard(
                    order = order,
                    amountFull = amountFull,
                    verifyPhase = verifyPhase,
                    failureReason = failureReason,
                    elapsedSec = elapsedCheckSec,
                    sessionClock = sessionClock,
                    onCopyRef = {
                        VelorixUtils.copyToClipboard(context, "Velorix Ref", order.orderCode)
                        onToast("Reference copied: ${order.orderCode}")
                    },
                    onRetryCheck = {
                        if (sessionSecondsLeft > 0) {
                            verifyPhase = VerifyPhase.CHECKING
                            onCheckStatus(order.id, handleStatusResponse)
                        } else {
                            showManualUtr = true
                        }
                    },
                    onOpenUtrFallback = { showManualUtr = true },
                    onDone = onDismiss
                )
            } else if (payMode == UpiPayMode.SCAN_QR) {
                // Universal UPI QR Card (matches screenshots media_4 & media_6)
                val qrCardRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding, desiredRadius = 22.dp)
                val qrCardContainer = ConcentricContainer(outerRadius = qrCardRadius, borderWidth = 1.dp)
                Surface(
                    color = velorixModalTile(),
                    shape = RoundedCornerShape(qrCardRadius),
                    border = BorderStroke(1.dp, velorixModalHairline()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(VelorixMint)
                                )
                                Text(
                                    text = if (universalSafeMode) "UNIVERSAL UPI QR" else "PRE-FILLED UPI QR",
                                    color = velorixModalInk(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                            Surface(
                                color = velorixModalHairline(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = order.orderCode,
                                    color = velorixModalInk(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .clip(qrCardContainer.shape(padding = 16.dp, desiredRadius = 20.dp))
                                    .background(Color.White)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Universal UPI QR Code",
                                    modifier = Modifier.size(212.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Pay exact $amountCompact • Add ${order.orderCode} in payment note for instant match",
                            color = VelorixTextSecondary,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(12.dp))

                        // Merchant VPA + Order Ref Copy Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Surface(
                                color = velorixModalTile(),
                                shape = qrCardContainer.shape(padding = 16.dp, desiredRadius = 12.dp),
                                border = BorderStroke(1.dp, velorixModalHairline()),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        VelorixUtils.copyToClipboard(context, "Velorix UPI ID", order.upiId)
                                        onToast("UPI ID copied: ${order.upiId}")
                                    }
                                    .testTag("copy_upi_vpa_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = order.upiId,
                                        color = velorixModalInk(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_copy),
                                        contentDescription = "Copy UPI",
                                        tint = VelorixMint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Surface(
                                color = VelorixMint.copy(alpha = 0.08f),
                                shape = qrCardContainer.shape(padding = 16.dp, desiredRadius = 12.dp),
                                border = BorderStroke(1.dp, VelorixMint.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable {
                                        VelorixUtils.copyToClipboard(context, "Velorix Ref", order.orderCode)
                                        onToast("Ref note copied: ${order.orderCode}")
                                    }
                                    .testTag("copy_order_ref_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = order.orderCode,
                                        color = VelorixMint,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_copy),
                                        contentDescription = "Copy Ref",
                                        tint = VelorixMint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Save QR & Scan QR in App Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = velorixModalTile(),
                                shape = qrCardContainer.shape(padding = 16.dp, desiredRadius = 14.dp),
                                border = BorderStroke(1.dp, velorixModalBorder()),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        if (qrBitmap != null) {
                                            val saved = VelorixUtils.saveQrToGallery(context, qrBitmap, "Velorix_${order.orderCode}")
                                            onToast(if (saved) "QR saved to Pictures/VeloRix" else "Could not save QR")
                                        }
                                    }
                                    .testTag("save_qr_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Save QR", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                color = VelorixMint,
                                shape = qrCardContainer.shape(padding = 16.dp, desiredRadius = 14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        val ok = VelorixUtils.launchUpiApp(context, activeUri)
                                        if (!ok) onToast("No UPI app detected. Copy ${order.upiId}")
                                    }
                                    .testTag("scan_qr_in_app_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Scan QR in App", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (universalSafeMode) {
                                "Universal Safe Mode Active • Tap to try Pre-filled Amount QR"
                            } else {
                                "Pre-filled Amount QR Active • Tap to use Universal Safe Mode"
                            },
                            color = VelorixTextMuted,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clickable { universalSafeMode = !universalSafeMode }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            } else {
                // Open UPI App Tab (matches screenshots media_5 & media_8)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (universalSafeMode) {
                            "Bank-Limit Bypass Mode Active: Enter $amountFull in your UPI app. It will auto-verify once paid:"
                        } else {
                            "Pre-filled Amount Mode Active: Confirm $amountFull in your installed UPI app:"
                        },
                        color = VelorixTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )

                    // Solid Mint Emerald Launch UPI Button
                    Button(
                        onClick = {
                            val ok = VelorixUtils.launchUpiApp(context, activeUri)
                            if (!ok) onToast("No UPI app detected. Copy ${order.upiId}")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VelorixMint,
                            contentColor = Color.Black
                        ),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_upi_app_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_maximize_redirect),
                            contentDescription = "Launch UPI",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pay $amountFull via Installed UPI App",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Dedicated FamPay Button
                    Surface(
                        color = velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                        border = BorderStroke(1.dp, velorixModalBorder()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable {
                                val ok = VelorixUtils.launchSpecificUpiApp(context, activeUri, "com.fampay.in")
                                if (!ok) onToast("FamPay not installed. Opening UPI chooser...")
                            }
                            .testTag("launch_fampay_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("FamPay", color = velorixModalInk(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Emerald-Outlined Bank-Limit Bypass Toggle Pill
                    Surface(
                        color = if (universalSafeMode) VelorixEmerald.copy(alpha = 0.08f) else velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (universalSafeMode) VelorixMint else velorixModalBorder()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable { universalSafeMode = !universalSafeMode }
                            .testTag("toggle_bank_limit_bypass")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (universalSafeMode) VelorixMint else VelorixTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (universalSafeMode) {
                                    "'Bank Limit Error' Bypass Enabled (Enter $amountCompact in App)"
                                } else {
                                    "Tap to Enable 'Bank Limit Error' Bypass"
                                },
                                color = if (universalSafeMode) VelorixMint else VelorixTextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Copy UPI ID Pill
                    Surface(
                        color = velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                        border = BorderStroke(1.dp, velorixModalBorder()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable {
                                VelorixUtils.copyToClipboard(context, "Velorix UPI ID", order.upiId)
                                onToast("UPI ID copied: ${order.upiId}")
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_copy),
                                contentDescription = "Copy UPI",
                                tint = VelorixMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Copy UPI ID: ${order.upiId}",
                                color = velorixModalInk(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (verifyPhase == VerifyPhase.IDLE) {
                // Session Expiration Countdown
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = VelorixTextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Session Expires in $sessionClock",
                        color = VelorixTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            // Auto-Verify Notice Card
            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                border = BorderStroke(1.dp, velorixModalHairline()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(VelorixMint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "Tip: Adding ${order.orderCode} in your UPI payment note helps match your deposit instantly when multiple players pay at once. A 12-digit UTR fallback is always available below.",
                        color = velorixModalMuted(),
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary CTA Button
            Button(
                onClick = {
                    when (verifyPhase) {
                        VerifyPhase.SUCCESS -> onDismiss()
                        VerifyPhase.FAILED -> onDismiss()
                        VerifyPhase.CHECKING -> Unit
                        VerifyPhase.IDLE, VerifyPhase.TIMED_OUT -> {
                            verifyPhase = VerifyPhase.CHECKING
                            onCheckStatus(order.id, handleStatusResponse)
                        }
                    }
                },
                enabled = !isCheckingStatus,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (verifyPhase) {
                        VerifyPhase.SUCCESS -> VelorixMint
                        else -> velorixModalCtaBg()
                    },
                    contentColor = when (verifyPhase) {
                        VerifyPhase.SUCCESS -> Color.Black
                        else -> velorixModalCtaInk()
                    },
                    disabledContainerColor = velorixModalCtaBg().copy(alpha = 0.55f),
                    disabledContentColor = velorixModalCtaInk().copy(alpha = 0.7f)
                ),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("i_have_paid_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (verifyPhase == VerifyPhase.SUCCESS) Color.Black else velorixModalCtaInk()
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (verifyPhase == VerifyPhase.SUCCESS) VelorixMint else velorixModalCtaBg(),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (verifyPhase) {
                        VerifyPhase.CHECKING -> "Verifying (${formatTimerMmSs(elapsedCheckSec)} / ${formatTimerMmSs(VERIFY_TIMEOUT_SECONDS)})..."
                        VerifyPhase.TIMED_OUT -> "Check Status Again"
                        VerifyPhase.SUCCESS -> "Done • Return to Wallet"
                        VerifyPhase.FAILED -> "Close Order"
                        VerifyPhase.IDLE -> "I Have Paid • Verify Now"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(10.dp))

            // Dark Cancel Payment & Return Button
            Surface(
                color = velorixModalTile(),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(1.dp, velorixModalBorder()),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable {
                        dismissKeyboard()
                        showAbortConfirm = true
                    }
                    .testTag("cancel_payment_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel",
                        tint = VelorixTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cancel Payment & Return",
                        color = VelorixTextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Optional collapsible manual 12-digit UTR fallback
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (showManualUtr) "Hide Manual 12-Digit UTR Entry" else "Need manual fallback? Enter 12-digit UTR",
                color = VelorixTextMuted,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .clickable { showManualUtr = !showManualUtr }
                    .padding(vertical = 4.dp)
            )

            AnimatedVisibility(visible = showManualUtr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.filter(Char::isDigit).take(12) },
                        label = { Text("12-Digit UPI UTR Number", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VelorixMint,
                            unfocusedBorderColor = velorixModalBorder(),
                            focusedTextColor = velorixModalInk(),
                            unfocusedTextColor = velorixModalInk()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("utr_input_field")
                    )
                    Button(
                        onClick = { onSubmitUtr(utrInput) },
                        enabled = !isBusy && utrInput.length == 12,
                        colors = ButtonDefaults.buttonColors(containerColor = VelorixMint, contentColor = Color.Black),
                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("submit_utr_button")
                    ) {
                        Text(if (isBusy) "Submitting..." else "Submit 12-Digit UTR", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Rate limit: 1 new deposit order per 10 min.",
                        color = VelorixTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer Reference
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = VelorixTextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Ref: ${order.orderCode} • Automatic UPI Webhook Sync",
                    color = VelorixTextMuted,
                    fontSize = 11.5.sp
                )
            }
        }
    }

    // Nested BitChord "Abort Payment?" Confirmation Modal (matches screenshot media_13)
    VelorixBitChordModalOverlay(
        visible = showAbortConfirm,
        onDismiss = { showAbortConfirm = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("abort_payment_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Warning",
                    tint = VelorixCoral,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Abort Payment?",
                    color = velorixModalInk(),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (verifyPhase == VerifyPhase.CHECKING || verifyPhase == VerifyPhase.TIMED_OUT) {
                    "If you already paid $amountFull, do NOT cancel — close or enter your 12-digit UTR so we can match ${order.orderCode} safely."
                } else {
                    "If you cancel, the locked session (${order.orderCode}) will be closed and no funds will be added."
                },
                color = VelorixTextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showAbortConfirm = false },
                    modifier = Modifier.testTag("abort_continue_paying_button")
                ) {
                    Text("Continue Paying", color = velorixModalInk(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        showAbortConfirm = false
                        onCancelOrder(order.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelorixCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("abort_confirm_cancel_button")
                ) {
                    Text(
                        text = "Yes, Cancel Payment",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UpiModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) velorixModalTile() else Color.Transparent,
        shape = concentricShape(outerRadius = 14.dp, padding = 4.dp, borderWidth = 1.dp),
        border = if (selected) BorderStroke(1.dp, velorixModalBorder()) else null,
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) velorixModalInk() else velorixModalMuted(),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                color = if (selected) velorixModalInk() else velorixModalMuted(),
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DottedAutoVerifySpinner() {
    val infinite = rememberInfiniteTransition(label = "dotted_spinner")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "spinner_phase"
    )
    val spinnerInk = velorixModalInk()
    Canvas(modifier = Modifier.size(20.dp)) {
        val dots = 8
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        for (i in 0 until dots) {
            val angle = (2.0 * PI * i / dots) + phase * 2.0 * PI
            val alpha = 0.25f + 0.75f * ((i.toFloat() / dots))
            drawCircle(
                color = spinnerInk.copy(alpha = alpha),
                radius = 1.6.dp.toPx(),
                center = Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
            )
        }
    }
}

@Composable
private fun PaymentProcessingTrackerCard(
    order: DepositOrder,
    amountFull: String,
    verifyPhase: VerifyPhase,
    failureReason: String,
    elapsedSec: Int,
    sessionClock: String,
    onCopyRef: () -> Unit,
    onRetryCheck: () -> Unit,
    onOpenUtrFallback: () -> Unit,
    onDone: () -> Unit
) {
    val accent = when (verifyPhase) {
        VerifyPhase.CHECKING, VerifyPhase.SUCCESS -> VelorixMint
        VerifyPhase.TIMED_OUT -> Color(0xFFFBBF24)
        VerifyPhase.FAILED -> VelorixCoral
        VerifyPhase.IDLE -> VelorixMint
    }
    val remainingSec = (VERIFY_TIMEOUT_SECONDS - elapsedSec).coerceAtLeast(0)
    val realProgress = when (verifyPhase) {
        VerifyPhase.SUCCESS -> 1f
        VerifyPhase.TIMED_OUT, VerifyPhase.FAILED -> 1f
        VerifyPhase.CHECKING -> (elapsedSec.toFloat() / VERIFY_TIMEOUT_SECONDS.toFloat()).coerceIn(0.04f, 1f)
        VerifyPhase.IDLE -> 0f
    }
    val badgeLabel = when (verifyPhase) {
        VerifyPhase.CHECKING -> "VERIFYING PAYMENT"
        VerifyPhase.TIMED_OUT -> "NOT CONFIRMED YET"
        VerifyPhase.SUCCESS -> "PAYMENT VERIFIED"
        VerifyPhase.FAILED -> "VERIFICATION STOPPED"
        VerifyPhase.IDLE -> "WAITING"
    }
    val timerChipLabel = when (verifyPhase) {
        VerifyPhase.CHECKING -> "${formatTimerMmSs(remainingSec)} left"
        VerifyPhase.TIMED_OUT -> "Timed out"
        VerifyPhase.SUCCESS -> "Credited"
        VerifyPhase.FAILED -> "Closed"
        VerifyPhase.IDLE -> sessionClock
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top status eyebrow row (flat, no nested outer box)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = badgeLabel,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Text(
                text = timerChipLabel,
                color = VelorixTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Open Radar Verification Hero (replaces static 3 shapes)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VerificationRadarBadge(phase = verifyPhase, accent = accent)

            Spacer(Modifier.height(16.dp))

            Text(
                text = when (verifyPhase) {
                    VerifyPhase.CHECKING -> "Verifying $amountFull Transfer"
                    VerifyPhase.TIMED_OUT -> "Still Waiting for Confirmation"
                    VerifyPhase.SUCCESS -> "+${VelorixUtils.formatVt(order.baseAmount)} Credited!"
                    VerifyPhase.FAILED -> "Could Not Confirm Payment"
                    VerifyPhase.IDLE -> "Waiting for Payment"
                },
                color = velorixModalInk(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = when (verifyPhase) {
                    VerifyPhase.CHECKING -> "Matching exact amount $amountFull and ref ${order.orderCode} with incoming UPI notifications..."
                    VerifyPhase.TIMED_OUT -> "No matching notification arrived within 90s. If money was deducted, enter your 12-digit UTR below so your wallet is credited safely."
                    VerifyPhase.SUCCESS -> "Your deposit order ${order.orderCode} is verified and added to your VeloRix Wallet."
                    VerifyPhase.FAILED -> failureReason.ifBlank { "This session is no longer active." }
                    VerifyPhase.IDLE -> "Complete payment in your UPI app."
                },
                color = VelorixTextSecondary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        // Real Progress Bar (tracks actual 90s timeout)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ref ${order.orderCode}",
                    color = velorixModalInk(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onCopyRef)
                )
                Text(
                    text = if (verifyPhase == VerifyPhase.CHECKING) {
                        "Checked ${formatTimerMmSs(elapsedSec)} / ${formatTimerMmSs(VERIFY_TIMEOUT_SECONDS)}"
                    } else {
                        "Session $sessionClock"
                    },
                    color = VelorixTextSecondary,
                    fontSize = 11.5.sp
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(velorixModalHairline())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(realProgress)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }

        // Quick recovery actions when timed out
        if (verifyPhase == VerifyPhase.TIMED_OUT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(onClick = onOpenUtrFallback)
                        .testTag("timeout_enter_utr_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Enter 12-Digit UTR", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    color = velorixModalTile(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(onClick = onRetryCheck)
                        .testTag("timeout_retry_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Retry Check", color = velorixModalInk(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else if (verifyPhase == VerifyPhase.SUCCESS) {
            Surface(
                color = VelorixMint,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clickable(onClick = onDone)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Done", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(velorixModalHairline())
        )

        // Clean flat 3-Step Verification Checklist (zero nested card!)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VerificationStepRow(
                stepNum = 1,
                title = "Order & Exact Amount Locked",
                subtitle = "${order.orderCode} • $amountFull",
                state = 2
            )
            VerificationStepRow(
                stepNum = 2,
                title = "UPI Notification Match",
                subtitle = when (verifyPhase) {
                    VerifyPhase.SUCCESS -> "Notification verified & matched"
                    VerifyPhase.TIMED_OUT -> "No match yet — use UTR or retry"
                    VerifyPhase.FAILED -> "Verification stopped"
                    else -> "Checking incoming UPI alert..."
                },
                state = when (verifyPhase) {
                    VerifyPhase.SUCCESS -> 2
                    VerifyPhase.CHECKING -> 1
                    else -> 0
                }
            )
            VerificationStepRow(
                stepNum = 3,
                title = "VeloRix Wallet Credit",
                subtitle = if (verifyPhase == VerifyPhase.SUCCESS) {
                    "+${VelorixUtils.formatVt(order.baseAmount)} added to wallet"
                } else {
                    "+${VelorixUtils.formatVt(order.baseAmount)} credited on confirmation"
                },
                state = if (verifyPhase == VerifyPhase.SUCCESS) 2 else 0
            )
        }
    }
}

@Composable
private fun VerificationRadarBadge(
    phase: VerifyPhase,
    accent: Color
) {
    val infinite = rememberInfiniteTransition(label = "verify_radar")
    val ring1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_ring_1"
    )
    val ring2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = androidx.compose.animation.core.StartOffset(900)
        ),
        label = "radar_ring_2"
    )
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_sweep"
    )

    Box(
        modifier = Modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val coreR = 28.dp.toPx()

            if (phase == VerifyPhase.CHECKING) {
                listOf(ring1, ring2).forEach { progress ->
                    val radius = coreR + (maxR - coreR) * progress
                    val alpha = (1f - progress) * 0.42f
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                // Rotating glowing arc around core
                drawArc(
                    color = accent.copy(alpha = 0.2f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(center.x - coreR - 6.dp.toPx(), center.y - coreR - 6.dp.toPx()),
                    size = Size((coreR + 6.dp.toPx()) * 2f, (coreR + 6.dp.toPx()) * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = sweepAngle,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(center.x - coreR - 6.dp.toPx(), center.y - coreR - 6.dp.toPx()),
                    size = Size((coreR + 6.dp.toPx()) * 2f, (coreR + 6.dp.toPx()) * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Static clean halo for SUCCESS / TIMED_OUT / FAILED
                drawCircle(
                    color = accent.copy(alpha = 0.16f),
                    radius = coreR + 12.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = accent.copy(alpha = 0.45f),
                    radius = coreR + 6.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Crisp central core badge
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (phase == VerifyPhase.SUCCESS) accent else accent.copy(alpha = 0.14f))
                .border(1.5.dp, accent.copy(alpha = if (phase == VerifyPhase.SUCCESS) 1f else 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when (phase) {
                VerifyPhase.SUCCESS -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Verified",
                    tint = Color.Black,
                    modifier = Modifier.size(28.dp)
                )
                VerifyPhase.TIMED_OUT, VerifyPhase.FAILED -> Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
                else -> Text(
                    text = "₹",
                    color = accent,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun VerificationStepRow(stepNum: Int, title: String, subtitle: String, state: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when (state) {
                        2 -> VelorixMint
                        1 -> VelorixEmerald.copy(alpha = 0.14f)
                        else -> velorixModalTile()
                    }
                )
                .border(
                    width = 1.2.dp,
                    color = when (state) {
                        2 -> VelorixMint
                        1 -> VelorixMint
                        else -> Color(0xFF3A3F4E)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (state == 2) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
            } else {
                Text(
                    text = stepNum.toString(),
                    color = if (state == 1) VelorixMint else VelorixTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column {
            Text(
                text = title,
                color = if (state == 0) velorixModalMuted() else velorixModalInk(),
                fontSize = 13.5.sp,
                fontWeight = if (state == 0) FontWeight.Medium else FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = if (state == 1) VelorixMint else VelorixTextMuted,
                fontSize = 12.sp
            )
        }
    }
}
