package com.tournaments.velorix.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tournaments.velorix.R
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.screens.ProfileAvatarImage
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.concentricContinuousShape
import kotlinx.coroutines.launch

/**
 * BitChord-style top-anchored Liquid Glass "Switch account" popup.
 *
 * Rendered directly inside the root [LocalAppBackdrop] scope (not inside a separate Android
 * Dialog window) so Kyant0's [Modifier.liquidGlass] + [ContinuousCornerShape] genuinely
 * captures, blurs, boosts vibrancy, and refracts the live screen artwork directly behind
 * the card's rounded edges — matching BitChord's `AccountProfileSelector` / `IosMenu` glass look.
 */
@Composable
fun BitChordAccountPopup(
    visible: Boolean,
    profile: UserProfile?,
    photoUrl: String?,
    avatarSelection: String?,
    onManageProfile: () -> Unit,
    onOpenQuickWallet: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val isDark = LocalVelorixDarkTheme.current
    val reducedMotion = remember(context) { isVelorixReducedMotionEnabled(context) }
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val glassPerf = LocalVelorixGlassPerformance.current
    val glassEnabled = LocalVelorixLiquidGlassEnabled.current
    val allowMotionBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur && !glassPerf

    var keepMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            keepMounted = visible
            progress.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        if (visible) {
            keepMounted = true
            launch {
                progress.animateTo(1f, tween(280, easing = ease))
            }
        } else if (keepMounted) {
            progress.animateTo(0f, tween(190, easing = ease))
            keepMounted = false
        }
    }

    if (!keepMounted) return

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val p = progress.value.coerceIn(0f, 1f)
    val inv = 1f - p
    val popupShape = remember {
        ContinuousCornerShape(
            topStart = CornerSize(28.dp),
            topEnd = CornerSize(28.dp),
            bottomEnd = CornerSize(28.dp),
            bottomStart = CornerSize(28.dp)
        )
    }

    val inkPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val inkMuted = if (isDark) Color(0xFFBABFC8) else Color(0xFF475569)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)
    val surfaceTint = if (isDark) {
        Color.Black.copy(alpha = if (reduceBlur) 0.96f else 0.90f)
    } else {
        Color(0xD8F8FAFC)
    }

    val displayName = profile?.username?.ifBlank { "Player" } ?: "Player"
    val handleText = "@${(profile?.inGameName?.ifBlank { displayName } ?: displayName).replace(" ", "")}"

    val glassModifier = if (glassEnabled && isGlassSupported()) {
        Modifier.liquidGlass(shape = popupShape, surfaceTint = surfaceTint)
    } else {
        Modifier.velorixKyantLiquidGlass(
            shape = popupShape,
            blurRadius = 28.dp,
            surfaceTint = if (isDark) Color.Black.copy(alpha = 0.91f) else Color(0xEBF8FAFC)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Color.Black.copy(
                    alpha = (if (isDark) 0.34f else 0.22f) * p
                )
            )
            .clickable(
                enabled = visible,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                VelorixUtils.performTactileTick(view)
                onDismiss()
            }
            .testTag("bitchord_account_popup_scrim")
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.24f, 0.0f)
                    val s = 0.91f + 0.09f * p
                    scaleX = s
                    scaleY = s
                    translationY = -14f * inv * density
                    alpha = p
                    if (allowMotionBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurPx = inv * 10f * density
                        renderEffect = if (blurPx > 0.6f) {
                            AndroidRenderEffect
                                .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        } else {
                            null
                        }
                    }
                }
                .then(glassModifier)
                .clip(popupShape)
                .clickable(
                    enabled = visible,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume taps inside the card */ }
                .testTag("bitchord_account_popup_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                // Header: "Switch account" + subtle close affordance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Switch account",
                        color = inkPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                onDismiss()
                            }
                            .testTag("account_popup_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close account menu",
                            tint = inkPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = handleText,
                    color = inkMuted,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(14.dp))

                // Active player row with circular avatar + trailing checkmark
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(concentricContinuousShape(outerRadius = 28.dp, padding = 22.dp, borderWidth = 1.dp))
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            onDismiss()
                            onManageProfile()
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("account_popup_active_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
                        if (!avatarSelection.isNullOrBlank()) {
                            ProfileAvatarImage(
                                avatarSelection = avatarSelection,
                                fallbackPhotoUrl = photoUrl,
                                size = 44.dp,
                                borderColor = Color.Transparent
                            )
                        } else if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Active profile avatar",
                                placeholder = painterResource(R.drawable.developer_pfp),
                                error = painterResource(R.drawable.developer_pfp),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.developer_pfp),
                                contentDescription = "Active profile avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = inkPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile?.email?.ifBlank { handleText } ?: handleText,
                            color = inkMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Active account",
                        tint = inkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = dividerColor, thickness = 1.dp)
                Spacer(Modifier.height(6.dp))

                BitChordPopupActionRow(
                    icon = Icons.Rounded.Add,
                    label = "Switch account",
                    ink = inkPrimary,
                    testTag = "account_popup_switch_button",
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onSwitchAccount()
                    }
                )

                BitChordPopupActionRow(
                    icon = Icons.Rounded.PersonOutline,
                    label = "Manage profile",
                    ink = inkPrimary,
                    testTag = "account_popup_manage_button",
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onManageProfile()
                    }
                )

                BitChordPopupActionRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "Quick wallet",
                    ink = inkPrimary,
                    testTag = "account_popup_wallet_button",
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onOpenQuickWallet()
                    }
                )

                BitChordPopupActionRow(
                    icon = Icons.Rounded.Close,
                    label = "Sign out",
                    ink = inkPrimary,
                    testTag = "account_popup_signout_button",
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onSignOut()
                    }
                )

                BitChordPopupActionRow(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    ink = inkPrimary,
                    testTag = "account_popup_settings_button",
                    onClick = {
                        VelorixUtils.performTactileTick(view)
                        onDismiss()
                        onOpenSettings()
                    }
                )
            }
        }
    }
}

@Composable
private fun BitChordPopupActionRow(
    icon: ImageVector,
    label: String,
    ink: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(concentricContinuousShape(outerRadius = 28.dp, padding = 22.dp, borderWidth = 1.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink.copy(alpha = 0.92f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            color = ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
