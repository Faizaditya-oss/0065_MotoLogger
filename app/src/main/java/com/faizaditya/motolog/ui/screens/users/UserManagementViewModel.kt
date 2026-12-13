package com.faizaditya.motolog.ui.screens.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.UserDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UserManagementState(
    val users: List<UserDto> = emptyList(),
    val search: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val accessDenied: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class UserManagementViewModel(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(UserManagementState())
    val state: StateFlow<UserManagementState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { api.getProfile() }
                .onSuccess { profile ->
                    if (!profile.isSuccessful || !profile.body()?.data?.role.equals("admin", true)) {
                        _state.value = _state.value.copy(loading = false, accessDenied = true)
                    } else {
                        loadUsers()
                    }
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        loading = false,
                        error = "Tidak dapat memverifikasi akun. Periksa koneksi backend lalu coba lagi."
                    )
                }
            }
    }

    fun onSearchChanged(value: String) {
        _state.value = _state.value.copy(search = value, error = null)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadUsers(value)
        }
    }

    fun refresh() = viewModelScope.launch { loadUsers(_state.value.search) }

    fun save(user: UserDto, creating: Boolean) = viewModelScope.launch {
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        runCatching {
            if (creating) api.createUser(user) else api.updateUser(user.id, user)
        }.onSuccess { response ->
            if (response.isSuccessful && response.body()?.success == true) {
                _state.value = _state.value.copy(saving = false, notice = if (creating) "Akun berhasil dibuat." else "Akun berhasil diperbarui.")
                loadUsers(_state.value.search)
            } else {
                _state.value = _state.value.copy(saving = false, error = response.body()?.message ?: "Tidak dapat menyimpan akun (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
        }
    }

    fun delete(user: UserDto) = viewModelScope.launch {
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        // SRS mengizinkan akun dinonaktifkan. Pakai Update agar akun yang
        // masih dirujuk oleh riwayat servis tidak merusak relasi transaksi.
        runCatching { api.updateUser(user.id, user.copy(isActive = false)) }.onSuccess { response ->
            if (response.isSuccessful && response.body()?.success == true) {
                _state.value = _state.value.copy(saving = false, notice = "Akun ${user.nama} berhasil dinonaktifkan.")
                loadUsers(_state.value.search)
            } else {
                _state.value = _state.value.copy(saving = false, error = response.body()?.message ?: "Akun tidak dapat dinonaktifkan (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
        }
    }

    private suspend fun loadUsers(search: String = _state.value.search) {
        _state.value = _state.value.copy(loading = true, error = null)
        runCatching { api.getUsers(search = search.takeIf(String::isNotBlank)) }.onSuccess { response ->
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(users = body.data.orEmpty(), loading = false)
            } else {
                _state.value = _state.value.copy(loading = false, error = body?.message ?: "Gagal memuat akun (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(loading = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
        }
    }
}

class UserManagementViewModelFactory(private val api: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(UserManagementViewModel::class.java)) error("ViewModel tidak dikenal")
        return UserManagementViewModel(api) as T
    }
}
