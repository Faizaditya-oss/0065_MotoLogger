package com.faizaditya.motolog.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.MechanicServisDto
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import com.faizaditya.motolog.data.remote.dto.UpdateStatusRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class MechanicDashboardUiState(
    val isLoading: Boolean = true,
    val mechanicName: String? = null,
    val summary: ServiceSummaryDto? = null,
    val orders: List<MechanicServisDto> = emptyList(),
    val updatingServiceId: String? = null,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val accessDenied: Boolean = false
)

class MechanicDashboardViewModel(private val apiService: ApiService) : ViewModel() {
    private val _uiState = MutableStateFlow(MechanicDashboardUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { loadDashboard(showLoading = true) }
    }

    fun updateStatus(serviceId: String, status: String) {
        if (_uiState.value.updatingServiceId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingServiceId = serviceId, errorMessage = null, actionMessage = null) }
            try {
                val response = apiService.updateStatus(serviceId, UpdateStatusRequest(status))
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    _uiState.update {
                        it.copy(
                            updatingServiceId = null,
                            actionMessage = body.message ?: "Status pesanan berhasil diperbarui."
                        )
                    }
                    loadDashboard(showLoading = false)
                } else {
                    _uiState.update {
                        it.copy(
                            updatingServiceId = null,
                            errorMessage = body?.message ?: "Status pesanan gagal diperbarui."
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        updatingServiceId = null,
                        errorMessage = "Tidak dapat terhubung ke server. Perubahan status belum tersimpan."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(updatingServiceId = null, errorMessage = "Terjadi kesalahan saat mengubah status.")
                }
            }
        }
    }

    private suspend fun loadDashboard(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading, errorMessage = null, accessDenied = false) }
        try {
            // Role dari server menjadi sumber otorisasi; nilai lokal saja tidak cukup.
            val profileResponse = apiService.getProfile()
            val profileBody = profileResponse.body()
            val profile = profileBody?.data
            if (!profileResponse.isSuccessful || profileBody?.success != true || profile == null) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Tidak dapat memverifikasi akun mekanik.")
                }
                return
            }
            if (!profile.role.equals("mekanik", ignoreCase = true)) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        accessDenied = true,
                        mechanicName = null,
                        summary = null,
                        orders = emptyList()
                    )
                }
                return
            }

            val statsResponse = apiService.getServisStats()
            val statsBody = statsResponse.body()
            val summary = statsBody?.data?.ringkasan
            if (!statsResponse.isSuccessful || statsBody?.success != true || summary == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = statsBody?.message ?: "Ringkasan pekerjaan belum dapat dimuat."
                    )
                }
                return
            }

            val ordersResponse = apiService.getCurrentMechanicServis()
            val ordersBody = ordersResponse.body()
            if (!ordersResponse.isSuccessful || ordersBody?.success != true) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = ordersBody?.message ?: "Daftar pesanan belum dapat dimuat."
                    )
                }
                return
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    mechanicName = profile.nama,
                    summary = summary,
                    orders = ordersBody.data.orEmpty(),
                    accessDenied = false
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Tidak dapat terhubung ke server. Periksa koneksi backend.")
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Terjadi kesalahan saat memuat dashboard mekanik.")
            }
        }
    }
}

class MechanicDashboardViewModelFactory(private val apiService: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(MechanicDashboardViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel tidak dikenal: ${modelClass.name}")
        }
        return MechanicDashboardViewModel(apiService) as T
    }
}
