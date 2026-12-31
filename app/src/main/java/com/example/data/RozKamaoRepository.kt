package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class RozKamaoRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pehle Google se login karein.")

    private fun generateReferralCode(uid: String, salt: Int = 0): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$uid:$salt:RK".toByteArray())
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (0 until 6).joinToString("") { idx ->
            val value = digest[idx].toInt() and 0xFF
            alphabet[value % alphabet.length].toString()
        }
        return "RK$suffix"
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeActiveTasks(): Flow<List<RewardTask>> =
        db.collection("tasks")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RewardTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "tasks")
                }
                throw error
            }

    fun observeTaskCompletions(userId: String): Flow<List<TaskCompletion>> =
        db.collection("users").document(userId).collection("task_completions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TaskCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/task_completions")
                }
                throw error
            }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/transactions")
                }
                throw error
            }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "withdrawals")
                }
                throw error
            }

    fun observeMyReferrals(userId: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerUid", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "referrals")
                }
                throw error
            }

    suspend fun ensureUserProfile(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("User logged in nahi hai."))
        val uid = currentUser.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            if (existing.exists()) return Result.success(Unit)

            var chosenCode = generateReferralCode(uid, 0)
            for (attempt in 1..4) {
                val codeDoc = db.collection("referral_codes").document(chosenCode).get().await()
                if (!codeDoc.exists()) break
                chosenCode = generateReferralCode(uid, attempt)
            }

            val displayName = (currentUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: currentUser.email?.substringBefore("@")
                ?: "RozKamao User").take(80)
            val email = (currentUser.email?.trim()?.takeIf { it.isNotEmpty() } ?: "user@example.com").take(120)
            val photoUrl = currentUser.photoUrl?.toString()?.take(500)

            val userPayload = mutableMapOf<String, Any>(
                "uid" to uid,
                "displayName" to displayName,
                "email" to email,
                "upiId" to "",
                "coinsBalance" to 0L,
                "totalEarnedCoins" to 0L,
                "totalWithdrawnCoins" to 0L,
                "streakCount" to 0L,
                "lastDailyBonusDay" to 0L,
                "lastActionType" to "init",
                "lastActionRef" to "init",
                "referralCode" to chosenCode,
                "referredByCode" to "",
                "referralApplied" to false,
                "referralCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                userPayload["photoUrl"] = photoUrl
            }

            val codePayload = mapOf(
                "ownerUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.batch().apply {
                set(db.collection("referral_codes").document(chosenCode), codePayload)
                set(userRef, userPayload)
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, upiId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Pehle login karein."))
        return try {
            val cleanName = displayName.trim()
            val cleanUpi = upiId.trim().lowercase()
            require(cleanName.length in 1..80) { "Naam 1 se 80 akshar ke beech hona chahiye." }
            require(cleanUpi.isEmpty() || AppConstants.UPI_REGEX.matches(cleanUpi)) {
                "Sahi UPI ID daalein (jaise name@upi)."
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "upiId" to cleanUpi,
                    "lastActionType" to "profile_update",
                    "lastActionRef" to "profile",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(profile: UserProfile): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val dayKey = AppConstants.currentIstDayKey()
            val dayKeyStr = dayKey.toString()
            if (profile.lastDailyBonusDay >= dayKey) {
                return Result.failure(IllegalStateException("Aaj ka daily bonus pehle hi claim ho chuka hai!"))
            }
            val newStreak = if (profile.lastDailyBonusDay == dayKey - 1L) {
                (profile.streakCount + 1L).coerceAtMost(3650L)
            } else {
                1L
            }

            val userRef = db.collection("users").document(uid)
            val claimRef = userRef.collection("daily_claims").document(dayKeyStr)
            val txRef = userRef.collection("transactions").document("bonus_$dayKeyStr")

            db.batch().apply {
                set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "dayKey" to dayKey,
                        "rewardCoins" to AppConstants.DAILY_BONUS_COINS,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "daily_bonus",
                        "amount" to AppConstants.DAILY_BONUS_COINS,
                        "title" to "Daily Check-in Bonus (Day $newStreak)",
                        "referenceId" to dayKeyStr,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    userRef,
                    mapOf(
                        "coinsBalance" to FieldValue.increment(AppConstants.DAILY_BONUS_COINS),
                        "totalEarnedCoins" to FieldValue.increment(AppConstants.DAILY_BONUS_COINS),
                        "streakCount" to newStreak,
                        "lastDailyBonusDay" to dayKey,
                        "lastActionType" to "daily_bonus",
                        "lastActionRef" to dayKeyStr,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(AppConstants.DAILY_BONUS_COINS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/daily_claims")
            Result.failure(e)
        }
    }

    suspend fun completeTask(
        task: RewardTask,
        watchedSeconds: Long = 0L,
        answerIndex: Int? = null,
        feedbackText: String? = null
    ): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            require(task.id.isNotBlank()) { "Invalid task ID." }
            val dayKey = AppConstants.currentIstDayKey()
            val completionId = "${task.id}_$dayKey"

            val compPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "taskId" to task.id,
                "dayKey" to dayKey,
                "category" to task.category,
                "rewardCoins" to task.rewardCoins,
                "createdAt" to FieldValue.serverTimestamp()
            )
            when (task.category) {
                "video" -> {
                    require(watchedSeconds >= task.requiredSeconds) {
                        "Video kam se kam ${task.requiredSeconds} second poora dekhein."
                    }
                    compPayload["watchedSeconds"] = watchedSeconds
                }
                "quiz" -> {
                    require(answerIndex != null && answerIndex in 0..3) {
                        "Kripya quiz ka ek jawab chunein."
                    }
                    compPayload["answerIndex"] = answerIndex.toLong()
                }
                "feedback" -> {
                    val cleanText = feedbackText?.trim().orEmpty()
                    require(cleanText.length in 10..500) {
                        "Feedback kam se kam 10 akshar ka likhein."
                    }
                    compPayload["feedbackText"] = cleanText
                }
            }

            val userRef = db.collection("users").document(uid)
            val compRef = userRef.collection("task_completions").document(completionId)
            val txRef = userRef.collection("transactions").document("task_$completionId")
            val txTitle = "${task.category.replaceFirstChar { it.uppercase() }}: ${task.title}".take(120)

            db.batch().apply {
                set(compRef, compPayload)
                set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "task_reward",
                        "amount" to task.rewardCoins,
                        "title" to txTitle,
                        "referenceId" to completionId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    userRef,
                    mapOf(
                        "coinsBalance" to FieldValue.increment(task.rewardCoins),
                        "totalEarnedCoins" to FieldValue.increment(task.rewardCoins),
                        "lastActionType" to "task_reward",
                        "lastActionRef" to completionId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(task.rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/task_completions")
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(profile: UserProfile, rawCode: String): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val code = rawCode.trim().uppercase()
            if (profile.referralApplied) {
                return Result.failure(IllegalStateException("Aap pehle hi ek referral code use kar chuke hain."))
            }
            require(AppConstants.CODE_REGEX.matches(code)) {
                "Sahi referral code daalein (6-10 letters/numbers)."
            }
            if (code == profile.referralCode) {
                return Result.failure(IllegalArgumentException("Apna khud ka referral code use nahi kar sakte!"))
            }

            val codeDoc = db.collection("referral_codes").document(code).get().await()
            if (!codeDoc.exists()) {
                return Result.failure(IllegalArgumentException("Yeh referral code maujood nahi hai."))
            }
            val referrerUid = codeDoc.getString("ownerUid")
                ?: return Result.failure(IllegalStateException("Invalid referral record."))
            if (referrerUid == uid) {
                return Result.failure(IllegalArgumentException("Apna khud ka referral code use nahi kar sakte!"))
            }

            val myRef = db.collection("users").document(uid)
            val referrerRef = db.collection("users").document(referrerUid)
            val referralRef = db.collection("referrals").document(uid)
            val myTxRef = myRef.collection("transactions").document("ref_join_$uid")
            val referrerTxRef = referrerRef.collection("transactions").document("ref_earn_$uid")

            db.batch().apply {
                set(
                    referralRef,
                    mapOf(
                        "refereeUid" to uid,
                        "referrerUid" to referrerUid,
                        "code" to code,
                        "refereeBonus" to AppConstants.REFEREE_BONUS_COINS,
                        "referrerBonus" to AppConstants.REFERRER_BONUS_COINS,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    myTxRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "referral_bonus",
                        "amount" to AppConstants.REFEREE_BONUS_COINS,
                        "title" to "Referral Bonus ($code)",
                        "referenceId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    referrerTxRef,
                    mapOf(
                        "userId" to referrerUid,
                        "type" to "referrer_credit",
                        "amount" to AppConstants.REFERRER_BONUS_COINS,
                        "title" to "Dost Referral Bonus",
                        "referenceId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    myRef,
                    mapOf(
                        "coinsBalance" to FieldValue.increment(AppConstants.REFEREE_BONUS_COINS),
                        "totalEarnedCoins" to FieldValue.increment(AppConstants.REFEREE_BONUS_COINS),
                        "referredByCode" to code,
                        "referralApplied" to true,
                        "lastActionType" to "referral_bonus",
                        "lastActionRef" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                // Uses FieldValue.increment so referee never reads referrer's private profile
                update(
                    referrerRef,
                    mapOf(
                        "coinsBalance" to FieldValue.increment(AppConstants.REFERRER_BONUS_COINS),
                        "totalEarnedCoins" to FieldValue.increment(AppConstants.REFERRER_BONUS_COINS),
                        "referralCount" to FieldValue.increment(1L),
                        "lastActionType" to "referrer_credit",
                        "lastActionRef" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(AppConstants.REFEREE_BONUS_COINS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        profile: UserProfile,
        coins: Long,
        upiId: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val cleanUpi = upiId.trim().lowercase()
            require(coins >= AppConstants.MIN_WITHDRAWAL_COINS) {
                "Minimum ${AppConstants.MIN_WITHDRAWAL_COINS} coins (${AppConstants.formatRupees(AppConstants.MIN_WITHDRAWAL_COINS)}) zaroori hain."
            }
            require(coins <= profile.coinsBalance) {
                "Aapke paas itne coins nahi hain."
            }
            require(AppConstants.UPI_REGEX.matches(cleanUpi)) {
                "Sahi UPI ID daalein (jaise name@ybl ya name@okaxis)."
            }

            val wdRef = db.collection("withdrawals").document()
            val requestId = wdRef.id
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document("wd_$requestId")
            val rupeeAmount = AppConstants.coinsToRupees(coins)

            db.batch().apply {
                set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to profile.email,
                        "userName" to profile.displayName.take(80),
                        "coins" to coins,
                        "rupeeAmount" to rupeeAmount,
                        "upiId" to cleanUpi,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "withdrawal_request",
                        "amount" to -coins,
                        "title" to "UPI Withdrawal ($cleanUpi)".take(120),
                        "referenceId" to requestId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    userRef,
                    mapOf(
                        "coinsBalance" to FieldValue.increment(-coins),
                        "lastActionType" to "withdrawal_request",
                        "lastActionRef" to requestId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals")
            Result.failure(e)
        }
    }
}
