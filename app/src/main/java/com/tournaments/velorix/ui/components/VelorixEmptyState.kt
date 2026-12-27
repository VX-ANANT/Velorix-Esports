package com.tournaments.velorix.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Curated, genuinely interactive empty state scenes — zero generic trophies, zero static slop:
 * - [WALLET_LEDGER]: TrustVest-style draggable X-ray magnifying glass over payment & bill cards
 * - [ARENA_LOBBIES]: Live sweeping radar scope with tap-to-ping sonar rings
 * - [ENROLLED_PASSES]: Slide-to-peek holographic Room Pass exposing a shimmering QR matrix
 * - [SCOREBOARD_ARCHIVE]: Scrubbable architectural podium equalizer with live rank caliper
 * - [ROSTER_SLOTS]: Magnetic orbiting squad seat constellation linked by tether lines
 * - [LOBBY_CHAT]: Interactive radio waveform chat bubbles rippling on tap/scrub
 * - [SUPPORT_TICKETS]: Pull-open dossier folder revealing a priority desk ticket slip
 * - [INBOX_ALERTS]: Swipe-to-cycle alert strip deck with spring snap-back
 */
enum class VelorixEmptyVariant {
    ARENA_LOBBIES,
    ENROLLED_PASSES,
    SCOREBOARD_ARCHIVE,
    WALLET_LEDGER,
    ROSTER_SLOTS,
    LOBBY_CHAT,
    SUPPORT_TICKETS,
    INBOX_ALERTS
}

@Immutable
private data class EmptyStagePalette(
    val isDark: Boolean,
    val containerBg: Color,
    val containerBorder: Color,
    val dotColor: Color,
    val cardBg: Color,
    val cardBgBack: Color,
    val cardBorder: Color,
    val lineStrong: Color,
    val lineSoft: Color,
    val accent: Color,
    val mint: Color,
    val ink: Color,
    val muted: Color,
    val handleColor: Color,
    val primaryBtnBg: Color,
    val primaryBtnFg: Color,
    val secondaryBtnBg: Color,
    val secondaryBtnBorder: Color,
    val secondaryBtnFg: Color
)

@Composable
private fun rememberEmptyStagePalette(accentOverride: Color? = null): EmptyStagePalette {
    val isDark = LocalVelorixDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val accent = accentOverride ?: if (isDark) VelorixEmerald else Color(0xFF10B981)
    return remember(isDark, cs.surface, cs.onSurface, accent) {
        if (isDark) {
            EmptyStagePalette(
                isDark = true,
                containerBg = Color(0xFF090A0F),
                containerBorder = Color.White.copy(alpha = 0.08f),
                dotColor = Color.White.copy(alpha = 0.11f),
                cardBg = Color(0xFF151822),
                cardBgBack = Color(0xFF0F1119),
                cardBorder = Color.White.copy(alpha = 0.13f),
                lineStrong = Color.White.copy(alpha = 0.25f),
                lineSoft = Color.White.copy(alpha = 0.11f),
                accent = accent,
                mint = Color(0xFF22D3A0),
                ink = Color.White,
                muted = Color(0xFF94A3B8),
                handleColor = Color(0xFFE5E7EB),
                primaryBtnBg = Color.White,
                primaryBtnFg = Color(0xFF09090B),
                secondaryBtnBg = Color(0xFF13151C),
                secondaryBtnBorder = Color.White.copy(alpha = 0.13f),
                secondaryBtnFg = Color(0xFFE2E8F0)
            )
        } else {
            EmptyStagePalette(
                isDark = false,
                containerBg = Color(0xFFFFFFFF),
                containerBorder = Color(0xFF0F172A).copy(alpha = 0.08f),
                dotColor = Color(0xFF0F172A).copy(alpha = 0.09f),
                cardBg = Color(0xFFFFFFFF),
                cardBgBack = Color(0xFFF3F5F8),
                cardBorder = Color(0xFFCBD5E1),
                lineStrong = Color(0xFFCBD5E1),
                lineSoft = Color(0xFFE2E8F0),
                accent = accent,
                mint = Color(0xFF10B981),
                ink = Color(0xFF0F172A),
                muted = Color(0xFF64748B),
                handleColor = Color(0xFF111827),
                primaryBtnBg = Color(0xFF0F172A),
                primaryBtnFg = Color.White,
                secondaryBtnBg = Color(0xFFF8FAFC),
                secondaryBtnBorder = Color(0xFF0F172A).copy(alpha = 0.12f),
                secondaryBtnFg = Color(0xFF1E293B)
            )
        }
    }
}

