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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.data.SUPPORT_EMAIL
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixSkewGuard
import com.tournaments.velorix.ui.screens.VELORIX_PRESET_AVATARS
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.data.VelorixUtils
import java.util.Locale
import kotlinx.coroutines.delay

private val SanctionAmber = Color(0xFFF6B70B)
private val SanctionAmberDark = Color(0xFFE59A00)
private val SanctionCardBg = Color(0xFF151311)
private val SanctionHeaderLight = Color(0xFFEAEAEA)
private val SanctionHeaderMid = Color(0xFFC4C4C6)
private val SanctionInk = Color(0xFFF3F3F3)
private val SanctionMuted = Color(0xFFC9C4BC)
private val SanctionPlateLight = Color(0xFFECEAE6)
private val SanctionPlateDark = Color(0xFFDAD6CF)
private val SanctionPlateText = Color(0xFF23201C)

/**
 * Exact 1:1 esports sanction card styled after the Free Fire temporary suspension
 * and permanent ban notices, rendered directly over the Auth page until the user
 * logs out via CONFIRM / X.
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
            String.format(Locale.US, "%dd%02d:%02d:%02d", days, hours, mins, secs)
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

    val cardCornerShape = remember {
        GenericShape { size, _ ->
            val cut = size.height * 0.035f
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - cut)
            lineTo(size.width - cut, size.height)
            lineTo(0f, size.height)
            close()
        }
    }

    BackHandler(enabled = true) {}

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.66f))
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
                .fillMaxWidth(0.93f)
                .widthIn(max = 460.dp)
                .shadow(20.dp, cardCornerShape)
                .clip(cardCornerShape)
                .background(SanctionCardBg)
        ) {
            // 1. Slanted white/silver top header bar + X sign-out corner button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(SanctionCardBg)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val closeZone = 42.dp.toPx()
                    val stepStart = (w - closeZone) * 0.62f
                    val stepEnd = stepStart + 24.dp.toPx()

                    // Left primary light bar
                    val leftPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(stepEnd, 0f)
                        lineTo(stepStart, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(leftPath, color = SanctionHeaderLight)

                    // Right muted slanted bevel bar stopping before X button
                    val rightPath = Path().apply {
                        moveTo(stepEnd, 0f)
                        lineTo(w - closeZone - 2.dp.toPx(), 0f)
                        lineTo(w - closeZone - 12.dp.toPx(), h)
                        lineTo(stepStart, h)
                        close()
                    }
                    drawPath(rightPath, color = SanctionHeaderMid)

                    // Thin amber slant highlight at bottom-right of close corner
                    drawLine(
                        color = SanctionAmber,
                        start = Offset(w - closeZone + 4.dp.toPx(), 0f),
                        end = Offset(w, h * 0.72f),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Close (X) -> logs out back to AuthScreen
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(42.dp)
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
                        tint = Color(0xFF9C9890),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 2. Top diagonal yellow & black hazard caution stripe
            HazardStripeBar(height = 5.dp)

            // 3. Matte charcoal main body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF171513),
                                Color(0xFF121110),
                                Color(0xFF1A1714)
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Notice text (distinct copy for Permanent vs Temporary)
                    Text(
                        text = if (isPermanent) {
                            "There are abnormal activities with your account. It has been suspended"
                        } else {
                            "System has detected abnormal activities in your account. Account has been temporarily suspended. Only download VeloRix from official channels. You may play normally again once account suspension is lifted. For any questions, please contact customer support."
                        },
                        fontFamily = InterFont,
                        color = SanctionInk,
                        fontSize = if (isPermanent) 14.sp else 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = if (isPermanent) 20.sp else 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    if (cleanReason.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Reason: $cleanReason",
                            fontFamily = InterFont,
                            color = SanctionMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hwidBanned && isPermanent) {
                        Spacer(Modifier.height(3.dp))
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
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Suspension ending in:",
                            fontFamily = InterFont,
                            color = SanctionInk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Spacer(Modifier.height(18.dp))
                    }

                    Spacer(Modifier.height(7.dp))

                    // Amber clock badge + Permanent / ticking countdown
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AmberClockBadge(modifier = Modifier.size(13.dp))
                        Text(
                            text = remainingText,
                            fontFamily = InterFont,
                            color = SanctionAmber,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Color.White.copy(alpha = 0.14f)
                    )
                    Spacer(Modifier.height(18.dp))

                    // 4. Embedded Player ID Banner Card (exact 1:1 Free Fire format)
                    SanctionPlayerIdBanner(
                        region = region,
                        uid = displayUid,
                        nickname = nickname,
                        level = playerLevel,
                        avatarSelection = avatarSelection,
                        fallbackPhotoUrl = fallbackPhotoUrl,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 310.dp)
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

                    Spacer(Modifier.height(22.dp))

                    // 5. Bottom action buttons: HELP (light gray chamfered) | CONFIRM (gold chamfered)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 310.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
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

            // 6. Bottom diagonal yellow & black hazard caution stripe
            HazardStripeBar(height = 4.dp)
        }
    }
}

@Composable
private fun HazardStripeBar(height: Dp) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(Color(0xFF181614))
    ) {
        val h = size.height
        val stripeW = (h * 1.4f).coerceAtLeast(6f)
        val gap = stripeW * 1.05f
        val skew = h * 0.9f
        var x = -h * 2f
        while (x < size.width + h * 2f) {
            val path = Path().apply {
                moveTo(x + skew, 0f)
                lineTo(x + skew + stripeW, 0f)
                lineTo(x + stripeW, h)
                lineTo(x, h)
                close()
            }
            drawPath(path, color = SanctionAmber)
            x += stripeW + gap
        }
    }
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
        // Clock hands (L-shape pointing up & right)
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
    val bannerShape = remember {
        GenericShape { size, _ ->
            val cut = 8f
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - cut)
            lineTo(size.width - cut, size.height)
            lineTo(0f, size.height)
            close()
        }
    }

    Box(
        modifier = modifier
            .height(98.dp)
            .shadow(10.dp, bannerShape)
            .clip(bannerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F100E),
                        Color(0xFF6B1410),
                        Color(0xFF310B0A)
                    )
                )
            )
    ) {
        // Decorative fiery diagonal streak + left yellow slanted corner wedge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left gold accent ribbon edge
            val goldLeft = Path().apply {
                moveTo(0f, h * 0.24f)
                lineTo(w * 0.14f, h * 0.24f)
                lineTo(w * 0.30f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(goldLeft, color = SanctionAmber)

            // Dark inset border under bottom-left gold corner
            val goldRim = Path().apply {
                moveTo(0f, h * 0.28f)
                lineTo(w * 0.10f, h * 0.28f)
                lineTo(w * 0.27f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(goldRim, color = SanctionAmber.copy(alpha = 0.85f))

            // Light off-white angled info plate on the right side
            val platePath = Path().apply {
                moveTo(w * 0.28f, h * 0.25f)
                lineTo(w, h * 0.25f)
                lineTo(w * 0.96f, h * 0.95f)
                lineTo(w * 0.30f, h * 0.95f)
                close()
            }
            drawPath(
                platePath,
                brush = Brush.verticalGradient(listOf(SanctionPlateLight, SanctionPlateDark))
            )

            // Subtle fiery slash highlight on far right edge
            val rightSlash = Path().apply {
                moveTo(w * 0.86f, h * 0.25f)
                lineTo(w, h * 0.25f)
                lineTo(w, h)
                lineTo(w * 0.94f, h)
                close()
            }
            drawPath(rightSlash, color = Color(0x558B1E14))
        }

        // Top-left stylized wordmark
        Text(
            text = "VELORIX",
            fontFamily = InterFont,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 4.dp)
        )

        // Bottom-left level badge sitting on the yellow wedge
        Text(
            text = "Lv.$level",
            fontFamily = InterFont,
            color = Color(0xFF141210),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 3.dp)
        )

        // Square framed avatar on left overlapping the wedge & plate
        SquareSanctionAvatar(
            avatarSelection = avatarSelection,
            fallbackPhotoUrl = fallbackPhotoUrl,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp, top = 12.dp)
                .size(46.dp)
                .border(1.5.dp, Color(0xFFF3F3F3))
        )

        // Player details right inside the light plate
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 94.dp, end = 14.dp, top = 20.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.5.dp)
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
                fontFamily = InterFont,
                color = SanctionPlateText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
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
            val c = size.height * 0.24f
            moveTo(0f, 0f)
            lineTo(size.width - c, 0f)
            lineTo(size.width, c)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                // Crisp subtle bottom bevel shadow line matching esports button aesthetic
                drawLine(
                    color = Color.Black.copy(alpha = 0.22f),
                    start = Offset(0f, size.height - 1.dp.toPx()),
                    end = Offset(size.width, size.height - 1.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = InterFont,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
    }
}
