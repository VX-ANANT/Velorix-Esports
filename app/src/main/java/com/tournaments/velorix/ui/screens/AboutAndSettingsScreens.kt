package com.tournaments.velorix.ui.screens

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import com.tournaments.velorix.ui.components.PredictiveBackContainer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import com.tournaments.velorix.ui.components.velorixPressSpringScale
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import com.tournaments.velorix.ui.components.AppLanguageDialog
import com.tournaments.velorix.ui.components.AppLanguagePreferences
import com.tournaments.velorix.ui.components.BitChordAppearanceSettingsCard
import com.tournaments.velorix.ui.components.BitChordGlassBackButton
import com.tournaments.velorix.ui.components.BitChordTopFadeBlur
import com.tournaments.velorix.ui.components.PerformanceSettingsScreen
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.audio.VelorixSfx
import com.tournaments.velorix.audio.VelorixSoundEngine
import com.tournaments.velorix.data.DEFAULT_DISCORD_URL
import com.tournaments.velorix.data.DEFAULT_GITHUB_URL
import com.tournaments.velorix.data.DEFAULT_INSTAGRAM_URL
import com.tournaments.velorix.data.DEFAULT_PATREON_URL
import com.tournaments.velorix.data.DEFAULT_UPI_ID
import com.tournaments.velorix.data.DEFAULT_X_URL
import com.tournaments.velorix.data.SystemAppConfig
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.components.VelorixLiquidSlider
import com.tournaments.velorix.ui.components.VelorixLiquidToggle
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.concentricShape
import com.tournaments.velorix.ui.theme.GffDevanagariFont
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixAmethyst
import com.tournaments.velorix.ui.theme.VelorixCrimson
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixMagenta
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlin.math.roundToInt

/**
 * Shared Appearance & Theme selector used identically in Profile Settings (`00:14`, `01:51`)
 * and App Settings & Info (`01:26`), including System Match toggle + 3 scheme cards with bottom active dot.
 */
