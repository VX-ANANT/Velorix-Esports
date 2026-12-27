package com.tournaments.velorix.ui.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.os.LocaleListCompat
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.concentricContinuousShape

data class VelorixLanguageOption(
    val tag: String,
    val nativeLabel: String,
    val subLabel: String
)

object AppLanguagePreferences {
    const val PREF_APP_LANGUAGE_TAG = "app_language_tag"

    val options: List<VelorixLanguageOption> = listOf(
        VelorixLanguageOption("", "System Default", "Follows device language"),
        VelorixLanguageOption("en", "English", "Default"),
        VelorixLanguageOption("hi", "हिन्दी", "Hindi"),
        VelorixLanguageOption("hi-Latn", "Hinglish", "Hindi + English (Gamer)"),
        VelorixLanguageOption("ta", "தமிழ்", "Tamil"),
        VelorixLanguageOption("te", "తెలుగు", "Telugu"),
        VelorixLanguageOption("bn", "বাংলা", "Bengali"),
        VelorixLanguageOption("mr", "मराठी", "Marathi")
    )

    fun savedTag(context: Context): String {
        val prefs = context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
        return prefs.getString(PREF_APP_LANGUAGE_TAG, "") ?: ""
    }

    fun labelForTag(tag: String): String {
        return options.firstOrNull { it.tag == tag }?.nativeLabel ?: "System Default"
    }

    fun applyLanguage(context: Context, tag: String) {
        context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_APP_LANGUAGE_TAG, tag)
            .apply()
        val locales = if (tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        runCatching {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}

/**
 * Exact 1:1 BitChord `AppLanguageDialog.kt` replica adapted for VeloRix Tournaments:
 * - Full-screen Dialog with `FLAG_BLUR_BEHIND` (`18.dp` radius on Android 12+) + dark dimmed scrim
 * - `fillMaxWidth(0.90f)` card, `ContinuousCornerShape(28.dp)`, `#111216.copy(0.88f)` Liquid Glass surface,
 *   directional specular rim, inner bevel, and ambient drop shadow
 * - 8 supported languages with native script + English sub-label and instant `AppCompatDelegate` locale sync.
 */
@Composable
fun AppLanguageDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onLanguageApplied: (VelorixLanguageOption) -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val view = LocalView.current
    val isDark = LocalVelorixDarkTheme.current
    val reduceBlur = LocalVelorixReduceDynamicBlur.current
    val disableBlend = LocalVelorixDisableBlendEffects.current

    var selectedTag by remember(visible) { mutableStateOf(AppLanguagePreferences.savedTag(context)) }
    val cardShape = remember { ContinuousCornerShape(28.dp) }
    val rowShape = remember { concentricContinuousShape(outerRadius = 28.dp, padding = 20.dp, borderWidth = 1.dp) }
    val ctaShape = remember { ContinuousCornerShape(percent = 50) }
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF71717A) else Color(0xFF64748B)
    val chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val rowBaseBg = if (isDark) Color(0xFF16181F).copy(alpha = 0.75f) else Color(0xFFF2F2F7)
    val rowBaseBorder = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f)
    val accentEmerald = when {
        disableBlend -> textPrimary
        isDark -> Color(0xFF10B981)
        else -> Color(0xFF059669)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow, reduceBlur) {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reduceBlur) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 70
                    }
                } else {
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(
                        alpha = when {
                            isDark && reduceBlur -> 0.74f
                            isDark -> 0.36f
                            reduceBlur -> 0.40f
                            else -> 0.22f
                        }
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 420.dp)
                    .bitChordGlassSurface(
                        shape = cardShape,
                        surfaceTint = if (isDark) {
                            Color.Black.copy(alpha = if (reduceBlur) 0.96f else 0.91f)
                        } else {
                            Color(0xFFFDFDFF).copy(alpha = if (reduceBlur) 0.98f else 0.95f)
                        },
                        withShadow = true,
                        shadowElevation = if (isDark) 28.dp else 20.dp
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume clicks inside dialog */ }
                    .padding(20.dp)
                    .testTag("app_language_dialog")
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(chipBg)
                            .bitChordSpecularRim(CircleShape, topLeftAlpha = if (isDark) 0.22f else 0.12f, midAlpha = 0.05f, bottomRightAlpha = 0.10f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "App Language",
                            tint = textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Language",
                            color = textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Choose your preferred display language",
                            color = textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(chipBg)
                            .bitChordSpecularRim(CircleShape, topLeftAlpha = if (isDark) 0.20f else 0.12f, midAlpha = 0.05f, bottomRightAlpha = 0.10f)
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                onDismiss()
                            }
                            .testTag("language_dialog_close"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close language picker",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Scrollable Language List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AppLanguagePreferences.options, key = { it.tag.ifBlank { "system" } }) { option ->
                        val isSelected = selectedTag == option.tag
                        val rowBg by animateColorAsState(
                            targetValue = when {
                                isSelected && disableBlend -> chipBg
                                isSelected -> accentEmerald.copy(alpha = if (isDark) 0.14f else 0.10f)
                                else -> rowBaseBg
                            },
                            animationSpec = tween(180),
                            label = "lang_row_bg"
                        )
                        val rowBorder by animateColorAsState(
                            targetValue = when {
                                isSelected && disableBlend -> textPrimary.copy(alpha = 0.35f)
                                isSelected -> accentEmerald.copy(alpha = 0.45f)
                                else -> rowBaseBorder
                            },
                            animationSpec = tween(180),
                            label = "lang_row_border"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(rowShape)
                                .background(rowBg)
                                .border(1.dp, rowBorder, rowShape)
                                .clickable {
                                    VelorixUtils.performTactileTick(view)
                                    selectedTag = option.tag
                                }
                                .padding(horizontal = 14.dp)
                                .testTag("language_option_${option.tag.ifBlank { "system" }}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.nativeLabel,
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = option.subLabel,
                                    color = if (isSelected) textPrimary.copy(alpha = 0.72f) else textMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accentEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Full-width Apply Pill Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(ctaShape)
                        .background(if (isDark) Color.White else Color(0xFF0F172A))
                        .clickable {
                            VelorixUtils.performTactileTick(view)
                            val chosen = AppLanguagePreferences.options.firstOrNull { it.tag == selectedTag }
                                ?: AppLanguagePreferences.options.first()
                            AppLanguagePreferences.applyLanguage(context, chosen.tag)
                            onLanguageApplied(chosen)
                            onDismiss()
                        }
                        .testTag("language_dialog_apply"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Apply",
                        color = if (isDark) Color(0xFF09090B) else Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
