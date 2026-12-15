package com.faizaditya.motolog.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.CustomerKendaraanDto
import com.faizaditya.motolog.data.remote.dto.CustomerProfileDto
import com.faizaditya.motolog.data.remote.dto.CustomerServisDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class CustomerDashboardUiState(
    val isLoading: Boolean = true,
    val profile: CustomerProfileDto? = null,
    val vehicles: List<CustomerKendaraanDto> = emptyList(),
    val serviceHistory: List<CustomerServisDto> = emptyList(),
    val errorMessage: String? = null,
    val accessDenied: Boolean = false
)

class CustomerDashboardViewModel(private val apiService: ApiService) : ViewModel() {
    private val _uiState = MutableStateFlow(CustomerDashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = !silent, errorMessage = null, accessDenied = false) }
            loadDashboard()
        }
    }

    private suspend fun loadDashboard() {
        try {
            val authResponse = apiService.getProfile()
            val authBody = authResponse.body()
            val authProfile = authBody?.data
            if (!authResponse.isSuccessful || authBody?.success != true || authProfile == null) {
                setError(authBody?.message ?: "Tidak dapat memverifikasi akun.")
                return
            }
            if (!authProfile.role.equals("pelanggan", ignoreCase = true)) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = null,
                        vehicles = emptyList(),
                        serviceHistory = emptyList(),
                        accessDenied = true
                    )
                }
                return
            }

            val profileResponse = apiService.getMyPelanggan()
            val profileBody = profileResponse.body()
            val customerProfile = profileBody?.data
            if (!profileResponse.isSuccessful || profileBody?.success != true || customerProfile == null) {
                setError(profileBody?.message ?: "Profil pelanggan belum dapat dimuat.")
                return
            }

            val vehicleResponse = apiService.getMyKendaraan()
            val vehicleBody = vehicleResponse.body()
            if (!vehicleResponse.isSuccessful || vehicleBody?.success != true) {
                setError(vehicleBody?.message ?: "Kendaraan belum dapat dimuat.")
                return
            }

            val serviceResponse = apiService.getMyServis()
            val serviceBody = serviceResponse.body()
            if (!serviceResponse.isSuccessful || serviceBody?.success != true) {
                setError(serviceBody?.message ?: "Riwayat servis belum dapat dimuat.")
                return
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    profile = customerProfile,
                    vehicles = vehicleBody.data.orEmpty(),
                    serviceHistory = serviceBody.data.orEmpty(),
                    errorMessage = null,
                    accessDenied = false
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            setError("Tidak dapat terhubung ke server. Periksa koneksi backend.")
        } catch (_: Exception) {
            setError("Terjadi kesalahan saat memuat dashboard pelanggan.")
        }
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }
}

class CustomerDashboardViewModelFactory(private val apiService: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(CustomerDashboardViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel tidak dikenal: ${modelClass.name}")
        }
        return CustomerDashboardViewModel(apiService) as T
    }
}
