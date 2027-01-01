package com.tournaments.velorix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.ALLOWED_INDIAN_STATES
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.ui.components.VelorixBeamCard
import com.tournaments.velorix.ui.components.VelorixBeamColorVariant
import com.tournaments.velorix.ui.components.VelorixCrestImage
import com.tournaments.velorix.ui.components.VelorixEtherFabricAmbientBackground
import com.tournaments.velorix.ui.components.VelorixSquircleShape
import com.tournaments.velorix.ui.theme.ConcentricContainer
import com.tournaments.velorix.ui.theme.OrbitronFont
import com.tournaments.velorix.ui.theme.PlusJakartaSansFont
import com.tournaments.velorix.ui.theme.VelorixCyan
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixGold
import com.tournaments.velorix.ui.theme.VelorixIndigo
import com.tournaments.velorix.ui.theme.VelorixKyantGreen

@Composable
fun OnboardingScreen(
    profile: UserProfile?,
    themeMode: String,
    isBusy: Boolean,
    onChangeThemeMode: (String) -> Unit,
    onOpenLegal: () -> Unit,
    onComplete: (username: String, ign: String, gameUid: String, state: String) -> Unit,
    onSkip: () -> Unit
) {
    var ign by remember(profile?.inGameName) {
        mutableStateOf(profile?.inGameName?.ifBlank { profile.username } ?: "")
    }
    var gameUid by remember(profile?.freeFireId) { mutableStateOf(profile?.freeFireId ?: "") }
    var state by remember(profile?.state) {
        mutableStateOf(profile?.state?.ifBlank { "Maharashtra" } ?: "Maharashtra")
    }
    var ageAndTermsChecked by remember { mutableStateOf(true) }

    val themeOptions = listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        VelorixEtherFabricAmbientBackground()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(VelorixSquircleShape())
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        VelorixCrestImage(modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Welcome to Velorix",
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "1-Step Championship Setup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = "Skip",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Welcome Token Gift Strip (clean monochrome HIG)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_untitledui_trophy),
                        contentDescription = "Welcome Bonus",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "+10 Welcome Combat Tokens unlocked on completion",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val onboardingCardContainer = remember { ConcentricContainer(outerRadius = 22.dp, borderWidth = 1.5.dp) }
            val themeTrackRadius = remember(onboardingCardContainer) { onboardingCardContainer.radius(padding = 18.dp, desiredRadius = 12.dp) }
            val themeTrackShape = RoundedCornerShape(themeTrackRadius)
            val themeSegmentShape = remember(themeTrackRadius) {
                ConcentricContainer(outerRadius = themeTrackRadius, borderWidth = 0.dp).shape(padding = 4.dp, desiredRadius = 9.dp)
            }
            val stateChipShape = remember(onboardingCardContainer) { onboardingCardContainer.shape(padding = 18.dp, desiredRadius = 10.dp) }

            VelorixBeamCard(
                colorVariant = VelorixBeamColorVariant.COLORFUL,
                cornerRadius = onboardingCardContainer.outerRadius,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ESPORTS CALLSIGN",
                        fontFamily = OrbitronFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = ign,
                        onValueChange = { ign = it.take(40) },
                        label = { Text("Gamertag / In-Game Name (IGN)") },
                        placeholder = { Text("e.g. VELORIX_ACE") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_ign_input")
                    )

                    OutlinedTextField(
                        value = gameUid,
                        onValueChange = { gameUid = it.take(32) },
                        label = { Text("Free Fire / BGMI UID (Optional)") },
                        placeholder = { Text("e.g. 2489105721") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_uid_input")
                    )

                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(themeTrackShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        themeOptions.forEach { (key, label) ->
                            val selected = themeMode.equals(key, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(themeSegmentShape)
                                    .background(if (selected) VelorixIndigo else Color.Transparent)
                                    .clickable { onChangeThemeMode(key) }
                                    .padding(vertical = 8.dp)
                                    .testTag("onboarding_theme_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = "STATE OF RESIDENCE (PROG ACT 2025)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALLOWED_INDIAN_STATES.take(12).forEach { st ->
                            val selected = state.equals(st, ignoreCase = true)
                            Surface(
                                color = if (selected) VelorixIndigo else MaterialTheme.colorScheme.surfaceVariant,
                                shape = stateChipShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) VelorixIndigo else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.clickable { state = st }
                            ) {
                                Text(
                                    text = st,
                                    fontSize = 11.sp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ageAndTermsChecked,
                            onCheckedChange = { ageAndTermsChecked = it },
                            colors = CheckboxDefaults.colors(checkedColor = VelorixKyantGreen),
                            modifier = Modifier.testTag("onboarding_consent_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "I confirm I am 18+ and accept Fair Play, Privacy (DPDP 2023) & Terms.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Read Legal & Fair Play Policies",
                                style = MaterialTheme.typography.labelSmall,
                                color = VelorixCyan,
                                modifier = Modifier
                                    .clickable { onOpenLegal() }
                                    .padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val finalIgn = ign.trim().ifBlank { profile?.username ?: "Player" }
                    onComplete(finalIgn, finalIgn, gameUid.trim(), state)
                },
                enabled = !isBusy && ageAndTermsChecked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelorixIndigo,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_complete_button")
            ) {
                if (isBusy) {
                    com.tournaments.velorix.ui.components.VelorixThinkingOrb(
                        state = com.tournaments.velorix.ui.components.ThinkingOrbState.WEAVING,
                        size = 22.dp,
                        color = Color.White.copy(alpha = 0.80f),
                        accentColor = Color.White
                    )
                } else {
                    Text(
                        text = "Enter Arena (+10 Tokens)",
                        fontFamily = PlusJakartaSansFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
