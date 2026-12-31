package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalPolicyScreen(
    isPrivacyDefault: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isPrivacyDefault) "Privacy Policy" else "Terms & Withdrawal Rules",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Wapas jayein",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    PolicySectionCard(
                        title = "1. Coins ki Value (Transparent Rate)",
                        body = "RozKamao mein coins sirf app ke internal reward points hain.\n• Fixed conversion rate: 10 Coins = ₹1\n• Example: 100 Coins = ₹10\n• Coins ka koi interest nahi milta aur ye kisi investment ya job ki tarah nahi hain."
                    )
                }
                item {
                    PolicySectionCard(
                        title = "2. Koi Guaranteed Kamai Nahi",
                        body = "RozKamao kisi bhi user se fixed, daily ya guaranteed kamai ka daava nahi karta. Aapke coins aapki valid activity, available tasks aur admin review par nirbhar karte hain. Tasks aur bonus amounts samay ke saath badal sakte hain."
                    )
                }
                item {
                    PolicySectionCard(
                        title = "3. Withdrawal ki Shartein",
                        body = "• Minimum withdrawal limit: 100 Coins (₹10).\n• Payout sirf valid UPI ID (jaise name@okaxis, name@ybl) par request kiya ja sakta hai.\n• Request submit karte hi coins reserve ho jaate hain aur status 'Pending' dikhta hai.\n• Admin jaanch ke baad status 'Approved' ya 'Rejected' karta hai.\n• Request reject hone par reserved coins automatically aapke wallet mein refund kar diye jaate hain."
                    )
                }
                item {
                    PolicySectionCard(
                        title = "4. Fair Use & Security Rules",
                        body = "• Har daily bonus aur har task din mein sirf ek baar (IST calendar day) claim kiya ja sakta hai.\n• Quiz ka sahi jawab, video timer aur feedback length server rules se verify hote hain.\n• Users apna khud ka referral code use nahi kar sakte.\n• Fake accounts, automation ya unfair activity par account ya withdrawal reject kiya ja sakta hai."
                    )
                }
                item {
                    PolicySectionCard(
                        title = "5. Privacy Policy (Data Suraksha)",
                        body = "• Google Sign-In ke zariye hum sirf aapka Naam, Email aur Profile Photo lete hain taaki aapka account aur wallet safe rahe.\n• Aapka UPI ID sirf aapke khud ke withdrawal requests process karne ke liye save hota hai.\n• Hum kabhi bhi aapka UPI PIN, OTP ya bank password nahi maangte.\n• Aapka data Google Firebase Auth aur Firestore ke server security rules se surakshit hai aur sirf aap ya verified admin hi zaroori details dekh sakte hain."
                    )
                }
                item {
                    PolicySectionCard(
                        title = "6. Support & Account Help",
                        body = "Kisi bhi sawaal, payout status ya account data deletion request ke liye sampark karein:\n${AppConstants.ADMIN_EMAIL}"
                    )
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = GoldPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Last updated: December 2026 • RozKamao Terms & Privacy",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