@Composable
fun VelorixAppearanceThemeControls(
    themeMode: String,
    onChangeThemeMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalVelorixDarkTheme.current
    val view = LocalView.current
    val isSystem = themeMode.equals("SYSTEM", ignoreCase = true)

    val tileBg = if (isDark) Color(0xFF0A0C10) else Color(0xFFF3F5FA)
    val tileActiveBg = if (isDark) Color(0xFF151923) else Color(0xFFFFFFFF)
    val borderNormal = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFD8DEE9)
    val borderActive = if (isDark) Color.White else Color(0xFF0F172A)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    val tileShape = remember { concentricShape(outerRadius = 22.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 16.dp) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // System Match Toggle Row
        Surface(
            color = tileBg,
            shape = tileShape,
            border = BorderStroke(1.dp, borderNormal),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(textPrimary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = null,
                        tint = textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "System Match",
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSystem) {
                            "Auto-switch on (${if (isDark) "Dark mode" else "Light mode"})"
                        } else {
                            "Manual theme override"
                        },
                        color = textMuted,
                        fontSize = 11.5.sp
                    )
                }
                VelorixLiquidToggle(
                    checked = isSystem,
                    onCheckedChange = { on ->
                        if (on) onChangeThemeMode("SYSTEM")
                        else onChangeThemeMode(if (isDark) "DARK" else "LIGHT")
                    },
                    modifier = Modifier.testTag("switch_system_match")
                )
            }
        }

        Text(
            text = "SELECT COLOR SCHEME",
            color = textMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        val schemes = listOf(
            Triple("LIGHT", "Light", Icons.Default.LightMode),
            Triple("DARK", "Dark", Icons.Default.DarkMode),
            Triple("SYSTEM", "System", Icons.Default.PhoneAndroid)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            schemes.forEach { (key, label, icon) ->
                val selected = themeMode.equals(key, ignoreCase = true)
                Surface(
                    color = if (selected) tileActiveBg else tileBg,
                    shape = tileShape,
                    border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) borderActive else borderNormal),
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            onChangeThemeMode(key)
                        }
                        .testTag("theme_mode_${key.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) textPrimary else textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = label,
                            color = if (selected) textPrimary else textMuted,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (selected) borderActive else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

private data class LegalPolicyRowSpec(
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val accent: Color,
    val legalTabIndex: Int
)

private val VELORIX_LEGAL_ROWS = listOf(
    LegalPolicyRowSpec(
        "Terms of Service",
        "Platform Rules, Conduct & Participation Rules",
        R.drawable.ic_legal_gavel,
        VelorixCyan,
        1
    ),
    LegalPolicyRowSpec(
        "Data Sovereignty & Privacy",
        "India DPDP Act 2023 & Zero-Telemetry Safeguards",
        R.drawable.ic_untitledui_shield_tick,
        VelorixEmerald,
        0
    ),
    LegalPolicyRowSpec(
        "Sentinel Anti-Cheat Protocol",
        "Mobile-Only Fair Play & Zero-Emulator Policy",
        R.drawable.ic_fair_play_swords,
        VelorixCrimson,
        2
    ),
    LegalPolicyRowSpec(
        "Escrow & Payout Arbitration",
        "Wallet Security, UPI Verification & Refund Policy",
        R.drawable.ic_refund_receipt,
        VelorixGold,
        3
    ),
    LegalPolicyRowSpec(
        "Operative Welfare & 18+ Safeguards",
        "Voluntary 24h Cooling-Off & Restricted States",
        R.drawable.ic_age_18_badge,
        VelorixAmethyst,
        1
    ),
    LegalPolicyRowSpec(
        "Statutory Jurisprudence & 2025 Act",
        "PROG Act 2025 Skill-Gaming Legal Framework",
        R.drawable.ic_untitledui_shield,
        VelorixRoyalBlueBright,
        1
    ),
    LegalPolicyRowSpec(
        "Proprietary License & EULA",
        "All Rights Reserved & Official APK End-User Terms",
        R.drawable.ic_legal_gavel,
        VelorixGold,
        4
    ),
    LegalPolicyRowSpec(
        "Open-Source Notices",
        "Apache 2.0 & MIT Attributions for Bundled Libraries",
        R.drawable.ic_untitledui_shield_tick,
        VelorixEmerald,
        5
    )
)

private data class EcosystemGuideCardSpec(
    val badge: String,
    val statusBadge: String,
    val title: String,
    val description: String,
    val ctaLabel: String,
    val ctaColor: Color,
    val bgColors: List<Color>,
    val borderColor: Color
)

private val VELORIX_ECOSYSTEM_GUIDES = listOf(
    EcosystemGuideCardSpec(
        badge = "GUIDE-01 • INTERACTIVE VIDEO • THEME ENGINE",
        statusBadge = "LIVE CONTROLS",
        title = "Live Card & Accent Customization",
        description = "Personalize your VeloRix AMOLED theme, optical Liquid Glass dock, and tactile sound effects.",
        ctaLabel = "Theme Support",
        ctaColor = Color(0xFF22C55E),
        bgColors = listOf(Color(0xFF06291A), Color(0xFF0A1412)),
        borderColor = Color(0xFF22C55E).copy(alpha = 0.42f)
    ),
    EcosystemGuideCardSpec(
        badge = "GUIDE-02 • ROOM CREDENTIALS • AUTO PAYOUT",
        statusBadge = "T-15 LIVE",
        title = "Match Rooms & Instant Payouts",
        description = "Receive T-15 Room ID drops directly on your Match Pass and withdraw winnings seamlessly via UPI.",
        ctaLabel = "Payout Support",
        ctaColor = Color(0xFF38BDF8),
        bgColors = listOf(Color(0xFF09233D), Color(0xFF0A101A)),
        borderColor = Color(0xFF38BDF8).copy(alpha = 0.42f)
    ),
    EcosystemGuideCardSpec(
        badge = "GUIDE-03 • SCORING ENGINE • BRACKETS",
        statusBadge = "PRO TIER",
        title = "Dynamic Brackets & Scoring",
        description = "Automated slot matrices, tied-rank prize splits, and Gemini Vision scoreboard verification.",
        ctaLabel = "Rules Support",
        ctaColor = Color(0xFF3B82F6),
        bgColors = listOf(Color(0xFF17184A), Color(0xFF0B0E1D)),
        borderColor = Color(0xFF6366F1).copy(alpha = 0.42f)
    )
)

@Composable
private fun EcosystemShowcaseCard(
    spec: EcosystemGuideCardSpec,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardContainer = remember { ConcentricContainer(outerRadius = 20.dp, borderWidth = 1.dp) }
    val cardShape = RoundedCornerShape(cardContainer.outerRadius)
    val playIconShape = remember(cardContainer) { cardContainer.shape(padding = 16.dp, desiredRadius = 13.dp) }
    Surface(
        color = Color.Transparent,
        shape = cardShape,
        border = BorderStroke(cardContainer.borderWidth, spec.borderColor),
        modifier = modifier
            .clip(cardShape)
            .background(Brush.verticalGradient(spec.bgColors))
            .clickable(onClick = onAction)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spec.badge,
                    color = spec.ctaColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "• ${spec.statusBadge}",
                    color = spec.ctaColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(playIconShape)
                    .background(spec.ctaColor.copy(alpha = 0.18f))
                    .border(1.dp, spec.ctaColor.copy(alpha = 0.4f), playIconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }

            Text(
                text = spec.title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = spec.description,
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View Guide & Contact",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    color = spec.ctaColor,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = spec.ctaLabel,
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen `About` Page (exact 1:1 match to 01:12 - 01:22 & 02:32).
 */
@Composable
fun AboutVelorixScreen(
    onBack: () -> Unit,
    onOpenLegalTab: (Int) -> Unit,
    onOpenSupport: () -> Unit,
    onToast: (String) -> Unit,
    systemConfig: SystemAppConfig = SystemAppConfig()
) {
    val context = LocalContext.current
    val activeUpiId = systemConfig.upiId.ifBlank { DEFAULT_UPI_ID }
    val activeGithubUrl = systemConfig.githubUrl.ifBlank { DEFAULT_GITHUB_URL }
    val activeInstagramUrl = systemConfig.instagramUrl.ifBlank { DEFAULT_INSTAGRAM_URL }
    val activeXUrl = systemConfig.xUrl.ifBlank { DEFAULT_X_URL }
    val activePatreonUrl = systemConfig.patreonUrl.ifBlank { DEFAULT_PATREON_URL }
    val activeDiscordUrl = systemConfig.discordUrl.ifBlank { DEFAULT_DISCORD_URL }

    // Video 02:32 confirms About screen uses sleek obsidian dark chrome for maximum brand clarity
    val pageBg = Color(0xFF000000)
    val cardBg = Color(0xFF0D0F14)
    val cardBorder = Color.White.copy(alpha = 0.08f)

    val aboutMetrics = rememberVelorixDisplayMetrics()
    val aboutStatusBarTop = velorixStatusBarTopPadding()

    PredictiveBackContainer(onBack = onBack) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("about_velorix_screen"),
        contentPadding = PaddingValues(
            start = aboutMetrics.gutter,
            end = aboutMetrics.gutter,
            top = aboutStatusBarTop + 8.dp,
            bottom = 152.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top App Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text("About", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Centered Hero Brand Crest
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                        .border(1.2.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.velorix_logo_image),
                        contentDescription = "VeloRix Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "VELORIX",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Esports Championship Platform by VX-Anant",
                    color = VelorixTextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(0xFF141821),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = "v1.0.0-dev",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = GffDevanagariFont,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = VelorixGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, VelorixGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clickable { onOpenLegalTab(4) }
                            .testTag("about_proprietary_badge")
                    ) {
                        Text(
                            text = "PROPRIETARY",
                            color = VelorixGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "© 2026 Anant Singh (VX-Anant / VeloRix Esports) • All Rights Reserved",
                    color = VelorixTextSecondary.copy(alpha = 0.85f),
                    fontSize = 10.5.sp
                )
            }
        }

        // AUTHOR & CREATOR
        item {
            SectionHeaderLabel("AUTHOR & CREATOR")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.developer_pfp),
                            contentDescription = "Anant Singh",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Anant Singh", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = VelorixRoyalBlue.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "Creator",
                                        color = Color(0xFF93C5FD),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("Lead Architect & Kotlin Compose Engineer", color = VelorixTextSecondary, fontSize = 11.5.sp)
                        }
                    }
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutIconRow(R.drawable.ic_github, Color.White, "GitHub Repository", activeGithubUrl.removePrefix("https://github.com/")) {
                        openProfileExternalUrl(context, activeGithubUrl, onToast)
                    }
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutIconRow(R.drawable.ic_instagram, VelorixMagenta, "Instagram", "@anant_sgh") {
                        openProfileExternalUrl(context, activeInstagramUrl, onToast)
                    }
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutIconRow(R.drawable.ic_x_twitter, Color.White, "X (Twitter)", "@Anant__sgh") {
                        openProfileExternalUrl(context, activeXUrl, onToast)
                    }
                }
            }
        }

        // LEGAL & COMPLIANCE
        item {
            SectionHeaderLabel("LEGAL & COMPLIANCE")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    VELORIX_LEGAL_ROWS.forEachIndexed { idx, row ->
                        if (idx > 0) HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                        AboutIconRow(row.iconRes, row.accent, row.title, row.subtitle) {
                            onOpenLegalTab(row.legalTabIndex)
                        }
                    }
                }
            }
        }

        // SUPPORT & DONATE
        item {
            SectionHeaderLabel("SUPPORT & DONATE")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    AboutIconRow(R.drawable.ic_patreon, VelorixCrimson, "Patreon", activePatreonUrl.removePrefix("https://")) {
                        openProfileExternalUrl(context, activePatreonUrl, onToast)
                    }
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutIconRow(R.drawable.ic_upi_logo, VelorixEmerald, "UPI Direct", activeUpiId) {
                        VelorixUtils.copyToClipboard(context, "VeloRix UPI", activeUpiId)
                        onToast("UPI ID $activeUpiId copied!")
                    }
                }
            }
        }

        // COMMUNITY
        item {
            SectionHeaderLabel("COMMUNITY")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                AboutIconRow(R.drawable.ic_discord, Color(0xFF818CF8), "Discord Community", activeDiscordUrl.removePrefix("https://")) {
                    openProfileExternalUrl(context, activeDiscordUrl, onToast)
                }
            }
        }

        // ATTRIBUTIONS & SPECIAL THANKS
        item {
            SectionHeaderLabel("ATTRIBUTIONS & SPECIAL THANKS")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    AboutVectorRow(Icons.Default.AutoAwesome, VelorixCyan, "GFF Devanagari Typography", "Brand Display System & Clean Modern Typefaces")
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutVectorRow(Icons.Default.Layers, VelorixAmethyst, "Liquid Glass Navigation Dock", "Chris Banes Haze GPU Backdrop & Motion Engine")
                    HorizontalDivider(color = cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                    AboutVectorRow(
                        icon = Icons.Default.Code,
                        accent = VelorixEmerald,
                        title = "Open-Source Licenses & Notices",
                        subtitle = "Jetpack Compose, Material 3, Haze, Coil, ZXing & Firebase",
                        onClick = { onOpenLegalTab(5) }
                    )
                }
            }
        }

        // PLATFORM ECOSYSTEM & DIRECT CONTACT
        item {
            SectionHeaderLabel("PLATFORM ECOSYSTEM & DIRECT CONTACT")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VELORIX_ECOSYSTEM_GUIDES.forEach { guide ->
                    EcosystemShowcaseCard(
                        spec = guide,
                        onAction = onOpenSupport,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
    }
}

/**
 * Full-Screen `App Settings & Info` Page (exact 1:1 match to 01:24 - 01:40).
 */
@Composable
fun AppSettingsAndInfoScreen(
    themeMode: String,
    isCreator: Boolean,
    onBack: () -> Unit,
    onChangeThemeMode: (String) -> Unit,
    onOpenDeveloperModal: () -> Unit,
    onOpenLiquidGlassModal: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenMyTickets: () -> Unit,
    onOpenDiagnosticsTester: () -> Unit,
    onOpenLegalTab: (Int) -> Unit,
    onToast: (String) -> Unit,
    systemConfig: SystemAppConfig = SystemAppConfig()
) {
    val context = LocalContext.current
    val activeUpiId = systemConfig.upiId.ifBlank { DEFAULT_UPI_ID }
    val activeGithubUrl = systemConfig.githubUrl.ifBlank { DEFAULT_GITHUB_URL }
    val activePatreonUrl = systemConfig.patreonUrl.ifBlank { DEFAULT_PATREON_URL }
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }

    var sfxEnabled by remember { mutableStateOf(VelorixSoundEngine.isEnabled(context)) }
    var sfxGain by remember { mutableFloatStateOf(VelorixSoundEngine.getGain(context)) }
    var hapticsEnabled by remember { mutableStateOf(VelorixSoundEngine.isHapticsEnabled(context)) }
    var showVisualGuideHome by remember { mutableStateOf(prefs.getBoolean("show_visual_guide_home", false)) }
    var showPerformancePage by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var activeLanguageTag by remember { mutableStateOf(AppLanguagePreferences.savedTag(context)) }
    val settingsHazeState = remember { HazeState() }

    if (showPerformancePage) {
        PerformanceSettingsScreen(
            onBack = { showPerformancePage = false },
            onToast = onToast
        )
        return
    }

    val isDark = LocalVelorixDarkTheme.current
    val pageBg = MaterialTheme.colorScheme.background
    val settingsBackdrop = rememberLayerBackdrop(
        onDraw = remember(pageBg) {
            {
                drawRect(pageBg)
                drawContent()
            }
        }
    )
    val cardBg = if (isDark) Color(0xFF0E1015) else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE4E7EC)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    val settingsMetrics = rememberVelorixDisplayMetrics()
    val settingsStatusBarTop = velorixStatusBarTopPadding()
    val settingsCardContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.dp) }
    val innerTileRadius = remember(settingsCardContainer) { settingsCardContainer.radius(padding = 16.dp, desiredRadius = 16.dp) }
    val innerTileShape = RoundedCornerShape(innerTileRadius)
    val innerTileNestedContainer = remember(innerTileRadius) { ConcentricContainer(outerRadius = innerTileRadius, borderWidth = 1.dp) }
    val innerLiquidIconShape = remember(innerTileNestedContainer) { innerTileNestedContainer.shape(padding = 13.dp, desiredRadius = 11.dp) }
    val innerLiquidBadgeShape = remember(innerTileNestedContainer) { innerTileNestedContainer.shape(padding = 13.dp, desiredRadius = 6.dp) }
    val innerClearBtnShape = remember(settingsCardContainer) { settingsCardContainer.shape(padding = 16.dp, desiredRadius = 14.dp) }
    val innerLegalRowRadius = remember(settingsCardContainer) { settingsCardContainer.radius(padding = 12.dp, desiredRadius = 14.dp) }
    val innerLegalRowShape = RoundedCornerShape(innerLegalRowRadius)
    val innerLegalIconShape = remember(innerLegalRowRadius) {
        ConcentricContainer(outerRadius = innerLegalRowRadius, borderWidth = 1.dp).shape(padding = 12.dp, desiredRadius = 10.dp)
    }

    PredictiveBackContainer(onBack = onBack) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(settingsBackdrop)
                .hazeSource(state = settingsHazeState)
                .testTag("app_settings_info_screen"),
            contentPadding = PaddingValues(
                start = settingsMetrics.gutter,
                end = settingsMetrics.gutter,
                top = settingsStatusBarTop + 64.dp,
                bottom = 152.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Header Title (sits cleanly beneath floating circular glass back button)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "App Settings & Info",
                        color = textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onOpenDeveloperModal, modifier = Modifier.testTag("settings_info_button")) {
                        Icon(Icons.Default.Info, contentDescription = "Developer Info", tint = textPrimary)
                    }
                }
            }

        // ABOUT THE DEVELOPER
        item {
            SectionHeaderLabel("ABOUT THE DEVELOPER")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(VelorixRoyalBlue, VelorixAmethyst)))
                                .border(1.2.dp, VelorixCyan.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("VX-ANANT", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Surface(
                                    color = VelorixEmerald.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "CREATOR",
                                        color = VelorixEmerald,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("Lead Architect & Core Kotlin Compose Engineer", color = textMuted, fontSize = 11.5.sp)
                        }
                    }

                    Text(
                        text = "Engineered for pure AMOLED minimalism, live Firestore escrow, optical Haze glass, and low-latency Indian competitive esports.",
                        color = textMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    SettingsOutlineLinkCard(
                        iconRes = R.drawable.ic_github,
                        iconTint = textPrimary,
                        title = "GitHub Repository",
                        subtitle = activeGithubUrl.removePrefix("https://github.com/"),
                        borderColor = cardBorder,
                        containerColor = if (isDark) Color(0xFF13161E) else Color(0xFFF8FAFC),
                        onClick = { openProfileExternalUrl(context, activeGithubUrl, onToast) }
                    )

                    SettingsOutlineLinkCard(
                        iconRes = R.drawable.ic_patreon,
                        iconTint = VelorixCrimson,
                        title = "Support on Patreon",
                        subtitle = activePatreonUrl.removePrefix("https://"),
                        borderColor = VelorixCrimson.copy(alpha = 0.35f),
                        containerColor = if (isDark) Color(0xFF1A0E12) else Color(0xFFFFF5F6),
                        onClick = { openProfileExternalUrl(context, activePatreonUrl, onToast) }
                    )

                    Surface(
                        color = if (isDark) Color(0xFF13161E) else Color(0xFFF8FAFC),
                        shape = innerTileShape,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                VelorixUtils.copyToClipboard(context, "VeloRix UPI", activeUpiId)
                                onToast("UPI ID $activeUpiId copied!")
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_upi_logo),
                                contentDescription = "Direct UPI Support",
                                tint = VelorixEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Direct UPI Support", color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(activeUpiId, color = textMuted, fontSize = 11.5.sp, fontFamily = GffDevanagariFont)
                            }
                            IconButton(
                                onClick = {
                                    VelorixUtils.copyToClipboard(context, "VeloRix UPI", activeUpiId)
                                    onToast("UPI ID copied!")
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI", tint = textMuted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    val uri = VelorixUtils.buildUniversalSafeUpiUri(activeUpiId, "VeloRix Support")
                                    VelorixUtils.launchUpiApp(context, uri)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open UPI", tint = VelorixCyan, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // APPEARANCE & DISPLAY
        item {
            SectionHeaderLabel("APPEARANCE & DISPLAY")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VelorixAppearanceThemeControls(
                        themeMode = themeMode,
                        onChangeThemeMode = onChangeThemeMode
                    )

                    Surface(
                        color = if (isDark) Color(0xFF14111D) else Color(0xFFFDF2F8),
                        shape = innerTileShape,
                        border = BorderStroke(1.dp, VelorixMagenta.copy(alpha = 0.34f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLiquidGlassModal)
                            .testTag("open_liquid_glass_settings")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(innerLiquidIconShape)
                                    .background(Brush.linearGradient(listOf(VelorixMagenta.copy(alpha = 0.35f), VelorixAmethyst.copy(alpha = 0.25f)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Liquid Glass (Beta)", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Surface(color = VelorixMagenta.copy(alpha = 0.2f), shape = innerLiquidBadgeShape) {
                                        Text(
                                            text = "NEW",
                                            color = VelorixMagenta,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text("Configure Haze optical blur, vibrancy & floating dock", color = textMuted, fontSize = 11.5.sp)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                        }
                    }

                    // Exact 1:1 BitChord Appearance & Liquid Glass Switch Card (6 toggles)
                    BitChordAppearanceSettingsCard(onToast = onToast)

                    // Performance & Refresh Rate Sub-Screen Entry Row
                    Surface(
                        color = if (isDark) Color(0xFF121215) else Color.White,
                        shape = innerTileShape,
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE4E7EC)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPerformancePage = true }
                            .testTag("open_performance_settings")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Performance", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("High performance mode & 60 / 90 / 120 Hz refresh rate", color = textMuted, fontSize = 12.sp)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                        }
                    }

                    // Settings -> Language (opens 1:1 BitChord AppLanguageDialog)
                    Surface(
                        color = if (isDark) Color(0xFF121215) else Color.White,
                        shape = innerTileShape,
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE4E7EC)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLanguageDialog = true }
                            .testTag("open_language_settings")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Language", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(AppLanguagePreferences.labelForTag(activeLanguageTag), color = textMuted, fontSize = 12.sp)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted)
                        }
                    }
                }
            }
        }

        // SOUND EFFECTS & TACTILE HAPTICS
        item {
            SectionHeaderLabel("SOUND EFFECTS & TACTILE HAPTICS")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(textPrimary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = textPrimary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sound Effects (Media Audio)", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Studio WAV cues for joins, drops & dock taps", color = textMuted, fontSize = 11.5.sp)
                        }
                        VelorixLiquidToggle(
                            checked = sfxEnabled,
                            onCheckedChange = {
                                sfxEnabled = it
                                prefs.edit().putBoolean("sfx_enabled", it).apply()
                                if (it) VelorixSoundEngine.play(context, VelorixSfx.COPY_SNAP)
                            },
                            modifier = Modifier.testTag("settings_sfx_toggle")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "SFX Gain ${(sfxGain * 100).roundToInt()}%",
                            color = textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(96.dp)
                        )
                        VelorixLiquidSlider(
                            value = sfxGain,
                            onValueChange = {
                                sfxGain = it
                                VelorixSoundEngine.setGain(context, it)
                            },
                            accentColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(textPrimary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, tint = textPrimary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibration & Sensory Haptics", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Crisp tactile tick on switches & action taps", color = textMuted, fontSize = 11.5.sp)
                        }
                        VelorixLiquidToggle(
                            checked = hapticsEnabled,
                            onCheckedChange = {
                                hapticsEnabled = it
                                VelorixSoundEngine.setHapticsEnabled(context, it)
                            },
                            modifier = Modifier.testTag("settings_haptics_toggle")
                        )
                    }
                }
            }
        }

        // NOTIFICATIONS & HOURLY INVITES
        item {
            var hourlyInvitesOn by remember {
                mutableStateOf(com.tournaments.velorix.fcm.VelorixFcmManager.isHourlyInvitesEnabled(context))
            }
            var roomAlertsOn by remember {
                mutableStateOf(com.tournaments.velorix.fcm.VelorixFcmManager.isRoomAlertsEnabled(context))
            }
            SectionHeaderLabel("PUSH NOTIFICATIONS & INVITES")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hourly Play Invites", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Interactive reminders every hour highlighting open prize lobbies", color = textMuted, fontSize = 11.5.sp)
                        }
                        VelorixLiquidToggle(
                            checked = hourlyInvitesOn,
                            onCheckedChange = {
                                hourlyInvitesOn = it
                                com.tournaments.velorix.fcm.VelorixFcmManager.setHourlyInvitesEnabled(context, it)
                            },
                            modifier = Modifier.testTag("settings_hourly_invites_toggle")
                        )
                    }

                    HorizontalDivider(color = cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Room ID & Winner Alerts", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Instant Room ID/Pass (joined & paid only) + Victory Card alerts", color = textMuted, fontSize = 11.5.sp)
                        }
                        VelorixLiquidToggle(
                            checked = roomAlertsOn,
                            onCheckedChange = {
                                roomAlertsOn = it
                                com.tournaments.velorix.fcm.VelorixFcmManager.setRoomAlertsEnabled(context, it)
                            },
                            modifier = Modifier.testTag("settings_room_alerts_toggle")
                        )
                    }
                }
            }
        }

        // SPECIFICATIONS & DIAGNOSTICS
        item {
            SectionHeaderLabel("SPECIFICATIONS & DIAGNOSTICS")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val specs = listOf(
                        "App Version" to "V1-0.0-Dev (Build 42)",
                        "System Runtime" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        "UI Framework" to "Jetpack Compose Material 3",
                        "Language Engine" to "Kotlin 2.1.20",
                        "Cloud Backend" to "Firebase Firestore Named DB",
                        "AI Sentinel Engine" to "Gemini 2.5 Flash (Live)",
                        "License" to "Proprietary (All Rights Reserved)"
                    )
                    specs.forEachIndexed { idx, (k, v) ->
                        if (idx > 0) HorizontalDivider(color = cardBorder)
                        val isLicenseRow = k == "License"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isLicenseRow) {
                                        Modifier
                                            .clickable { onOpenLegalTab(4) }
                                            .padding(vertical = 4.dp)
                                            .testTag("settings_license_row")
                                    } else {
                                        Modifier
                                    }
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(k, color = textMuted, fontSize = 12.5.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = v,
                                    color = if (isLicenseRow) VelorixGold else textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (isLicenseRow) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "View License and EULA",
                                        tint = VelorixGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            val freedKb = VelorixUtils.clearAppCacheKb(context)
                            onToast("Cleared $freedKb KB temporary cache.")
                        },
                        border = BorderStroke(1.dp, cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = textPrimary),
                        shape = innerClearBtnShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("clear_cache_button")
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear Temporary Cache", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // SUPPORT & ARENA CONTROLS
        item {
            SectionHeaderLabel("SUPPORT & ARENA CONTROLS")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionTile(
                        icon = Icons.Default.HeadsetMic,
                        accent = VelorixRoyalBlueBright,
                        title = "24/7 Gemini AI Support",
                        subtitle = "Instant answers for rooms, UPI & rules",
                        onClick = onOpenSupport
                    )
                    SettingsActionTile(
                        icon = Icons.Default.Smartphone,
                        accent = VelorixCyan,
                        title = "My Support & Appeal Tickets",
                        subtitle = "Track live resolution status & replies",
                        onClick = onOpenMyTickets
                    )
                    if (isCreator) {
                        SettingsActionTile(
                            icon = Icons.Default.Tune,
                            accent = VelorixGold,
                            title = "System Situation & Audio Tester",
                            subtitle = "Local preview overlays & studio WAV deck",
                            onClick = onOpenDiagnosticsTester
                        )
                    }
                }
            }
        }

        // VISUAL GUIDE, VIDEO & DIRECT CONTACT
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderLabel("VISUAL GUIDE, VIDEO & DIRECT CONTACT")
                Text(
                    text = "Open Full Guide",
                    color = VelorixCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onOpenSupport)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Visual Guide on Home Screen", color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                VelorixLiquidToggle(
                    checked = showVisualGuideHome,
                    onCheckedChange = {
                        showVisualGuideHome = it
                        prefs.edit().putBoolean("show_visual_guide_home", it).apply()
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VELORIX_ECOSYSTEM_GUIDES.forEach { guide ->
                    EcosystemShowcaseCard(
                        spec = guide,
                        onAction = onOpenSupport,
                        modifier = Modifier.width(305.dp)
                    )
                }
            }
        }

        // LEGAL, COMPLIANCE & POLICIES
        item {
            SectionHeaderLabel("LEGAL, COMPLIANCE & POLICIES")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VELORIX_LEGAL_ROWS.forEach { row ->
                        Surface(
                            color = if (isDark) Color(0xFF13161E) else Color(0xFFF8FAFC),
                            shape = innerLegalRowShape,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLegalTab(row.legalTabIndex) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(innerLegalIconShape)
                                        .background(row.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(row.iconRes),
                                        contentDescription = row.title,
                                        tint = row.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.title, color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(row.subtitle, color = textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        }

        // REAL Progressive Top Blur + Floating Circular Glass Back Button
        BitChordTopFadeBlur(
            chromeHeight = 80.dp,
            scrimColor = pageBg,
            backdrop = settingsBackdrop,
            hazeState = settingsHazeState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        BitChordGlassBackButton(
            onClick = onBack,
            backdrop = settingsBackdrop,
            testTag = "settings_back_button",
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 8.dp)
        )

        AppLanguageDialog(
            visible = showLanguageDialog,
            onDismiss = { showLanguageDialog = false },
            onLanguageApplied = { chosen ->
                activeLanguageTag = chosen.tag
                onToast("Language Updated • ${chosen.nativeLabel}")
            }
        )
    }
    }
}

@Composable
private fun SectionHeaderLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
}

