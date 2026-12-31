package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object AppConstants {
    const val ADMIN_EMAIL = "budekbraja23@gmail.com"
    const val COINS_PER_RUPEE = 10
    const val MIN_WITHDRAWAL_COINS = 100L
    const val DAILY_BONUS_COINS = 10L
    const val REFEREE_BONUS_COINS = 20L
    const val REFERRER_BONUS_COINS = 25L

    private const val IST_OFFSET_MS = 19_800_000L
    private const val DAY_MS = 86_400_000L

    val UPI_REGEX = Regex("^[a-zA-Z0-9.\\-_]{2,64}@[a-zA-Z]{2,32}$")
    val CODE_REGEX = Regex("^[A-Z0-9]{6,10}$")

    fun currentIstDayKey(nowMs: Long = System.currentTimeMillis()): Long {
        return (nowMs + IST_OFFSET_MS) / DAY_MS
    }

    fun coinsToRupees(coins: Long): Double = coins / COINS_PER_RUPEE.toDouble()

    fun formatRupees(coins: Long): String {
        val value = coinsToRupees(coins)
        return if (value % 1.0 == 0.0) {
            "₹${value.toLong()}"
        } else {
            String.format(Locale.US, "₹%.1f", value)
        }
    }

    fun formatTimestamp(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Abhi"
        val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN"))
        formatter.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return formatter.format(date)
    }

    fun isAdminEmail(email: String?, isVerified: Boolean): Boolean {
        return isVerified && email.equals(ADMIN_EMAIL, ignoreCase = false)
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val upiId: String = "",
    val coinsBalance: Long = 0L,
    val totalEarnedCoins: Long = 0L,
    val totalWithdrawnCoins: Long = 0L,
    val streakCount: Long = 0L,
    val lastDailyBonusDay: Long = 0L,
    val lastActionType: String = "init",
    val lastActionRef: String = "init",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referralApplied: Boolean = false,
    val referralCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "video", // "video", "quiz", "feedback"
    val rewardCoins: Long = 10L,
    val active: Boolean = true,
    val requiredSeconds: Long = 15L,
    val videoTipHeadline: String = "",
    val videoTipPoints: String = "",
    val quizQuestion: String = "",
    val quizOptions: List<String> = emptyList(),
    val createdByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val dayKey: Long = 0L,
    val category: String = "",
    val rewardCoins: Long = 0L,
    val watchedSeconds: Long = 0L,
    val answerIndex: Long = 0L,
    val feedbackText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "",
    val amount: Long = 0L,
    val title: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val coins: Long = 0L,
    val rupeeAmount: Double = 0.0,
    val upiId: String = "",
    val status: String = "pending", // "pending", "approved", "rejected"
    val adminNote: String = "",
    val reviewedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val refereeUid: String = "",
    val referrerUid: String = "",
    val code: String = "",
    val refereeBonus: Long = 0L,
    val referrerBonus: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
