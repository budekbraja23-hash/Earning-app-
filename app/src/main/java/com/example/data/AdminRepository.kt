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

class AdminRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireAdminEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin login zaroori hai.")
        check(AppConstants.isAdminEmail(user.email, user.isEmailVerified)) {
            "Sirf verified admin email ko access hai."
        }
        return user.email ?: AppConstants.ADMIN_EMAIL
    }

    fun observeAllTasks(): Flow<List<RewardTask>> =
        db.collection("tasks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RewardTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "tasks")
                throw error
            }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.coinsBalance }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                throw error
            }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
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
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "withdrawals")
                throw error
            }

    suspend fun addTask(
        title: String,
        description: String,
        category: String,
        rewardCoins: Long,
        requiredSeconds: Long = 15L,
        videoTipHeadline: String = "",
        videoTipPoints: String = "",
        quizQuestion: String = "",
        quizOptions: List<String> = emptyList(),
        correctOptionIndex: Int = 0
    ): Result<Unit> = try {
        val adminEmail = requireAdminEmail()
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        require(cleanTitle.length in 3..80) { "Title 3 se 80 akshar ka ho." }
        require(cleanDesc.length in 5..300) { "Description 5 se 300 akshar ka ho." }
        require(category in listOf("video", "quiz", "feedback")) { "Invalid category." }
        require(rewardCoins in 1L..200L) { "Reward 1 se 200 coins ke beech ho." }

        val taskRef = db.collection("tasks").document()
        val payload = mutableMapOf<String, Any>(
            "title" to cleanTitle,
            "description" to cleanDesc,
            "category" to category,
            "rewardCoins" to rewardCoins,
            "active" to true,
            "createdByEmail" to adminEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val batch = db.batch()
        when (category) {
            "video" -> {
                payload["requiredSeconds"] = requiredSeconds.coerceIn(5L, 180L)
                if (videoTipHeadline.isNotBlank()) payload["videoTipHeadline"] = videoTipHeadline.trim().take(120)
                if (videoTipPoints.isNotBlank()) payload["videoTipPoints"] = videoTipPoints.trim().take(600)
            }
            "quiz" -> {
                val options = quizOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                require(quizQuestion.trim().length in 5..240) { "Quiz sawal 5-240 akshar ka ho." }
                require(options.size >= 2) { "Kam se kam 2 options daalein." }
                val safeCorrect = correctOptionIndex.coerceIn(0, options.lastIndex)
                payload["quizQuestion"] = quizQuestion.trim()
                payload["quizOptions"] = options
                batch.set(
                    db.collection("task_answers").document(taskRef.id),
                    mapOf(
                        "correctOptionIndex" to safeCorrect.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.set(taskRef, payload)
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "tasks")
        Result.failure(e)
    }

    suspend fun toggleTaskActive(taskId: String, active: Boolean): Result<Unit> = try {
        requireAdminEmail()
        db.collection("tasks").document(taskId).update(
            mapOf(
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "tasks/$taskId")
        Result.failure(e)
    }

    suspend fun deleteTask(taskId: String, category: String): Result<Unit> = try {
        requireAdminEmail()
        db.batch().apply {
            delete(db.collection("tasks").document(taskId))
            if (category == "quiz") {
                delete(db.collection("task_answers").document(taskId))
            }
        }.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "tasks/$taskId")
        Result.failure(e)
    }

    suspend fun seedStarterTasks(): Result<Int> = try {
        val adminEmail = requireAdminEmail()
        val batch = db.batch()

        val v1 = db.collection("tasks").document("starter_video_intro")
        batch.set(
            v1,
            mapOf(
                "title" to "RozKamao Safe Guide Video",
                "description" to "15 second ka chhota guide dekhein aur coins aur UPI niyam samjhein.",
                "category" to "video",
                "rewardCoins" to 15L,
                "active" to true,
                "requiredSeconds" to 15L,
                "videoTipHeadline" to "Transparent Reward System",
                "videoTipPoints" to "10 Coins = ₹1 (fixed value)\nMinimum withdrawal: 100 Coins = ₹10\nHar task din mein sirf ek baar claim hota hai",
                "createdByEmail" to adminEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val v2 = db.collection("tasks").document("starter_video_upi")
        batch.set(
            v2,
            mapOf(
                "title" to "Digital Safety Tips Video",
                "description" to "20 second ka online suraksha video dekhein — UPI PIN kabhi share na karein.",
                "category" to "video",
                "rewardCoins" to 20L,
                "active" to true,
                "requiredSeconds" to 20L,
                "videoTipHeadline" to "Apna UPI Secure Rakhein",
                "videoTipPoints" to "Sirf apna UPI ID save karein, PIN ya OTP kabhi nahi\nWithdrawal request admin review ke baad process hoti hai\nKoi bhi app guaranteed kamai ka daava nahi kar sakta",
                "createdByEmail" to adminEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val q1 = db.collection("tasks").document("starter_quiz_gk")
        batch.set(
            q1,
            mapOf(
                "title" to "Aaj Ka Bharat GK Quiz",
                "description" to "Aasan sawaal ka sahi jawab dein aur daily quiz coins paayein.",
                "category" to "quiz",
                "rewardCoins" to 20L,
                "active" to true,
                "quizQuestion" to "Bharat ka national flower kaunsa hai?",
                "quizOptions" to listOf("Gulaab (Rose)", "Kamal (Lotus)", "Surajmukhi (Sunflower)", "Genda (Marigold)"),
                "createdByEmail" to adminEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("task_answers").document(q1.id),
            mapOf(
                "correctOptionIndex" to 1L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val f1 = db.collection("tasks").document("starter_feedback_app")
        batch.set(
            f1,
            mapOf(
                "title" to "App Improvement Feedback",
                "description" to "RozKamao ko behtar banane ke liye apna sujhav likhein (min 10 akshar).",
                "category" to "feedback",
                "rewardCoins" to 10L,
                "active" to true,
                "createdByEmail" to adminEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()
        Result.success(4)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "tasks")
        Result.failure(e)
    }

    suspend fun approveWithdrawal(request: WithdrawalRequest, note: String): Result<Unit> = try {
        val adminEmail = requireAdminEmail()
        require(request.status == "pending") { "Yeh request pehle hi process ho chuki hai." }
        val cleanNote = note.trim().ifBlank { "UPI payout approved." }.take(240)
        val wdRef = db.collection("withdrawals").document(request.id)
        val userRef = db.collection("users").document(request.userId)

        db.batch().apply {
            update(
                wdRef,
                mapOf(
                    "status" to "approved",
                    "adminNote" to cleanNote,
                    "reviewedByEmail" to adminEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            update(
                userRef,
                mapOf(
                    "totalWithdrawnCoins" to FieldValue.increment(request.coins),
                    "lastActionType" to "withdrawal_approve",
                    "lastActionRef" to request.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${request.id}")
        Result.failure(e)
    }

    suspend fun rejectWithdrawal(request: WithdrawalRequest, note: String): Result<Unit> = try {
        val adminEmail = requireAdminEmail()
        require(request.status == "pending") { "Yeh request pehle hi process ho chuki hai." }
        val cleanNote = note.trim().ifBlank { "Request reject hui. Coins wallet mein refund kiye gaye." }.take(240)
        val wdRef = db.collection("withdrawals").document(request.id)
        val userRef = db.collection("users").document(request.userId)
        val refundTxRef = userRef.collection("transactions").document("refund_${request.id}")

        db.batch().apply {
            update(
                wdRef,
                mapOf(
                    "status" to "rejected",
                    "adminNote" to cleanNote,
                    "reviewedByEmail" to adminEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            set(
                refundTxRef,
                mapOf(
                    "userId" to request.userId,
                    "type" to "withdrawal_refund",
                    "amount" to request.coins,
                    "title" to "Withdrawal Refund (Rejected)",
                    "referenceId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(request.coins),
                    "lastActionType" to "withdrawal_refund",
                    "lastActionRef" to request.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${request.id}")
        Result.failure(e)
    }
}
