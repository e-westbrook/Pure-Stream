package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.auth.AuthRepository
import com.personal.jellyfintv.data.auth.QuickConnectStatus
import com.personal.jellyfintv.data.auth.QuickConnectTicket
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val serverUrl: String = "http://",
    val username: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val quickConnectTicket: QuickConnectTicket? = null,
    val isQuickConnectPolling: Boolean = false,
    val errorMessage: String? = null,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var quickConnectJob: Job? = null

    fun onServerUrlChanged(value: String) {
        _uiState.update { it.copy(serverUrl = value, errorMessage = null) }
    }

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(username = value, errorMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun loginWithPassword() {
        val state = _uiState.value
        if (state.isSubmitting) return

        cancelQuickConnect()
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.loginWithPassword(
                serverUrl = state.serverUrl,
                username = state.username,
                password = state.password,
            )
            result.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = error.message ?: "Failed to connect to server.",
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false, password = "") }
            }
        }
    }

    fun startQuickConnect() {
        val state = _uiState.value
        if (state.isSubmitting || state.isQuickConnectPolling) return

        cancelQuickConnect()
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

        quickConnectJob = viewModelScope.launch {
            val ticketResult = authRepository.initiateQuickConnect(state.serverUrl)
            ticketResult.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        isQuickConnectPolling = false,
                        quickConnectTicket = null,
                        errorMessage = error.message ?: "Unable to start Quick Connect.",
                    )
                }
                return@launch
            }

            val ticket = ticketResult.getOrThrow()
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    quickConnectTicket = ticket,
                    isQuickConnectPolling = true,
                )
            }

            authRepository.pollQuickConnect(ticket).collect { status ->
                when (status) {
                    is QuickConnectStatus.Waiting -> {
                        _uiState.update {
                            it.copy(quickConnectTicket = status.ticket, isQuickConnectPolling = true)
                        }
                    }

                    is QuickConnectStatus.Authenticated -> {
                        _uiState.update {
                            it.copy(
                                quickConnectTicket = null,
                                isQuickConnectPolling = false,
                                errorMessage = null,
                            )
                        }
                    }

                    is QuickConnectStatus.Error -> {
                        _uiState.update {
                            it.copy(
                                quickConnectTicket = null,
                                isQuickConnectPolling = false,
                                errorMessage = status.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelQuickConnect() {
        quickConnectJob?.cancel()
        quickConnectJob = null
        _uiState.update {
            it.copy(
                quickConnectTicket = null,
                isQuickConnectPolling = false,
            )
        }
    }

    override fun onCleared() {
        cancelQuickConnect()
        super.onCleared()
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LoginViewModel(authRepository) as T
            }
    }
}
