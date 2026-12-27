package com.faizaditya.motolog.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.repository.AuthOutcome
import com.faizaditya.motolog.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loggedIn: Boolean = false,
    val role: String? = null,
    val userId: String? = null
)

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChanged(value: String) = _uiState.update {
        it.copy(email = value, emailError = null, errorMessage = null)
    }

    fun onPasswordChanged(value: String) = _uiState.update {
        it.copy(password = value, passwordError = null, errorMessage = null)
    }

    fun resetSession() = _uiState.update {
        it.copy(
            email = "",
            loggedIn = false,
            role = null,
            userId = null,
            password = "",
            errorMessage = null
        )
    }

    fun onSessionExpired() = _uiState.update {
        it.copy(
            loggedIn = false,
            role = null,
            userId = null,
            password = "",
            isLoading = false,
            errorMessage = "Sesi Anda berakhir. Silakan masuk kembali."
        )
    }

    fun login() {
        val current = _uiState.value
        if (current.isLoading) return

        val email = current.email.trim()
        val password = current.password
        val emailError = when {
            email.isBlank() -> "Email wajib diisi."
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Format email belum valid."
            else -> null
        }
        val passwordError = when {
            password.isBlank() -> "Kata sandi wajib diisi."
            password.length < 6 -> "Kata sandi minimal 6 karakter."
            else -> null
        }
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, errorMessage = null)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, emailError = null, passwordError = null, errorMessage = null)
            }
            when (val outcome = authRepository.login(email, password)) {
                is AuthOutcome.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        loggedIn = true,
                        role = outcome.session.role,
                        userId = outcome.session.userId,
                        password = ""
                    )
                }
                is AuthOutcome.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = outcome.message)
                }
            }
        }
    }
}

class LoginViewModelFactory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel tidak dikenal: ${modelClass.name}")
        }
        return LoginViewModel(authRepository) as T
    }
}
