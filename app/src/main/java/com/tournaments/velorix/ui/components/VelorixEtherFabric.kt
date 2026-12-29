package com.tournaments.velorix.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tournaments.velorix.R
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.PlusJakartaSansFont
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixEtherDeep
import com.tournaments.velorix.ui.theme.VelorixEtherIndigo
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.VelorixMagenta
import com.tournaments.velorix.ui.theme.VelorixTextPrimary
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Authentic Ether Fabric AGSL silk warp shader (ported from VelorixEtherFabricTextureView / velorix_31.txt)
private const val ETHER_FABRIC_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float uIsDark;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float2 p = uv * 2.0 - 1.0;
        p.x *= iResolution.x / max(iResolution.y, 1.0);

        float t = iTime * 0.28;
        float w1 = sin(p.x * 2.4 + t + sin(p.y * 1.9 - t * 0.7));
        float w2 = cos(p.y * 2.6 - t * 0.85 + cos(p.x * 2.1 + t * 0.6));
        float w3 = sin((p.x + p.y) * 1.8 + t * 0.55);
        float silk = (w1 * 0.45 + w2 * 0.35 + w3 * 0.20) * 0.5 + 0.5;
        float ribbon = smoothstep(0.22, 0.88, silk);
        float glow = pow(clamp(silk, 0.0, 1.0), 3.0);

        float3 darkBase = float3(0.031, 0.031, 0.059);    // #08080F
        float3 darkIndigo = float3(0.169, 0.133, 0.314);  // #2B2250
        float3 darkAmethyst = float3(0.490, 0.280, 0.820);
        float3 darkCyan = float3(0.120, 0.520, 0.820);

        float3 lightBase = float3(0.969, 0.961, 0.988);   // #F7F5FC
        float3 lightLav = float3(0.910, 0.885, 0.980);
        float3 lightAccent = float3(0.768, 0.710, 0.992);

        float3 dCol = mix(darkBase, darkIndigo, ribbon * 0.78);
        dCol = mix(dCol, darkAmethyst, glow * 0.34);
        dCol = mix(dCol, darkCyan, pow(max(0.0, w2 * 0.5 + 0.5), 4.0) * 0.16);

        float3 lCol = mix(lightBase, lightLav, ribbon * 0.72);
        lCol = mix(lCol, lightAccent, glow * 0.28);

        float3 col = mix(lCol, dCol, uIsDark);
        return half4(col, 1.0);
    }
