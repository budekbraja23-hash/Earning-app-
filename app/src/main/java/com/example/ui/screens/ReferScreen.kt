package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppConstants
import com.example.data.ReferralRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BlueOutlinedButton
import com.example.ui.components.CoinPill
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.RoyalBlueButton
import com.example.ui.theme.CobaltRoyal
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg

@Composable
fun ReferScreen(
    profile: UserProfile,
    referralsState: UiState<List<ReferralRecord>>,
    isBusy: Boolean,
    onApplyCode: (String, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var friendCode by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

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
                    text = "Refer & Earn",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Hero Gift Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = NavyDeep
                ) {
                    Column {
                        val preview = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_refer_banner_1798700949039)
                        } else null
                        AsyncImage(
                            model = R.drawable.img_refer_banner_1798700949039,
                            contentDescription = "Refer and earn gift illustration",
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavyDeep)
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Doston ko Invite Karein",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldLight
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Jab dost aapka code use karein: aapko +${AppConstants.REFERRER_BONUS_COINS} Coins aur dost ko +${AppConstants.REFEREE_BONUS_COINS} Coins milte hain!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // My Referral Code Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Aapka Unique Referral Code",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, CobaltRoyal.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = profile.referralCode.ifBlank { "--------" },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    letterSpacing = 3.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(vertical = 14.dp)
                                    .testTag("my_referral_code_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BlueOutlinedButton(
                                text = "Copy Karein",
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Referral Code", profile.referralCode))
                                    onShowMessage("Code copy ho gaya: ${profile.referralCode}")
                                },
                                icon = Icons.Rounded.ContentCopy,
                                testTag = "copy_referral_code_button",
                                modifier = Modifier.weight(1f)
                            )
                            GoldPrimaryButton(
                                text = "Share Karein",
                                onClick = {
                                    val shareText = "RozKamao app par daily tasks aur quiz se reward coins paayein! Mera referral code use karein: ${profile.referralCode} (dono ko bonus coins milenge). Note: Guaranteed kamai ka daava nahi."
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Referral Code Share Karein"))
                                },
                                icon = Icons.Rounded.Share,
                                testTag = "share_referral_code_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Apply Friend's Code Card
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
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = CobaltRoyal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Dost ka Code Lagayein",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (profile.referralApplied) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = StatusApprovedBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = StatusApproved
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Aap pehle hi code (${profile.referredByCode}) apply kar chuke hain.",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = StatusApproved
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Ek account mein sirf ek baar dost ka referral code lagta hai. Apna khud ka code use nahi ho sakta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = friendCode,
                                onValueChange = {
                                    friendCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10)
                                    localError = null
                                },
                                label = { Text("Dost ka Referral Code") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_code_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            if (localError != null) {
                                Text(
                                    text = localError ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            RoyalBlueButton(
                                text = "Code Apply Karein (+${AppConstants.REFEREE_BONUS_COINS} Coins)",
                                onClick = {
                                    val clean = friendCode.trim().uppercase()
                                    when {
                                        !AppConstants.CODE_REGEX.matches(clean) ->
                                            localError = "6 se 10 letters/numbers ka sahi code daalein."
                                        clean == profile.referralCode ->
                                            localError = "Apna khud ka referral code use nahi kar sakte!"
                                        else -> {
                                            localError = null
                                            onApplyCode(clean) { friendCode = "" }
                                        }
                                    }
                                },
                                isLoading = isBusy,
                                icon = Icons.Rounded.CardGiftcard,
                                testTag = "apply_referral_button"
                            )
                        }
                    }
                }
            }

            // Referral Stats / List
            item {
                Text(
                    text = "Aapke Successful Referrals (${profile.referralCount})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            when (referralsState) {
                is UiState.Success -> {
                    if (referralsState.data.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Share,
                                title = "Abhi koi referral nahi",
                                subtitle = "Apna code doston ke saath share karein aur bonus coins kamaayein."
                            )
                        }
                    } else {
                        items(referralsState.data, key = { it.id }) { rec ->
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Dost ne code lagaya",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = AppConstants.formatTimestamp(rec.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    CoinPill(coins = rec.referrerBonus)
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            item {
                DisclaimerBanner(
                    text = "Fair Use Rule: Self-referral ya fake accounts banana strictly mana hai aur server security rules se blocked hai."
                )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
