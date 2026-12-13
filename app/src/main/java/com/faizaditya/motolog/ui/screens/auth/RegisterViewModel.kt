package com.faizaditya.motolog.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.repository.AuthRepository
import com.faizaditya.motolog.data.repository.RegistrationOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val nama: String = "",
    val email: String = "",
    val noHp: String = "",
    val alamat: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val namaError: String? = null,
    val emailError: String? = null,
    val noHpError: String? = null,
    val alamatError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val registered: Boolean = false
)

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    fun onNamaChanged(value: String) = _uiState.update { it.copy(nama = value, namaError = null) }
    fun onEmailChanged(value: String) = _uiState.update { it.copy(email = value, emailError = null) }
    fun onNoHpChanged(value: String) = _uiState.update { it.copy(noHp = value, noHpError = null) }
    fun onAlamatChanged(value: String) = _uiState.update { it.copy(alamat = value, alamatError = null) }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value, passwordError = null) }
    fun onConfirmPasswordChanged(value: String) = _uiState.update {
        it.copy(confirmPassword = value, confirmPasswordError = null)
    }

    fun reset() {
        _uiState.value = RegisterUiState()
    }

    fun register() {
        val current = _uiState.value
        if (current.isLoading || current.registered) return

        val email = current.email.trim()
        val namaError = if (current.nama.isBlank()) "Nama wajib diisi." else null
        val emailError = when {
            email.isBlank() -> "Email wajib diisi."
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Format email belum valid."
            else -> null
        }
        val noHpError = if (current.noHp.isBlank()) "Nomor telepon wajib diisi." else null
        val alamatError = if (current.alamat.isBlank()) "Alamat wajib diisi." else null
        val passwordError = when {
            current.password.isBlank() -> "Kata sandi wajib diisi."
            current.password.length < 6 -> "Kata sandi minimal 6 karakter."
            else -> null
        }
        val confirmPasswordError = when {
            current.confirmPassword.isBlank() -> "Ulangi kata sandi."
            current.password != current.confirmPassword -> "Kata sandi belum sama."
            else -> null
        }

        if (listOf(namaError, emailError, noHpError, alamatError, passwordError, confirmPasswordError)
                .any { it != null }
        ) {
            _uiState.update {
                it.copy(
                    namaError = namaError,
                    emailError = emailError,
                    noHpError = noHpError,
                    alamatError = alamatError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.register(
                nama = current.nama,
                email = email,
                password = current.password,
                noHp = current.noHp,
                alamat = current.alamat
            )) {
                RegistrationOutcome.Success -> _uiState.update {
                    it.copy(isLoading = false, registered = true, password = "", confirmPassword = "")
                }
                is RegistrationOutcome.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }
}

class RegisterViewModelFactory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(RegisterViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel tidak dikenal: ${modelClass.name}")
        }
        return RegisterViewModel(authRepository) as T
    }
}
