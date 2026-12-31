package com.tournaments.velorix.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.tournaments.velorix.ui.components.VelorixNumberPopIn
import com.tournaments.velorix.ui.components.VelorixTiltCard
import com.tournaments.velorix.ui.components.rememberVelorixDisplayMetrics
import com.tournaments.velorix.ui.components.velorixStatusBarTopPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tournaments.velorix.R
import com.tournaments.velorix.data.DepositOrder
import com.tournaments.velorix.data.TransactionRecord
import com.tournaments.velorix.data.UserProfile
import com.tournaments.velorix.data.VelorixUtils
import com.tournaments.velorix.data.WithdrawalRequest
import com.tournaments.velorix.ui.components.CardInfoSettingsBitChordModal
import com.tournaments.velorix.ui.components.ConvertTokensBitChordModal
import com.tournaments.velorix.ui.components.ThinkingOrbState
import com.tournaments.velorix.ui.components.VelorixEmptyVariant
import com.tournaments.velorix.ui.components.VelorixInteractiveEmptyState
import com.tournaments.velorix.ui.components.VelorixSkeletonLedgerFeed
import com.tournaments.velorix.ui.components.VelorixSkeletonReveal
import com.tournaments.velorix.ui.components.WalletCardTheme
import com.tournaments.velorix.ui.components.WithdrawWinningsBitChordModal
import com.tournaments.velorix.ui.theme.LocalVelorixDarkTheme
import com.tournaments.velorix.ui.theme.VelorixBlack
import com.tournaments.velorix.ui.theme.VelorixCoral
import com.tournaments.velorix.ui.theme.VelorixEmerald
import com.tournaments.velorix.ui.theme.VelorixRoyalBlueBright
import com.tournaments.velorix.ui.theme.VelorixTextMuted
import com.tournaments.velorix.ui.theme.VelorixTextSecondary
import kotlinx.coroutines.launch

private enum class WalletHistoryFilter(val label: String) {
    ALL("All"),
    DEPOSITS("Deposits"),
    PAYOUTS("Payouts"),
    MATCHES("Matches"),
    REWARDS("Rewards")
}

