package com.example.ui.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.lock.AppLockManager
import com.example.data.lock.PatternCheckResult
import com.example.data.lock.PatternValidationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppLockMode {
    UNLOCK,
    SETUP_NEW,
    CONFIRM_NEW
}

data class AppLockUiState(
    val mode: AppLockMode = AppLockMode.UNLOCK,
    val enteredCount: Int = 0,
    val statusMessage: LockStatusMessage? = null,
    val lockoutSeconds: Long = 0L,
    val isVerifying: Boolean = false
)

enum class LockStatusMessage {
    MIN_DOTS,
    WRONG_PATTERN,
    MISMATCH,
    LOCKED_OUT
}

class AppLockViewModel(
    val appLockManager: AppLockManager,
    initialMode: AppLockMode
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppLockUiState(mode = initialMode))
    val uiState: StateFlow<AppLockUiState> = _uiState.asStateFlow()

    private var firstDraftPattern: List<Int>? = null
    private var lockoutTimerJob: Job? = null

    init {
        refreshLockout()
    }

    fun refreshLockout() {
        val rem = appLockManager.remainingLockoutSeconds()
        if (rem > 0L) {
            startLockoutCountdown(rem)
        }
    }

    fun onPatternProgress(count: Int) {
        _uiState.value = _uiState.value.copy(enteredCount = count)
    }

    fun onPatternComplete(
        nodes: List<Int>,
        onUnlocked: () -> Unit,
        onPatternSaved: () -> Unit
    ) {
        val currentMode = _uiState.value.mode
        if (currentMode == AppLockMode.UNLOCK) {
            if (_uiState.value.lockoutSeconds > 0L) return
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isVerifying = true)
                when (val res = appLockManager.verifyPattern(nodes)) {
                    is PatternCheckResult.Success -> {
                        _uiState.value = _uiState.value.copy(
                            isVerifying = false,
                            enteredCount = 0,
                            statusMessage = null
                        )
                        onUnlocked()
                    }
                    is PatternCheckResult.TooShort -> {
                        _uiState.value = _uiState.value.copy(
                            isVerifying = false,
                            enteredCount = 0,
                            statusMessage = LockStatusMessage.MIN_DOTS
                        )
                    }
                    is PatternCheckResult.Wrong -> {
                        _uiState.value = _uiState.value.copy(
                            isVerifying = false,
                            enteredCount = 0,
                            statusMessage = LockStatusMessage.WRONG_PATTERN
                        )
                    }
                    is PatternCheckResult.LockedOut -> {
                        _uiState.value = _uiState.value.copy(
                            isVerifying = false,
                            enteredCount = 0,
                            statusMessage = LockStatusMessage.LOCKED_OUT
                        )
                        startLockoutCountdown(res.remainingSeconds)
                    }
                    PatternCheckResult.NotConfigured -> {
                        _uiState.value = _uiState.value.copy(isVerifying = false)
                        onUnlocked()
                    }
                }
            }
        } else if (currentMode == AppLockMode.SETUP_NEW) {
            val validation = AppLockManager.validatePattern(nodes)
            if (validation != PatternValidationResult.VALID) {
                _uiState.value = _uiState.value.copy(
                    enteredCount = 0,
                    statusMessage = LockStatusMessage.MIN_DOTS
                )
            } else {
                firstDraftPattern = nodes
                _uiState.value = _uiState.value.copy(
                    mode = AppLockMode.CONFIRM_NEW,
                    enteredCount = 0,
                    statusMessage = null
                )
            }
        } else if (currentMode == AppLockMode.CONFIRM_NEW) {
            if (nodes != firstDraftPattern) {
                firstDraftPattern = null
                _uiState.value = _uiState.value.copy(
                    mode = AppLockMode.SETUP_NEW,
                    enteredCount = 0,
                    statusMessage = LockStatusMessage.MISMATCH
                )
            } else {
                viewModelScope.launch {
                    val res = appLockManager.setPattern(nodes)
                    if (res == PatternValidationResult.VALID) {
                        _uiState.value = _uiState.value.copy(enteredCount = 0, statusMessage = null)
                        onPatternSaved()
                    }
                }
            }
        }
    }

    fun recoverAndRemoveLock(onRemoved: () -> Unit) {
        appLockManager.removeAppLock()
        _uiState.value = _uiState.value.copy(
            lockoutSeconds = 0L,
            statusMessage = null,
            enteredCount = 0
        )
        lockoutTimerJob?.cancel()
        onRemoved()
    }

    private fun startLockoutCountdown(initialSeconds: Long) {
        lockoutTimerJob?.cancel()
        lockoutTimerJob = viewModelScope.launch {
            var remaining = initialSeconds
            while (isActive && remaining > 0L) {
                _uiState.value = _uiState.value.copy(
                    lockoutSeconds = remaining,
                    statusMessage = LockStatusMessage.LOCKED_OUT
                )
                delay(1000L)
                remaining = appLockManager.remainingLockoutSeconds()
            }
            _uiState.value = _uiState.value.copy(
                lockoutSeconds = 0L,
                statusMessage = null
            )
        }
    }

    class Factory(
        private val appLockManager: AppLockManager,
        private val initialMode: AppLockMode
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppLockViewModel(appLockManager, initialMode) as T
        }
    }
}
