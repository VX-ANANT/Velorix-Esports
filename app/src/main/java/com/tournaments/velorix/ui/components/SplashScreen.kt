package com.tournaments.velorix.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.ui.theme.InterFont
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.VelorixTextPrimary
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlinx.coroutines.delay

/**
 * Authentic Velorix Crest rendered directly from the original velorix_logo_image.png asset.
 */
@Composable
fun VelorixCrestImage(
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.velorix_logo_image),
        contentDescription = stringResource(R.string.splash_brand),
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun VelorixSplashScreen(
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(2100L)
        onFinished()
    }

    val infinite = rememberInfiniteTransition(label = "splash_pulse")
    val ringPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val dot1 by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 180), RepeatMode.Reverse),
        label = "dot2"
    )
    val dot3 by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, delayMillis = 360), RepeatMode.Reverse),
        label = "dot3"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("velorix_splash_screen")
    ) {
        // Authentic animated Ether Fabric silk aurora background
        VelorixEtherFabricAmbientBackground(forceDark = true)

        // Subtle vignette so the crest glows sharply in the center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        // Center prism rings + authentic Velorix Crest
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.36f
                    drawCircle(
                        color = VelorixAmethyst.copy(alpha = 0.22f),
                        radius = baseR * 1.36f * ringPulse,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = VelorixCyan.copy(alpha = 0.30f),
                        radius = baseR * 1.16f * (2f - ringPulse),
                        center = c,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .clip(VelorixSquircleShape(0.28f, 36.dp))
                        .background(Color(0xD912101B))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.sweepGradient(listOf(VelorixCyan, VelorixIndigo, VelorixAmethyst, VelorixCyan)),
                            shape = VelorixSquircleShape(0.28f, 36.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    VelorixCrestImage(modifier = Modifier.size(96.dp))
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.splash_brand),
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 5.sp,
                color = VelorixTextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.splash_subtitle),
                fontFamily = InterFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 3.sp,
                color = VelorixTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(76.dp))
        }

        // Bottom loading dots + authentic original Powered by Android PNG
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    dot1 to VelorixCyan,
                    dot2 to VelorixIndigo,
                    dot3 to VelorixAmethyst
                ).forEach { (a, c) ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(a)
                            .clip(CircleShape)
                            .background(c)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Image(
                painter = painterResource(R.drawable.img_powered_by_android),
                contentDescription = stringResource(R.string.splash_android),
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(48.dp)
            )
        }
    }
}
