package com.tournaments.velorix.ui.components

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.performance.DisplayRefreshRates
import com.tournaments.velorix.ui.components.backdrop.backdrops.layerBackdrop
import com.tournaments.velorix.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Exact 1:1 BitChord `SettingsSheet.kt` Appearance & Liquid Glass card
 * (`RoundedCornerShape(24.dp)`, `bg #121215`, `1.dp` white/06% border, green `#22C55E` `BitChordIosSwitch`).
 *
 * Directly drives the shared `velorix_prefs` keys observed live by `MainActivity`:
 * - `reduce_animation`
 * - `reduce_dynamic_blur`
 * - `disable_blend_effects`
 * - `liquid_glass_enabled`
 * - `liquid_glass_performance`
 * - `progressive_blur`
 */
@Composable
fun BitChordAppearanceSettingsCard(
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val isDark = LocalVelorixDarkTheme.current
    val cardBg = if (isDark) Color(0xFF121215) else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE4E7EC)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF8E929B) else Color(0xFF64748B)
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var reduceAnimation by remember { mutableStateOf(prefs.getBoolean("reduce_animation", false)) }
    var reduceDynamicBlur by remember { mutableStateOf(prefs.getBoolean("reduce_dynamic_blur", false)) }
    var disableBlendEffects by remember { mutableStateOf(prefs.getBoolean("disable_blend_effects", false)) }
    var liquidGlassEnabled by remember { mutableStateOf(prefs.getBoolean("liquid_glass_enabled", glassSupported)) }
    var glassPerformance by remember { mutableStateOf(prefs.getBoolean("liquid_glass_performance", false)) }
    var progressiveBlur by remember { mutableStateOf(prefs.getBoolean("progressive_blur", true)) }

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AppearanceSwitchRow(
                icon = Icons.Rounded.MotionPhotosOff,
                title = "Reduce animation",
                subtitle = "Freezes drifting ambient gradients and heavy motion",
                checked = reduceAnimation,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_reduce_animation",
                onCheckedChange = { enabled ->
                    reduceAnimation = enabled
                    prefs.edit().putBoolean("reduce_animation", enabled).apply()
                    onToast(if (enabled) "Reduced animation enabled." else "Full animations restored.")
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

            AppearanceSwitchRow(
                icon = Icons.Rounded.WaterDrop,
                title = "Reduce dynamic blur",
                subtitle = "Swaps frosted glass for solid fills across the app",
                checked = reduceDynamicBlur,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_reduce_dynamic_blur",
                onCheckedChange = { enabled ->
                    reduceDynamicBlur = enabled
                    prefs.edit().putBoolean("reduce_dynamic_blur", enabled).apply()
                    onToast(if (enabled) "Dynamic blur reduced." else "Dynamic blur restored.")
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

            AppearanceSwitchRow(
                icon = Icons.Rounded.Contrast,
                title = "Disable blend effects",
                subtitle = "Shows icons, text and dark menus in plain white instead of tinting them with the artwork",
                checked = disableBlendEffects,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_disable_blend_effects",
                onCheckedChange = { enabled ->
                    disableBlendEffects = enabled
                    prefs.edit().putBoolean("disable_blend_effects", enabled).apply()
                    onToast(if (enabled) "Blend effects disabled." else "Blend effects restored.")
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

            AppearanceSwitchRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Liquid Glass",
                subtitle = "Real refracting glass on the floating nav bar. Android 12+ only; uses more GPU.",
                checked = liquidGlassEnabled && glassSupported,
                enabled = glassSupported,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_liquid_glass",
                onCheckedChange = { enabled ->
                    liquidGlassEnabled = enabled
                    prefs.edit().putBoolean("liquid_glass_enabled", enabled).apply()
                    onToast(if (enabled) "Liquid Glass refraction enabled." else "Liquid Glass disabled.")
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

            AppearanceSwitchRow(
                icon = null,
                title = "Better Performance for Glass",
                subtitle = null,
                checked = glassPerformance,
                enabled = glassSupported && liquidGlassEnabled,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_glass_performance",
                onCheckedChange = { enabled ->
                    glassPerformance = enabled
                    prefs.edit().putBoolean("liquid_glass_performance", enabled).apply()
                    onToast(if (enabled) "Glass performance mode enabled." else "Full lens refraction restored.")
                }
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

            AppearanceSwitchRow(
                icon = null,
                title = "Progressive Blur",
                subtitle = null,
                checked = progressiveBlur,
                enabled = !reduceDynamicBlur,
                textPrimary = textPrimary,
                textMuted = textMuted,
                testTag = "switch_progressive_blur",
                onCheckedChange = { enabled ->
                    progressiveBlur = enabled
                    prefs.edit().putBoolean("progressive_blur", enabled).apply()
                    onToast(if (enabled) "Progressive top blur enabled." else "Progressive top blur disabled.")
                }
            )
        }
    }
}

@Composable
private fun AppearanceSwitchRow(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    checked: Boolean,
    textPrimary: Color,
    textMuted: Color,
    testTag: String,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (subtitle != null) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) textPrimary else textMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) textPrimary else textPrimary.copy(alpha = 0.5f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = textMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        BitChordIosSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            testTag = testTag
        )
    }
}

/**
 * Exact 1:1 BitChord **Settings → Performance** sub-screen:
 * - Circular glass back button (`BitChordGlassBackButton`) + `BitChordTopFadeBlur`
 * - Bold display title `Performance` (`30.sp` ExtraBold)
 * - Grouped card (`RoundedCornerShape(24.dp)`, `bg #121215`, `1.dp` white/07% border, `padding 16.dp`)
 * - Row 1: Speedometer + `High performance mode` + subtitle + `BitChordIosSwitch`
 * - Row 2: Timer + `Refresh rate` + 3-segment pill selector (`60 Hz` | `90 Hz` | `120 Hz`)
 *   wired live to `DisplayRefreshRates.apply(...)`.
 */
@Composable
fun PerformanceSettingsScreen(
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }
    val isDark = LocalVelorixDarkTheme.current
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = if (isDark) Color(0xFF121215) else Color.White
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFE4E7EC)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF71717A) else Color(0xFF64748B)
    val segmentBg = if (isDark) Color(0xFF1E1F24) else Color(0xFFE2E8F0)
    val segmentActiveBg = if (isDark) Color(0xFF52525B) else Color.White
    val segmentInactiveInk = if (isDark) Color(0xFFD4D4D8) else Color(0xFF475569)

    var highPerfMode by remember {
        mutableStateOf(prefs.getBoolean(DisplayRefreshRates.PREF_HIGH_PERFORMANCE_MODE, true))
    }
    var targetHz by remember {
        mutableIntStateOf(prefs.getInt(DisplayRefreshRates.PREF_TARGET_REFRESH_RATE_HZ, 120))
    }
    val rateOptions = DisplayRefreshRates.defaultRateOptions
    val localHazeState = remember { HazeState() }
    val perfBackdrop = rememberLayerBackdrop(
        onDraw = remember(pageBg) {
            {
                drawRect(pageBg)
                drawContent()
            }
        }
    )
    val listState = rememberLazyListState()
    val statusTop = velorixStatusBarTopPadding()

    PredictiveBackContainer(onBack = onBack) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("performance_settings_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(perfBackdrop)
                .hazeSource(state = localHazeState),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 68.dp,
                bottom = 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Text(
                    text = "Performance",
                    color = textPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }

            item {
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Row 1 — High performance mode
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = "High performance mode",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (highPerfMode) {
                                        "$targetHz Hz requested. Android may lower it when needed."
                                    } else {
                                        "Locked to 60 Hz for balanced battery life."
                                    },
                                    color = textMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            BitChordIosSwitch(
                                checked = highPerfMode,
                                testTag = "switch_high_performance_mode",
                                onCheckedChange = { enabled ->
                                    highPerfMode = enabled
                                    prefs.edit()
                                        .putBoolean(DisplayRefreshRates.PREF_HIGH_PERFORMANCE_MODE, enabled)
                                        .apply()
                                    val applied = activity?.let {
                                        DisplayRefreshRates.apply(it, enabled, targetHz)
                                    } ?: if (enabled) targetHz else 60
                                    onToast(
                                        if (enabled) "High performance mode ON ($applied Hz)."
                                        else "Balanced 60 Hz mode enabled."
                                    )
                                }
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        Spacer(Modifier.height(16.dp))

                        // Row 2 — Refresh rate + 3-Segment Pill Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = "Refresh rate",
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(segmentBg)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rateOptions.forEach { hz ->
                                val selected = targetHz == hz
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) segmentActiveBg else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "refresh_segment_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(pillBg)
                                        .then(
                                            if (selected && isDark) {
                                                Modifier.border(
                                                    0.75.dp,
                                                    Color.White.copy(alpha = 0.14f),
                                                    RoundedCornerShape(50)
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            VelorixUtils.performTactileTick(view)
                                            targetHz = hz
                                            prefs.edit()
                                                .putInt(DisplayRefreshRates.PREF_TARGET_REFRESH_RATE_HZ, hz)
                                                .apply()
                                            val applied = activity?.let {
                                                DisplayRefreshRates.apply(it, highPerfMode, hz)
                                            } ?: hz
                                            onToast(
                                                if (highPerfMode) "$applied Hz refresh rate requested."
                                                else "Saved $hz Hz for when High performance mode is ON."
                                            )
                                        }
                                        .testTag("refresh_rate_option_$hz"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$hz Hz",
                                        color = if (selected) textPrimary else segmentInactiveInk,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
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
            backdrop = perfBackdrop,
            hazeState = localHazeState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        BitChordGlassBackButton(
            onClick = onBack,
            backdrop = perfBackdrop,
            testTag = "performance_back_button",
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 8.dp)
        )
    }
    }
}
