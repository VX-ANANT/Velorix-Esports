package com.tournaments.velorix.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tournaments.velorix.R
import com.tournaments.velorix.data.TransactionRecord
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.VelorixKyantGreen
import com.tournaments.velorix.ui.theme.VelorixMagenta
import com.tournaments.velorix.ui.theme.VelorixThermalInk
import com.tournaments.velorix.ui.theme.VelorixThermalMuted
import com.tournaments.velorix.ui.theme.VelorixThermalPaper
import com.tournaments.velorix.ui.theme.VelorixThermalRule
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Authentic superellipse Squircle shape reconstructed from VelorixSquircleShape.java.
 */
class VelorixSquircleShape(
    private val cornerFraction: Float = 0.24f,
    private val maxCornerDp: Dp = 32.dp
) : Shape {
    companion object {
        private val Q_X = floatArrayOf(
            0.0f, 0.336f, 0.443f, 0.52f, 0.582f, 0.635f, 0.681f, 0.722f, 0.758f, 0.791f,
            0.82f, 0.847f, 0.871f, 0.892f, 0.912f, 0.929f, 0.944f, 0.957f, 0.969f, 0.978f,
            0.986f, 0.992f, 0.997f, 0.999f, 1.0f
        )
        private val Q_Y = floatArrayOf(
            0.0f, 0.001f, 0.003f, 0.008f, 0.014f, 0.022f, 0.031f, 0.043f, 0.056f, 0.071f,
            0.088f, 0.108f, 0.129f, 0.153f, 0.18f, 0.209f, 0.242f, 0.278f, 0.319f, 0.365f,
            0.418f, 0.48f, 0.557f, 0.664f, 1.0f
        )
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val maxPx = with(density) { maxCornerDp.toPx() }
        val r = min(min(w, h) * cornerFraction, min(maxPx, min(w, h) * 0.5f))
        val path = Path().apply {
            val rightStart = w - r
            moveTo(rightStart, 0f)
            for (i in 1 until Q_X.size) lineTo(rightStart + Q_X[i] * r, Q_Y[i] * r)
            lineTo(w, h - r)
            for (i in Q_X.size - 2 downTo 0) lineTo(rightStart + Q_X[i] * r, h - Q_Y[i] * r)
            lineTo(r, h)
            for (i in 1 until Q_X.size) lineTo(r - Q_X[i] * r, h - Q_Y[i] * r)
            lineTo(0f, r)
            for (i in Q_X.size - 2 downTo 0) lineTo(r - Q_X[i] * r, Q_Y[i] * r)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Authentic 8-lobed starburst / asterisk collector badge shape (VelorixAsteriskShape parity).
 */
class VelorixAsteriskShape(
    private val lobes: Int = 8,
    private val depth: Float = 0.16f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = min(cx, cy) * (1f - depth)
        val steps = 96
        val path = Path().apply {
            for (i in 0..steps) {
                val theta = (2.0 * PI * i) / steps
                val mod = 1f + depth * cos(lobes * theta).toFloat()
                val x = cx + baseR * mod * cos(theta).toFloat()
                val y = cy + baseR * mod * sin(theta).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Delegates directly to the optical expanding-lens [VelorixLiquidToggle] so every switch
 * across VeloRix shares identical 62x28dp track & 50x34dp overhanging glass-lens physics.
 */
@Composable
fun VelorixLiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = VelorixKyantGreen
) {
    VelorixLiquidToggle(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        activeColor = activeColor
    )
}

/**
 * Smooth ScrollFade top/bottom edge scrim (VelorixScrollFade parity for Wallet & Feeds).
 */
fun Modifier.velorixScrollFade(
    edgeColor: Color,
    fadeHeight: Dp = 20.dp
): Modifier = drawWithCache {
    val px = fadeHeight.toPx()
    val topBrush = Brush.verticalGradient(
        colors = listOf(edgeColor, Color.Transparent),
        startY = 0f,
        endY = px
    )
    val bottomBrush = Brush.verticalGradient(
        colors = listOf(Color.Transparent, edgeColor),
        startY = (size.height - px).coerceAtLeast(0f),
        endY = size.height
    )
    onDrawWithContent {
        drawContent()
        drawRect(brush = topBrush, size = Size(size.width, px))
        drawRect(
            brush = bottomBrush,
            topLeft = Offset(0f, (size.height - px).coerceAtLeast(0f)),
            size = Size(size.width, px)
        )
    }
}

enum class VelorixBeamColorVariant { COLORFUL, OCEAN, SUNSET, MONO }

enum class VelorixBeamSize { MD, SM }

/**
 * Authentic Dual-Pass Rotating SweepGradient Prism Border Beam (VelorixBeamCardKt / velorix_27.txt parity).
 * Renders a soft outer prism halo stroke (2.4x width) + sharp 1.9dp inner core stroke rotating smoothly.
 */
@Composable
fun VelorixBeamCard(
    modifier: Modifier = Modifier,
    colorVariant: VelorixBeamColorVariant = VelorixBeamColorVariant.COLORFUL,
    beamSize: VelorixBeamSize = VelorixBeamSize.MD,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color? = null,
    secondaryColor: Color? = null,
    content: @Composable () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val angleState = if (!reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "prism_beam")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (beamSize == VelorixBeamSize.MD) 3200 else 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "beam_rot"
        )
    } else {
        null
    }

    val sweepColors = remember(colorVariant, accentColor, secondaryColor, isDark) {
        if (accentColor != null && secondaryColor != null) {
            listOf(
                Color.Transparent,
                accentColor.copy(alpha = 0.25f),
                accentColor,
                secondaryColor,
                secondaryColor.copy(alpha = 0.20f),
                Color.Transparent,
                Color.Transparent
            )
        } else {
            when (colorVariant) {
                VelorixBeamColorVariant.COLORFUL -> listOf(
                    Color.Transparent,
                    VelorixCyan.copy(alpha = 0.25f),
                    VelorixCyan,
                    VelorixIndigo,
                    VelorixAmethyst,
                    VelorixMagenta,
                    VelorixGold.copy(alpha = 0.85f),
                    Color.Transparent,
                    Color.Transparent
                )
                VelorixBeamColorVariant.OCEAN -> listOf(
                    Color.Transparent,
                    Color(0xFF0EA5E9).copy(alpha = 0.22f),
                    VelorixCyan,
                    VelorixEmerald,
                    Color(0xFF38BDF8),
                    Color.Transparent,
                    Color.Transparent
                )
                VelorixBeamColorVariant.SUNSET -> listOf(
                    Color.Transparent,
                    VelorixGold.copy(alpha = 0.25f),
                    VelorixGold,
                    Color(0xFFFF6B35),
                    VelorixMagenta,
                    Color.Transparent,
                    Color.Transparent
                )
                VelorixBeamColorVariant.MONO -> listOf(
                    Color.Transparent,
                    (if (isDark) Color.White else Color(0xFF334155)).copy(alpha = 0.16f),
                    (if (isDark) Color.White else Color(0xFF1E293B)).copy(alpha = 0.72f),
                    Color.Transparent,
                    Color.Transparent
                )
            }
        }
    }

    val coreStrokeDp = if (beamSize == VelorixBeamSize.MD) 1.8.dp else 1.3.dp
    val baseBorderColor = MaterialTheme.colorScheme.outline
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .drawWithCache {
                val crPx = cornerRadius.toPx()
                val cr = CornerRadius(crPx, crPx)
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseStroke = Stroke(width = 1.dp.toPx())
                val haloStroke = Stroke(width = (coreStrokeDp * 2.6f).toPx())
                val coreStroke = Stroke(width = coreStrokeDp.toPx())
                val sweepBrush = Brush.sweepGradient(colors = sweepColors, center = center)
                val rimColor = baseBorderColor.copy(alpha = if (isDark) 0.75f else 0.9f)
                val haloAlpha = if (isDark) 0.28f else 0.18f
                val coreAlpha = if (isDark) 0.95f else 0.85f

                onDrawWithContent {
                    drawContent()
                    drawRoundRect(color = rimColor, cornerRadius = cr, style = baseStroke)
                    rotate(degrees = angleState?.value ?: 35f, pivot = center) {
                        drawRoundRect(brush = sweepBrush, alpha = haloAlpha, cornerRadius = cr, style = haloStroke)
                        drawRoundRect(brush = sweepBrush, alpha = coreAlpha, cornerRadius = cr, style = coreStroke)
                    }
                }
            }
    ) {
        content()
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val speed: Float,
    val drift: Float,
    val sizeDp: Float,
    val color: Color,
    val initialRot: Float
)

@Composable
fun VelorixPaperConfettiLayer(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    if (triggerCount <= 0) return

    val progress = remember { Animatable(0f) }
    var active by remember(triggerCount) { androidx.compose.runtime.mutableStateOf(true) }
    val pieces = remember(triggerCount) {
        val palette = listOf(VelorixIndigo, VelorixCyan, VelorixGold, VelorixKyantGreen, VelorixAmethyst, VelorixMagenta, Color.White)
        List(48) {
            ConfettiPiece(
                xFrac = Random.nextFloat(),
                speed = 0.7f + Random.nextFloat() * 0.9f,
                drift = (Random.nextFloat() - 0.5f) * 150f,
                sizeDp = 5f + Random.nextFloat() * 6f,
                color = palette[it % palette.size],
                initialRot = Random.nextFloat() * 360f
            )
        }
    }

    LaunchedEffect(triggerCount) {
        active = true
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(1900, easing = LinearEasing))
        active = false
    }

    if (!active) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (i in pieces.indices) {
            val p = pieces[i]
            val x = (p.xFrac * size.width) + (p.drift * t)
            val y = -30f + (size.height * 0.92f * t * p.speed)
            val rot = p.initialRot + (t * 420f)
            val px = p.sizeDp.dp.toPx()
            rotate(degrees = rot, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - px / 2f, y - px / 2f),
                    size = Size(px, px * 0.55f)
                )
            }
        }
    }
}

