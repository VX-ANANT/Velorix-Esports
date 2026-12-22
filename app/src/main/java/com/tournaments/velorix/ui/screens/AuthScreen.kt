package com.tournaments.velorix.ui.screens

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tournaments.velorix.R
import com.tournaments.velorix.ui.components.ContinuousCornerShape
import com.tournaments.velorix.ui.components.LocalAppBackdrop
import com.tournaments.velorix.ui.components.VelorixErrorMessageReveal
import com.tournaments.velorix.ui.components.VelorixEtherFabricAmbientBackground
import com.tournaments.velorix.ui.components.VelorixIconSwap
import com.tournaments.velorix.ui.components.VelorixTextStateSwap
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.tournaments.velorix.ui.components.isGlassSupported
import com.tournaments.velorix.ui.components.liquidGlass
import com.tournaments.velorix.ui.components.velorixErrorShake
import com.tournaments.velorix.ui.components.velorixKyantLiquidGlass
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.PlusJakartaSansFont

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String? = null,
    onEmailSignInClick: (emailOrPhone: String, password: String, isRegister: Boolean) -> Unit = { _, _, _ -> },
    onForgotPasswordClick: (email: String) -> Unit = {},
    onGoogleSignInClick: () -> Unit,
    onOpenLegalClick: () -> Unit = {}
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val skyComplianceBlue = Color(0xFF56B7F9)
    val authBackdrop = rememberLayerBackdrop(
        onDraw = remember {
            {
                drawRect(Color.Black)
                drawContent()
            }
        }
    )
    val authGlassTint = Color(0x660B0D14)
    val authPillShape = remember { ContinuousCornerShape(percent = 50) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("auth_screen")
    ) {
        // Live backdrop layer recorded for Kyant0 Liquid Glass refraction (exact same pipeline as LiquidGlassBottomBar)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(authBackdrop)
        ) {
            // 0. Instant ambient fallback behind video while MP4 prepares
            VelorixEtherFabricAmbientBackground(forceDark = true)

            // 1. Full-bleed looping background video (res/raw/auth_bg_video.mp4)
            AuthLoopingVideoBackground(modifier = Modifier.fillMaxSize())

            // 2. Smooth cinematic bottom fade to pure #000000 (preserving vivid video behind logo & inputs)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Black.copy(alpha = 0.08f),
                            0.42f to Color.Black.copy(alpha = 0.14f),
                            0.58f to Color.Black.copy(alpha = 0.72f),
                            0.72f to Color.Black.copy(alpha = 0.96f),
                            1.00f to Color.Black
                        )
                    )
            )
        }

        // 3. Scrollable foreground auth layout with exact LiquidGlassBottomBar glass engine
        CompositionLocalProvider(LocalAppBackdrop provides authBackdrop) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(42.dp))

                // Frameless floating white VELORIX Tournaments crest
                Image(
                    painter = painterResource(R.drawable.velorix_logo_image),
                    contentDescription = "Velorix Tournaments",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(168.dp)
                        .height(112.dp)
                )

                Spacer(Modifier.height(18.dp))

                // Liquid Glass Header Pill ("Sign in to continue") — exact bottom nav bar engine
                Box(
                    modifier = Modifier
                        .then(
                            if (isGlassSupported()) {
                                Modifier.liquidGlass(shape = authPillShape, surfaceTint = authGlassTint)
                            } else {
                                Modifier.velorixKyantLiquidGlass(
                                    shape = authPillShape,
                                    blurRadius = 10.dp,
                                    surfaceTint = Color(0x880B0D14),
                                    borderBrush = Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.36f),
                                            Color.White.copy(alpha = 0.08f),
                                            Color.White.copy(alpha = 0.24f)
                                        )
                                    ),
                                    borderWidth = 1.dp
                                )
                            }
                        )
                        .padding(horizontal = 22.dp, vertical = 9.dp)
                ) {
                    VelorixTextStateSwap(
                        text = if (isRegisterMode) "Create your account" else "Sign in to continue",
                        fontFamily = PlusJakartaSansFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(22.dp))

                // Frosted Glass Input 1: Email or Phone
                AuthFrostedInputField(
                    value = emailOrPhone,
                    onValueChange = { emailOrPhone = it.take(80) },
                    placeholder = "Email or Phone",
                    leadingIconRes = R.drawable.ic_iconsax_profile,
                    keyboardType = KeyboardType.Email,
                    modifier = Modifier
                        .velorixErrorShake(errorMessage)
                        .testTag("auth_email_input")
                )

                Spacer(Modifier.height(14.dp))

                // Frosted Glass Input 2: Password
                AuthFrostedInputField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    placeholder = "Password",
                    leadingIconRes = R.drawable.ic_iconsax_lock,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingContent = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.size(40.dp)
                        ) {
                            VelorixIconSwap(
                                showSecond = passwordVisible,
                                iconA = {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = "Show password",
                                        tint = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                iconB = {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = "Hide password",
                                        tint = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .velorixErrorShake(errorMessage)
                        .testTag("auth_password_input")
                )

                Spacer(Modifier.height(10.dp))

                // Right-aligned frosted "Forgot Password?" pill
                if (!isRegisterMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isGlassSupported()) {
                                        Modifier.liquidGlass(shape = authPillShape, surfaceTint = authGlassTint)
                                    } else {
                                        Modifier.velorixKyantLiquidGlass(
                                            shape = authPillShape,
                                            blurRadius = 10.dp,
                                            surfaceTint = Color(0x880B0D14),
                                            borderBrush = Brush.linearGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.36f),
                                                    Color.White.copy(alpha = 0.08f),
                                                    Color.White.copy(alpha = 0.24f)
                                                )
                                            ),
                                            borderWidth = 1.dp
                                        )
                                    }
                                )
                                .clip(authPillShape)
                                .clickable(enabled = !isLoading) { onForgotPasswordClick(emailOrPhone) }
                                .padding(horizontal = 15.dp, vertical = 7.dp)
                                .testTag("auth_forgot_password_button")
                        ) {
                            Text(
                                text = "Forgot Password?",
                                fontFamily = InterFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Primary Solid White "Sign In" Button
                Button(
                    onClick = { onEmailSignInClick(emailOrPhone, password, isRegisterMode) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = Color.White.copy(alpha = 0.7f),
                        disabledContentColor = Color.Black.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("auth_email_submit_button")
                ) {
                    if (isLoading) {
                        com.tournaments.velorix.ui.components.VelorixThinkingOrb(
                            state = com.tournaments.velorix.ui.components.ThinkingOrbState.CONNECTING,
                            size = 22.dp,
                            color = Color.Black.copy(alpha = 0.78f),
                            accentColor = Color.Black
                        )
                    } else {
                        VelorixTextStateSwap(
                            text = if (isRegisterMode) "Create Account" else "Sign In",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Inline error or info feedback
                AnimatedVisibility(visible = !errorMessage.isNullOrBlank() || !infoMessage.isNullOrBlank()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        VelorixErrorMessageReveal(
                            visible = !errorMessage.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                fontFamily = InterFont,
                                fontSize = 12.5.sp,
                                color = Color(0xFFFF7A7A),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (!infoMessage.isNullOrBlank()) {
                            Text(
                                text = infoMessage,
                                fontFamily = InterFont,
                                fontSize = 12.5.sp,
                                color = Color(0xFF4ADE80),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                // Minimal "OR" horizontal divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color.White.copy(alpha = 0.16f)
                    )
                    Text(
                        text = "OR",
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color.White.copy(alpha = 0.16f)
                    )
                }

                Spacer(Modifier.height(26.dp))

                // Dark Frosted Glass "Sign in with Google" Button (with 4-color Google G icon)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xD9303036),
                                    Color(0xE61A1A1F)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(enabled = !isLoading, onClick = onGoogleSignInClick)
                        .testTag("google_sign_in_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.google_favicon_2025),
                            contentDescription = "Google",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Sign in with Google",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Dark Glass Legal & Compliance Card
                Surface(
                    color = Color(0xE60D0D11),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLegalClick)
                        .testTag("auth_compliance_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_shield_tick),
                                contentDescription = "Verified Skill Gaming",
                                tint = skyComplianceBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_age_18_badge),
                                contentDescription = "18+ Only",
                                tint = skyComplianceBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Skill Gaming • 18+ Only • DPDP Compliant",
                                fontFamily = InterFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = skyComplianceBlue
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "By continuing, you accept ",
                                fontFamily = InterFont,
                                fontSize = 11.5.sp,
                                color = Color(0xFF9CA3AF)
                            )
                            Text(
                                text = "Terms • Privacy • Fair Play",
                                fontFamily = InterFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = skyComplianceBlue
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Bottom Mode Toggle Pill ("Don't have an account? Register to continue")
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xCC121216))
                        .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(99.dp))
                        .clickable { isRegisterMode = !isRegisterMode }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("auth_toggle_mode_button")
                ) {
                    Text(
                        text = if (isRegisterMode) "Already have an account? Sign in"
                        else "Don't have an account? Register to continue",
                        fontFamily = PlusJakartaSansFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
        }
    }
}

@Composable
private fun AuthFrostedInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIconRes: Int,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fieldShape = remember { ContinuousCornerShape(18.dp) }
    val surfaceTint = Color(0x660B0D14)
    val glassModifier = if (isGlassSupported()) {
        Modifier.liquidGlass(
            shape = fieldShape,
            surfaceTint = surfaceTint
        )
    } else {
        Modifier.velorixKyantLiquidGlass(
            shape = fieldShape,
            blurRadius = 10.dp,
            surfaceTint = Color(0x880B0D14),
            borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.24f)
                )
            ),
            borderWidth = 1.dp
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .then(glassModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = if (trailingContent != null) 8.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(leadingIconRes),
                contentDescription = placeholder,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = InterFont,
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = InterFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    ),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = visualTransformation,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * Full-bleed muted looping background video player using TextureView + MediaPlayer
 * with openRawResourceFd, UI-thread CENTER_CROP scaling, error handling, and clean lifecycle release.
 */
@Composable
private fun AuthLoopingVideoBackground(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mediaPlayerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceHolder = remember { arrayOfNulls<Surface>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = mediaPlayerHolder[0] ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { if (mp.isPlaying) mp.pause() }
                Lifecycle.Event.ON_RESUME -> runCatching { if (!mp.isPlaying) mp.start() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mediaPlayerHolder[0]?.stop()
                mediaPlayerHolder[0]?.release()
                mediaPlayerHolder[0] = null
            }
            runCatching {
                surfaceHolder[0]?.release()
                surfaceHolder[0] = null
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                val textureView = this
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        runCatching {
                            val surface = Surface(st)
                            surfaceHolder[0] = surface
                            val mp = MediaPlayer()
                            val afd = ctx.resources.openRawResourceFd(R.raw.auth_bg_video)
                            if (afd != null) {
                                afd.use {
                                    mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                                }
                            } else {
                                val uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.auth_bg_video}")
                                mp.setDataSource(ctx, uri)
                            }
                            mp.setSurface(surface)
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            mp.setOnErrorListener { _, _, _ -> true }
                            mp.setOnVideoSizeChangedListener { _, videoW, videoH ->
                                textureView.post {
                                    applyCenterCropTransform(textureView, textureView.width, textureView.height, videoW, videoH)
                                }
                            }
                            mp.setOnPreparedListener { player ->
                                textureView.post {
                                    applyCenterCropTransform(textureView, textureView.width, textureView.height, player.videoWidth, player.videoHeight)
                                }
                                runCatching { player.start() }
                            }
                            mp.prepareAsync()
                            mediaPlayerHolder[0] = mp
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                        val mp = mediaPlayerHolder[0] ?: return
                        runCatching {
                            applyCenterCropTransform(textureView, width, height, mp.videoWidth, mp.videoHeight)
                        }
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        runCatching {
                            mediaPlayerHolder[0]?.stop()
                            mediaPlayerHolder[0]?.release()
                            mediaPlayerHolder[0] = null
                        }
                        runCatching {
                            surfaceHolder[0]?.release()
                            surfaceHolder[0] = null
                        }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int
) {
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    }
    textureView.setTransform(matrix)
}