@Composable
private fun AboutIconRow(
    iconRes: Int,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(concentricShape(outerRadius = 20.dp, padding = 14.dp, borderWidth = 1.dp, desiredRadius = 10.dp))
                .background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = VelorixTextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VelorixTextSecondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AboutVectorRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    val rowPressSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .velorixPressSpringScale(rowPressSource, pressedScale = 0.982f)
                        .clickable(interactionSource = rowPressSource, indication = LocalIndication.current, onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(concentricShape(outerRadius = 20.dp, padding = 14.dp, borderWidth = 1.dp, desiredRadius = 10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = VelorixTextSecondary, fontSize = 11.5.sp)
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = VelorixTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsOutlineLinkCard(
    iconRes: Int,
    iconTint: Color,
    title: String,
    subtitle: String,
    borderColor: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val cardPressSource = remember { MutableInteractionSource() }
    Surface(
        color = containerColor,
        shape = concentricShape(outerRadius = 22.dp, padding = 16.dp, borderWidth = 1.dp, desiredRadius = 16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .velorixPressSpringScale(cardPressSource, pressedScale = 0.978f)
            .clickable(interactionSource = cardPressSource, indication = LocalIndication.current, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painterResource(iconRes), contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingsActionTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val tilePressSource = remember { MutableInteractionSource() }
    Surface(
        color = if (isDark) Color(0xFF13161E) else Color(0xFFF8FAFC),
        shape = concentricShape(outerRadius = 22.dp, padding = 14.dp, borderWidth = 1.dp, desiredRadius = 16.dp),
        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE4E7EC)),
        modifier = Modifier
            .fillMaxWidth()
            .velorixPressSpringScale(tilePressSource, pressedScale = 0.976f)
            .clickable(interactionSource = tilePressSource, indication = LocalIndication.current, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