/**
 * Authentic 22-tooth jagged thermal receipt bottom edge (VelorixTornShape / velorix_39.txt parity).
 */
private val VelorixTornShape = GenericShape { size, _ ->
    val teeth = 22
    val toothWidth = size.width / teeth
    val toothHeight = 14f
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - toothHeight)
    for (i in teeth downTo 1) {
        val rightX = i * toothWidth
        val leftX = (i - 1) * toothWidth
        val midX = (rightX + leftX) / 2f
        lineTo(midX, size.height)
        lineTo(leftX, size.height - toothHeight)
    }
    lineTo(0f, 0f)
    close()
}

/**
 * Authentic Thermal Paper Receipt Printer Dialog (VelorixReceiptPrinterKt / velorix_37.txt parity):
 * Metallic top printer slot + smoothly extruded crisp #FDFCF9 light thermal paper with monospace ledger & jagged bottom tear.
 */
@Composable
fun VelorixTransactionReceiptDialog(
    tx: TransactionRecord,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val feedProgress = remember(tx.id) { Animatable(0f) }
    var paperHeightPx by remember { mutableIntStateOf(1200) }

    LaunchedEffect(tx.id) {
        feedProgress.snapTo(0f)
        feedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
    }

    val signPrefix = if (tx.isDebit) "-" else "+"
    val amountColor = if (tx.isDebit) VelorixCrimson else Color(0xFF059669)
    val timestampText = tx.createdAt?.toDate()?.time?.let { VelorixUtils.formatDateTime(it) }
        ?: VelorixUtils.formatDateTime(System.currentTimeMillis())

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("thermal_receipt_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Metallic Thermal Printer Feed Slot (18.dp housing + 5.dp dark slit)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF3A3D4D), Color(0xFF1A1C26), Color(0xFF11121A))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF050508))
                )
            }

            // Clipped Paper Feed Window so paper slides seamlessly out of the top slit
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .offset(y = (-5).dp)
                    .clipToBounds()
            ) {
                Surface(
                    shape = VelorixTornShape,
                    color = VelorixThermalPaper,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { if (it.height > 0) paperHeightPx = it.height }
                        .graphicsLayer {
                            translationY = (1f - feedProgress.value) * -paperHeightPx.toFloat()
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                            .padding(bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "VELORIX ESPORTS",
                            fontFamily = OrbitronFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            color = VelorixThermalInk
                        )
                        Text(
                            text = "OFFICIAL LEDGER RECEIPT",
                            fontFamily = OrbitronFont,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = VelorixThermalMuted
                        )

                        Spacer(Modifier.height(14.dp))
                        DashedReceiptDivider()
                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (tx.type == "DAILY_REWARD") "+${tx.amount.toInt()} TOKENS"
                            else "$signPrefix₹${"%.2f".format(tx.amount)}",
                            fontFamily = OrbitronFont,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = amountColor
                        )

                        Spacer(Modifier.height(6.dp))

                        val isCompleted = tx.status.equals("COMPLETED", ignoreCase = true) ||
                            tx.status.equals("APPROVED", ignoreCase = true)
                        Surface(
                            color = if (isCompleted) Color(0xFFD1FAE5) else Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_check_circle),
                                    contentDescription = "Status",
                                    tint = if (isCompleted) Color(0xFF047857) else Color(0xFFB45309),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tx.status,
                                    fontFamily = OrbitronFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCompleted) Color(0xFF047857) else Color(0xFFB45309)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        DashedReceiptDivider()
                        Spacer(Modifier.height(10.dp))

                        ReceiptLine("DETAIL", tx.title)
                        ReceiptLine("TYPE", tx.type.replace("_", " "))
                        ReceiptLine("DATE", timestampText)
                        if (tx.referenceId.isNotBlank()) ReceiptLine("REF ID", tx.referenceId)
                        if (tx.utrNumber.isNotBlank()) ReceiptLine("UTR", tx.utrNumber)

                        Spacer(Modifier.height(12.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_barcode),
                            contentDescription = "Receipt Verification Barcode",
                            tint = VelorixThermalInk.copy(alpha = 0.85f),
                            modifier = Modifier.size(width = 172.dp, height = 30.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        DashedReceiptDivider()
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color(0xFFF3F4F6),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, VelorixThermalRule),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable {
                                        VelorixUtils.copyToClipboard(
                                            context,
                                            "Receipt ID",
                                            tx.referenceId.ifBlank { tx.id }
                                        )
                                    }
                                    .testTag("copy_receipt_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_untitledui_copy),
                                        contentDescription = "Copy Ref",
                                        tint = VelorixThermalInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Copy ID",
                                        fontFamily = OrbitronFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VelorixThermalInk
                                    )
                                }
                            }

                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = VelorixThermalInk, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("close_receipt_button")
                            ) {
                                Text(
                                    text = "Done",
                                    fontFamily = OrbitronFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashedReceiptDivider() {
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .drawWithCache {
                val endX = size.width
                onDrawBehind {
                    drawLine(
                        color = VelorixThermalRule,
                        start = Offset(0f, 1f),
                        end = Offset(endX, 1f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }
            }
    )
}

@Composable
private fun ReceiptLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = OrbitronFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = VelorixThermalMuted
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            fontFamily = OrbitronFont,
            fontSize = 11.5.sp,
            color = VelorixThermalInk,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
        )
    }
}
