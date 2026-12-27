package com.tournaments.velorix.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.data.AdminFloatingBannerPayload
import com.tournaments.velorix.data.AndroidReleaseConfig
import com.tournaments.velorix.data.ApkDownloadState
import com.tournaments.velorix.data.SystemStatusConfig
import com.tournaments.velorix.data.UserAccountAlert
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.concentricContinuousShape
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val SolidFallbackDark = Color(0xFF111216)
private val MaintenanceGlowCrimson = Color(0xFF3B0716)
private val BroadcastIndigo = Color(0xFF6366F1)
private val BroadcastMagenta = Color(0xFFD946EF)

/**
 * Helper matching BitChord's `LiquidGlass` + `AppSettings.reduceDynamicBlur` compliance:
 * - Honors `reduceDynamicBlur`: falls back cleanly to opaque `#111216`.
 * - Honors `disableBlendEffects`: reduces chroma sheen.
 */
@Composable
private fun Modifier.pushGlassCardModifier(
    tintColor: Color = Color(0xFF111216),
    cornerRadius: Int = 28
): Modifier {
    val shape = ContinuousCornerShape(cornerRadius.dp)
    val isDark = LocalVelorixDarkTheme.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlend = LocalVelorixDisableBlendEffects.current
    val baseBg = if (isDark) {
        if (reduceBlur || disableBlend) SolidFallbackDark else tintColor.copy(alpha = 0.88f)
    } else {
        Color(0xFFFDFDFF).copy(alpha = if (reduceBlur || disableBlend) 0.98f else 0.94f)
    }
    return this
        .clip(shape)
        .background(baseBg, shape)
        .then(
            if (reduceBlur || !isDark) {
                Modifier.border(1.dp, if (isDark) velorixModalBorder() else Color.Black.copy(alpha = 0.10f), shape)
            } else {
                Modifier
                    .bitChordInnerBevel()
                    .bitChordSpecularRim(shape)
            }
        )
}

/**
 * P1 — Maintenance Kill-Switch (`app_config/system_status`).
 * Full-screen `#000000` canvas with subtle crimson radial glow (`#3B0716`),
 * centered `ContinuousCornerShape(28.dp)` Liquid Glass card, live HH:MM:SS countdown,
 * and `Check Status` button. Auto-dismisses with `fadeOut` + `scaleOut`.
 */
