package com.faizaditya.motolog.ui.screens.dashboard.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

data class AdminDashboardUiState(
    val isLoading: Boolean = true,
    val summary: ServiceSummaryDto? = null,
    val errorMessage: String? = null,
    val accessDenied: Boolean = false
) {
    val hasNoServices: Boolean
        get() = summary != null && (summary.totalServis ?: 0) == 0
}

class AdminDashboardViewModel(private val apiService: ApiService) : ViewModel() {
    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState = _uiState.asStateFlow()
    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            val previous = _uiState.value
            _uiState.value = previous.copy(isLoading = previous.summary == null, errorMessage = null)
            try {
                coroutineScope {
                    val profileRequest = async { apiService.getProfile() }
                    val statsRequest = async { apiService.getServisStats() }

                    val profileResponse = profileRequest.await()
                    val profileBody = profileResponse.body()
                    val profile = profileBody?.data
                    if (!profileResponse.isSuccessful || profileBody?.success != true || profile == null) {
                        statsRequest.cancel()
                        _uiState.value = AdminDashboardUiState(
                            isLoading = false,
                            summary = previous.summary,
                            errorMessage = profileBody?.message ?: "Tidak dapat memverifikasi peran akun."
                        )
                        return@coroutineScope
                    }
                    if (!profile.role.equals("admin", ignoreCase = true)) {
                        statsRequest.cancel()
                        _uiState.value = AdminDashboardUiState(
                            isLoading = false,
                            accessDenied = true
                        )
                        return@coroutineScope
                    }

                    val response = statsRequest.await()
                    val body = response.body()
                    val summary = body?.data?.ringkasan
                    if (response.isSuccessful && body?.success == true && summary != null) {
                        _uiState.value = AdminDashboardUiState(isLoading = false, summary = summary)
                    } else {
                        _uiState.value = AdminDashboardUiState(
                            isLoading = false,
                            summary = previous.summary,
                            errorMessage = body?.message ?: "Ringkasan servis belum dapat dimuat."
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _uiState.value = AdminDashboardUiState(
                    isLoading = false,
                    summary = previous.summary,
                    errorMessage = "Tidak dapat terhubung ke server. Periksa koneksi backend."
                )
            } catch (_: Exception) {
                _uiState.value = AdminDashboardUiState(
                    isLoading = false,
                    summary = previous.summary,
                    errorMessage = "Terjadi kesalahan saat memuat ringkasan servis."
                )
            }
        }
    }
}

class AdminDashboardViewModelFactory(private val apiService: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(AdminDashboardViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel tidak dikenal: ${modelClass.name}")
        }
        return AdminDashboardViewModel(apiService) as T
    }
}
