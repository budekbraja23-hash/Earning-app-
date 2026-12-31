package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConstants
import com.example.data.CoinTransaction
import com.example.data.ReferralRecord
import com.example.data.RewardTask
import com.example.data.RozKamaoRepository
import com.example.data.TaskCompletion
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActionFeedback(
    val message: String,
    val isError: Boolean = false
)

class RozKamaoViewModel(
    private val repository: RozKamaoRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _profileReadyError = MutableStateFlow<String?>(null)
    val profileReadyError: StateFlow<String?> = _profileReadyError.asStateFlow()

    init {
        ensureProfile()
    }

    fun ensureProfile() {
        viewModelScope.launch {
            val result = repository.ensureUserProfile()
            _profileReadyError.value = result.exceptionOrNull()?.let { friendlyErrorMessage(it) }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeTasksState: StateFlow<UiState<List<RewardTask>>> =
        repository.observeActiveTasks()
            .map<List<RewardTask>, UiState<List<RewardTask>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val todayCompletedTaskIds: StateFlow<Set<String>> =
        repository.observeTaskCompletions(currentUserId)
            .map { list ->
                val today = AppConstants.currentIstDayKey()
                list.filter { it.dayKey == today }.map { it.taskId }.toSet()
            }
            .catch { error ->
                val fsError = findFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val transactionsState: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<CoinTransaction>, UiState<List<CoinTransaction>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId)
            .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myReferralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeMyReferrals(currentUserId)
            .map<List<ReferralRecord>, UiState<List<ReferralRecord>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showMessage(message: String, isError: Boolean = false) {
        _feedback.value = ActionFeedback(message, isError)
    }

    fun claimDailyBonus(profile: UserProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimDailyBonus(profile)
            _isBusy.value = false
            result.onSuccess { coins ->
                _feedback.value = ActionFeedback("Shaandaar! +$coins Coins daily bonus add ho gaya.")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun completeTask(
        task: RewardTask,
        watchedSeconds: Long = 0L,
        answerIndex: Int? = null,
        feedbackText: String? = null,
        onDone: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.completeTask(task, watchedSeconds, answerIndex, feedbackText)
            _isBusy.value = false
            result.onSuccess { coins ->
                _feedback.value = ActionFeedback("Badhai ho! Task poora hua, +$coins Coins add ho gaye.")
                onDone()
            }.onFailure { error ->
                val message = if (task.category == "quiz" &&
                    generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                    "Galat jawab ya task pehle hi claim ho chuka hai. Sahi option chunein!"
                } else {
                    friendlyErrorMessage(error)
                }
                _feedback.value = ActionFeedback(message, isError = true)
            }
        }
    }

    fun applyReferralCode(profile: UserProfile, rawCode: String, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.applyReferralCode(profile, rawCode)
            _isBusy.value = false
            result.onSuccess { coins ->
                _feedback.value = ActionFeedback("Referral lag gaya! Aapko +$coins aur dost ko +${AppConstants.REFERRER_BONUS_COINS} Coins mile.")
                onSuccess()
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun requestWithdrawal(
        profile: UserProfile,
        coins: Long,
        upiId: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.requestWithdrawal(profile, coins, upiId)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Withdrawal request submit ho gayi! Admin review ke baad status update hoga.")
                onSuccess()
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun updateProfile(displayName: String, upiId: String, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(displayName, upiId)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Profile save ho gaya!")
                onSuccess()
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private suspend fun handleStreamError(error: Throwable, emitError: suspend (String) -> Unit) {
        val firestoreError = findFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        emitError(friendlyErrorMessage(firestoreError ?: error))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
