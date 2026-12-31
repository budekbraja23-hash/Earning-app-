package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayLesson
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppConstants
import com.example.data.RewardTask
import com.example.data.UserProfile
import com.example.ui.components.CoinPill
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GoldCoinEmblem
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.CobaltBright
import com.example.ui.theme.CobaltRoyal
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg

@Composable
fun HomeScreen(
    profile: UserProfile,
    activeTasks: List<RewardTask>,
    completedTaskIds: Set<String>,
    isBusy: Boolean,
    onClaimDailyBonus: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToRefer: () -> Unit,
    onNavigateToTerms: () -> Unit
) {
    val todayKey = AppConstants.currentIstDayKey()
    val bonusClaimedToday = profile.lastDailyBonusDay >= todayKey
    val firstName = profile.displayName.trim().substringBefore(" ").ifBlank { "Dost" }
    val pendingTaskCount = activeTasks.count { it.id !in completedTaskIds }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Namaste, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Aaj ke tasks poore karein aur coins jama karein",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = GoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${profile.streakCount} din",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Hero Balance Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_balance_card"),
                    shape = RoundedCornerShape(26.dp),
                    color = NavyDeep,
                    shadowElevation = 6.dp
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_hero_banner_1798700948783)
                        } else null
                        AsyncImage(
                            model = R.drawable.img_hero_banner_1798700948783,
                            contentDescription = "Balance card background",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize(),
                            alpha = 0.48f
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Aapka Coins Balance",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = GoldPrimary.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "10 Coins = ₹1",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GoldCoinEmblem(sizeDp = 50)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "${profile.coinsBalance}",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = GoldLight,
                                        modifier = Modifier.testTag("home_coins_balance")
                                    )
                                    Text(
                                        text = "Anumaan value: ${AppConstants.formatRupees(profile.coinsBalance)}  •  Min payout: 100 coins (₹10)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniStatTile(
                                    label = "Total Kamai",
                                    value = "${profile.totalEarnedCoins} coins",
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatTile(
                                    label = "Withdrawn",
                                    value = "${profile.totalWithdrawnCoins} coins",
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatTile(
                                    label = "Referrals",
                                    value = "${profile.referralCount} dost",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Daily Bonus Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.5.dp,
                        if (bonusClaimedToday) StatusApproved.copy(alpha = 0.4f) else GoldPrimary.copy(alpha = 0.7f)
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (bonusClaimedToday) StatusApprovedBg
                                            else GoldPrimary.copy(alpha = 0.18f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (bonusClaimedToday) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                        contentDescription = "Daily Bonus",
                                        tint = if (bonusClaimedToday) StatusApproved else GoldPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Daily Check-in Bonus",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (bonusClaimedToday) {
                                            "Aaj ka bonus claim ho chuka hai. Kal phir aayein!"
                                        } else {
                                            "Roz ek baar +${AppConstants.DAILY_BONUS_COINS} Coins muft claim karein"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            CoinPill(coins = AppConstants.DAILY_BONUS_COINS)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        GoldPrimaryButton(
                            text = if (bonusClaimedToday) "Aaj Claim Ho Gaya ✓" else "Daily Bonus Claim Karein (+10 Coins)",
                            onClick = onClaimDailyBonus,
                            enabled = !bonusClaimedToday,
                            isLoading = isBusy && !bonusClaimedToday,
                            icon = if (bonusClaimedToday) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                            testTag = "claim_daily_bonus_button"
                        )
                    }
                }
            }

            // Quick Actions
            item {
                Text(
                    text = "Jaldi Shuru Karein",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Rounded.PlayLesson,
                        title = "Tasks",
                        subtitle = if (pendingTaskCount > 0) "$pendingTaskCount baki" else "Sab done",
                        accent = CobaltBright,
                        onClick = onNavigateToTasks,
                        testTag = "home_quick_tasks",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Wallet",
                        subtitle = "UPI payout",
                        accent = GoldPrimary,
                        onClick = onNavigateToWallet,
                        testTag = "home_quick_wallet",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.Share,
                        title = "Refer",
                        subtitle = "+${AppConstants.REFERRER_BONUS_COINS} coins",
                        accent = StatusApproved,
                        onClick = onNavigateToRefer,
                        testTag = "home_quick_refer",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Transparent Rules Summary & No Guaranteed Income Notice
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTerms() }
                        .testTag("home_terms_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = CobaltRoyal,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Coins Value aur Withdrawal Shartein",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "• 10 Coins = ₹1 (yeh app ke reward points hain)\n• Minimum withdrawal: 100 Coins (₹10) UPI ke through\n• Har withdrawal request admin verification ke baad approve/reject hoti hai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "Zaroori Soochna: RozKamao kisi bhi guaranteed ya fixed kamai ka daava nahi karta. Coins sirf valid tasks, bonus aur fair referrals par server verification ke baad milte hain."
                )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
