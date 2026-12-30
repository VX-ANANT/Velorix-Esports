package com.tournaments.velorix.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.data.SUPPORT_EMAIL
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.screens.VELORIX_PRESET_AVATARS
import com.tournaments.velorix.ui.theme.InterFont
import java.util.Locale
import kotlinx.coroutines.delay

private val SanctionAmber = Color(0xFFF6B70B)
private val SanctionAmberDark = Color(0xFFE59A00)
private val SanctionCardBg = Color(0xFF151311)
private val SanctionCloseZoneBg = Color(0xFF1F1C18)
private val SanctionHeaderLight = Color(0xFFEAEAEA)
private val SanctionHeaderMid = Color(0xFFC4C4C6)
private val SanctionInk = Color(0xFFF5F3EF)
private val SanctionBodyInk = Color(0xFFDCD8D1)
private val SanctionPlateLight = Color(0xFFECEAE6)
private val SanctionPlateDark = Color(0xFFDCD8D1)
private val SanctionPlateText = Color(0xFF23201C)

/**
 * Esports sanction card styled after competitive suspension/ban notices,
 * rendered over the Auth page until the user signs out via CONFIRM / X.
 */
@Composable
fun AccountSanctionCardOverlay(
    isPermanent: Boolean,
    reason: String,
    profile: UserProfile?,
    avatarSelection: String? = null,
    fallbackPhotoUrl: String? = null,
    suspendedUntilMillis: Long = profile?.suspendedUntil ?: 0L,
    hwidBanned: Boolean = profile?.hwidBanned == true,
    supportEmail: String = SUPPORT_EMAIL,
    confirmLabel: String = "CONFIRM",
    onHelp: (() -> Unit)? = null,
    onConfirmSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var helpStatusNote by remember { mutableStateOf<String?>(null) }

    var nowMillis by remember { mutableLongStateOf(VelorixSkewGuard.nowServerMillis()) }
    LaunchedEffect(isPermanent, suspendedUntilMillis) {
        if (!isPermanent && suspendedUntilMillis > 0L) {
            while (true) {
                nowMillis = VelorixSkewGuard.nowServerMillis()
                delay(1_000L)
            }
        }
    }

    val remainingText = remember(isPermanent, suspendedUntilMillis, nowMillis) {
        if (isPermanent) {
            "Permanent"
        } else if (suspendedUntilMillis <= 0L) {
            "Pending Review"
        } else {
            val diffSec = ((suspendedUntilMillis - nowMillis) / 1_000L).coerceAtLeast(0L)
            val days = diffSec / 86_400L
            val hours = (diffSec % 86_400L) / 3_600L
            val mins = (diffSec % 3_600L) / 60L
            val secs = diffSec % 60L
            String.format(Locale.US, "%dd %02d:%02d:%02d", days, hours, mins, secs)
        }
    }

    val region = profile?.state?.ifBlank { "India" } ?: "India"
    val displayUid = profile?.freeFireId?.ifBlank {
        profile.id.take(10).uppercase(Locale.US)
    }?.ifBlank { "—" } ?: "—"
    val nickname = profile?.inGameName?.ifBlank {
        profile.username
    }?.ifBlank { "Player" } ?: "Player"
    val playerLevel = (1 + (profile?.matchesPlayed ?: 0)).coerceAtLeast(1)
    val cleanReason = reason.trim()

    val launchSupportEmail: () -> Unit = {
        val statusLabel = if (isPermanent) "Permanent Ban" else "Temporary Suspension"
        val subject = "Velorix Appeal - $statusLabel ($displayUid)"
        val body = buildString {
            appendLine("Hello Velorix Support,")
            appendLine()
            appendLine("I would like to appeal / inquire about my account sanction.")
            appendLine("Status: $statusLabel")
            if (cleanReason.isNotBlank()) appendLine("Reason: $cleanReason")
            if (hwidBanned) appendLine("Device Restriction: Active")
            if (!isPermanent && suspendedUntilMillis > 0L) appendLine("Remaining: $remainingText")
            appendLine("Region: $region")
            appendLine("UID: $displayUid")
            appendLine("Nickname: $nickname")
            profile?.email?.takeIf { it.isNotBlank() }?.let { appendLine("Email: $it") }
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$supportEmail")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            VelorixUtils.copyToClipboard(context, "Support Email", supportEmail)
            helpStatusNote = "Support email copied: $supportEmail"
        }
    }

    val cardShape = remember { RoundedCornerShape(4.dp) }
    val bodyGradient = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF171513), Color(0xFF121110), Color(0xFF1A1714))
        )
    }

    BackHandler(enabled = true) {}

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag(if (isPermanent) "account_banned_gate" else "account_suspended_gate"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .shadow(24.dp, cardShape)
                .clip(cardShape)
                .background(SanctionCardBg)
                .border(1.dp, Color.White.copy(alpha = 0.10f), cardShape)
        ) {
            // 1. Slanted metallic header bar with clean separated X zone (no line crossing icon)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(SanctionCloseZoneBg)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val closeZone = 44.dp.toPx()
                        val slantEnd = w - closeZone
                        val stepStart = slantEnd * 0.62f
                        val stepEnd = stepStart + 24.dp.toPx()

                        val leftPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(stepEnd, 0f)
                            lineTo(stepStart, h)
                            lineTo(0f, h)
                            close()
                        }
                        val rightPath = Path().apply {
                            moveTo(stepEnd, 0f)
                            lineTo(slantEnd, 0f)
                            lineTo((slantEnd - 10.dp.toPx()).coerceAtLeast(stepStart), h)
                            lineTo(stepStart, h)
                            close()
                        }
                        val bevelStart = Offset(slantEnd, 0f)
                        val bevelEnd = Offset((slantEnd - 10.dp.toPx()).coerceAtLeast(stepStart), h)

                        onDrawBehind {
                            drawPath(leftPath, color = SanctionHeaderLight)
                            drawPath(rightPath, color = SanctionHeaderMid)
                            drawLine(
                                color = SanctionAmber,
                                start = bevelStart,
                                end = bevelEnd,
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(44.dp)
                        .fillMaxHeight()
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            onConfirmSignOut()
                        }
                        .testTag("sanction_close_signout_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Sign out",
                        tint = Color(0xFFE5E2DC),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. Top diagonal amber & charcoal hazard stripe (flush inside card frame)
            HazardStripeBar(height = 5.dp)

            // 3. Matte charcoal main body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bodyGradient)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Notice headline
                    Text(
                        text = if (isPermanent) {
                            "Account Permanently Suspended"
                        } else {
                            "Account Temporarily Suspended"
                        },
                        fontFamily = InterFont,
                        color = SanctionInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.1).sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    // Body detail
                    Text(
                        text = if (isPermanent) {
                            "Abnormal activity was detected on your account and access has been permanently restricted. For appeals or questions, contact customer support."
                        } else {
                            "Abnormal activity was detected on your account. Only download VeloRix from official channels. Access resumes automatically once the suspension expires."
                        },
                        fontFamily = InterFont,
                        color = SanctionBodyInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 17.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    if (cleanReason.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(SanctionAmber.copy(alpha = 0.10f))
                                .border(0.75.dp, SanctionAmber.copy(alpha = 0.28f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = SanctionAmber, fontWeight = FontWeight.SemiBold)) {
                                        append("Reason: ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFFE8E3DC), fontWeight = FontWeight.Normal)) {
                                        append(cleanReason)
                                    }
                                },
                                fontFamily = InterFont,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hwidBanned && isPermanent) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Device restriction active",
                            fontFamily = InterFont,
                            color = Color(0xFFDF9D38),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!isPermanent) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Suspension ending in:",
                            fontFamily = InterFont,
                            color = SanctionBodyInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        AmberClockBadge(modifier = Modifier.size(14.dp))
                        Text(
                            text = remainingText,
                            style = TextStyle(
                                fontFamily = InterFont,
                                color = SanctionAmber,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = Color.White.copy(alpha = 0.12f)
                    )
                    Spacer(Modifier.height(16.dp))

                    // 4. Embedded Player ID Banner Card
                    SanctionPlayerIdBanner(
                        region = region,
                        uid = displayUid,
                        nickname = nickname,
                        level = playerLevel,
                        avatarSelection = avatarSelection,
                        fallbackPhotoUrl = fallbackPhotoUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 340.dp)
                    )

                    if (!helpStatusNote.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = helpStatusNote!!,
                            fontFamily = InterFont,
                            color = SanctionAmber,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // 5. Bottom action buttons: HELP | CONFIRM
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 340.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChamferedActionButton(
                            label = "HELP",
                            topColor = Color(0xFFEDEDED),
                            bottomColor = Color(0xFFCFCFCF),
                            textColor = Color(0xFF1A1816),
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                if (onHelp != null) onHelp() else launchSupportEmail()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sanction_help_button")
                        )

                        ChamferedActionButton(
                            label = confirmLabel,
                            topColor = Color(0xFFFCC51A),
                            bottomColor = SanctionAmberDark,
                            textColor = Color(0xFF1A1816),
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                onConfirmSignOut()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sanction_confirm_signout_button")
                        )
                    }
                }
            }

            // 6. Bottom diagonal amber & charcoal hazard stripe (flush inside card frame)
            HazardStripeBar(height = 4.dp)
        }
    }
}

