package com.tournaments.velorix.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.audio.VelorixSfx
import com.tournaments.velorix.audio.VelorixSoundEngine
import com.tournaments.velorix.data.DEFAULT_DISCORD_URL
import com.tournaments.velorix.data.DEFAULT_GITHUB_URL
import com.tournaments.velorix.data.DEFAULT_INSTAGRAM_URL
import com.tournaments.velorix.data.DEFAULT_PATREON_URL
import com.tournaments.velorix.data.DEFAULT_UPI_ID
import com.tournaments.velorix.data.DEFAULT_X_URL
import com.tournaments.velorix.data.SituationPreviewType
import com.tournaments.velorix.data.SupportTicket
import com.tournaments.velorix.data.SystemAppConfig
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.data.safeHttpsUrl
import com.tournaments.velorix.ui.components.LocalVelorixGlassBlurIntensity
import com.tournaments.velorix.ui.components.LocalVelorixReduceDynamicBlur
import com.tournaments.velorix.ui.components.VelorixBitChordModalOverlay
import com.tournaments.velorix.ui.components.VelorixModalContainer
import com.tournaments.velorix.ui.components.VelorixModalContentPadding
import com.tournaments.velorix.ui.components.velorixModalBorder
import com.tournaments.velorix.ui.components.velorixModalCtaBg
import com.tournaments.velorix.ui.components.velorixModalCtaInk
import com.tournaments.velorix.ui.components.velorixModalHairline
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.components.velorixModalInk
import com.tournaments.velorix.ui.components.velorixModalMuted
import com.tournaments.velorix.ui.components.velorixModalTile
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.VelorixLiquidSlider
import com.tournaments.velorix.ui.components.VelorixLiquidToggle
import com.tournaments.velorix.ui.components.VelorixTextStateSwap
import com.tournaments.velorix.ui.components.velorixCardResize
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.concentricShape
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.math.abs

internal data class PresetAvatarSpec(
    val key: String,
    val label: String,
    val bgColors: List<Color>,
    val emblemRes: Int?,
    val monogram: String
)

internal val VELORIX_PRESET_AVATARS = listOf(
    PresetAvatarSpec("preset:0", "Founder", listOf(Color(0xFF1E293B), Color(0xFF0F172A)), R.drawable.developer_pfp, "VX"),
    PresetAvatarSpec("preset:1", "Crest", listOf(Color(0xFF1D4ED8), Color(0xFF0F172A)), R.drawable.velorix_logo_image, "VR"),
    PresetAvatarSpec("preset:2", "Cyber", listOf(Color(0xFF0284C7), Color(0xFF1E1B4B)), null, "CY"),
    PresetAvatarSpec("preset:3", "Apex", listOf(Color(0xFF059669), Color(0xFF064E3B)), null, "AP"),
    PresetAvatarSpec("preset:4", "Nova", listOf(Color(0xFF9333EA), Color(0xFF3B0764)), null, "NV"),
    PresetAvatarSpec("preset:5", "Viper", listOf(Color(0xFFE11D48), Color(0xFF4C0519)), null, "VP"),
    PresetAvatarSpec("preset:6", "Solar", listOf(Color(0xFFD97706), Color(0xFF451A03)), null, "SL"),
    PresetAvatarSpec("preset:7", "Ghost", listOf(Color(0xFF475569), Color(0xFF0F172A)), null, "GH")
)

/**
 * Shared profile avatar renderer supporting:
 * - Zero-permission Photo Picker internal file URI
 * - Preset esports avatar keys ("preset:0" .. "preset:7")
 * - Google Sign-In photoUrl or default `developer_pfp`
 */
