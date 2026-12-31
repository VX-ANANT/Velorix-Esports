package com.tournaments.velorix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixRoyalBlue
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import com.tournaments.velorix.ui.theme.concentricShape

enum class WalletCardTheme(
    val shortName: String,
    val displayName: String,
    val swatchColors: List<Color>,
    val cardGlowColor: Color,
    val cardBaseColor: Color,
    val accentColor: Color
) {
    VIBRANT(
        shortName = "Vibrant",
        displayName = "Vibrant Azure",
        swatchColors = listOf(Color(0xFF4370CE), Color(0xFF284EA5)),
        cardGlowColor = Color(0xFF2D5FD1),
        cardBaseColor = Color(0xFF101522),
        accentColor = Color(0xFF3E6CE0)
    ),
    OBSIDIAN(
        shortName = "Obsidian",
        displayName = "Obsidian Copper",
        swatchColors = listOf(Color(0xFF535D6E), Color(0xFFC26430)),
        cardGlowColor = Color(0xFFBE5C28),
        cardBaseColor = Color(0xFF131317),
        accentColor = Color(0xFF3B63D6)
    ),
    ROYAL(
        shortName = "Royal",
        displayName = "Royal Cobalt",
        swatchColors = listOf(Color(0xFF3461E0), Color(0xFF1E3A8A)),
        cardGlowColor = Color(0xFF2B56DB),
        cardBaseColor = Color(0xFF0E1324),
        accentColor = Color(0xFF3461E0)
    ),
    CYBER(
        shortName = "Cyber",
        displayName = "Cyber Violet",
        swatchColors = listOf(Color(0xFF5E5CE6), Color(0xFF4238C5)),
        cardGlowColor = Color(0xFF635BFF),
        cardBaseColor = Color(0xFF121024),
        accentColor = Color(0xFF5E5CE6)
    ),
    EMERALD(
        shortName = "Emerald",
        displayName = "Emerald Volt",
        swatchColors = listOf(Color(0xFF4DC688), Color(0xFF168A5B)),
        cardGlowColor = Color(0xFF289F66),
        cardBaseColor = Color(0xFF0D1714),
        accentColor = Color(0xFF34C77B)
    ),
    CRIMSON(
        shortName = "Crimson",
        displayName = "Crimson Ember",
        swatchColors = listOf(Color(0xFFDC4558), Color(0xFF9C1B30)),
        cardGlowColor = Color(0xFFC93247),
        cardBaseColor = Color(0xFF180E12),
        accentColor = Color(0xFFDC4558)
    ),
    NEON(
        shortName = "Neon",
        displayName = "Neon Orchid",
        swatchColors = listOf(Color(0xFF9A3EE6), Color(0xFF6E22B8)),
        cardGlowColor = Color(0xFF9638E8),
        cardBaseColor = Color(0xFF160E21),
        accentColor = Color(0xFF9A3EE6)
    );

    companion object {
        fun fromKey(key: String?): WalletCardTheme =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: OBSIDIAN
    }
}