@Composable
fun MaintenanceModeOverlay(
    visible: Boolean,
    status: SystemStatusConfig,
    isChecking: Boolean,
    onCheckStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalVelorixReduceAnimation.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(visible, status.estimatedResumeAt) {
        while (visible && status.estimatedResumeAt > 0L) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val remainingMs = (status.estimatedResumeAt - nowMillis).coerceAtLeast(0L)
    val showCountdown = status.estimatedResumeAt > 0L && remainingMs > 0L

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceAnim) fadeIn(tween(120)) else fadeIn(tween(260)) + scaleIn(tween(280), initialScale = 0.94f),
        exit = if (reduceAnim) fadeOut(tween(120)) else fadeOut(tween(240)) + scaleOut(tween(240), targetScale = 0.92f),
        modifier = modifier.fillMaxSize()
    ) {
        BackHandler(enabled = true) {}
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("admin_maintenance_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle crimson radial glow (#3B0716)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(MaintenanceGlowCrimson.copy(alpha = 0.85f), Color.Transparent),
                            radius = 950f
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .pushGlassCardModifier(tintColor = Color(0xFF14090E), cornerRadius = 28)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(VelorixCrimson.copy(alpha = 0.16f))
                            .border(1.dp, VelorixCrimson.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = "Maintenance",
                            tint = Color(0xFFFF6B8A),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = status.title.ifBlank { "Scheduled Arena Maintenance" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = velorixModalInk(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = status.message.ifBlank {
                            "VeloRix servers are being upgraded for peak tournament performance."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = velorixModalMuted(),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    if (showCountdown) {
                        Spacer(Modifier.height(18.dp))
                        Surface(
                            color = velorixModalHairline(),
                            shape = concentricContinuousShape(outerRadius = 28.dp, padding = 24.dp, borderWidth = 1.dp),
                            border = BorderStroke(1.dp, VelorixCrimson.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Resuming in ${formatCountdownHms(remainingMs)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (LocalVelorixDarkTheme.current) Color(0xFFFFA3B5) else Color(0xFFBE123C),
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = onCheckStatus,
                        enabled = !isChecking,
                        shape = concentricContinuousShape(outerRadius = 28.dp, padding = 24.dp, borderWidth = 1.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = velorixModalCtaBg(),
                            contentColor = velorixModalCtaInk(),
                            disabledContainerColor = velorixModalBorder()
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("maintenance_check_status_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = velorixModalCtaInk(),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Checking...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Check Status", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * P2 (Mandatory) & P4 (Optional) — BitChord `UpdateAvailableDialog` replica.
 * Liquid Glass `ContinuousCornerShape(28.dp)` modal with VeloRix badge, version transition pill,
 * bulleted changelog, APK size chip, live 0%-100% download bar, SHA-256 verification status,
 * and `FileProvider` install flow.
 */
@Composable
fun UpdateAvailableDialog(
    visible: Boolean,
    release: AndroidReleaseConfig,
    currentVersionName: String,
    isMandatory: Boolean,
    downloadState: ApkDownloadState,
    onUpdateNow: () -> Unit,
    onInstallReady: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalVelorixReduceAnimation.current
    val view = LocalView.current

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceAnim) fadeIn(tween(120)) else fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.92f),
        exit = if (reduceAnim) fadeOut(tween(120)) else fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.94f),
        modifier = modifier.fillMaxSize()
    ) {
        BackHandler(enabled = true) {
            if (!isMandatory && downloadState !is ApkDownloadState.Downloading && downloadState !is ApkDownloadState.Verifying) {
                onLater()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (!isMandatory && downloadState !is ApkDownloadState.Downloading && downloadState !is ApkDownloadState.Verifying) {
                            onLater()
                        }
                    }
                )
                .testTag(if (isMandatory) "mandatory_update_dialog" else "optional_update_dialog"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 420.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .pushGlassCardModifier(tintColor = Color(0xFF10131C), cornerRadius = 28)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.velorix_logo_image),
                                contentDescription = "VeloRix",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(concentricContinuousShape(outerRadius = 28.dp, padding = 22.dp, borderWidth = 1.dp))
                                    .background(velorixModalHairline())
                                    .padding(5.dp)
                            )
                            Column {
                                Text(
                                    text = if (isMandatory) "REQUIRED UPDATE" else "UPDATE AVAILABLE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp,
                                    color = if (isMandatory) VelorixCrimson else VelorixEmerald
                                )
                                Text(
                                    text = release.releaseTitle.ifBlank { "New VeloRix Build" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = velorixModalInk(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (release.apkSizeMb.isNotBlank()) {
                            Surface(
                                color = velorixModalHairline(),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, velorixModalBorder())
                            ) {
                                Text(
                                    text = release.apkSizeMb,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = velorixModalInk(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Version transition pill (e.g., V1-0.0-Dev -> V1-8.9-Live)
                    Surface(
                        color = velorixModalHairline(),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, velorixModalBorder()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentVersionName.ifBlank { "v${Build.VERSION.RELEASE}" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF94A3B8)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = VelorixEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = release.latestVersionName.ifBlank { "Build #${release.latestVersionCode}" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = velorixModalInk()
                            )
                        }
                    }

                    // Bulleted changelog
                    if (release.changelog.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        val changelogShape = concentricContinuousShape(outerRadius = 28.dp, padding = 22.dp, borderWidth = 1.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(changelogShape)
                                .background(velorixModalTile())
                                .border(1.dp, velorixModalHairline(), changelogShape)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "WHAT'S NEW",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFF94A3B8)
                            )
                            release.changelog.forEach { bullet ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(VelorixEmerald)
                                    )
                                    Text(
                                        text = bullet,
                                        fontSize = 13.sp,
                                        color = velorixModalInk(),
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }

                    // Download / Verify / Install status area
                    when (downloadState) {
                        is ApkDownloadState.Downloading -> {
                            Spacer(Modifier.height(16.dp))
                            val animatedPct by animateFloatAsState(
                                targetValue = (downloadState.percent / 100f).coerceIn(0f, 1f),
                                animationSpec = if (reduceAnim) tween(0) else tween(160),
                                label = "apk_dl_progress"
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Downloading update...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = velorixModalMuted()
                                    )
                                    Text(
                                        text = "${downloadState.percent}%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VelorixEmerald
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedPct },
                                    color = VelorixEmerald,
                                    trackColor = velorixModalBorder(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                        is ApkDownloadState.Verifying -> {
                            Spacer(Modifier.height(16.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = VelorixEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Verifying SHA-256 package integrity...",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = velorixModalInk()
                                )
                            }
                        }
                        is ApkDownloadState.ReadyToInstall -> {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = VelorixEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (downloadState.needsInstallPermission) {
                                        "Verified! Grant install permission to continue."
                                    } else {
                                        "Verified & ready to install."
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VelorixEmerald
                                )
                            }
                        }
                        is ApkDownloadState.Failed -> {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = downloadState.reason,
                                fontSize = 12.sp,
                                color = Color(0xFFFF8BA3),
                                textAlign = TextAlign.Center
                            )
                        }
                        ApkDownloadState.Idle -> Unit
                    }

                    Spacer(Modifier.height(20.dp))

                    val isBusy = downloadState is ApkDownloadState.Downloading || downloadState is ApkDownloadState.Verifying

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isMandatory && !isBusy) {
                            OutlinedButton(
                                onClick = {
                                    VelorixUtils.performTactileTick(view)
                                    onLater()
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, velorixModalBorder()),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = velorixModalInk()),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_later_button")
                            ) {
                                Text("Later", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                VelorixUtils.performTactileTick(view)
                                if (downloadState is ApkDownloadState.ReadyToInstall) {
                                    onInstallReady()
                                } else {
                                    onUpdateNow()
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = velorixModalCtaBg(),
                                contentColor = velorixModalCtaInk(),
                                disabledContainerColor = velorixModalBorder()
                            ),
                            modifier = Modifier
                                .weight(if (!isMandatory && !isBusy) 1.25f else 1f)
                                .height(48.dp)
                                .testTag("update_now_button")
                        ) {
                            val icon = when (downloadState) {
                                is ApkDownloadState.ReadyToInstall -> Icons.Rounded.SystemUpdate
                                else -> Icons.Rounded.Download
                            }
                            val label = when (downloadState) {
                                is ApkDownloadState.Downloading -> "${downloadState.percent}%"
                                is ApkDownloadState.Verifying -> "Verifying..."
                                is ApkDownloadState.ReadyToInstall -> if (downloadState.needsInstallPermission) "Allow & Install" else "Install Update"
                                is ApkDownloadState.Failed -> "Retry Download"
                                ApkDownloadState.Idle -> "Update Now"
                            }
                            if (!isBusy) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                            }
                            Text(label, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * P3 — Account WARNING (acknowledgement-gated) & SUSPENDED (blocking) Liquid Glass modal.
 */
@Composable
fun AccountAlertModal(
    alert: UserAccountAlert?,
    isAcknowledging: Boolean,
    onAcknowledge: (String) -> Unit,
    onContactSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalVelorixReduceAnimation.current
    val view = LocalView.current

    AnimatedVisibility(
        visible = alert != null,
        enter = if (reduceAnim) fadeIn(tween(120)) else fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.93f),
        exit = if (reduceAnim) fadeOut(tween(120)) else fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.94f),
        modifier = modifier.fillMaxSize()
    ) {
        alert?.let { item ->
            val isSuspended = item.isSuspended
            BackHandler(enabled = true) {}
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isSuspended) 0.92f else 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag(if (isSuspended) "account_suspended_gate" else "account_warning_modal"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 410.dp)
                        .pushGlassCardModifier(tintColor = Color(0xFF1A080E), cornerRadius = 28)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(VelorixCrimson.copy(alpha = 0.18f))
                                .border(1.dp, VelorixCrimson.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSuspended) Icons.Rounded.Block else Icons.Rounded.WarningAmber,
                                contentDescription = item.title,
                                tint = Color(0xFFFF6B8A),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = if (isSuspended) "ACCOUNT SUSPENDED" else "OFFICIAL WARNING",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = Color(0xFFFF6B8A)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = velorixModalInk(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = item.message.ifBlank {
                                if (isSuspended) {
                                    "Your tournament joins and withdrawals are locked pending Fair Play review."
                                } else {
                                    "Please review our Fair Play policy and confirm below to continue."
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = velorixModalMuted(),
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        Spacer(Modifier.height(22.dp))

                        if (isSuspended) {
                            Button(
                                onClick = {
                                    VelorixUtils.performTactileTick(view)
                                    onContactSupport()
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = velorixModalCtaBg(),
                                    contentColor = velorixModalCtaInk()
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("suspended_contact_support_button")
                            ) {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Contact Support", fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    VelorixUtils.performTactileTick(view)
                                    onAcknowledge(item.id)
                                },
                                enabled = !isAcknowledging,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = velorixModalCtaBg(),
                                    contentColor = velorixModalCtaInk()
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("warning_acknowledge_button")
                            ) {
                                if (isAcknowledging) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = velorixModalCtaInk(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text("I Understand", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * P5 (Broadcast Banner) & P6 (Live Room Credentials Banner).
 * Drops below status bar with `SnappySpring` for 5000ms, supports swipe-up dismiss,
 * honors `reduceAnimation` and `reduceDynamicBlur`.
 */
@Composable
fun AdminFloatingBanner(
    banner: AdminFloatingBannerPayload?,
    onTap: (AdminFloatingBannerPayload) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalVelorixReduceAnimation.current
    val view = LocalView.current
    var dragOffsetY by remember(banner?.id) { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = banner != null,
        enter = if (reduceAnim) {
            fadeIn(tween(120))
        } else {
            slideInVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 420f),
                initialOffsetY = { -it - 40 }
            ) + fadeIn(tween(180))
        },
        exit = if (reduceAnim) {
            fadeOut(tween(100))
        } else {
            slideOutVertically(
                animationSpec = tween(200),
                targetOffsetY = { -it - 40 }
            ) + fadeOut(tween(180))
        },
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        banner?.let { item ->
            val accentColor = when {
                item.isRoomLive -> VelorixEmerald
                item.category.equals("OFFICIAL_ALERT", true) || item.category.equals("URGENT", true) -> VelorixCrimson
                item.category.equals("PROMO", true) || item.category.equals("PRIZE", true) -> BroadcastMagenta
                item.category.equals("ANNOUNCEMENT", true) || item.category.equals("MATCH_UPDATE", true) -> BroadcastIndigo
                else -> VelorixIndigo
            }
            val iconVector = if (item.isRoomLive) Icons.Rounded.Key else Icons.Rounded.Campaign

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, dragOffsetY.roundToInt().coerceAtMost(12)) }
                    .pointerInput(item.id) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY < -52f) {
                                    VelorixUtils.performTactileTick(view)
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                val next = dragOffsetY + dragAmount
                                if (next <= 0f) dragOffsetY = next
                            }
                        )
                    }
                    .pushGlassCardModifier(tintColor = Color(0xFF0E1118), cornerRadius = 22)
                    .clickable {
                        VelorixUtils.performTactileTick(view)
                        onTap(item)
                    }
                    .testTag(if (item.isRoomLive) "room_live_floating_banner" else "admin_floating_broadcast_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!item.bannerImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.bannerImageUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(concentricContinuousShape(outerRadius = 22.dp, padding = 12.dp, borderWidth = 1.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.18f))
                                .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = item.category,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = velorixModalInk(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.message.isNotBlank()) {
                            Text(
                                text = item.message,
                                fontSize = 11.5.sp,
                                color = velorixModalMuted(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!item.actionLabel.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = accentColor.copy(alpha = if (item.isRoomLive) 0.22f else 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    onTap(item)
                                }
                                .testTag("admin_banner_action_button")
                        ) {
                            Text(
                                text = item.actionLabel,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (item.isRoomLive) VelorixEmerald else velorixModalInk(),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss Banner",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatCountdownHms(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format("%02d:%02d:%02d", hours, minutes, seconds)
}