@Composable
fun VelorixInteractiveEmptyState(
    variant: VelorixEmptyVariant,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    compact: Boolean = false,
    showContainer: Boolean = true,
    interactionHint: String? = null,
    primaryCtaLabel: String? = null,
    primaryCtaTestTag: String? = null,
    onPrimaryCtaClick: (() -> Unit)? = null,
    secondaryCtaLabel: String? = null,
    secondaryCtaTestTag: String? = null,
    onSecondaryCtaClick: (() -> Unit)? = null
) {
    val palette = rememberEmptyStagePalette(accentColor)
    val defaultHint = when (variant) {
        VelorixEmptyVariant.WALLET_LEDGER -> "Drag the lens to scan"
        VelorixEmptyVariant.ARENA_LOBBIES -> "Tap anywhere to ping radar"
        VelorixEmptyVariant.ENROLLED_PASSES -> "Slide pass to reveal QR"
        VelorixEmptyVariant.SCOREBOARD_ARCHIVE -> "Scrub across bars"
        VelorixEmptyVariant.ROSTER_SLOTS -> "Drag to magnetize slots"
        VelorixEmptyVariant.LOBBY_CHAT -> "Tap signal wave"
        VelorixEmptyVariant.SUPPORT_TICKETS -> "Tap or pull down folder"
        VelorixEmptyVariant.INBOX_ALERTS -> "Swipe top card to cycle"
    }
    val resolvedHint = interactionHint ?: defaultHint

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 16.dp else 22.dp,
                    vertical = if (compact) 18.dp else 26.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val stageShape = if (showContainer) {
                concentricShape(
                    outerRadius = 24.dp,
                    padding = if (compact) 16.dp else 22.dp,
                    borderWidth = 1.dp,
                    desiredRadius = 18.dp
                )
            } else {
                RoundedCornerShape(18.dp)
            }
            InteractiveSceneHost(
                variant = variant,
                palette = palette,
                stageHeight = if (compact) 152.dp else 188.dp,
                stageShape = stageShape,
                hint = resolvedHint
            )

            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))

            VelorixTextsRevealLine(shown = true, lineIndex = 0) {
                Text(
                    text = title,
                    fontFamily = GffDevanagariFont,
                    color = palette.ink,
                    fontSize = if (compact) 15.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(5.dp))

            VelorixTextsRevealLine(shown = true, lineIndex = 1) {
                Text(
                    text = subtitle,
                    fontFamily = GffDevanagariFont,
                    color = palette.muted,
                    fontSize = if (compact) 12.sp else 12.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            AnimatedVisibility(
                visible = (primaryCtaLabel != null && onPrimaryCtaClick != null) ||
                    (secondaryCtaLabel != null && onSecondaryCtaClick != null),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier.padding(top = if (compact) 14.dp else 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (secondaryCtaLabel != null && onSecondaryCtaClick != null) {
                        Surface(
                            color = palette.secondaryBtnBg,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, palette.secondaryBtnBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onSecondaryCtaClick)
                                .let { if (secondaryCtaTestTag != null) it.testTag(secondaryCtaTestTag) else it }
                        ) {
                            Text(
                                text = secondaryCtaLabel,
                                fontFamily = GffDevanagariFont,
                                color = palette.secondaryBtnFg,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            )
                        }
                    }

                    if (primaryCtaLabel != null && onPrimaryCtaClick != null) {
                        Button(
                            onClick = onPrimaryCtaClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryBtnBg,
                                contentColor = palette.primaryBtnFg
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .let { if (primaryCtaTestTag != null) it.testTag(primaryCtaTestTag) else it }
                        ) {
                            Text(
                                text = primaryCtaLabel,
                                fontFamily = GffDevanagariFont,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showContainer) {
        Surface(
            color = palette.containerBg,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.containerBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            content()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun InteractiveSceneHost(
    variant: VelorixEmptyVariant,
    palette: EmptyStagePalette,
    stageHeight: Dp,
    stageShape: RoundedCornerShape,
    hint: String
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }

    val phase = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "empty_scene_loop")
        val v by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "empty_scene_phase"
        )
        v
    } else {
        0.15f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(stageShape)
            .testTag("empty_state_stage_${variant.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        when (variant) {
            VelorixEmptyVariant.WALLET_LEDGER -> WalletMagnifierXRayScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.ARENA_LOBBIES -> ArenaRadarPingScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.ENROLLED_PASSES -> RoomPassQrPeelScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.SCOREBOARD_ARCHIVE -> ScoreboardEqualizerScrubScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.ROSTER_SLOTS -> RosterMagneticOrbitScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.LOBBY_CHAT -> LobbySignalWaveformScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.SUPPORT_TICKETS -> SupportDossierDrawerScene(palette, phase, reducedMotion)
            VelorixEmptyVariant.INBOX_ALERTS -> InboxSwipeDeckScene(palette, phase, reducedMotion)
        }

        // Whisper-quiet interaction badge anchored neatly at bottom edge
        Text(
            text = hint,
            fontFamily = GffDevanagariFont,
            color = palette.muted.copy(alpha = 0.62f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
    }
}

/**
 * 1. WALLET_LEDGER — TrustVest-style draggable X-ray magnifying glass!
 * Renders the wireframe payment request card & tilted cash bills twice:
 * once muted underneath, and once magnified (1.28x) + emerald-illuminated strictly inside
 * the circular glass lens clipping path as the user drags it around.
 */
@Composable
private fun WalletMagnifierXRayScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val lensOffsetX = remember { Animatable(0f) }
    val lensOffsetY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val idleX = if (!reducedMotion && !isDragging) sin(phase * 2f * PI.toFloat()) * 22f else 0f
    val idleY = if (!reducedMotion && !isDragging) cos(phase * 4f * PI.toFloat()) * 6f else 0f

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    VelorixUtils.performTactileTick(view)
                    val cx = size.width / 2f
                    val cy = size.height / 2f - 8f
                    val tx = ((tap.x - cx) / size.width * 2f).coerceIn(-0.62f, 0.62f)
                    val ty = ((tap.y - cy) / size.height * 2f).coerceIn(-0.48f, 0.48f)
                    scope.launch {
                        launch { lensOffsetX.animateTo(tx, spring(0.62f, 280f)) }
                        launch { lensOffsetY.animateTo(ty, spring(0.62f, 280f)) }
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        VelorixUtils.performTactileTick(view)
                    },
                    onDragEnd = {
                        isDragging = false
                        scope.launch {
                            launch { lensOffsetX.animateTo(0f, spring(0.60f, 180f)) }
                            launch { lensOffsetY.animateTo(0f, spring(0.60f, 180f)) }
                        }
                    },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, amount ->
                        change.consume()
                        scope.launch {
                            lensOffsetX.snapTo((lensOffsetX.value + amount.x / (size.width * 0.45f)).coerceIn(-0.68f, 0.68f))
                            lensOffsetY.snapTo((lensOffsetY.value + amount.y / (size.height * 0.45f)).coerceIn(-0.55f, 0.55f))
                        }
                    }
                )
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f - 6.dp.toPx()

        // Base muted wireframe card + two tilted banknote bills (TrustVest composition)
        drawWalletTrustVestScene(
            center = Offset(cx, cy),
            palette = palette,
            illuminated = false
        )

        // Lens position (drifts smoothly when untouched, snaps under finger when dragged)
        val lensCenter = Offset(
            x = cx - 10.dp.toPx() + lensOffsetX.value * size.width * 0.42f + idleX.dp.toPx(),
            y = cy - 2.dp.toPx() + lensOffsetY.value * size.height * 0.36f + idleY.dp.toPx()
        )
        val lensRadius = 33.dp.toPx()

        // Bold angled handle behind the lens rim (drawn down-left like the reference)
        val angleRad = (132.0 * PI / 180.0).toFloat()
        val handleStart = Offset(
            lensCenter.x + cos(angleRad) * (lensRadius + 3.dp.toPx()),
            lensCenter.y + sin(angleRad) * (lensRadius + 3.dp.toPx())
        )
        val handleEnd = Offset(
            lensCenter.x + cos(angleRad) * (lensRadius + 34.dp.toPx()),
            lensCenter.y + sin(angleRad) * (lensRadius + 34.dp.toPx())
        )
        // Connector neck
        drawLine(
            color = if (palette.isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
            start = Offset(
                lensCenter.x + cos(angleRad) * (lensRadius - 1.dp.toPx()),
                lensCenter.y + sin(angleRad) * (lensRadius - 1.dp.toPx())
            ),
            end = handleStart,
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Butt
        )
        // Thick grip handle
        drawLine(
            color = palette.handleColor,
            start = handleStart,
            end = handleEnd,
            strokeWidth = 11.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Magnified X-Ray layer clipped strictly inside the circular lens!
        val lensClip = Path().apply {
            addOval(Rect(lensCenter.x - lensRadius, lensCenter.y - lensRadius, lensCenter.x + lensRadius, lensCenter.y + lensRadius))
        }
        clipPath(lensClip) {
            drawCircle(
                color = if (palette.isDark) Color(0xFF0E1716) else Color(0xFFF0FDF8),
                radius = lensRadius,
                center = lensCenter
            )
            scale(scaleX = 1.24f, scaleY = 1.24f, pivot = lensCenter) {
                drawWalletTrustVestScene(
                    center = Offset(cx, cy),
                    palette = palette,
                    illuminated = true
                )
            }
            // Soft diagonal glass sheen across the lens
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.12f)
                    ),
                    start = Offset(lensCenter.x - lensRadius, lensCenter.y - lensRadius),
                    end = Offset(lensCenter.x + lensRadius, lensCenter.y + lensRadius)
                ),
                topLeft = Offset(lensCenter.x - lensRadius, lensCenter.y - lensRadius),
                size = Size(lensRadius * 2f, lensRadius * 2f)
            )
        }

        // Crisp double steel bezel rim around lens
        drawCircle(
            color = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.14f),
            radius = lensRadius + 3.dp.toPx(),
            center = lensCenter + Offset(0f, 2.dp.toPx()),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = if (palette.isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            radius = lensRadius,
            center = lensCenter,
            style = Stroke(width = 4.dp.toPx())
        )
        drawCircle(
            color = palette.mint.copy(alpha = 0.55f),
            radius = lensRadius - 2.dp.toPx(),
            center = lensCenter,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

private fun DrawScope.drawWalletTrustVestScene(
    center: Offset,
    palette: EmptyStagePalette,
    illuminated: Boolean
) {
    val activeMint = palette.mint
    val borderStroke = if (illuminated) activeMint else activeMint.copy(alpha = 0.55f)
    val mainLine = if (illuminated) activeMint else palette.lineStrong
    val subLine = if (illuminated) activeMint.copy(alpha = 0.52f) else palette.lineSoft

    // 1. Center main payment request card
    val cardW = 148.dp.toPx()
    val cardH = 76.dp.toPx()
    val cardTopLeft = Offset(center.x - cardW / 2f + 16.dp.toPx(), center.y - cardH / 2f + 4.dp.toPx())

    // Subtle soft glow under center card
    if (illuminated) {
        drawRoundRect(
            color = activeMint.copy(alpha = 0.14f),
            topLeft = cardTopLeft + Offset(0f, 2.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
    }
    drawRoundRect(
        color = palette.cardBg,
        topLeft = cardTopLeft,
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(10.dp.toPx())
    )
    drawRoundRect(
        color = borderStroke,
        topLeft = cardTopLeft,
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(10.dp.toPx()),
        style = Stroke(width = (if (illuminated) 1.6f else 1.15f).dp.toPx())
    )
    // Header divider line
    drawLine(
        color = if (illuminated) activeMint.copy(alpha = 0.35f) else palette.cardBorder,
        start = Offset(cardTopLeft.x, cardTopLeft.y + 18.dp.toPx()),
        end = Offset(cardTopLeft.x + cardW, cardTopLeft.y + 18.dp.toPx()),
        strokeWidth = 0.9.dp.toPx()
    )
    // Window dots (top right like TrustVest reference)
    listOf(Color(0xFFFB7185), Color(0xFFFBBF24), activeMint).forEachIndexed { idx, col ->
        drawCircle(
            color = if (illuminated) col else col.copy(alpha = 0.65f),
            radius = 2.4.dp.toPx(),
            center = Offset(cardTopLeft.x + cardW - (10 + idx * 8).dp.toPx(), cardTopLeft.y + 9.dp.toPx())
        )
    }
    // Mint badge square inside center card
    val badgePos = Offset(cardTopLeft.x + 12.dp.toPx(), cardTopLeft.y + 28.dp.toPx())
    drawRoundRect(
        color = activeMint.copy(alpha = if (illuminated) 0.25f else 0.14f),
        topLeft = badgePos,
        size = Size(24.dp.toPx(), 16.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawCircle(
        color = activeMint,
        radius = 4.dp.toPx(),
        center = Offset(badgePos.x + 12.dp.toPx(), badgePos.y + 8.dp.toPx())
    )
    // Content skeleton lines
    drawRoundRect(mainLine, Offset(cardTopLeft.x + 44.dp.toPx(), cardTopLeft.y + 30.dp.toPx()), Size(64.dp.toPx(), 5.5.dp.toPx()), CornerRadius(99f))
    drawRoundRect(subLine, Offset(cardTopLeft.x + 44.dp.toPx(), cardTopLeft.y + 41.dp.toPx()), Size(82.dp.toPx(), 4.dp.toPx()), CornerRadius(99f))
    drawRoundRect(subLine, Offset(cardTopLeft.x + 12.dp.toPx(), cardTopLeft.y + 54.dp.toPx()), Size(98.dp.toPx(), 4.dp.toPx()), CornerRadius(99f))
    drawRoundRect(if (illuminated) activeMint.copy(alpha = 0.75f) else subLine, Offset(cardTopLeft.x + 12.dp.toPx(), cardTopLeft.y + 63.dp.toPx()), Size(44.dp.toPx(), 4.dp.toPx()), CornerRadius(99f))

    // 2. Top-left tilted mini cash bill
    drawTiltedBanknotePill(
        topLeft = Offset(center.x - 104.dp.toPx(), center.y - 50.dp.toPx()),
        angleDeg = -13f,
        palette = palette,
        illuminated = illuminated
    )

    // 3. Bottom-right tilted mini cash bill
    drawTiltedBanknotePill(
        topLeft = Offset(center.x - 4.dp.toPx(), center.y + 20.dp.toPx()),
        angleDeg = 14f,
        palette = palette,
        illuminated = illuminated
    )
}

private fun DrawScope.drawTiltedBanknotePill(
    topLeft: Offset,
    angleDeg: Float,
    palette: EmptyStagePalette,
    illuminated: Boolean
) {
    val w = 96.dp.toPx()
    val h = 34.dp.toPx()
    val pivot = Offset(topLeft.x + w / 2f, topLeft.y + h / 2f)
    rotate(degrees = angleDeg, pivot = pivot) {
        drawRoundRect(
            color = Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.08f),
            topLeft = topLeft + Offset(0f, 3.dp.toPx()),
            size = Size(w, h),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = palette.cardBg,
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = if (illuminated) palette.mint else palette.cardBorder,
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = Stroke(width = (if (illuminated) 1.4f else 0.9f).dp.toPx())
        )
        // Mini mint banknote emblem
        drawRoundRect(
            color = palette.mint.copy(alpha = if (illuminated) 0.28f else 0.16f),
            topLeft = Offset(topLeft.x + 8.dp.toPx(), topLeft.y + 9.dp.toPx()),
            size = Size(19.dp.toPx(), 13.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawCircle(
            color = palette.mint,
            radius = 3.2.dp.toPx(),
            center = Offset(topLeft.x + 17.5.dp.toPx(), topLeft.y + 15.5.dp.toPx())
        )
        // Skeleton bars
        val lineCol = if (illuminated) palette.mint else palette.lineStrong
        drawRoundRect(lineCol, Offset(topLeft.x + 33.dp.toPx(), topLeft.y + 12.dp.toPx()), Size(36.dp.toPx(), 4.dp.toPx()), CornerRadius(99f))
        drawRoundRect(if (illuminated) palette.mint.copy(alpha = 0.55f) else palette.lineSoft, Offset(topLeft.x + 33.dp.toPx(), topLeft.y + 20.dp.toPx()), Size(50.dp.toPx(), 3.2.dp.toPx()), CornerRadius(99f))
        // Tiny 3-dot menu
        repeat(3) { i ->
            drawCircle(
                color = if (illuminated) palette.mint else palette.lineStrong,
                radius = 1.4.dp.toPx(),
                center = Offset(topLeft.x + w - (10 + i * 5).dp.toPx(), topLeft.y + 10.dp.toPx())
            )
        }
    }
}

/**
 * 2. ARENA_LOBBIES — Interactive Tactical Radar & Tap-to-Ping Sonar!
 */
@Composable
private fun ArenaRadarPingScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var pingPos by remember { mutableStateOf(Offset(0.32f, -0.18f)) }
    val pingRipple = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            pingRipple.snapTo(0.25f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    VelorixUtils.performTactileTick(view)
                    val nx = ((offset.x / size.width) - 0.5f).coerceIn(-0.45f, 0.45f)
                    val ny = ((offset.y / size.height) - 0.5f).coerceIn(-0.42f, 0.42f)
                    pingPos = Offset(nx, ny)
                    scope.launch {
                        pingRipple.snapTo(0f)
                        pingRipple.animateTo(1f, tween(950))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f - 4.dp.toPx())
            val maxR = minOf(size.width * 0.40f, size.height * 0.44f)

            // Concentric tactical radar rings
            listOf(0.34f, 0.66f, 1.0f).forEach { frac ->
                drawCircle(
                    color = palette.cardBorder.copy(alpha = if (frac == 1f) 0.55f else 0.35f),
                    radius = maxR * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            // Crosshair lines
            drawLine(palette.lineSoft, Offset(center.x - maxR - 18.dp.toPx(), center.y), Offset(center.x + maxR + 18.dp.toPx(), center.y), 1.dp.toPx())
            drawLine(palette.lineSoft, Offset(center.x, center.y - maxR - 6.dp.toPx()), Offset(center.x, center.y + maxR + 6.dp.toPx()), 1.dp.toPx())

            // Rotating radar sweep wedge
            val sweepDeg = phase * 360f
            rotate(degrees = sweepDeg, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.98f to palette.accent.copy(alpha = 0.28f),
                        1.0f to Color.Transparent,
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2f, maxR * 2f)
                )
                drawLine(
                    color = palette.accent.copy(alpha = 0.85f),
                    start = center,
                    end = Offset(center.x + maxR, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center radar dot
            drawCircle(palette.accent, 3.8.dp.toPx(), center)

            // User's live tapped sonar ping ripple
            val px = center.x + pingPos.x * size.width
            val py = center.y + pingPos.y * size.height
            val rp = pingRipple.value
            if (rp < 0.99f) {
                drawCircle(
                    color = palette.accent.copy(alpha = (1f - rp) * 0.72f),
                    radius = (6 + rp * 34).dp.toPx(),
                    center = Offset(px, py),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
            drawCircle(palette.accent.copy(alpha = 0.28f), 8.dp.toPx(), Offset(px, py))
            drawCircle(palette.accent, 3.5.dp.toPx(), Offset(px, py))

            // Subtle ambient standby blip
            val blip = Offset(center.x - maxR * 0.52f, center.y + maxR * 0.26f)
            drawCircle(VelorixCyan.copy(alpha = 0.4f + 0.4f * sin(phase * 2f * PI.toFloat()).coerceAtLeast(0f)), 3.dp.toPx(), blip)
        }
    }
}

/**
 * 3. ENROLLED_PASSES — Slide-to-peek holographic Room Pass exposing a shimmering QR matrix!
 */
@Composable
private fun RoomPassQrPeelScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(0.32f) }
    var lastHapticStep by remember { mutableIntStateOf(0) }

    val autoPeek = if (!reducedMotion && reveal.value == 0.32f) {
        sin(phase * 2f * PI.toFloat()) * 0.08f
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val target = if (reveal.value > 0.55f) 1f else 0.25f
                            reveal.animateTo(target, spring(0.68f, 280f))
                        }
                    },
                    onHorizontalDrag = { change, drag ->
                        change.consume()
                        val next = (reveal.value + drag / (size.width * 0.55f)).coerceIn(0.05f, 1f)
                        val step = (next * 4).roundToInt()
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            VelorixUtils.performTactileTick(view)
                        }
                        scope.launch { reveal.snapTo(next) }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    VelorixUtils.performTactileTick(view)
                    scope.launch {
                        val next = if (reveal.value > 0.6f) 0.25f else 1f
                        reveal.animateTo(next, spring(0.64f, 260f))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val openFrac = (reveal.value + autoPeek).coerceIn(0.05f, 1f)
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, palette.cardBorder),
            shadowElevation = if (palette.isDark) 8.dp else 10.dp,
            modifier = Modifier
                .width(230.dp)
                .height(98.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                // Hidden layer: holographic QR code matrix + Slot #01 ready badge
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.14f),
                                    VelorixCyan.copy(alpha = 0.08f),
                                    palette.cardBg
                                )
                            )
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Crisp stylized QR code canvas
                    Canvas(Modifier.size(58.dp)) {
                        val cell = size.width / 7f
                        val pattern = listOf(
                            "1110111", "1010101", "1110111",
                            "0011010", "1101101", "1010011", "1110101"
                        )
                        pattern.forEachIndexed { r, row ->
                            row.forEachIndexed { c, ch ->
                                if (ch == '1') {
                                    drawRoundRect(
                                        color = palette.accent,
                                        topLeft = Offset(c * cell + 1f, r * cell + 1f),
                                        size = Size(cell - 2f, cell - 2f),
                                        cornerRadius = CornerRadius(2.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PASS #01",
                            fontFamily = GffDevanagariFont,
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "JOIN ANY LOBBY",
                            fontFamily = GffDevanagariFont,
                            color = palette.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "QR unlocks automatically",
                            fontFamily = GffDevanagariFont,
                            color = palette.muted,
                            fontSize = 9.5.sp
                        )
                    }
                }

                // Sliding cover shutter moving left -> right to peel open QR
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = openFrac * 185.dp.toPx()
                        }
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(
                                Modifier
                                    .width(44.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.accent)
                            )
                            Box(
                                Modifier
                                    .width(104.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.lineStrong)
                            )
                            Box(
                                Modifier
                                    .width(74.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.lineSoft)
                            )
                        }
                        Text(
                            text = "››",
                            fontFamily = GffDevanagariFont,
                            color = palette.accent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4. SCOREBOARD_ARCHIVE — Scrubbable architectural podium equalizer with live rank caliper!
 */
@Composable
private fun ScoreboardEqualizerScrubScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    var activeBar by remember { mutableIntStateOf(2) }
    val heights = remember { listOf(0.42f, 0.72f, 0.96f, 0.62f, 0.36f) }
    val labels = remember { listOf("#04", "#02", "#01", "#03", "#05") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val idx = ((change.position.x / size.width) * heights.size).toInt().coerceIn(0, heights.lastIndex)
                    if (idx != activeBar) {
                        activeBar = idx
                        VelorixUtils.performTactileTick(view)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val idx = ((tap.x / size.width) * heights.size).toInt().coerceIn(0, heights.lastIndex)
                    activeBar = idx
                    VelorixUtils.performTactileTick(view)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live rank pill tracking the scrubbed bar
            Surface(
                color = palette.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "RANK ${labels[activeBar]}  •  VERIFIED STANDINGS",
                    fontFamily = GffDevanagariFont,
                    color = palette.accent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(84.dp)
            ) {
                heights.forEachIndexed { idx, baseFrac ->
                    val isSelected = idx == activeBar
                    val wave = if (!reducedMotion) sin(phase * 2f * PI.toFloat() + idx * 0.9f) * 0.05f else 0f
                    val target = (baseFrac + wave + if (isSelected) 0.08f else 0f).coerceIn(0.24f, 1.0f)
                    val animatedH = target * 74f
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(animatedH.dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    if (isSelected) {
                                        Brush.verticalGradient(listOf(palette.accent, palette.accent.copy(alpha = 0.35f)))
                                    } else {
                                        Brush.verticalGradient(listOf(palette.lineStrong, palette.lineSoft))
                                    }
                                )
                        )
                        Text(
                            text = labels[idx],
                            fontFamily = GffDevanagariFont,
                            color = if (isSelected) palette.ink else palette.muted,
                            fontSize = 9.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5. ROSTER_SLOTS — Magnetic orbiting squad constellation linked by dashed tether lines!
 */
@Composable
private fun RosterMagneticOrbitScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pullX = remember { Animatable(0f) }
    val pullY = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { VelorixUtils.performTactileTick(view) },
                    onDragEnd = {
                        scope.launch {
                            launch { pullX.animateTo(0f, spring(0.48f, 220f)) }
                            launch { pullY.animateTo(0f, spring(0.48f, 220f)) }
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        scope.launch {
                            pullX.snapTo((pullX.value + amount.x).coerceIn(-68f, 68f))
                            pullY.snapTo((pullY.value + amount.y).coerceIn(-38f, 38f))
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val coreX = pullX.value
        val coreY = pullY.value
        val baseAngle = if (!reducedMotion) phase * 2f * PI.toFloat() else 0f

        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 4.dp.toPx()
            val core = Offset(cx + coreX, cy + coreY)

            repeat(5) { i ->
                val a = baseAngle + i * (2f * PI.toFloat() / 5f)
                val rx = 74.dp.toPx()
                val ry = 36.dp.toPx()
                val sat = Offset(cx + cos(a) * rx + coreX * 0.25f, cy + sin(a) * ry + coreY * 0.25f)
                drawLine(
                    color = palette.accent.copy(alpha = 0.26f),
                    start = core,
                    end = sat,
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
                drawCircle(palette.cardBg, 14.dp.toPx(), sat)
                drawCircle(
                    color = palette.cardBorder,
                    radius = 14.dp.toPx(),
                    center = sat,
                    style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f))
                )
            }
        }

        Surface(
            color = palette.cardBg,
            shape = CircleShape,
            border = BorderStroke(1.8.dp, palette.accent),
            shadowElevation = if (palette.isDark) 8.dp else 10.dp,
            modifier = Modifier
                .size(54.dp)
                .graphicsLayer {
                    translationX = coreX
                    translationY = coreY - 12f
                }
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "#01",
                    fontFamily = GffDevanagariFont,
                    color = palette.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * 6. LOBBY_CHAT — Interactive radio signal waveform chat bubbles pulsing on tap!
 */
@Composable
private fun LobbySignalWaveformScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pulse = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    VelorixUtils.performTactileTick(view)
                    scope.launch {
                        pulse.snapTo(1f)
                        pulse.animateTo(0f, tween(680))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.cardBorder),
            shadowElevation = if (palette.isDark) 6.dp else 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val baseBars = listOf(0.30f, 0.58f, 0.88f, 0.44f, 0.96f, 0.62f, 0.34f, 0.78f, 0.46f, 0.28f)
                baseBars.forEachIndexed { idx, base ->
                    val wave = if (!reducedMotion) sin(phase * 4f * PI.toFloat() + idx * 0.65f) * 0.16f else 0f
                    val boost = pulse.value * 0.35f * sin(idx * 0.7f + pulse.value * 3f).coerceAtLeast(0f)
                    val h = ((base + wave + boost).coerceIn(0.18f, 1.0f)) * 34f
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(h.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (idx % 3 == 0) palette.accent else palette.lineStrong)
                    )
                }
            }
        }
    }
}

/**
 * 7. SUPPORT_TICKETS — Pull-down priority dossier folder revealing a ticket slip!
 */
@Composable
private fun SupportDossierDrawerScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val opened = remember { Animatable(0f) }
    var isOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    VelorixUtils.performTactileTick(view)
                    isOpen = !isOpen
                    scope.launch {
                        opened.animateTo(if (isOpen) 1f else 0f, spring(0.58f, 260f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        isOpen = opened.value > 0.45f
                        scope.launch {
                            opened.animateTo(if (isOpen) 1f else 0f, spring(0.60f, 240f))
                        }
                    },
                    onVerticalDrag = { change, drag ->
                        change.consume()
                        scope.launch {
                            opened.snapTo((opened.value + drag / 90f).coerceIn(0f, 1.1f))
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val openVal = opened.value
        val gentlePeek = if (!reducedMotion && !isOpen) (0.5f + 0.5f * sin(phase * 2f * PI.toFloat())) * 4f else 0f

        Box(modifier = Modifier.size(170.dp, 114.dp), contentAlignment = Alignment.BottomCenter) {
            // Back folder plate
            Box(
                Modifier
                    .width(156.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.cardBgBack)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            )

            // Inner glowing ticket slip sliding upward when opened
            Surface(
                color = palette.cardBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.65f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .width(136.dp)
                    .height(66.dp)
                    .graphicsLayer {
                        translationY = (-16f - openVal * 32f - gentlePeek) * density
                    }
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "VRX PRIORITY",
                        fontFamily = GffDevanagariFont,
                        color = palette.accent,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(Modifier.width(86.dp).height(5.dp).clip(RoundedCornerShape(99.dp)).background(palette.lineStrong))
                    Box(Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(99.dp)).background(palette.lineSoft))
                }
            }

            // Front pocket flap tilting forward slightly when opened
            Surface(
                color = palette.cardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = if (palette.isDark) 6.dp else 8.dp,
                modifier = Modifier
                    .width(160.dp)
                    .height(58.dp)
                    .graphicsLayer {
                        cameraDistance = 12f * density
                        rotationX = -openVal * 26f
                        translationY = openVal * 6f
                    }
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.lineStrong)
                    )
                }
            }
        }
    }
}

/**
 * 8. INBOX_ALERTS — Swipeable caught-up card deck cycling cleanly on swipe!
 */
@Composable
private fun InboxSwipeDeckScene(
    palette: EmptyStagePalette,
    phase: Float,
    reducedMotion: Boolean
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var topIdx by remember { mutableIntStateOf(0) }
    val dragX = remember { Animatable(0f) }

    val labels = remember {
        listOf(
            "ROOM ID DROPS" to "Standby",
            "DEPOSIT CREDITS" to "Instant",
            "ARENA NOTICES" to "All clear"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragX.value) > 72f) {
                            VelorixUtils.performTactileTick(view)
                            topIdx = (topIdx + 1) % labels.size
                        }
                        scope.launch {
                            dragX.animateTo(0f, spring(0.62f, 280f))
                        }
                    },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        scope.launch { dragX.snapTo((dragX.value + amount).coerceIn(-160f, 160f)) }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current.density
        for (layer in 2 downTo 0) {
            val isTop = layer == 0
            val item = labels[(topIdx + layer) % labels.size]
            val breath = if (!reducedMotion && isTop && dragX.value == 0f) sin(phase * 2f * PI.toFloat()) * 2f else 0f

            Surface(
                color = if (isTop) palette.cardBg else palette.cardBgBack,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isTop) palette.accent.copy(alpha = 0.45f) else palette.cardBorder),
                shadowElevation = if (isTop) 8.dp else 2.dp,
                modifier = Modifier
                    .width((196 - layer * 16).dp)
                    .height(50.dp)
                    .graphicsLayer {
                        translationX = if (isTop) dragX.value else 0f
                        translationY = (layer * 11f - 10f + breath) * density
                        rotationZ = if (isTop) dragX.value / 24f else 0f
                        alpha = 1f - layer * 0.22f
                    }
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isTop) palette.accent else palette.lineStrong)
                        )
                        Text(
                            text = item.first,
                            fontFamily = GffDevanagariFont,
                            color = if (isTop) palette.ink else palette.muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = item.second,
                        fontFamily = GffDevanagariFont,
                        color = if (isTop) palette.accent else palette.muted,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