@Composable
fun WithdrawWinningsBitChordModal(
    visible: Boolean,
    withdrawableBalance: Double,
    depositedBalance: Double,
    savedBeneficiaries: List<String>,
    initialUpi: String,
    isBusy: Boolean,
    accentColor: Color,
    onAddBeneficiary: (String) -> Unit,
    onRemoveBeneficiary: (String) -> Unit,
    onConfirmWithdraw: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var upiInput by remember(visible, initialUpi) { mutableStateOf(initialUpi) }
    var amountInput by remember(visible) { mutableStateOf("") }
    var saveBeneficiary by remember(visible) { mutableStateOf(true) }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val canSubmit = !isBusy &&
        upiInput.trim().contains("@") &&
        upiInput.trim().length >= 5 &&
        parsedAmount >= 50.0 &&
        parsedAmount <= 10000.0 &&
        parsedAmount <= withdrawableBalance

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("withdraw_winnings_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Withdraw Winnings",
                color = velorixModalInk(),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Withdrawable Balance",
                    color = VelorixTextSecondary,
                    fontSize = 14.sp
                )
                Text(
                    text = VelorixUtils.formatVt(withdrawableBalance),
                    color = VelorixEmerald,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Deposited funds (${VelorixUtils.formatVt(depositedBalance)}) are for match entries. Tournament winnings can be withdrawn to UPI.",
                color = VelorixTextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            if (savedBeneficiaries.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "SAVED UPI BENEFICIARIES (1-TAP SELECT)",
                    color = VelorixTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedBeneficiaries.forEach { savedUpi ->
                        val isSelected = upiInput.equals(savedUpi, ignoreCase = true)
                        Surface(
                            color = if (isSelected) accentColor.copy(alpha = 0.16f) else velorixModalTile(),
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (isSelected) accentColor else velorixModalBorder()
                            ),
                            modifier = Modifier
                                .clickable { upiInput = savedUpi }
                                .testTag("beneficiary_chip_$savedUpi")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified UPI",
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = savedUpi,
                                    color = velorixModalInk(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveBeneficiary(savedUpi) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove saved UPI",
                                        tint = VelorixTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = upiInput,
                onValueChange = { upiInput = it.take(64) },
                label = { Text("UPI ID (e.g. name@okhdfc)", fontSize = 12.sp) },
                singleLine = true,
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = velorixModalBorder(),
                    focusedContainerColor = velorixModalTile(),
                    unfocusedContainerColor = velorixModalTile(),
                    focusedTextColor = velorixModalInk(),
                    unfocusedTextColor = velorixModalInk(),
                    focusedLabelColor = VelorixTextSecondary,
                    unfocusedLabelColor = VelorixTextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modal_withdraw_upi_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { saveBeneficiary = !saveBeneficiary }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (saveBeneficiary) VelorixEmerald else Color.Transparent)
                        .border(
                            1.4.dp,
                            if (saveBeneficiary) VelorixEmerald else Color(0xFF475467),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (saveBeneficiary) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "Save this UPI ID as a verified beneficiary for 1-tap payouts",
                    color = VelorixTextSecondary,
                    fontSize = 12.sp
                )
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it.filter(Char::isDigit).take(6) },
                placeholder = { Text("Amount (VT) - Min 50", color = VelorixTextSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = velorixModalBorder(),
                    focusedContainerColor = velorixModalTile(),
                    unfocusedContainerColor = velorixModalTile(),
                    focusedTextColor = velorixModalInk(),
                    unfocusedTextColor = velorixModalInk()
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modal_withdraw_amount_input")
            )

            val withdrawalTax = com.tournaments.velorix.data.computeWithdrawalTax(parsedAmount)
            val withdrawalNet = com.tournaments.velorix.data.computeWithdrawalNetPayout(parsedAmount)

            Text(
                text = "Min: VT 50  •  Max: VT 10,000  •  1 request per 10 min",
                color = VelorixTextMuted,
                fontSize = 12.sp
            )

            Surface(
                color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 14.dp),
                border = BorderStroke(0.5.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_tax_warning_banner")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "5% withdrawal fee/tax applies to every payout",
                        color = Color(0xFFFBBF24),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (parsedAmount >= 50.0) {
                            "Withdraw ₹${String.format(java.util.Locale.US, "%.2f", parsedAmount)} → You receive ₹${String.format(java.util.Locale.US, "%.2f", withdrawalNet)} (₹${String.format(java.util.Locale.US, "%.2f", withdrawalTax)} fee deducted)."
                        } else {
                            "Example: Withdraw ₹100 → You receive ₹95.00 (₹5.00 fee deducted)."
                        },
                        color = VelorixTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("withdraw_cancel_button")
                ) {
                    Text("Cancel", color = VelorixTextSecondary, fontSize = 14.sp)
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        val clean = upiInput.trim()
                        if (saveBeneficiary && clean.contains("@")) {
                            onAddBeneficiary(clean)
                        }
                        onConfirmWithdraw(parsedAmount, clean)
                        onDismiss()
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                        disabledContainerColor = velorixModalTile(),
                        disabledContentColor = Color(0xFF5D6675)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("withdraw_confirm_button")
                ) {
                    Text(
                        text = if (parsedAmount >= 50.0) {
                            "Confirm • Get ₹${String.format(java.util.Locale.US, "%.2f", withdrawalNet)}"
                        } else {
                            "Confirm Payout"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConvertTokensBitChordModal(
    visible: Boolean,
    availableTokens: Int,
    isBusy: Boolean,
    accentColor: Color,
    onConfirmConvert: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var tokenInput by remember(visible) { mutableStateOf("10") }
    val parsedTokens = tokenInput.toIntOrNull() ?: 0
    val receiveVt = parsedTokens / 10
    val canConvert = !isBusy && parsedTokens >= 10 && parsedTokens % 10 == 0 && parsedTokens <= availableTokens

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("convert_tokens_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Convert Tokens to VT",
                color = velorixModalInk(),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Exchange Rate: 10 Tokens = 1 VT",
                color = VelorixTextSecondary,
                fontSize = 14.sp
            )
            Text(
                text = "Available: $availableTokens Tokens",
                color = VelorixRoyalBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(2.dp))

            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it.filter(Char::isDigit).take(6) },
                label = { Text("Tokens to Convert", fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = velorixModalBorder(),
                    focusedContainerColor = velorixModalTile(),
                    unfocusedContainerColor = velorixModalTile(),
                    focusedTextColor = velorixModalInk(),
                    unfocusedTextColor = velorixModalInk(),
                    focusedLabelColor = VelorixTextSecondary,
                    unfocusedLabelColor = VelorixTextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("convert_tokens_input")
            )

            Text(
                text = "You will receive: VT $receiveVt",
                color = VelorixEmerald,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("convert_cancel_button")
                ) {
                    Text("Cancel", color = VelorixTextSecondary, fontSize = 14.sp)
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        onConfirmConvert(parsedTokens)
                        onDismiss()
                    },
                    enabled = canConvert,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                        disabledContainerColor = velorixModalTile(),
                        disabledContentColor = Color(0xFF5D6675)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("convert_confirm_button")
                ) {
                    Text(
                        text = "Confirm Convert",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CardInfoSettingsBitChordModal(
    visible: Boolean,
    profile: UserProfile?,
    selectedTheme: WalletCardTheme,
    dailyPayoutUsed: Double,
    cardGroups: List<String>,
    cvv: String,
    onSelectTheme: (WalletCardTheme) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val totalBalance = profile?.totalPlayableVt ?: 0.0
    val holderUpper = (profile?.inGameName?.ifBlank { profile.username } ?: profile?.username ?: "VELORIX PLAYER").uppercase()
    val ign = profile?.inGameName?.ifBlank { profile.username } ?: "Velorix Player"
    val uidDisplay = profile?.freeFireId?.ifBlank { profile.id.take(10) } ?: "5587450199"
    val payoutLimit = 10_000.0
    val limitPct = ((dailyPayoutUsed / payoutLimit) * 100.0).toInt().coerceIn(0, 100)
    val cardNumberFormatted = cardGroups.joinToString("   ")

    VelorixBitChordModalOverlay(
        visible = visible,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("card_info_settings_modal"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Card Info & Settings",
                    color = velorixModalInk(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = VelorixTextSecondary
                    )
                }
            }

            // Available Balance + Mini Card Thumbnail
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Available Balance", color = VelorixTextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = VelorixUtils.formatVtDecimal(totalBalance),
                        color = velorixModalInk(),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 58.dp)
                        .clip(VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(selectedTheme.cardBaseColor, selectedTheme.cardGlowColor)
                            )
                        )
                        .border(0.8.dp, velorixModalBorder(), VelorixModalContainer.shape(padding = VelorixModalContentPadding, desiredRadius = 10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "VRX",
                        color = velorixModalInk(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Daily Payout Limit Progress
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily Payout Limit", color = VelorixTextSecondary, fontSize = 13.sp)
                    Text(
                        text = "${VelorixUtils.formatVt(dailyPayoutUsed)} / VT 10,000",
                        color = velorixModalInk(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(concentricShape(outerRadius = 28.dp, padding = VelorixModalContentPadding, borderWidth = 1.dp, desiredRadius = 8.dp))
                        .background(velorixModalTile())
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                        clipRect {
                            val stripeCount = ((limitPct.coerceAtLeast(6)) / 2).coerceIn(3, 40)
                            for (i in 0 until stripeCount) {
                                val x = i * 7.dp.toPx()
                                if (x < size.width) {
                                    drawLine(
                                        color = selectedTheme.accentColor,
                                        start = Offset(x, size.height),
                                        end = Offset(x + 4.dp.toPx(), 0f),
                                        strokeWidth = 2.4.dp.toPx()
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${limitPct.coerceAtLeast(6)}%",
                        color = VelorixTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            HorizontalDivider(color = velorixModalHairline())

            // Card & Accent Theme Selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Card & Accent Theme",
                        color = velorixModalInk(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedTheme.displayName,
                        color = selectedTheme.accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WalletCardTheme.entries.forEach { theme ->
                        val active = theme == selectedTheme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable { onSelectTheme(theme) }
                                .testTag("card_theme_${theme.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(theme.swatchColors))
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) velorixModalInk() else velorixModalBorder(),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected Theme",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = theme.shortName,
                                color = if (active) velorixModalInk() else velorixModalMuted(),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = velorixModalHairline())

            // Card Holder & Player Identity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Card Holder", color = VelorixTextSecondary, fontSize = 13.sp)
                Text(holderUpper, color = velorixModalInk(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Player Identity", color = VelorixTextSecondary, fontSize = 13.sp)
                Text("IGN: $ign • UID: $uidDisplay", color = velorixModalInk(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            // ID-Derived Card Number with Copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Card Number (ID Derived)", color = VelorixTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = cardNumberFormatted,
                        color = velorixModalInk(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
                IconButton(
                    onClick = {
                        VelorixUtils.copyToClipboard(context, "Velorix Card Number", cardGroups.joinToString(" "))
                        onToast("Card number copied!")
                    },
                    modifier = Modifier.testTag("copy_card_number_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_untitledui_copy),
                        contentDescription = "Copy Card Number",
                        tint = VelorixTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = velorixModalHairline())

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("CVV", color = VelorixTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(cvv, color = velorixModalInk(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("MEMBER / VALID", color = VelorixTextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("09/26", color = velorixModalInk(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedTheme.accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("card_info_done_button")
            ) {
                Text("Done", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