@Composable
fun WalletScreen(
    profile: UserProfile?,
    transactions: List<TransactionRecord>,
    hasLoadedTransactions: Boolean = true,
    depositOrders: List<DepositOrder>,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onStartDeposit: (Double) -> Unit,
    onReopenDeposit: (DepositOrder) -> Unit,
    onRequestWithdrawal: (Double, String) -> Unit,
    onConvertTokens: (Int) -> Unit,
    onOpenReceipt: (TransactionRecord) -> Unit,
    onRefreshWallet: () -> Unit = {},
    isAccountSuspended: Boolean = false,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    val prefs = remember(context) { context.getSharedPreferences("velorix_prefs", Context.MODE_PRIVATE) }

    var cardTheme by remember {
        mutableStateOf(WalletCardTheme.fromKey(prefs.getString("wallet_card_theme", WalletCardTheme.OBSIDIAN.name)))
    }
    var savedBeneficiaries by remember(profile?.upiId) {
        val stored = prefs.getStringSet("saved_upi_beneficiaries", emptySet()).orEmpty().toMutableSet()
        if (!profile?.upiId.isNullOrBlank()) stored.add(profile!!.upiId.trim())
        mutableStateOf(stored.filter { it.contains("@") }.sorted())
    }

    var customAmountInput by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf<Int?>(null) }
    var historyFilter by remember { mutableStateOf(WalletHistoryFilter.ALL) }

    val ledgerDataReady = hasLoadedTransactions || transactions.isNotEmpty()
    var ledgerRevealSettled by remember { mutableStateOf(ledgerDataReady) }
    LaunchedEffect(ledgerDataReady) {
        if (ledgerDataReady && !ledgerRevealSettled) {
            kotlinx.coroutines.delay(460L)
            ledgerRevealSettled = true
        }
    }

    var showWithdrawModal by remember { mutableStateOf(false) }
    var showConvertModal by remember { mutableStateOf(false) }
    var showCardInfoModal by remember { mutableStateOf(false) }

    var isRewardsCardFlipped by remember { mutableStateOf(false) }
    var flipDragAccum by remember { mutableStateOf(0f) }
    val flipRotation by animateFloatAsState(
        targetValue = if (isRewardsCardFlipped) 180f else 0f,
        animationSpec = tween(
            durationMillis = 520,
            easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        ),
        label = "wallet_card_flip_rotation"
    )

    val totalBalance = profile?.totalPlayableVt ?: 0.0
    val depositedBal = (profile?.balance ?: 0.0) + (profile?.bonusBalance ?: 0.0)
    val winningBal = profile?.winningBalance ?: 0.0
    val tokens = profile?.tokens ?: 0
    val tokensInVt = tokens / 10
    val withdrawablePct = if (totalBalance > 0.0) {
        ((winningBal / totalBalance) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    val displayName = profile?.inGameName?.ifBlank { profile.username } ?: profile?.username ?: "Velorix Player"
    val handle = profile?.email?.substringBefore("@")?.ifBlank { profile.username.lowercase().replace(" ", "") } ?: "velorix"
    val stateLabel = profile?.state?.ifBlank { "India" } ?: "India"
    val cardGroups = remember(profile?.freeFireId, profile?.id) {
        VelorixUtils.deriveCardGroups(profile?.freeFireId.orEmpty(), profile?.id.orEmpty())
    }
    val cardCvv = remember(profile?.id) { VelorixUtils.deriveCardCvv(profile?.id.orEmpty()) }
    val referralCode = profile?.referralCode?.ifBlank { VelorixUtils.generateReferralCode(profile.id) } ?: "VRX-VELO-RIX7"

    val pendingDeposits = remember(depositOrders) { depositOrders.filter { it.status == "PENDING" } }
    val dailyPayoutUsed = remember(withdrawals) {
        val dayCutoff = System.currentTimeMillis() - 86_400_000L
        withdrawals.filter { (it.createdAt?.toDate()?.time ?: 0L) >= dayCutoff }.sumOf { it.amount }
    }

    val filteredTransactions = remember(transactions, historyFilter) {
        when (historyFilter) {
            WalletHistoryFilter.ALL -> transactions
            WalletHistoryFilter.DEPOSITS -> transactions.filter { it.type.equals("DEPOSIT", true) }
            WalletHistoryFilter.PAYOUTS -> transactions.filter { it.type.equals("WITHDRAWAL", true) }
            WalletHistoryFilter.MATCHES -> transactions.filter {
                it.type.equals("ENTRY_FEE", true) ||
                    it.type.equals("PRIZE", true) ||
                    it.type.equals("WINNINGS", true) ||
                    it.type.equals("REFUND", true)
            }
            WalletHistoryFilter.REWARDS -> transactions.filter {
                it.type.equals("DAILY_REWARD", true) ||
                    it.type.equals("TOKEN_CONVERSION", true) ||
                    it.type.equals("REFERRAL", true) ||
                    it.type.equals("REFERRAL_BONUS", true) ||
                    it.type.equals("REFERRAL_COMMISSION", true)
            }
        }
    }

    val statusBarTop = velorixStatusBarTopPadding()
    val isDark = LocalVelorixDarkTheme.current
    val bgCanvas = if (isDark) VelorixBlack else Color(0xFFF2F2F7)
    val surfaceCard = if (isDark) Color(0xFF101217) else Color(0xFFFFFFFF)
    val surfaceField = if (isDark) Color(0xFF111319) else Color(0xFFFFFFFF)
    val surfaceTrack = if (isDark) Color(0xFF1A1D24) else Color(0xFFE5E5EA)
    val dividerColor = if (isDark) Color(0xFF1A1D24) else Color.Black.copy(alpha = 0.08f)
    val borderColor = if (isDark) Color(0xFF232630) else Color.Black.copy(alpha = 0.10f)
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textSecondary = if (isDark) VelorixTextSecondary else Color(0xFF6E6E73)
    val textMuted = if (isDark) VelorixTextMuted else Color(0xFF8E8E93)
    val accentBlue = if (isDark) VelorixRoyalBlueBright else Color(0xFF007AFF)
    val greenTint = if (isDark) VelorixEmerald else Color(0xFF248A3D)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCanvas)
            .testTag("wallet_screen")
    ) {
        val metrics = rememberVelorixDisplayMetrics(maxWidth)
        val gutter = metrics.gutter
        val presetCircleSize = ((maxWidth - gutter * 2 - 36.dp) / 4f).coerceIn(62.dp, 82.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTop + 16.dp, bottom = 152.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing + 2.dp)
        ) {
            // 1. Header ("Wallet" Large Title + player name + Flip & Refresh circular buttons)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "Wallet",
                            color = textPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.41).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletTopCircleButton(
                            icon = Icons.Rounded.CreditCard,
                            contentDescription = "Flip Card",
                            tag = "wallet_header_flip_button"
                        ) {
                            VelorixUtils.performTactileTick(view)
                            isRewardsCardFlipped = !isRewardsCardFlipped
                        }
                        WalletTopCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh Wallet",
                            tag = "wallet_header_refresh_button"
                        ) {
                            VelorixUtils.performTactileTick(view)
                            onRefreshWallet()
                        }
                    }
                }
            }

            // 2. Swipeable 2-Card Carousel (VELORIX Wallet Card <-> REWARDS Card)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 3D Flip Card (VELORIX Wallet Card <-> REWARDS Card)
                    VelorixTiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { flipDragAccum = 0f },
                                    onHorizontalDrag = { _, dragAmount -> flipDragAccum += dragAmount },
                                    onDragEnd = {
                                        if (flipDragAccum < -64f && !isRewardsCardFlipped) {
                                            VelorixUtils.performTactileTick(view)
                                            isRewardsCardFlipped = true
                                        } else if (flipDragAccum > 64f && isRewardsCardFlipped) {
                                            VelorixUtils.performTactileTick(view)
                                            isRewardsCardFlipped = false
                                        }
                                        flipDragAccum = 0f
                                    }
                                )
                            }
                            .testTag("wallet_card_pager"),
                        shape = RoundedCornerShape(24.dp),
                        maxTiltDeg = 7f,
                        clipContent = false
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .graphicsLayer {
                                    cameraDistance = 18f * density
                                    rotationY = flipRotation
                                    clip = false
                                }
                        ) {
                            if (flipRotation <= 90f) {
                                VelorixVirtualWalletCard(
                                    theme = cardTheme,
                                    displayName = displayName,
                                    freeFireId = profile?.freeFireId?.ifBlank { profile.id.take(10) } ?: "5587450199",
                                    totalBalance = totalBalance,
                                    withdrawableBalance = winningBal,
                                    cardGroups = cardGroups,
                                    handle = handle,
                                    stateLabel = stateLabel,
                                    onClick = {
                                        dismissKeyboard()
                                        showCardInfoModal = true
                                    }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { rotationY = 180f }
                                ) {
                                    VelorixRewardsVirtualCard(
                                        displayName = displayName,
                                        freeFireId = profile?.freeFireId?.ifBlank { profile.id.take(10) } ?: "5587450199",
                                        tokens = tokens,
                                        tokensInVt = tokensInVt,
                                        cardGroups = cardGroups,
                                        onClick = {
                                            dismissKeyboard()
                                            showConvertModal = true
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Slide Indicator Pill + Hint
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clickable {
                                VelorixUtils.performTactileTick(view)
                                isRewardsCardFlipped = !isRewardsCardFlipped
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        repeat(2) { idx ->
                            val active = (if (isRewardsCardFlipped) 1 else 0) == idx
                            val pillWidth by animateDpAsState(
                                targetValue = if (active) 22.dp else 6.dp,
                                animationSpec = tween(220),
                                label = "indicator_width"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (active) {
                                    if (idx == 0) cardTheme.cardGlowColor else cardTheme.accentColor
                                } else Color(0xFF3E424D),
                                animationSpec = tween(220),
                                label = "indicator_color"
                            )
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (!isRewardsCardFlipped) Icons.Rounded.Refresh else Icons.Rounded.CreditCard,
                            contentDescription = null,
                            tint = VelorixTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (!isRewardsCardFlipped) "Swipe or tap to flip to Rewards" else "Swipe or tap to flip to Wallet",
                            color = VelorixTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 3. 4 Circular Quick Action Buttons
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WalletQuickActionCircle(
                        icon = if (!isRewardsCardFlipped) Icons.Rounded.Refresh else Icons.Rounded.CreditCard,
                        label = if (!isRewardsCardFlipped) "Rewards Card" else "Wallet Card",
                        isAccent = false,
                        accentColor = cardTheme.accentColor,
                        tag = "wallet_action_flip"
                    ) {
                        VelorixUtils.performTactileTick(view)
                        isRewardsCardFlipped = !isRewardsCardFlipped
                    }

                    WalletQuickActionCircle(
                        icon = Icons.Rounded.NorthEast,
                        label = if (isAccountSuspended) "Locked" else "Withdraw",
                        isAccent = !isAccountSuspended,
                        accentColor = if (isAccountSuspended) Color(0xFFEF4444) else cardTheme.accentColor,
                        tag = "wallet_toggle_withdraw_button"
                    ) {
                        VelorixUtils.performTactileTick(view)
                        dismissKeyboard()
                        if (isAccountSuspended) {
                            onToast("Withdrawals are locked while your account is suspended.")
                        } else {
                            showWithdrawModal = true
                        }
                    }

                    WalletQuickActionCircle(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Exchange",
                        isAccent = false,
                        accentColor = cardTheme.accentColor,
                        tag = "convert_tokens_button"
                    ) {
                        VelorixUtils.performTactileTick(view)
                        dismissKeyboard()
                        showConvertModal = true
                    }

                    WalletQuickActionCircle(
                        icon = Icons.Rounded.Tune,
                        label = "Card Info",
                        isAccent = false,
                        accentColor = cardTheme.accentColor,
                        tag = "wallet_action_card_info"
                    ) {
                        VelorixUtils.performTactileTick(view)
                        dismissKeyboard()
                        showCardInfoModal = true
                    }
                }
            }

            // 4. Quick Top-Up Section (4 Circular Preset Buttons + Custom Field + Gradient CTA)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Top-Up",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "1 VT = ₹1.00 • Instant UPI (1/10m)",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                    }

                    // 4 Large Circular Preset Chips (VT 50, VT 100, VT 200, VT 500)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(50, 100, 200, 500).forEach { preset ->
                            val isSelected = selectedPreset == preset || customAmountInput == preset.toString()
                            Box(
                                modifier = Modifier
                                    .size(presetCircleSize)
                                    .clip(CircleShape)
                                    .background(surfaceCard)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) cardTheme.accentColor else borderColor,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        VelorixUtils.performTactileTick(view)
                                        selectedPreset = preset
                                        customAmountInput = preset.toString()
                                    }
                                    .testTag("preset_vt_$preset"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "VT $preset",
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "₹$preset",
                                        color = textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customAmountInput,
                        onValueChange = {
                            val clean = it.filter(Char::isDigit).take(6)
                            customAmountInput = clean
                            selectedPreset = clean.toIntOrNull()
                        },
                        label = { Text("Custom Amount (VT)", fontSize = 13.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cardTheme.accentColor,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = surfaceField,
                            unfocusedContainerColor = surfaceField,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedLabelColor = textSecondary,
                            unfocusedLabelColor = textSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deposit_amount_input")
                    )

                    val enteredBaseAmt = (customAmountInput.toDoubleOrNull() ?: 50.0).coerceAtLeast(0.0)
                    val totalWithFee = if (enteredBaseAmt >= 10.0) {
                        com.tournaments.velorix.data.computeDepositTotalBeforePaise(enteredBaseAmt)
                    } else 0.0

                    // Prominent ₹2.50 deposit processing fee warning strip
                    Surface(
                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.5.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deposit_fee_warning_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "₹2.50 processing fee applies to every deposit",
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (enteredBaseAmt >= 10.0) {
                                    "Add ${VelorixUtils.formatVt(enteredBaseAmt)} → Pay ${VelorixUtils.formatInr(totalWithFee)} total (you receive ${VelorixUtils.formatVt(enteredBaseAmt)}). Withdrawals carry a 5% fee."
                                } else {
                                    "Example: Add ₹10 VT → Pay ₹12.50 total. Withdrawals carry a 5% fee (₹100 → ₹95 received)."
                                },
                                color = textSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // Full-Width Royal Blue Pill CTA Button
                    Button(
                        onClick = {
                            dismissKeyboard()
                            val amt = customAmountInput.toDoubleOrNull() ?: 50.0
                            if (amt >= 10.0) {
                                onStartDeposit(amt)
                            } else {
                                onToast("Minimum top-up is VT 10")
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(99.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        cardTheme.accentColor.copy(alpha = 0.90f),
                                        cardTheme.accentColor,
                                        cardTheme.accentColor.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .testTag("start_upi_deposit_button")
                    ) {
                        Text(
                            text = if (enteredBaseAmt >= 10.0) {
                                "Add VT ${enteredBaseAmt.toInt()} • Pay ${VelorixUtils.formatInr(totalWithFee)}"
                            } else {
                                "Add Funds to Wallet"
                            },
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Pending UPI Orders Banner (if user closed sheet while pending)
            if (pendingDeposits.isNotEmpty()) {
                items(
                    items = pendingDeposits,
                    key = { "dep_${it.id}" },
                    contentType = { "pending_deposit" }
                ) { order ->
                    Surface(
                        color = surfaceCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, greenTint.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter)
                            .clickable {
                                dismissKeyboard()
                                onReopenDeposit(order)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Active UPI Session • ${order.orderCode}", color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("${VelorixUtils.formatInr(order.exactAmount)} • Tap to resume auto-verify", color = greenTint, fontSize = 12.sp)
                            }
                            Text("Resume", color = greenTint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 5. Balance & Limits Section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = gutter),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Balance & Limits",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "${VelorixUtils.formatVt(winningBal)} withdrawable",
                            color = greenTint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Withdrawable Ratio Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(surfaceTrack)
                    ) {
                        if (withdrawablePct > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((withdrawablePct / 100f).coerceIn(0.03f, 1f))
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(greenTint.copy(alpha = 0.85f))
                            )
                        }
                        VelorixNumberPopIn(
                            text = "$withdrawablePct%",
                            color = textPrimary.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    BalanceLimitRow(
                        label = "Deposited (Match Entry Balance)",
                        value = VelorixUtils.formatVt(depositedBal),
                        valueColor = textPrimary
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.5.dp)

                    BalanceLimitRow(
                        label = "Withdrawable Prize Winnings",
                        value = VelorixUtils.formatVt(winningBal),
                        valueColor = greenTint
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.5.dp)

                    // Reward Tokens Row + Convert CTA
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Reward Tokens ($tokens TKN)",
                                color = textSecondary,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Exchange rate: 10 Tokens = 1 VT",
                                color = textMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "Convert",
                            color = accentBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    dismissKeyboard()
                                    showConvertModal = true
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("balance_limits_convert_button")
                        )
                    }
                    HorizontalDivider(color = dividerColor, thickness = 0.5.dp)

                    // Partner Referral Row + Copy & Share Icons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Partner Referral (10% • ${profile?.referralCount ?: 0} invited)",
                                color = textSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = referralCode,
                                color = textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_copy),
                                contentDescription = "Copy Referral Code",
                                tint = textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        VelorixUtils.copyToClipboard(context, "Velorix Referral Code", referralCode)
                                        onToast("Referral code copied: $referralCode")
                                    }
                                    .testTag("copy_referral_code_button")
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_untitledui_share_2),
                                contentDescription = "Share Referral Code",
                                tint = accentBlue,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        VelorixUtils.shareText(
                                            context,
                                            "Join VeloRix Esports",
                                            "Join me on VeloRix Esports! Use my Partner Referral Code $referralCode when signing up."
                                        )
                                    }
                                    .testTag("share_referral_code_button")
                            )
                        }
                    }
                }
            }

            // 6. History Section Header + Filter Pills
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "History",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "${filteredTransactions.size} entries",
                            color = textSecondary,
                            fontSize = 13.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletHistoryFilter.entries.forEach { filter ->
                            val selected = historyFilter == filter
                            Surface(
                                color = if (selected) {
                                    if (isDark) Color.White else Color(0xFF000000)
                                } else {
                                    surfaceTrack
                                },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .clickable { historyFilter = filter }
                                    .testTag("history_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = filter.label,
                                    color = if (selected) {
                                        if (isDark) Color.Black else Color.White
                                    } else {
                                        textSecondary
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Scrollable Color-Coded Transaction History List with Thinking Orb -> Skeleton -> Data reveal
            if (!ledgerRevealSettled || filteredTransactions.isEmpty()) {
                item(key = "wallet_ledger_state") {
                    VelorixSkeletonReveal(
                        isRevealed = ledgerDataReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = gutter),
                        skeleton = { pulseAlpha ->
                            VelorixSkeletonLedgerFeed(
                                pulseAlpha = pulseAlpha,
                                orbState = ThinkingOrbState.SOLVING,
                                label = "Syncing wallet ledger...",
                                accentColor = cardTheme.accentColor,
                                rowCount = 3
                            )
                        }
                    ) {
                        if (filteredTransactions.isEmpty()) {
                            VelorixInteractiveEmptyState(
                                variant = VelorixEmptyVariant.WALLET_LEDGER,
                                title = "No transactions in this view",
                                subtitle = "Deposits, match entries, payouts, and reward conversions appear here live.",
                                accentColor = cardTheme.accentColor,
                                compact = true
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                filteredTransactions.take(5).forEach { tx ->
                                    WalletTransactionHistoryRow(
                                        tx = tx,
                                        onClick = { onOpenReceipt(tx) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredTransactions,
                    key = { it.id },
                    contentType = { it.type }
                ) { tx ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(horizontal = gutter)
                    ) {
                        WalletTransactionHistoryRow(
                            tx = tx,
                            onClick = { onOpenReceipt(tx) }
                        )
                    }
                }
            }
        }

        // BitChord Frosted-Glass Modals (live Haze blur behind each modal!)
        WithdrawWinningsBitChordModal(
            visible = showWithdrawModal,
            withdrawableBalance = winningBal,
            depositedBalance = depositedBal,
            savedBeneficiaries = savedBeneficiaries,
            initialUpi = savedBeneficiaries.firstOrNull() ?: profile?.upiId.orEmpty(),
            isBusy = isBusy,
            accentColor = cardTheme.accentColor,
            onAddBeneficiary = { upi ->
                val updated = (savedBeneficiaries + upi).distinct().sorted()
                savedBeneficiaries = updated
                prefs.edit().putStringSet("saved_upi_beneficiaries", updated.toSet()).apply()
            },
            onRemoveBeneficiary = { upi ->
                val updated = savedBeneficiaries.filterNot { it.equals(upi, ignoreCase = true) }
                savedBeneficiaries = updated
                prefs.edit().putStringSet("saved_upi_beneficiaries", updated.toSet()).apply()
            },
            onConfirmWithdraw = onRequestWithdrawal,
            onDismiss = { showWithdrawModal = false }
        )

        ConvertTokensBitChordModal(
            visible = showConvertModal,
            availableTokens = tokens,
            isBusy = isBusy,
            accentColor = cardTheme.accentColor,
            onConfirmConvert = onConvertTokens,
            onDismiss = { showConvertModal = false }
        )

        CardInfoSettingsBitChordModal(
            visible = showCardInfoModal,
            profile = profile,
            selectedTheme = cardTheme,
            dailyPayoutUsed = dailyPayoutUsed,
            cardGroups = cardGroups,
            cvv = cardCvv,
            onSelectTheme = { theme ->
                cardTheme = theme
                prefs.edit().putString("wallet_card_theme", theme.name).apply()
            },
            onToast = onToast,
            onDismiss = { showCardInfoModal = false }
        )
    }
}

@Composable
private fun WalletTopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE5E5EA))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isDark) Color.White else Color(0xFF000000),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun VelorixVirtualWalletCard(
    theme: WalletCardTheme,
    displayName: String,
    freeFireId: String,
    totalBalance: Double,
    withdrawableBalance: Double,
    cardGroups: List<String>,
    handle: String,
    stateLabel: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(shape)
            .background(theme.cardBaseColor)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .testTag("velorix_virtual_wallet_card")
    ) {
        // Warm radial theme glow positioned top-right like Obsidian Copper screenshot
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.cardGlowColor.copy(alpha = 0.86f),
                        theme.cardGlowColor.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.28f),
                    radius = size.width * 0.80f
                )
            )
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.28f)
                    )
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Contactless + IGN/UID + VELORIX wordmark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ContactlessArcsIcon()
                    Text(
                        text = "IGN: $displayName • UID: $freeFireId",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "VELORIX",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp
                )
            }

            // Middle Row: Gold EMV Chip + Withdrawable & Main Balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VirtualEmvChip(isGold = true)
                Column(horizontalAlignment = Alignment.End) {
                    VelorixNumberPopIn(
                        text = "${VelorixUtils.formatVt(withdrawableBalance)} withdrawable",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 11.5.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    VelorixNumberPopIn(
                        text = VelorixUtils.formatVt(totalBalance),
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Card Number (ID-Derived)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                cardGroups.forEach { group ->
                    Text(
                        text = group,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            // Bottom Row: Holder Name + Handle/State + Expiry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = displayName.uppercase(),
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "@$handle • verified • $stateLabel",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = "09/26",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VelorixRewardsVirtualCard(
    displayName: String,
    freeFireId: String,
    tokens: Int,
    tokensInVt: Int,
    cardGroups: List<String>,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF3E4B5F), Color(0xFF607089), Color(0xFF8B99B0))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .testTag("velorix_rewards_virtual_card")
    ) {
        // Subtle metallic arc silhouette seen in screenshot media_3
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.height * 0.62f,
                center = Offset(size.width * 0.56f, size.height * 0.42f),
                style = Stroke(width = 24.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    VirtualEmvChip(isGold = false)
                    Text(
                        text = "IGN: $displayName • UID: $freeFireId",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "REWARDS",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }

            Column {
                Text(
                    text = "Convertible Reward Tokens (10 = 1 VT)",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$tokens Tokens  (VT $tokensInVt)",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                cardGroups.forEach { group ->
                    Text(
                        text = group,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayName.uppercase(),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "09/26  •  Tap to Convert →",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ContactlessArcsIcon() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        listOf(0.32f, 0.56f, 0.80f).forEach { factor ->
            val r = size.minDimension * factor
            drawArc(
                color = Color.White.copy(alpha = 0.85f),
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(-r * 0.45f, (size.height - r) / 2f),
                size = Size(r, r),
                style = stroke
            )
        }
    }
}

@Composable
private fun VirtualEmvChip(isGold: Boolean) {
    val colors = if (isGold) {
        listOf(Color(0xFFEBC67A), Color(0xFFC8913D), Color(0xFFE7BA64))
    } else {
        listOf(Color(0xFFE9EEF5), Color(0xFFC2CBD9), Color(0xFFDFE6F0))
    }
    Canvas(
        modifier = Modifier
            .size(width = 48.dp, height = 34.dp)
            .clip(RoundedCornerShape(7.dp))
    ) {
        drawRoundRect(
            brush = Brush.linearGradient(colors),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        val lineColor = Color.Black.copy(alpha = 0.22f)
        val w = size.width
        val h = size.height
        drawLine(lineColor, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = 1.dp.toPx())
        drawLine(lineColor, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = 1.dp.toPx())
        drawLine(lineColor, Offset(0f, h * 0.36f), Offset(w, h * 0.36f), strokeWidth = 1.dp.toPx())
        drawLine(lineColor, Offset(0f, h * 0.66f), Offset(w, h * 0.66f), strokeWidth = 1.dp.toPx())
    }
}

@Composable
private fun WalletQuickActionCircle(
    icon: ImageVector,
    label: String,
    isAccent: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val circleBg = if (isAccent) accentColor else if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val circleBorder = if (isAccent) accentColor else if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val iconTint = if (isAccent) Color.White else if (isDark) Color.White else Color(0xFF000000)
    val labelTint = if (isDark) VelorixTextSecondary else Color(0xFF6E6E73)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clickable(onClick = onClick).testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(
                    width = 0.5.dp,
                    color = circleBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            color = labelTint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BalanceLimitRow(label: String, value: String, valueColor: Color) {
    val isDark = LocalVelorixDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = if (isDark) VelorixTextSecondary else Color(0xFF6E6E73), fontSize = 14.sp)
        Text(text = value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WalletTransactionHistoryRow(
    tx: TransactionRecord,
    onClick: () -> Unit
) {
    val isDark = LocalVelorixDarkTheme.current
    val textPrimary = if (isDark) Color.White else Color(0xFF000000)
    val textMuted = if (isDark) VelorixTextMuted else Color(0xFF6E6E73)
    val badgeBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val blueTint = if (isDark) VelorixRoyalBlueBright else Color(0xFF007AFF)
    val greenTint = if (isDark) VelorixEmerald else Color(0xFF248A3D)
    val redTint = if (isDark) VelorixCoral else Color(0xFFD70015)

    val isTokenReward = tx.type.equals("DAILY_REWARD", ignoreCase = true)
    val isConversion = tx.type.equals("TOKEN_CONVERSION", ignoreCase = true)
    val isDebit = tx.isDebit

    val badgeIcon = when {
        isTokenReward || isConversion -> Icons.Rounded.AutoAwesome
        isDebit -> Icons.Rounded.NorthEast
        else -> Icons.Rounded.SouthWest
    }
    val badgeTint = when {
        isTokenReward || isConversion -> blueTint
        isDebit -> redTint
        else -> greenTint
    }
    val amountText = when {
        isTokenReward -> "+ ${tx.amount.toInt()} TKN"
        isDebit -> "- ${VelorixUtils.formatVt(tx.amount)}"
        else -> "+ ${VelorixUtils.formatVt(tx.amount)}"
    }
    val amountColor = when {
        isTokenReward -> blueTint
        isDebit -> redTint
        else -> greenTint
    }
    val timestampText = tx.createdAt?.toDate()?.time?.let { VelorixUtils.formatDateTime(it) } ?: "Just now"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("tx_row_${tx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = tx.type,
                        tint = badgeTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = tx.title,
                        color = textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$timestampText  • Tap for receipt",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = amountText,
                color = amountColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
    }
}