@Composable
fun ProfileAvatarImage(
    avatarSelection: String?,
    fallbackPhotoUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.22f)
) {
    val preset = VELORIX_PRESET_AVATARS.firstOrNull { it.key == avatarSelection }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            preset != null -> {
                if (preset.emblemRes != null) {
                    Image(
                        painter = painterResource(preset.emblemRes),
                        contentDescription = preset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(preset.bgColors)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.monogram,
                            color = Color.White,
                            fontSize = (size.value * 0.34f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            !avatarSelection.isNullOrBlank() && avatarSelection != "default" -> {
                AsyncImage(
                    model = avatarSelection,
                    contentDescription = "Profile Avatar",
                    placeholder = painterResource(R.drawable.developer_pfp),
                    error = painterResource(R.drawable.developer_pfp),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            !fallbackPhotoUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = fallbackPhotoUrl,
                    contentDescription = "Profile Avatar",
                    placeholder = painterResource(R.drawable.developer_pfp),
                    error = painterResource(R.drawable.developer_pfp),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> {
                Image(
                    painter = painterResource(R.drawable.developer_pfp),
                    contentDescription = "Profile Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Esports Passport & QR Check-In BitChord Frosted Modal (matches 01:07 - 01:11 exact layout).
 */
@Composable
fun EsportsPassportQrModal(
    visible: Boolean,
    profile: UserProfile?,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val handle = profile?.username?.ifBlank { "Player" } ?: "Player"
    val ign = profile?.inGameName?.ifBlank { handle } ?: handle
    val ffUid = profile?.freeFireId?.ifBlank { "Not Linked" } ?: "Not Linked"
    val passCode = remember(profile?.id) {
        val id = profile?.id?.uppercase()?.filter { it.isLetterOrDigit() } ?: "VLX000"
        "PASS #${id.take(6).padEnd(6, '7')}"
    }
    val qrPayload = remember(profile?.id, ign, ffUid) {
        "velorix://passport?uid=${profile?.id.orEmpty()}&handle=$handle&ign=$ign&ff=$ffUid"
    }
    val qrBitmap = remember(qrPayload) { VelorixUtils.generateQrBitmap(qrPayload, 512) }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("esports_passport_modal"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 11.dp))
                            .background(velorixModalHairline())
                            .border(1.dp, velorixModalBorder(), VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_qr_code),
                            contentDescription = "Esports Passport",
                            tint = velorixModalInk(),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ESPORTS PASSPORT",
                            color = velorixModalInk(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Official Competitive ID Check-In",
                            color = VelorixTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VelorixTextSecondary)
                }
            }

            val passportCardRadius = VelorixModalContainer.radius(padding = VelorixModalContentPadding, desiredRadius = 20.dp)
            val passportCardContainer = ConcentricContainer(outerRadius = passportCardRadius, borderWidth = 1.dp)
            // Inner Verified Athlete Card
            Surface(
                color = velorixModalTile(),
                shape = RoundedCornerShape(passportCardRadius),
                border = BorderStroke(1.dp, velorixModalBorder()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = VelorixEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "VERIFIED ATHLETE",
                                color = velorixModalInk(),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                        }
                        Text(
                            text = passCode,
                            color = VelorixTextSecondary,
                            fontSize = 10.5.sp,
                            fontFamily = InterFont,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    val qrFrameRadius = passportCardContainer.radius(padding = 18.dp, desiredRadius = 18.dp)
                    // Crisp White QR Card with centered VeloRix Crest
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .clip(RoundedCornerShape(qrFrameRadius))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Athlete Passport QR",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val crestShape = concentricShape(outerRadius = qrFrameRadius, padding = 10.dp, desiredRadius = 10.dp)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(crestShape)
                                .background(Color.Black)
                                .border(2.dp, Color.White, crestShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.velorix_logo_image),
                                contentDescription = "VeloRix Crest",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = handle,
                        color = velorixModalInk(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "IGN: $ign",
                        color = VelorixTextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                VelorixUtils.copyToClipboard(context, "Free Fire UID", ffUid)
                                onToast("Game UID copied!")
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "UID: $ffUid",
                            color = velorixModalInk(),
                            fontSize = 12.5.sp,
                            fontFamily = InterFont,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy UID",
                            tint = VelorixTextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Bottom Action Row: Copy Info | Share Pass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val summary = "VeloRix Esports Passport\nPlayer: $handle\nIGN: $ign\nUID: $ffUid\n$passCode"
                        VelorixUtils.copyToClipboard(context, "Esports Passport", summary)
                        onToast("Passport details copied!")
                    },
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = velorixModalInk()),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("passport_copy_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Info", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        val share = "Check out my official VeloRix Esports Passport!\nHandle: $handle\nIGN: $ign\nGame UID: $ffUid\n$passCode"
                        VelorixUtils.shareText(context, "VeloRix Esports Passport", share)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = velorixModalCtaBg(), contentColor = velorixModalCtaInk()),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("passport_share_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Pass", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Choose Avatar BitChord Frosted Modal (matches 01:44 - 01:46 with zero-permission Android Photo Picker).
 */
@Composable
fun ChooseAvatarBitChordModal(
    visible: Boolean,
    currentSelection: String?,
    fallbackPhotoUrl: String?,
    onSaveAvatar: (String?) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var draftSelection by remember(visible, currentSelection) { mutableStateOf(currentSelection) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = VelorixUtils.copyAvatarUriToInternalStorage(context, uri)
            if (saved != null) {
                draftSelection = saved
                onToast("Photo selected! Tap Save Avatar to apply.")
            } else {
                onToast("Could not load selected photo.")
            }
        }
    }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("choose_avatar_modal"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 11.dp))
                        .background(velorixModalHairline()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = velorixModalInk(), modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Choose Avatar", color = velorixModalInk(), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Select a look or upload from gallery", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
            }

            ProfileAvatarImage(
                avatarSelection = draftSelection,
                fallbackPhotoUrl = fallbackPhotoUrl,
                size = 92.dp,
                borderColor = VelorixCyan.copy(alpha = 0.7f)
            )

            TextButton(
                onClick = { draftSelection = "default" },
                colors = ButtonDefaults.textButtonColors(contentColor = VelorixCrimson),
                modifier = Modifier.testTag("remove_avatar_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Remove Photo (Use Default)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, velorixModalBorder()),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = velorixModalTile(),
                    contentColor = velorixModalInk()
                ),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_gallery_avatar_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pick from Device Gallery", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }

            Text(
                text = "PRESET AVATARS",
                color = VelorixTextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth()
            )

            // 4 x 2 Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VELORIX_PRESET_AVATARS.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { preset ->
                            val selected = draftSelection == preset.key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) VelorixCyan else velorixModalBorder(),
                                        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp)
                                    )
                                    .clickable { draftSelection = preset.key }
                                    .testTag("preset_avatar_${preset.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (preset.emblemRes != null) {
                                    Image(
                                        painter = painterResource(preset.emblemRes),
                                        contentDescription = preset.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(preset.bgColors)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.monogram,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(VelorixCyan),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = VelorixTextSecondary, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSaveAvatar(if (draftSelection == "default") null else draftSelection)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VelorixEmerald, contentColor = Color.White),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("save_avatar_button")
                ) {
                    Text("Save Avatar", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                }
            }
        }
    }
}

private const val DAILY_POPUP_PREF_KEY = "velorix_last_popup_date"

/** Returns true when today's local YYYY-MM-DD date has not yet been acknowledged in Android storage. */
fun shouldShowDailyPopup(context: Context): Boolean {
    val prefs = context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
    val lastDate = prefs.getString(DAILY_POPUP_PREF_KEY, null)
    val today = runCatching { LocalDate.now().toString() }.getOrDefault("")
    return today.isNotEmpty() && lastDate != today
}

/** Persists today's local YYYY-MM-DD date to SharedPreferences when Continue is tapped. */
fun markDailyPopupSeen(context: Context) {
    val today = runCatching { LocalDate.now().toString() }.getOrDefault("")
    if (today.isNotEmpty()) {
        context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(DAILY_POPUP_PREF_KEY, today)
            .apply()
    }
}

/**
 * VeloRix Daily First-Open & Developer Info Popup:
 * Pure OLED obsidian (#0A0A0C) 28.dp card over dimmed Haze blur backdrop, grouped #111114 cards,
 * live 2-second UPI "Copied to clipboard!" subtitle swap, and tactile Star Repo / Continue bar.
 */
@Composable
fun DeveloperInfoBitChordModal(
    visible: Boolean,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
    systemConfig: SystemAppConfig = SystemAppConfig()
) {
    if (!visible) return

    val context = LocalContext.current
    val view = LocalView.current
    val activeUpiId = systemConfig.upiId.ifBlank { DEFAULT_UPI_ID }
    val activeGithubUrl = systemConfig.githubUrl.ifBlank { DEFAULT_GITHUB_URL }
    val activeDiagramUrl = if (activeGithubUrl.startsWith("https://github.com/", ignoreCase = true)) {
        "https://gitdiagram.com/" + activeGithubUrl.substring("https://github.com/".length)
    } else {
        activeGithubUrl
    }
    val activeDiscordUrl = systemConfig.discordUrl.ifBlank { DEFAULT_DISCORD_URL }
    val activeXUrl = systemConfig.xUrl.ifBlank { DEFAULT_X_URL }
    val activeInstagramUrl = systemConfig.instagramUrl.ifBlank { DEFAULT_INSTAGRAM_URL }
    val activePatreonUrl = systemConfig.patreonUrl.ifBlank { DEFAULT_PATREON_URL }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val blurIntensity = LocalVelorixGlassBlurIntensity.current.coerceIn(0f, 1f)

    var upiCopyTrigger by remember { mutableIntStateOf(0) }
    var upiCopiedRecently by remember(visible) { mutableStateOf(false) }

    LaunchedEffect(upiCopyTrigger) {
        if (upiCopyTrigger > 0) {
            upiCopiedRecently = true
            delay(2_000L)
            upiCopiedRecently = false
        }
    }

    Dialog(
        onDismissRequest = {
            markDailyPopupSeen(context)
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur, blurIntensity) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radiusPx = (36 + (38 * blurIntensity)).toInt()
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = radiusPx
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (reduceBlur) 0.74f else 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    markDailyPopupSeen(context)
                    onDismiss()
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            val modalMaxHeight = maxHeight * 0.86f
            val cardShape = RoundedCornerShape(28.dp)
            val isDark = LocalVelorixDarkTheme.current

            Surface(
                color = if (isDark) Color.Black.copy(alpha = if (reduceBlur) 0.96f else 0.91f) else Color(0xFFFDFDFF).copy(alpha = if (reduceBlur) 0.98f else 0.94f),
                shape = cardShape,
                border = BorderStroke(1.dp, velorixModalBorder()),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 390.dp)
                    .heightIn(max = modalMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click inside card */ }
                    .testTag("developer_info_modal")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Circular Logo Badge (92.dp, #050507, 1.dp white/15%)
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF050507))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.velorix_logo_image),
                            contentDescription = "VeloRix Tournaments",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // 2. App Title
                    Text(
                        text = "VeloRix Tournaments",
                        fontFamily = InterFont,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = velorixModalInk(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 16.dp)
                    )

                    // 3. Version Badge Pill (V1-0.0-Dev)
                    Surface(
                        color = velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 8.dp),
                        border = BorderStroke(1.dp, velorixModalBorder()),
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        Text(
                            text = "V1-0.0-Dev",
                            fontFamily = InterFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp,
                            color = velorixModalMuted(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    // Section 1: Developer & Source (mt-6 = 24.dp)
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "Developer & Source",
                        fontFamily = InterFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = velorixModalMuted(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 10.dp)
                    )

                    Surface(
                        color = velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 20.dp),
                        border = BorderStroke(1.dp, velorixModalHairline()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_github,
                                iconSize = 20.dp,
                                tintIcon = true,
                                title = "GitHub Repository",
                                subtitle = activeGithubUrl.removePrefix("https://github.com/")
                            ) {
                                openProfileExternalUrl(context, activeGithubUrl, onToast)
                            }
                            HorizontalDivider(color = velorixModalHairline())
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_architecture_nodes,
                                iconSize = 20.dp,
                                tintIcon = true,
                                title = "Interactive Architecture",
                                subtitle = "gitdiagram.com/VX-ANANT/..."
                            ) {
                                openProfileExternalUrl(context, activeDiagramUrl, onToast)
                            }
                            HorizontalDivider(color = velorixModalHairline())
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_discord,
                                iconSize = 20.dp,
                                tintIcon = true,
                                title = "Discord Community",
                                subtitle = activeDiscordUrl.removePrefix("https://")
                            ) {
                                openProfileExternalUrl(context, activeDiscordUrl, onToast)
                            }
                            HorizontalDivider(color = velorixModalHairline())
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_x_twitter,
                                iconSize = 18.dp,
                                tintIcon = true,
                                title = "X (Twitter)",
                                subtitle = "@Anant__sgh"
                            ) {
                                openProfileExternalUrl(context, activeXUrl, onToast)
                            }
                            HorizontalDivider(color = velorixModalHairline())
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_instagram,
                                iconSize = 20.dp,
                                tintIcon = true,
                                title = "Instagram",
                                subtitle = "@anant_sgh"
                            ) {
                                openProfileExternalUrl(context, activeInstagramUrl, onToast)
                            }
                        }
                    }

                    // Section 2: Backing & Support (mt-5 = 20.dp)
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Backing & Support",
                        fontFamily = InterFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = velorixModalMuted(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 10.dp)
                    )

                    Surface(
                        color = velorixModalTile(),
                        shape = VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 20.dp),
                        border = BorderStroke(1.dp, velorixModalHairline()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_patreon,
                                iconSize = 18.dp,
                                tintIcon = true,
                                title = "Patreon Backing",
                                subtitle = activePatreonUrl.removePrefix("https://")
                            ) {
                                openProfileExternalUrl(context, activePatreonUrl, onToast)
                            }
                            HorizontalDivider(color = velorixModalHairline())
                            DevModalLinkRow(
                                iconRes = R.drawable.ic_upi_logo,
                                iconSize = 20.dp,
                                tintIcon = false,
                                title = "Direct UPI (India)",
                                subtitle = if (upiCopiedRecently) "Copied to clipboard!" else activeUpiId,
                                subtitleColor = if (upiCopiedRecently) Color(0xFF22C55E) else Color(0xFF71717A),
                                modifier = Modifier.testTag("dev_modal_upi_row")
                            ) {
                                VelorixUtils.performTactileTick(view)
                                VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                                VelorixUtils.copyToClipboard(context, "VeloRix Support UPI", activeUpiId)
                                upiCopyTrigger++
                            }
                        }
                    }

                    // Bottom Action Bar (mt-5 = 20.dp, 2 equal columns, gap-3 = 12.dp)
                    Spacer(Modifier.height(20.dp))
                    val starInteraction = remember { MutableInteractionSource() }
                    val starPressed by starInteraction.collectIsPressedAsState()
                    val starScale by animateFloatAsState(
                        targetValue = if (starPressed) 0.98f else 1f,
                        animationSpec = tween(100),
                        label = "star_repo_scale"
                    )

                    val continueInteraction = remember { MutableInteractionSource() }
                    val continuePressed by continueInteraction.collectIsPressedAsState()
                    val continueScale by animateFloatAsState(
                        targetValue = if (continuePressed) 0.98f else 1f,
                        animationSpec = tween(100),
                        label = "continue_scale"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = velorixModalTile(),
                            shape = VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 14.dp),
                            border = BorderStroke(1.dp, velorixModalBorder()),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = starScale
                                    scaleY = starScale
                                }
                                .clip(VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 14.dp))
                                .clickable(
                                    interactionSource = starInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    VelorixUtils.performTactileTick(view)
                                    openProfileExternalUrl(context, activeGithubUrl, onToast)
                                }
                                .testTag("dev_modal_star_repo_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = velorixModalInk(),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Star Repo",
                                    fontFamily = InterFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = velorixModalInk()
                                )
                            }
                        }

                        Surface(
                            color = velorixModalCtaBg(),
                            shape = VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = continueScale
                                    scaleY = continueScale
                                }
                                .clip(VelorixModalContainer.shape(padding = 20.dp, desiredRadius = 14.dp))
                                .clickable(
                                    interactionSource = continueInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    VelorixUtils.performTactileTick(view)
                                    markDailyPopupSeen(context)
                                    onDismiss()
                                }
                                .testTag("dev_modal_continue_button")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Continue",
                                    fontFamily = InterFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = velorixModalCtaInk()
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
private fun DevModalLinkRow(
    iconRes: Int,
    iconSize: Dp,
    tintIcon: Boolean,
    title: String,
    subtitle: String,
    subtitleColor: Color = Color(0xFF71717A),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(concentricShape(outerRadius = 14.dp, padding = 14.dp, borderWidth = 1.dp, desiredRadius = 12.dp))
                .background(velorixModalHairline())
                .border(
                    1.dp,
                    velorixModalBorder(),
                    concentricShape(outerRadius = 14.dp, padding = 14.dp, borderWidth = 1.dp, desiredRadius = 12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (tintIcon) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = title,
                    tint = velorixModalInk(),
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFont,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = velorixModalInk()
            )
            Spacer(Modifier.height(2.dp))
            VelorixTextStateSwap(
                text = subtitle,
                fontFamily = InterFont,
                fontSize = 12.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color(0xFF71717A),
            modifier = Modifier.size(16.dp)
        )
    }
}