@Composable
private fun HazardStripeBar(height: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(Color(0xFF181614))
            .drawWithCache {
                val h = size.height
                val stripeW = (h * 1.4f).coerceAtLeast(6f)
                val gap = stripeW * 1.05f
                val skew = h * 0.9f
                val combinedPath = Path()
                var x = -h * 2f
                while (x < size.width + h * 2f) {
                    combinedPath.moveTo(x + skew, 0f)
                    combinedPath.lineTo(x + skew + stripeW, 0f)
                    combinedPath.lineTo(x + stripeW, h)
                    combinedPath.lineTo(x, h)
                    combinedPath.close()
                    x += stripeW + gap
                }
                onDrawBehind {
                    drawPath(combinedPath, color = SanctionAmber)
                }
            }
    )
}

@Composable
private fun AmberClockBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.22f
        drawRoundRect(
            color = SanctionAmber,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(r, r)
        )
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val stroke = (size.minDimension * 0.13f).coerceAtLeast(1.4f)
        drawLine(
            color = SanctionCardBg,
            start = Offset(cx, cy),
            end = Offset(cx, size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = SanctionCardBg,
            start = Offset(cx, cy),
            end = Offset(size.width * 0.76f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SanctionPlayerIdBanner(
    region: String,
    uid: String,
    nickname: String,
    level: Int,
    avatarSelection: String?,
    fallbackPhotoUrl: String?,
    modifier: Modifier = Modifier
) {
    val bannerShape = remember { RoundedCornerShape(4.dp) }
    val bannerBg = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1F100E), Color(0xFF6B1410), Color(0xFF310B0A))
        )
    }

    Box(
        modifier = modifier
            .height(98.dp)
            .shadow(10.dp, bannerShape)
            .clip(bannerShape)
            .background(bannerBg)
            .border(1.dp, Color(0x55F6B70B), bannerShape)
    ) {
        // Left amber wedge + clean edge-to-edge right light info plate (no slanted right overlay)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val plateTop = 26.dp.toPx()
                    val plateBottom = h - 4.dp.toPx()
                    val wedgeTopX = 56.dp.toPx()
                    val wedgeBotX = 76.dp.toPx()

                    val goldWedge = Path().apply {
                        moveTo(0f, plateTop)
                        lineTo(wedgeTopX, plateTop)
                        lineTo(wedgeBotX, h)
                        lineTo(0f, h)
                        close()
                    }
                    val platePath = Path().apply {
                        moveTo(wedgeTopX + 2.dp.toPx(), plateTop)
                        lineTo(w, plateTop)
                        lineTo(w, plateBottom)
                        lineTo(wedgeBotX + 2.dp.toPx(), plateBottom)
                        close()
                    }
                    val plateBrush = Brush.verticalGradient(
                        colors = listOf(SanctionPlateLight, SanctionPlateDark),
                        startY = plateTop,
                        endY = plateBottom
                    )
                    onDrawBehind {
                        drawPath(goldWedge, color = SanctionAmber)
                        drawPath(platePath, brush = plateBrush)
                    }
                }
        )

        // Top-left wordmark with clean spacing above plate
        Text(
            text = "VELORIX",
            fontFamily = InterFont,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.4.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 5.dp)
        )

        // Bottom-left level badge cleanly inside the gold wedge
        Text(
            text = "Lv.$level",
            fontFamily = InterFont,
            color = Color(0xFF141210),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 5.dp)
        )

        // Square framed avatar cleanly balanced between wordmark and bottom
        SquareSanctionAvatar(
            avatarSelection = avatarSelection,
            fallbackPhotoUrl = fallbackPhotoUrl,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp, top = 8.dp)
                .size(48.dp)
                .border(1.5.dp, Color(0xFFF3F3F3))
        )

        // Player details cleanly centered inside the light plate
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .padding(start = 88.dp, end = 12.dp, top = 26.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = "Region: $region",
                fontFamily = InterFont,
                color = SanctionPlateText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
            Text(
                text = "UID: $uid",
                style = TextStyle(
                    fontFamily = InterFont,
                    color = SanctionPlateText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 14.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Nickname: $nickname",
                fontFamily = InterFont,
                color = SanctionPlateText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun SquareSanctionAvatar(
    avatarSelection: String?,
    fallbackPhotoUrl: String?,
    modifier: Modifier = Modifier
) {
    val preset = VELORIX_PRESET_AVATARS.firstOrNull { it.key == avatarSelection }
    Box(
        modifier = modifier.background(Color(0xFF1E1A18)),
        contentAlignment = Alignment.Center
    ) {
        when {
            preset != null && preset.emblemRes != null -> {
                Image(
                    painter = painterResource(preset.emblemRes),
                    contentDescription = preset.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            preset != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(preset.bgColors)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.monogram,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            !avatarSelection.isNullOrBlank() && avatarSelection != "default" -> {
                AsyncImage(
                    model = avatarSelection,
                    contentDescription = "Player Avatar",
                    placeholder = painterResource(R.drawable.developer_pfp),
                    error = painterResource(R.drawable.developer_pfp),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !fallbackPhotoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = fallbackPhotoUrl,
                    contentDescription = "Player Avatar",
                    placeholder = painterResource(R.drawable.developer_pfp),
                    error = painterResource(R.drawable.developer_pfp),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(R.drawable.developer_pfp),
                    contentDescription = "Player Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ChamferedActionButton(
    label: String,
    topColor: Color,
    bottomColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = remember {
        GenericShape { size, _ ->
            val c = size.height * 0.22f
            moveTo(0f, 0f)
            lineTo(size.width - c, 0f)
            lineTo(size.width, c)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
    }
    val gradient = remember(topColor, bottomColor) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(gradient)
            .drawWithCache {
                val topHighlight = Color.White.copy(alpha = 0.36f)
                val botShadow = Color.Black.copy(alpha = 0.24f)
                val stroke = 1.5.dp.toPx()
                val bevelEndX = size.width - (size.height * 0.22f)
                onDrawBehind {
                    drawLine(
                        color = topHighlight,
                        start = Offset(0f, 0.75.dp.toPx()),
                        end = Offset(bevelEndX, 0.75.dp.toPx()),
                        strokeWidth = stroke
                    )
                    drawLine(
                        color = botShadow,
                        start = Offset(0f, size.height - 0.75.dp.toPx()),
                        end = Offset(size.width, size.height - 0.75.dp.toPx()),
                        strokeWidth = stroke
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = InterFont,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
