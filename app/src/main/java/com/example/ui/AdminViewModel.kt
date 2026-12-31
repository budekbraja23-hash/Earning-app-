package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.RewardTask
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

class AdminViewModel(
    private val repository: AdminRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    val tasksState: StateFlow<UiState<List<RewardTask>>> =
        repository.observeAllTasks()
            .map<List<RewardTask>, UiState<List<RewardTask>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeAllWithdrawals()
            .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(error) { emit(UiState.Error(it)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun clearFeedback() {
        _feedback.value = null
    }

    fun addTask(
        title: String,
        description: String,
        category: String,
        rewardCoins: Long,
        requiredSeconds: Long,
        videoTipHeadline: String,
        videoTipPoints: String,
        quizQuestion: String,
        quizOptions: List<String>,
        correctOptionIndex: Int,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addTask(
                title, description, category, rewardCoins, requiredSeconds,
                videoTipHeadline, videoTipPoints, quizQuestion, quizOptions, correctOptionIndex
            )
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Naya task successfully add ho gaya!")
                onSuccess()
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun toggleTaskActive(task: RewardTask) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.toggleTaskActive(task.id, !task.active)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback(if (!task.active) "Task active kar diya gaya." else "Task pause kar diya gaya.")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun deleteTask(task: RewardTask) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTask(task.id, task.category)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Task delete ho gaya.")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun seedStarterTasks() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedStarterTasks()
            _isBusy.value = false
            result.onSuccess { count ->
                _feedback.value = ActionFeedback("$count starter tasks (Video, Quiz, Feedback) add ho gaye!")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun approveWithdrawal(request: WithdrawalRequest, note: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveWithdrawal(request, note)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Request approve ho gayi!")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    fun rejectWithdrawal(request: WithdrawalRequest, note: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectWithdrawal(request, note)
            _isBusy.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Request reject hui aur coins user ko refund ho gaye.")
            }.onFailure { error ->
                _feedback.value = ActionFeedback(friendlyErrorMessage(error), isError = true)
            }
        }
    }

    private suspend fun handleStreamError(error: Throwable, emitError: suspend (String) -> Unit) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emitError(friendlyErrorMessage(firestoreError ?: error))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
