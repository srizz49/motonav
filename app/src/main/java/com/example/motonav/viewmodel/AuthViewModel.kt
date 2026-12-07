package com.example.motonav.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motonav.data.repository.AuthOutcome
import com.example.motonav.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val emailInput: String = "",
    val passwordInput: String = "",
    val nameInput: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val pendingVerificationEmail: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.value = _uiState.value.copy(emailInput = email, errorMessage = null, infoMessage = null)
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(passwordInput = password, errorMessage = null, infoMessage = null)
    }

    fun onNameChanged(name: String) {
        _uiState.value = _uiState.value.copy(nameInput = name, errorMessage = null, infoMessage = null)
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(isPasswordVisible = !_uiState.value.isPasswordVisible)
    }

    fun login() {
        val state = _uiState.value
        if (!authRepository.isValidEmail(state.emailInput)) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid email address.")
            return
        }
        if (state.passwordInput.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Password is required.")
            return
        }

        _uiState.value = state.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            val result = authRepository.login(state.emailInput, state.passwordInput)
            result.onSuccess { outcome ->
                when (outcome) {
                    is AuthOutcome.Authenticated -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            pendingVerificationEmail = null,
                            isAuthenticated = true
                        )
                    }
                    is AuthOutcome.VerificationRequired -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            pendingVerificationEmail = outcome.email,
                            infoMessage = outcome.message,
                            isAuthenticated = false
                        )
                    }
                }
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = ex.message ?: "Login failed"
                )
            }
        }
    }

    fun signUp() {
        val state = _uiState.value
        if (state.nameInput.trim().length < 2) {
            _uiState.value = state.copy(errorMessage = "Full name must be at least 2 characters.")
            return
        }
        if (!authRepository.isValidEmail(state.emailInput)) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid email address.")
            return
        }
        authRepository.validatePassword(state.passwordInput)?.let { pwdErr ->
            _uiState.value = state.copy(errorMessage = pwdErr)
            return
        }

        _uiState.value = state.copy(isLoading = true, errorMessage = null, infoMessage = null)
        viewModelScope.launch {
            val result = authRepository.signUp(state.nameInput, state.emailInput, state.passwordInput)
            result.onSuccess { outcome ->
                when (outcome) {
                    is AuthOutcome.Authenticated -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            pendingVerificationEmail = null,
                            isAuthenticated = true
                        )
                    }
                    is AuthOutcome.VerificationRequired -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            pendingVerificationEmail = outcome.email,
                            infoMessage = outcome.message,
                            isAuthenticated = false
                        )
                    }
                }
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = ex.message ?: "Sign up failed"
                )
            }
        }
    }

    fun checkVerificationStatus() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val result = authRepository.checkEmailVerification()
            result.onSuccess { outcome ->
                when (outcome) {
                    is AuthOutcome.Authenticated -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            pendingVerificationEmail = null,
                            infoMessage = null,
                            isAuthenticated = true
                        )
                    }
                    is AuthOutcome.VerificationRequired -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = outcome.message,
                            isAuthenticated = false
                        )
                    }
                }
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = ex.message ?: "Could not verify email."
                )
            }
        }
    }

    fun resendVerificationEmail() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val result = authRepository.resendVerificationEmail()
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(isLoading = false, infoMessage = msg)
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = ex.message)
            }
        }
    }

    fun sendPasswordReset() {
        val email = _uiState.value.emailInput
        if (!authRepository.isValidEmail(email)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Enter a valid email address first to reset your password.")
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(email)
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(isLoading = false, infoMessage = msg)
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = ex.message)
            }
        }
    }

    fun cancelPendingVerification() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = _uiState.value.copy(
                pendingVerificationEmail = null,
                infoMessage = null,
                errorMessage = null,
                isAuthenticated = false
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = AuthUiState()
        }
    }
}