"""

/**
 * Authentic animated Ether Fabric silk aurora background (AGSL RuntimeShader on API 33+,
 * smooth multi-orb silk fallback on older Android versions).
 */
@Composable
fun VelorixEtherFabricAmbientBackground(
    modifier: Modifier = Modifier,
    forceDark: Boolean? = null
) {
    val isDark = forceDark ?: LocalVelorixDarkTheme.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    val timeState = if (!reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "ether_fabric")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 62.8318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 48_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ether_time"
        )
    } else {
        null
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { runCatching { RuntimeShader(ETHER_FABRIC_AGSL) }.getOrNull() }
        val brush = remember(shader) { shader?.let { ShaderBrush(it) } }
        if (shader != null && brush != null) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .drawWithCache {
                        shader.setFloatUniform("iResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
                        onDrawBehind {
                            shader.setFloatUniform("iTime", timeState?.value ?: 12f)
                            drawRect(brush = brush)
                        }
                    }
            )
            return
        }
    }

    // Silk multi-orb fallback for API < 33
    val baseColor = if (isDark) VelorixEtherDeep else Color(0xFFF7F5FC)
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val r1 = size.maxDimension * 0.62f
                val r2 = size.maxDimension * 0.55f
                val r3 = size.maxDimension * 0.46f
                val w = size.width
                val h = size.height
                onDrawBehind {
                    val timeSec = timeState?.value ?: 12f
                    drawRect(color = baseColor)

                    val orb1 = Offset(
                        x = w * (0.28f + 0.18f * cos(timeSec * 0.5f)),
                        y = h * (0.25f + 0.14f * sin(timeSec * 0.4f))
                    )
                    val orb2 = Offset(
                        x = w * (0.76f + 0.16f * sin(timeSec * 0.35f)),
                        y = h * (0.62f + 0.16f * cos(timeSec * 0.45f))
                    )
                    if (isDark) {
                        val orb3 = Offset(
                            x = w * (0.48f + 0.15f * cos(timeSec * 0.6f + 1.2f)),
                            y = h * (0.82f + 0.10f * sin(timeSec * 0.5f))
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(VelorixEtherIndigo.copy(alpha = 0.85f), Color.Transparent),
                                center = orb1,
                                radius = r1
                            ),
                            radius = r1,
                            center = orb1
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(VelorixAmethyst.copy(alpha = 0.32f), Color.Transparent),
                                center = orb2,
                                radius = r2
                            ),
                            radius = r2,
                            center = orb2
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(VelorixCyan.copy(alpha = 0.18f), Color.Transparent),
                                center = orb3,
                                radius = r3
                            ),
                            radius = r3,
                            center = orb3
                        )
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFEDE7FB), Color.Transparent),
                                center = orb1,
                                radius = r1
                            ),
                            radius = r1,
                            center = orb1
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFC4B5FD).copy(alpha = 0.35f), Color.Transparent),
                                center = orb2,
                                radius = r2
                            ),
                            radius = r2,
                            center = orb2
                        )
                    }
                }
            }
    )
}

data class LenticularEdition(
    val serial: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color
)

private val VelorixLenticularEditions = listOf(
    LenticularEdition(
        serial = "VRX-LENT-001",
        badge = "SEASON 01 • EDITION",
        title = "ROYAL ARENA",
        subtitle = "Official Velorix Competitive Pass",
        primaryColor = VelorixIndigo,
        secondaryColor = VelorixAmethyst,
        glowColor = VelorixCyan
    ),
    LenticularEdition(
        serial = "VRX-LENT-002",
        badge = "GRAND CHAMPION",
        title = "GOLDEN CROWN",
        subtitle = "Verified Podium Hall of Fame",
        primaryColor = VelorixGold,
        secondaryColor = Color(0xFFFF7A00),
        glowColor = Color(0xFFFDE68A)
    ),
    LenticularEdition(
        serial = "VRX-LENT-003",
        badge = "FOUNDER COLLECTOR",
        title = "ELITE PRISM",
        subtitle = "Genesis 1,100 Pre-Register Vault",
        primaryColor = VelorixCyan,
        secondaryColor = VelorixMagenta,
        glowColor = VelorixEmerald
    )
)

/**
 * Interactive 3D-tilting Holographic Lenticular Collector Card (VelorixLenticularArtwork parity).
 * Drag across the card to tilt and shift the holographic foil spectrum; tap to cycle collector editions.
 */
@Composable
fun VelorixLenticularCard(
    holderName: String,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    var editionIndex by remember { mutableIntStateOf(0) }
    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }

    val tiltXState = animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "lent_tilt_x"
    )
    val tiltYState = animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "lent_tilt_y"
    )

    val autoPhaseState = if (!reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "lent_shimmer")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Reverse),
            label = "lent_phase"
        )
    } else {
        null
    }

    val edition = VelorixLenticularEditions[editionIndex]
    val hexPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(212.dp)
            .graphicsLayer {
                rotationX = tiltXState.value
                rotationY = tiltYState.value
                cameraDistance = 14f * density
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDragCancel = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        targetTiltY = (targetTiltY + dragAmount.x * 0.12f).coerceIn(-16f, 16f)
                        targetTiltX = (targetTiltX - dragAmount.y * 0.12f).coerceIn(-12f, 12f)
                    }
                )
            }
            .clickable {
                VelorixUtils.performTactileTick(view)
                editionIndex = (editionIndex + 1) % VelorixLenticularEditions.size
            }
            .testTag("velorix_lenticular_card")
    ) {
        VelorixBeamCard(
            colorVariant = when (editionIndex) {
                0 -> VelorixBeamColorVariant.COLORFUL
                1 -> VelorixBeamColorVariant.SUNSET
                else -> VelorixBeamColorVariant.OCEAN
            },
            cornerRadius = 22.dp,
            containerColor = Color(0xFF0C0D16),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Cybernetic perspective floor grid + hexagonal emblem + holographic foil sweep
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.56f
                            val gridColor = edition.glowColor.copy(alpha = 0.18f)
                            val hexCenter = Offset(w * 0.80f, h * 0.42f)
                            val hexR = min(w, h) * 0.25f
                            hexPath.rewind()
                            for (i in 0 until 6) {
                                val angle = (PI / 3.0 * i) - (PI / 6.0)
                                val px = hexCenter.x + (hexR * cos(angle)).toFloat()
                                val py = hexCenter.y + (hexR * sin(angle)).toFloat()
                                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                            }
                            hexPath.close()
                            val hexFill = Brush.linearGradient(
                                colors = listOf(
                                    edition.primaryColor.copy(alpha = 0.32f),
                                    edition.secondaryColor.copy(alpha = 0.12f)
                                )
                            )
                            val hexStroke = Stroke(width = 1.6.dp.toPx())
                            val auraColors = listOf(
                                edition.primaryColor.copy(alpha = 0.42f),
                                edition.secondaryColor.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                            val sheenColors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.07f),
                                edition.glowColor.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.11f),
                                Color.Transparent
                            )

                            onDrawBehind {
                                val autoPhase = autoPhaseState?.value ?: 0.5f
                                val sheenOffset = ((tiltYState.value / 16f) * 0.45f + (autoPhase - 0.5f) * 0.55f).coerceIn(-0.9f, 0.9f)
                                val auraCenter = Offset(w * (0.5f + sheenOffset * 0.25f), h * 0.35f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = auraColors,
                                        center = auraCenter,
                                        radius = w * 0.72f
                                    ),
                                    radius = w * 0.72f,
                                    center = auraCenter
                                )
                                for (i in 0..5) {
                                    val frac = i / 5f
                                    val y = horizonY + (h - horizonY) * (frac * frac)
                                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                                }
                                for (i in -4..4) {
                                    val bottomX = w * 0.5f + i * (w * 0.18f)
                                    val topX = w * 0.5f + i * (w * 0.05f)
                                    drawLine(gridColor, Offset(topX, horizonY), Offset(bottomX, h), strokeWidth = 1f)
                                }
                                drawPath(path = hexPath, brush = hexFill)
                                drawPath(path = hexPath, color = edition.glowColor.copy(alpha = 0.65f), style = hexStroke)

                                val sheenCenterX = w * (0.5f + sheenOffset * 0.75f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = sheenColors,
                                        start = Offset(sheenCenterX - w * 0.35f, 0f),
                                        end = Offset(sheenCenterX + w * 0.35f, h)
                                    )
                                )
                            }
                        }
                )

                // Foreground Typography & Edition Telemetry
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = edition.primaryColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, edition.glowColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = edition.badge,
                                fontFamily = OrbitronFont,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = edition.serial,
                            fontFamily = OrbitronFont,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }

                    Column {
                        Text(
                            text = edition.title,
                            fontFamily = OrbitronFont,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = edition.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PASS HOLDER",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                            Text(
                                text = holderName.ifBlank { "VELORIX PRO" }.uppercase(),
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VelorixLenticularEditions.indices.forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == editionIndex) 16.dp else 6.dp, 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == editionIndex) edition.glowColor
                                            else Color.White.copy(alpha = 0.3f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Authentic Vel-X-yra Genesis Pre-Register Drop Vault Overlay (VelorixGenesisGiftKt parity).
 */
@Composable
fun VelorixGenesisGiftOverlay(
    playerName: String,
    alreadyClaimed: Boolean,
    onClaimReward: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val reduceMotion = LocalVelorixReduceAnimation.current
    var unboxed by remember { mutableStateOf(alreadyClaimed) }
    var confettiPop by remember { mutableIntStateOf(0) }

    val pulseState = if (!reduceMotion && !unboxed) {
        val infinite = rememberInfiniteTransition(label = "genesis_box")
        infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "box_pulse"
        )
    } else {
        null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("genesis_gift_overlay"),
            contentAlignment = Alignment.Center
        ) {
            VelorixEtherFabricAmbientBackground(forceDark = true)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            )

            AnimatedContent(
                targetState = unboxed,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = spring(0.84f, 480f)))
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "genesis_reveal"
            ) { isRevealed ->
                if (!isRevealed) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = VelorixAmethyst.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, VelorixAmethyst.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "GENESIS 1,100 • PRE-REGISTER DROP",
                                fontFamily = OrbitronFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(24.dp))

                        // Interactive pulsing 3D-styled Genesis Vault Box
                        val vaultShape = remember { VelorixSquircleShape(0.24f, 34.dp) }
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .graphicsLayer {
                                    val p = pulseState?.value ?: 1f
                                    scaleX = p
                                    scaleY = p
                                }
                                .clip(vaultShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF2E1E59), Color(0xFF141126), Color(0xFF1F163D))
                                    )
                                )
                                .border(
                                    width = 1.8.dp,
                                    brush = Brush.sweepGradient(
                                        listOf(VelorixCyan, VelorixIndigo, VelorixAmethyst, VelorixMagenta, VelorixGold, VelorixCyan)
                                    ),
                                    shape = vaultShape
                                )
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    unboxed = true
                                    confettiPop++
                                    onClaimReward()
                                }
                                .testTag("genesis_unbox_trigger"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Vertical & horizontal metallic ribbon
                                val rw = 20.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(VelorixGold.copy(alpha = 0.85f), VelorixAmethyst.copy(alpha = 0.85f))
                                    ),
                                    topLeft = Offset((size.width - rw) / 2f, 0f),
                                    size = Size(rw, size.height)
                                )
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(VelorixCyan.copy(alpha = 0.75f), VelorixGold.copy(alpha = 0.85f))
                                    ),
                                    topLeft = Offset(0f, (size.height - rw) / 2f),
                                    size = Size(size.width, rw)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(VelorixAsteriskShape())
                                    .background(Color(0xFF0E0B1A))
                                    .border(1.5.dp, VelorixGold, VelorixAsteriskShape()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "V",
                                    fontFamily = OrbitronFont,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VelorixGold
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Text(
                            text = "Vel-X-yra Founder Vault",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = VelorixTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Tap the Genesis Vault to claim your Founder Drop & daily Combat Streak reward.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VelorixTextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                unboxed = true
                                confettiPop++
                                onClaimReward()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VelorixIndigo, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("genesis_open_button")
                        ) {
                            Text("UNBOX GENESIS VAULT", fontFamily = OrbitronFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Maybe later",
                            style = MaterialTheme.typography.labelLarge,
                            color = VelorixTextSecondary,
                            modifier = Modifier
                                .clickable { onDismiss() }
                                .padding(10.dp)
                        )
                    }
                } else {
                    VelorixBeamCard(
                        colorVariant = VelorixBeamColorVariant.COLORFUL,
                        cornerRadius = 28.dp,
                        containerColor = Color(0xFF14151A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(VelorixAsteriskShape())
                                    .background(
                                        Brush.linearGradient(listOf(VelorixIndigo, VelorixAmethyst, VelorixCyan))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_untitledui_trophy),
                                    contentDescription = "Genesis Reward",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "VEL-X-YRA DROP UNLOCKED",
                                fontFamily = OrbitronFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = VelorixCyan
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "+25 VT • GENESIS PASS",
                                fontFamily = OrbitronFont,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = VelorixGold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Welcome to the 1,100 Founder Roster, ${playerName.ifBlank { "Champion" }}. Your daily streak & Vel-X-yra collector emblem are active.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VelorixTextSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(20.dp))

                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = VelorixIndigo, contentColor = Color.White),
                                shape = concentricShape(
                                    outerRadius = 28.dp,
                                    padding = 24.dp,
                                    borderWidth = 1.8.dp,
                                    desiredRadius = 14.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("genesis_close_button")
                            ) {
                                Text("RETURN TO ARENA", fontFamily = OrbitronFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            VelorixPaperConfettiLayer(triggerCount = confettiPop)
        }
    }
}