private data class ReportIssueOption(
    val title: String,
    val subtitle: String,
    val firestoreCategory: String
)

private val REPORT_ISSUE_OPTIONS = listOf(
    ReportIssueOption("Deposit / Top-up Issue", "Missing VT credit or UTR verification", "DEPOSIT_DISPUTE"),
    ReportIssueOption("Withdrawal / Payout Delay", "UPI transfer pending or failed payout", "WITHDRAWAL"),
    ReportIssueOption("Room ID & Password Issue", "Credentials locked or unable to join", "MATCH_DISPUTE"),
    ReportIssueOption("Report Cheater / Hacker", "Emulator, teaming, or unfair gameplay", "MATCH_DISPUTE"),
    ReportIssueOption("Add Bank / Change Details", "Update verified payout UPI handle", "SUPPORT"),
    ReportIssueOption("Account / Profile Issue", "UID update, ban appeal, or verification", "BAN_APPEAL"),
    ReportIssueOption("Other Query / Help", "General tournament or platform support", "SUPPORT")
)

/**
 * Report Official Report Modal (1:1 parity with original app screenshot).
 */
@Composable
fun ReportRequestBitChordModal(
    visible: Boolean,
    isBusy: Boolean,
    contactEmail: String = "",
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultIncidentTime = remember(visible) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
    }
    var contact by remember(visible, contactEmail) { mutableStateOf(contactEmail) }
    var incidentTime by remember(visible, defaultIncidentTime) { mutableStateOf(defaultIncidentTime) }
    var relatedId by remember(visible) { mutableStateOf("") }
    var subject by remember(visible) { mutableStateOf("") }
    var details by remember(visible) { mutableStateOf("") }
    var selectedPriority by remember(visible) { mutableStateOf("Urgent") }

    val canSubmit = !isBusy && subject.trim().length >= 3 && details.trim().length >= 5

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss,
        showHandle = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .testTag("report_request_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Red circular warning badge + title + subtitle + bare close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF991B1B))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_warning_filled),
                        contentDescription = "Warning",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Submit Official Report",
                        color = velorixModalInk(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Logged in Admin Panel for priority resolution",
                        color = velorixModalMuted(),
                        fontSize = 11.5.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close report",
                        tint = velorixModalInk()
                    )
                }
            }

            HorizontalDivider(color = velorixModalHairline())

            // 1. Contact (email/phone)
            ReportDarkField(
                value = contact,
                onValueChange = { contact = it.take(100) },
                placeholder = "Email or phone number *",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = velorixModalInk(),
                        modifier = Modifier.size(18.dp)
                    )
                },
                testTag = "report_contact_input"
            )

            // 2. Incident Time
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "When did this happen? (Incident Time) *",
                    color = velorixModalMuted(),
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
                ReportDarkField(
                    value = incidentTime,
                    onValueChange = { incidentTime = it.take(64) },
                    placeholder = "dd MMM yyyy, hh:mm a",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = velorixModalInk(),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    testTag = "report_time_input"
                )
            }

            // 3. Related Match / Tournament / UTR ID
            ReportDarkField(
                value = relatedId,
                onValueChange = { relatedId = it.take(80) },
                placeholder = "Related Match / Tournament / UTR ID (Optional)",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.LocalOffer,
                        contentDescription = null,
                        tint = velorixModalInk(),
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = false,
                maxLines = 2,
                testTag = "report_ref_input"
            )

            // 4. Short Subject / Title
            ReportDarkField(
                value = subject,
                onValueChange = { subject = it.take(120) },
                placeholder = "Short Subject / Title *",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = velorixModalInk(),
                        modifier = Modifier.size(18.dp)
                    )
                },
                testTag = "report_subject_input"
            )

            // 5. Detailed Problem Description
            ReportDarkField(
                value = details,
                onValueChange = { details = it.take(1000) },
                placeholder = "Detailed Problem Description *",
                leadingIcon = null,
                singleLine = false,
                minHeight = 96.dp,
                maxLines = 6,
                testTag = "report_details_input"
            )

            // Priority Level
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Priority Level",
                    color = velorixModalMuted(),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Normal", "High", "Urgent").forEach { level ->
                        val active = selectedPriority == level
                        Surface(
                            color = if (active) Color(0xFF1D63D8) else velorixModalTile(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) Color(0xFF3B82F6) else velorixModalBorder()
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedPriority = level }
                                .testTag("report_priority_${level.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = level,
                                    color = if (active) Color.White else velorixModalInk(),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Rate limit: 1 ticket or report every 5 minutes.",
                color = velorixModalMuted(),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 2.dp)
            )

            Spacer(Modifier.height(2.dp))

            // Footer buttons: Cancel + pure white Submit to Admin
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, velorixModalBorder()),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = velorixModalTile(),
                        contentColor = velorixModalInk()
                    ),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                    modifier = Modifier
                        .weight(0.78f)
                        .height(48.dp)
                ) {
                    Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = {
                        val refLine = relatedId.trim().takeIf { it.isNotBlank() }?.let { "\nRef ID: $it" } ?: ""
                        val contactLine = contact.trim().takeIf { it.isNotBlank() }?.let { "\nContact: $it" } ?: ""
                        val timeLine = incidentTime.trim().takeIf { it.isNotBlank() }?.let { "\nTime: $it" } ?: ""
                        val fullMessage = "${details.trim()}$refLine$timeLine$contactLine"
                        val lower = "${subject.lowercase()} ${details.lowercase()}"
                        val inferredCategory = when {
                            lower.contains("utr") || lower.contains("deposit") || lower.contains("payment") || lower.contains("withdraw") || lower.contains("payout") -> "PAYMENT"
                            lower.contains("room") || lower.contains("hack") || lower.contains("cheat") || lower.contains("appeal") || lower.contains("match") -> "MATCH"
                            lower.contains("uid") || lower.contains("ban") || lower.contains("account") || lower.contains("login") -> "ACCOUNT"
                            else -> "SUPPORT"
                        }
                        onSubmitTicket(
                            inferredCategory,
                            "[$selectedPriority] ${subject.trim()}",
                            fullMessage
                        )
                        onDismiss()
                    },
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = velorixModalCtaBg(),
                        contentColor = velorixModalCtaInk(),
                        disabledContainerColor = velorixModalBorder(),
                        disabledContentColor = velorixModalMuted()
                    ),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                    modifier = Modifier
                        .weight(1.22f)
                        .height(48.dp)
                        .testTag("submit_report_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Submit to Admin", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ReportDarkField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: (@Composable () -> Unit)?,
    singleLine: Boolean = true,
    minHeight: Dp = 50.dp,
    maxLines: Int = 1,
    testTag: String
) {
    Surface(
        color = velorixModalTile(),
        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 13.dp),
        border = BorderStroke(1.dp, velorixModalBorder()),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = if (singleLine && minHeight <= 52.dp) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadingIcon != null) {
                Box(modifier = Modifier.padding(top = if (singleLine) 0.dp else 1.dp)) {
                    leadingIcon()
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = velorixModalMuted(),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    textStyle = TextStyle(
                        color = velorixModalInk(),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    ),
                    cursorBrush = SolidColor(Color(0xFF38BDF8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
        }
    }
}

/**
 * Full-screen Support & Request Tickets Hub (1:1 parity with original app screenshot).
 */
@Composable
fun MyTicketsBitChordModal(
    visible: Boolean,
    tickets: List<SupportTicket>,
    onNewTicket: () -> Unit,
    onSyncTickets: () -> Unit = {},
    onDismiss: () -> Unit
) {
    if (!visible) return

    var selectedFilter by remember(visible) { mutableStateOf("All") }
    var expandedTicketId by remember(visible) { mutableStateOf<String?>(null) }

    val openCount = remember(tickets) {
        tickets.count { it.status.equals("OPEN", ignoreCase = true) }
    }
    val inReviewCount = remember(tickets) {
        tickets.count {
            it.status.equals("IN_REVIEW", ignoreCase = true) ||
                it.status.equals("IN REVIEW", ignoreCase = true) ||
                it.status.equals("PENDING", ignoreCase = true)
        }
    }
    val resolvedCount = remember(tickets) {
        tickets.count {
            it.status.equals("RESOLVED", ignoreCase = true) ||
                it.status.equals("CLOSED", ignoreCase = true)
        }
    }

    val filteredTickets = remember(tickets, selectedFilter) {
        when (selectedFilter) {
            "Open" -> tickets.filter { it.status.equals("OPEN", ignoreCase = true) }
            "In Review" -> tickets.filter {
                it.status.equals("IN_REVIEW", ignoreCase = true) ||
                    it.status.equals("IN REVIEW", ignoreCase = true) ||
                    it.status.equals("PENDING", ignoreCase = true)
            }
            "Resolved" -> tickets.filter {
                it.status.equals("RESOLVED", ignoreCase = true) ||
                    it.status.equals("CLOSED", ignoreCase = true)
            }
            "Appeals" -> tickets.filter {
                it.category.contains("MATCH", true) ||
                    it.category.contains("APPEAL", true) ||
                    it.subject.contains("appeal", true)
            }
            "Payouts" -> tickets.filter {
                it.category.contains("PAYMENT", true) ||
                    it.category.contains("PAYOUT", true) ||
                    it.subject.contains("withdraw", true) ||
                    it.subject.contains("utr", true)
            }
            else -> tickets
        }
    }

    val isDark = LocalVelorixDarkTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color(0xFF060E12), Color(0xFF040507), Color(0xFF040507))
                        } else {
                            listOf(Color(0xFFECFDF5), Color(0xFFF6F7FB), Color(0xFFF6F7FB))
                        }
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("my_tickets_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(velorixModalTile())
                            .border(1.dp, velorixModalBorder(), CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("tickets_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = velorixModalInk(),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Support & Request Tickets",
                            color = velorixModalInk(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Live synced with VeloRix Admin Panel",
                            color = velorixModalMuted(),
                            fontSize = 11.5.sp
                        )
                    }

                    Surface(
                        color = if (isDark) Color(0xFF07231E) else Color(0xFFCCFBF1),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, (if (isDark) Color(0xFF14B8A6) else Color(0xFF0D9488)).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSyncTickets() }
                            .testTag("tickets_sync_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sync tickets",
                                tint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Sync",
                                color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 3 KPI Summary Cards (OPEN, IN REVIEW, RESOLVED)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TicketKpiCard(
                        count = openCount,
                        label = "OPEN",
                        accent = if (isDark) Color(0xFFFACC15) else Color(0xFFB45309),
                        bg = if (isDark) Color(0xFF171306) else Color(0xFFFEF9C3),
                        modifier = Modifier.weight(1f)
                    )
                    TicketKpiCard(
                        count = inReviewCount,
                        label = "IN REVIEW",
                        accent = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        bg = if (isDark) Color(0xFF06171E) else Color(0xFFE0F2FE),
                        modifier = Modifier.weight(1f)
                    )
                    TicketKpiCard(
                        count = resolvedCount,
                        label = "RESOLVED",
                        accent = if (isDark) Color(0xFF10B981) else Color(0xFF059669),
                        bg = if (isDark) Color(0xFF051914) else Color(0xFFDCFCE7),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Horizontal Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "All" to "All (${tickets.size})",
                        "Open" to "Open ($openCount)",
                        "In Review" to "In Review",
                        "Resolved" to "Resolved",
                        "Appeals" to "Appeals",
                        "Payouts" to "Payouts"
                    )
                    filters.forEach { (key, label) ->
                        val active = selectedFilter == key
                        Surface(
                            color = if (active) (if (isDark) Color(0xFF062528) else Color(0xFFCCFBF1)) else velorixModalTile(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) (if (isDark) Color(0xFF14B8A6) else Color(0xFF0D9488)) else velorixModalBorder()
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedFilter = key }
                                .testTag("ticket_filter_${key.lowercase().replace(" ", "_")}")
                        ) {
                            Text(
                                text = label,
                                color = if (active) (if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)) else velorixModalInk(),
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Ticket List
                if (filteredTickets.isEmpty()) {
                    VelorixInteractiveEmptyState(
                        variant = VelorixEmptyVariant.SUPPORT_TICKETS,
                        title = if (tickets.isEmpty()) "No tickets filed yet" else "No matching tickets",
                        subtitle = "Need help with a match, deposit, or payout? Tap + New Ticket to open a priority thread.",
                        compact = true
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 86.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        filteredTickets.forEach { ticket ->
                            val upperStatus = ticket.status.uppercase()
                            val statusColor = when {
                                upperStatus.contains("RESOLVED") || upperStatus.contains("CLOSED") -> if (isDark) Color(0xFF10B981) else Color(0xFF059669)
                                upperStatus.contains("REVIEW") || upperStatus.contains("PENDING") -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                else -> if (isDark) Color(0xFFFACC15) else Color(0xFFB45309)
                            }
                            val statusBg = when {
                                upperStatus.contains("RESOLVED") || upperStatus.contains("CLOSED") -> if (isDark) Color(0xFF07281F) else Color(0xFFDCFCE7)
                                upperStatus.contains("REVIEW") || upperStatus.contains("PENDING") -> if (isDark) Color(0xFF0A2433) else Color(0xFFE0F2FE)
                                else -> if (isDark) Color(0xFF231D08) else Color(0xFFFEF9C3)
                            }
                            val categoryLabel = when {
                                ticket.category.contains("PAY", true) -> "Payout"
                                ticket.category.contains("MATCH", true) -> "Match"
                                ticket.category.contains("ACC", true) -> "Account"
                                else -> "Account"
                            }
                            val dateStr = remember(ticket.createdAt) {
                                val dt = ticket.createdAt?.toDate()
                                if (dt != null) SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).format(dt)
                                else "Synced"
                            }
                            val expanded = expandedTicketId == ticket.id.ifBlank { ticket.ticketCode }

                            Surface(
                                color = if (isDark) Color(0xFF0A0D12) else Color.White,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, velorixModalBorder()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .velorixCardResize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        val key = ticket.id.ifBlank { ticket.ticketCode }
                                        expandedTicketId = if (expanded) null else key
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = velorixModalTile(),
                                                shape = concentricShape(outerRadius = 18.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 8.dp),
                                                border = BorderStroke(1.dp, velorixModalBorder())
                                            ) {
                                                Text(
                                                    text = ticket.ticketCode.ifBlank { "VRX-TICKET" },
                                                    color = velorixModalInk(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                            Surface(
                                                color = if (isDark) Color(0xFF102438) else Color(0xFFE0F2FE),
                                                shape = concentricShape(outerRadius = 18.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 8.dp),
                                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.30f))
                                            ) {
                                                Text(
                                                    text = categoryLabel,
                                                    color = if (isDark) Color(0xFF60A5FA) else Color(0xFF0369A1),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            color = statusBg,
                                            shape = concentricShape(outerRadius = 18.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 10.dp),
                                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(statusColor)
                                                )
                                                Text(
                                                    text = ticket.status.replace("_", " ").uppercase(),
                                                    color = statusColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = ticket.subject,
                                        color = velorixModalInk(),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ticket.message,
                                        color = velorixModalMuted(),
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        maxLines = if (expanded) 12 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (expanded && ticket.adminReply.isNotBlank()) {
                                        Surface(
                                            color = if (isDark) Color(0xFF062118) else Color(0xFFECFDF5),
                                            shape = concentricShape(outerRadius = 18.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 10.dp),
                                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Admin Reply: ${ticket.adminReply}",
                                                color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp,
                                                modifier = Modifier.padding(11.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${ticket.category.lowercase().replace("_", "-")} • $dateStr",
                                            color = Color(0xFF64748B),
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = if (expanded) "Hide" else "Track ›",
                                            color = Color(0xFF22D3EE),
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

            // Floating cyan + New Ticket button bottom-right
            Surface(
                color = Color(0xFF22E6F2),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onDismiss()
                        onNewTicket()
                    }
                    .testTag("tickets_new_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color(0xFF04161A),
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "New Ticket",
                        color = Color(0xFF04161A),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TicketKpiCard(
    count: Int,
    label: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = count.toString(),
                color = accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = velorixModalMuted(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * Redeem Code & Gift Vouchers BitChord Modal.
 */
@Composable
fun RedeemVoucherBitChordModal(
    visible: Boolean,
    onRedeemCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var voucherCode by remember(visible) { mutableStateOf("") }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("redeem_voucher_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 11.dp))
                        .background(VelorixCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = VelorixCyan, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Redeem Code & Vouchers", color = velorixModalInk(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Drop codes will be enabled in an upcoming update", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VelorixTextSecondary)
                }
            }

            OutlinedTextField(
                value = voucherCode,
                onValueChange = { voucherCode = it.uppercase().take(24) },
                placeholder = { Text("Enter promo or gift code (e.g. VLX-DROP)", color = VelorixTextSecondary, fontSize = 13.sp) },
                singleLine = true,
                enabled = false,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VelorixCyan,
                    unfocusedBorderColor = velorixModalBorder(),
                    disabledBorderColor = velorixModalBorder(),
                    focusedTextColor = velorixModalInk(),
                    unfocusedTextColor = velorixModalInk(),
                    disabledTextColor = velorixModalMuted(),
                    disabledPlaceholderColor = velorixModalMuted(),
                    focusedContainerColor = velorixModalTile(),
                    unfocusedContainerColor = velorixModalTile(),
                    disabledContainerColor = velorixModalTile()
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val clean = voucherCode.trim()
                    if (clean.isNotEmpty()) {
                        onRedeemCode(clean)
                        onDismiss()
                    }
                },
                enabled = false,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelorixCyan,
                    contentColor = Color.Black,
                    disabledContainerColor = velorixModalBorder(),
                    disabledContentColor = velorixModalMuted()
                ),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("redeem_voucher_confirm")
            ) {
                Text("Coming Soon", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Liquid Glass (Beta) Configuration BitChord Modal opened from App Settings & Info.
 */
@Composable
fun LiquidGlassSettingsBitChordModal(
    visible: Boolean,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    var glassEnabled by remember(visible) { mutableStateOf(prefs.getBoolean("liquid_glass_enabled", true)) }
    var glassPerformance by remember(visible) { mutableStateOf(prefs.getBoolean("liquid_glass_performance", false)) }
    var reduceBlur by remember(visible) { mutableStateOf(prefs.getBoolean("reduce_dynamic_blur", false)) }
    var progressiveBlur by remember(visible) { mutableStateOf(prefs.getBoolean("progressive_blur", true)) }
    var blurStrength by remember(visible) { mutableFloatStateOf(prefs.getFloat("liquid_glass_blur", 1f)) }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Liquid Glass Engine", color = velorixModalInk(), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Real-time Haze optical dock & glass-lens controls", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VelorixTextSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Optical Liquid Glass Dock", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Live backdrop refraction on floating bar & live pass", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                Spacer(Modifier.width(12.dp))
                VelorixLiquidToggle(
                    checked = glassEnabled,
                    onCheckedChange = {
                        glassEnabled = it
                        prefs.edit().putBoolean("liquid_glass_enabled", it).apply()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Frosted Performance Mode", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Softer wide frost for lower GPU cost on older devices", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                Spacer(Modifier.width(12.dp))
                VelorixLiquidToggle(
                    checked = glassPerformance,
                    onCheckedChange = {
                        glassPerformance = it
                        prefs.edit().putBoolean("liquid_glass_performance", it).apply()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reduce Dynamic Blur", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Use crisp solid surfaces with glass hairline edge", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                Spacer(Modifier.width(12.dp))
                VelorixLiquidToggle(
                    checked = reduceBlur,
                    onCheckedChange = {
                        reduceBlur = it
                        prefs.edit().putBoolean("reduce_dynamic_blur", it).apply()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Progressive Blur", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Optical top status-bar blur that fades smoothly to crisp", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                Spacer(Modifier.width(12.dp))
                VelorixLiquidToggle(
                    checked = progressiveBlur,
                    onCheckedChange = {
                        progressiveBlur = it
                        prefs.edit().putBoolean("progressive_blur", it).apply()
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Backdrop Blur Intensity", color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("${(blurStrength * 100).toInt()}%", color = VelorixCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                VelorixLiquidSlider(
                    value = blurStrength,
                    onValueChange = {
                        blurStrength = it
                        prefs.edit().putFloat("liquid_glass_blur", it).apply()
                    },
                    accentColor = VelorixAmethyst
                )
            }

            Button(
                onClick = {
                    onToast("Liquid Glass settings applied!")
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = velorixModalCtaBg(), contentColor = velorixModalCtaInk()),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Local-only Diagnostics & MJ Signature Audio Engine Tester Modal (matches 02:36 - 02:42).
 * Strictly client-side preview & local SoundPool auditioning — ZERO Firestore admin mutations.
 */
@Composable
fun LocalDiagnosticsAudioTesterModal(
    visible: Boolean,
    isMaintenanceLive: Boolean,
    isBannedLive: Boolean,
    isSuspendedLive: Boolean,
    onPreviewSituation: (SituationPreviewType) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tracks = remember {
        listOf(
            Triple("Billie Jean Groove", "Tournament Join & Confirmed Slot", VelorixSfx.JOIN_GROOVE),
            Triple("Smooth Criminal Stab", "T-15 Room ID Live Reveal", VelorixSfx.ROOM_STAB),
            Triple("Beat It Power Chord", "Deposit Verified & Bonus Credit", VelorixSfx.DEPOSIT_POWER),
            Triple("Bad Tactile Snap", "Dock Navigation & Clipboard Copy", VelorixSfx.COPY_SNAP),
            Triple("Thriller Alert Chime", "In-App Priority Alert Drop", VelorixSfx.ALERT_CHIME)
        )
    }

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .testTag("diagnostics_audio_tester_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("System Diagnostics & Audio", color = velorixModalInk(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Local UI preview & studio WAV audition", color = VelorixTextSecondary, fontSize = 11.5.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VelorixTextSecondary)
                }
            }

            // Read-only cloud status strip
            Text("LIVE CLOUD STATUS (READ-ONLY)", color = VelorixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPillChip("Maint: ${if (isMaintenanceLive) "ON" else "OFF"}", if (isMaintenanceLive) VelorixGold else VelorixEmerald, Modifier.weight(1f))
                StatusPillChip("Ban: ${if (isBannedLive) "ON" else "OFF"}", if (isBannedLive) VelorixCrimson else VelorixEmerald, Modifier.weight(1f))
                StatusPillChip("Susp: ${if (isSuspendedLive) "ON" else "OFF"}", if (isSuspendedLive) VelorixGold else VelorixEmerald, Modifier.weight(1f))
            }

            // MJ Signature Audio Engine
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = VelorixAmethyst, modifier = Modifier.size(16.dp))
                    Text("MJ Signature Audio Engine", color = velorixModalInk(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Surface(color = VelorixAmethyst.copy(alpha = 0.22f), shape = RoundedCornerShape(999.dp)) {
                    Text("STUDIO", color = if (LocalVelorixDarkTheme.current) Color(0xFFD8B4FE) else Color(0xFF6D28D9), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }

            tracks.forEach { (title, cue, sfx) ->
                Surface(
                    color = velorixModalTile(),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                    border = BorderStroke(1.dp, velorixModalHairline()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            VelorixSoundEngine.play(context, sfx, ignoreToggle = true)
                            onToast("Playing $title")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = velorixModalInk(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(cue, color = VelorixTextSecondary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(VelorixAmethyst.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play $title", tint = velorixModalInk(), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Text("LOCAL GATE OVERLAY PREVIEWS", color = VelorixTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onDismiss(); onPreviewSituation(SituationPreviewType.MAINTENANCE) },
                    border = BorderStroke(1.dp, VelorixGold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VelorixGold),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Maintenance", fontSize = 11.5.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = { onDismiss(); onPreviewSituation(SituationPreviewType.SUSPENDED) },
                    border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VelorixCrimson),
                    shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Suspended", fontSize = 11.5.sp, maxLines = 1) }
            }
        }
    }
}

@Composable
private fun StatusPillChip(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 7.dp)
        )
    }
}

internal fun openProfileExternalUrl(context: Context, url: String, onToast: (String) -> Unit) {
    val safeUrl = safeHttpsUrl(url)
    if (safeUrl.isEmpty()) {
        onToast("Unable to open link right now.")
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }.onFailure {
        onToast("Unable to open link right now.")
    }
}
