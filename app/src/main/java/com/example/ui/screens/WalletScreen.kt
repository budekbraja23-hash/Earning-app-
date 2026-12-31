package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.CoinTransaction
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.CenteredLoader
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldCoinEmblem
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.WithdrawalStatusChip
import com.example.ui.theme.CobaltRoyal
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg

@Composable
fun WalletScreen(
    profile: UserProfile,
    transactionsState: UiState<List<CoinTransaction>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    isBusy: Boolean,
    onRequestWithdrawal: (Long, String, () -> Unit) -> Unit
) {
    var upiInput by remember(profile.uid) { mutableStateOf(profile.upiId) }
    var coinsInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Withdrawals, 1 = Coin History
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.upiId) {
        if (upiInput.isBlank() && profile.upiId.isNotBlank()) {
            upiInput = profile.upiId
        }
    }

    val parsedCoins = coinsInput.trim().toLongOrNull() ?: 0L
    val canWithdraw = profile.coinsBalance >= AppConstants.MIN_WITHDRAWAL_COINS

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Mera Wallet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Wallet Balance Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = NavyDeep
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(NavyDeep, CobaltRoyal)))
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Available Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${profile.coinsBalance} Coins",
                                style = MaterialTheme.typography.headlineLarge,
                                color = GoldLight,
                                modifier = Modifier.testTag("wallet_balance_text")
                            )
                            Text(
                                text = "Value: ${AppConstants.formatRupees(profile.coinsBalance)}  •  10 Coins = ₹1",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        GoldCoinEmblem(sizeDp = 54)
                    }
                }
            }

            // UPI Withdrawal Request Form
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = CobaltRoyal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "UPI Withdrawal Request",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "Minimum ${AppConstants.MIN_WITHDRAWAL_COINS} Coins (${AppConstants.formatRupees(AppConstants.MIN_WITHDRAWAL_COINS)}) zaroori hain. Request submit hone par coins reserve ho jaate hain; reject hone par wapas refund milte hain.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = upiInput,
                            onValueChange = {
                                upiInput = it
                                localError = null
                            },
                            label = { Text("UPI ID (jaise name@okaxis)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_upi_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        OutlinedTextField(
                            value = coinsInput,
                            onValueChange = { input ->
                                coinsInput = input.filter { it.isDigit() }
                                localError = null
                            },
                            label = { Text("Coins (Minimum 100)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            supportingText = {
                                if (parsedCoins > 0) {
                                    Text("Payout value: ${AppConstants.formatRupees(parsedCoins)}")
                                } else {
                                    Text("Available: ${profile.coinsBalance} coins")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_coins_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        if (localError != null) {
                            Text(
                                text = localError ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        GoldPrimaryButton(
                            text = if (canWithdraw) "Withdrawal Request Bhejein" else "Min 100 Coins Chahiye (${profile.coinsBalance}/100)",
                            onClick = {
                                val cleanUpi = upiInput.trim().lowercase()
                                when {
                                    !AppConstants.UPI_REGEX.matches(cleanUpi) ->
                                        localError = "Sahi UPI ID daalein (jaise ravi@ybl)."
                                    parsedCoins < AppConstants.MIN_WITHDRAWAL_COINS ->
                                        localError = "Kam se kam 100 coins daalein."
                                    parsedCoins > profile.coinsBalance ->
                                        localError = "Aapke balance se zyada coins nahi nikal sakte."
                                    else -> {
                                        localError = null
                                        onRequestWithdrawal(parsedCoins, cleanUpi) {
                                            coinsInput = ""
                                            selectedTab = 0
                                        }
                                    }
                                }
                            },
                            enabled = canWithdraw,
                            isLoading = isBusy,
                            icon = Icons.Rounded.Send,
                            testTag = "submit_withdrawal_button"
                        )
                    }
                }
            }

            // Tabs: Requests vs Coin History
            item {
                SecondaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Requests", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("wallet_tab_requests")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Coins History", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("wallet_tab_history")
                    )
                }
            }

            if (selectedTab == 0) {
                when (withdrawalsState) {
                    is UiState.Loading -> item { CenteredLoader("Requests load ho rahi hain...") }
                    is UiState.Error -> item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Requests load nahi hui",
                            subtitle = withdrawalsState.message
                        )
                    }
                    is UiState.Success -> {
                        if (withdrawalsState.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = "Abhi koi withdrawal request nahi",
                                    subtitle = "100 coins poore hone par upar se UPI withdrawal request bhejein."
                                )
                            }
                        } else {
                            items(withdrawalsState.data, key = { it.id }) { req ->
                                WithdrawalItemCard(request = req)
                            }
                        }
                    }
                }
            } else {
                when (transactionsState) {
                    is UiState.Loading -> item { CenteredLoader("History load ho rahi hai...") }
                    is UiState.Error -> item {
                        EmptyStateCard(
                            icon = Icons.Rounded.History,
                            title = "History load nahi hui",
                            subtitle = transactionsState.message
                        )
                    }
                    is UiState.Success -> {
                        if (transactionsState.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.History,
                                    title = "Abhi koi coin entry nahi",
                                    subtitle = "Daily bonus ya pehla task poora karke history shuru karein."
                                )
                            }
                        } else {
                            items(transactionsState.data, key = { it.id }) { tx ->
                                TransactionItemCard(tx = tx)
                            }
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "Shartein: UPI withdrawals manual verification ke baad process hote hain (status: pending, approved, rejected). Galat UPI ya unfair activity par request reject ho sakti hai aur coins wallet mein refund kiye jaate hain."
                )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun WithdrawalItemCard(request: WithdrawalRequest) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${request.coins} Coins (${AppConstants.formatRupees(request.coins)})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "UPI: ${request.upiId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WithdrawalStatusChip(status = request.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = AppConstants.formatTimestamp(request.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.adminNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "Admin note: ${request.adminNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionItemCard(tx: CoinTransaction) {
    val isCredit = tx.amount > 0
    val tint = if (isCredit) StatusApproved else StatusRejected
    val bg = if (isCredit) StatusApprovedBg else StatusRejectedBg

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = if (isCredit) "Credit" else "Debit",
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = AppConstants.formatTimestamp(tx.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isCredit) "+${tx.amount}" else "${tx.amount}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}
