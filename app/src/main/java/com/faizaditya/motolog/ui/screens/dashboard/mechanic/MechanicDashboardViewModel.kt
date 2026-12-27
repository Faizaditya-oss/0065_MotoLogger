package com.faizaditya.motolog.ui.screens.dashboard.mechanic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.DetailServisInputDto
import com.faizaditya.motolog.data.remote.dto.MechanicServisDto
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import com.faizaditya.motolog.data.remote.dto.UpdateDetailServisRequest
import com.faizaditya.motolog.data.remote.dto.UpdateStatusRequest
import com.faizaditya.motolog.ui.screens.servis.ServicePartSelection
import com.faizaditya.motolog.ui.screens.servis.asPriceText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.math.BigDecimal

data class MechanicDashboardUiState(
    val isLoading: Boolean = true,
    val mechanicName: String? = null,
    val summary: ServiceSummaryDto? = null,
    val orders: List<MechanicServisDto> = emptyList(),
    val availableParts: List<SparepartDto> = emptyList(),
    val partsServiceId: String? = null,
    val selectedParts: List<ServicePartSelection> = emptyList(),
    val currentLaborCost: BigDecimal? = null,
    val isLoadingParts: Boolean = false,
    val isSavingParts: Boolean = false,
    val updatingServiceId: String? = null,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val accessDenied: Boolean = false
) {
    val hasContent: Boolean
        get() = mechanicName != null || summary != null || orders.isNotEmpty()
}

class MechanicDashboardViewModel(private val apiService: ApiService) : ViewModel() {
    private val _uiState = MutableStateFlow(MechanicDashboardUiState())
    val uiState = _uiState.asStateFlow()
    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh(silent: Boolean = false) {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch { loadDashboard(showLoading = !silent) }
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

    fun manageParts(serviceId: String) {
        if (_uiState.value.updatingServiceId != null || _uiState.value.isSavingParts) return
        viewModelScope.launch {
            _uiState.update { it.copy(partsServiceId = serviceId, isLoadingParts = true, errorMessage = null) }
            try {
                val serviceResponse = apiService.getServisById(serviceId)
                val serviceBody = serviceResponse.body()
                if (!serviceResponse.isSuccessful || serviceBody?.success != true || serviceBody.data == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingParts = false,
                            partsServiceId = null,
                            errorMessage = serviceBody?.message ?: "Detail servis tidak dapat dimuat."
                        )
                    }
                    return@launch
                }

                val sparepartResponse = apiService.getSparepart()
                val sparepartBody = sparepartResponse.body()
                if (!sparepartResponse.isSuccessful || sparepartBody?.success != true) {
                    _uiState.update {
                        it.copy(
                            isLoadingParts = false,
                            partsServiceId = null,
                            errorMessage = sparepartBody?.message ?: "Daftar sparepart tidak dapat dimuat."
                        )
                    }
                    return@launch
                }

                val selections = serviceBody.data.detailServis.orEmpty().map {
                    ServicePartSelection(it.sparepartId, it.jumlah, it.hargaSatuan.asPriceText())
                }
                _uiState.update {
                    it.copy(
                        isLoadingParts = false,
                        partsServiceId = serviceId,
                        availableParts = sparepartBody.data.orEmpty(),
                        selectedParts = selections,
                        currentLaborCost = serviceBody.data.biayaJasa
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isLoadingParts = false,
                        partsServiceId = null,
                        errorMessage = "Tidak dapat terhubung ke server saat memuat sparepart."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingParts = false,
                        partsServiceId = null,
                        errorMessage = "Terjadi kesalahan saat memuat detail sparepart."
                    )
                }
            }
        }
    }

    fun addPart(sparepartId: String) {
        _uiState.update { state ->
            val exists = state.selectedParts.any { it.sparepartId == sparepartId }
            val price = state.availableParts.firstOrNull { it.id == sparepartId }?.hargaJual.asPriceText()
            val updated = if (!exists) {
                state.selectedParts + ServicePartSelection(sparepartId, 1, price)
            } else {
                state.selectedParts.map {
                    if (it.sparepartId == sparepartId) it.copy(quantity = it.quantity + 1) else it
                }
            }
            state.copy(selectedParts = updated)
        }
    }

    fun changePartPrice(sparepartId: String, price: String) {
        _uiState.update { state ->
            state.copy(
                selectedParts = state.selectedParts.map {
                    if (it.sparepartId == sparepartId) it.copy(priceText = price) else it
                }
            )
        }
    }

    fun changePartQuantity(sparepartId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.selectedParts.mapNotNull { item ->
                if (item.sparepartId != sparepartId) item
                else item.copy(quantity = item.quantity + delta).takeIf { it.quantity > 0 }
            }
            state.copy(selectedParts = updated)
        }
    }

    fun closePartsEditor() {
        _uiState.update {
            it.copy(
                partsServiceId = null,
                selectedParts = emptyList(),
                currentLaborCost = null,
                isLoadingParts = false
            )
        }
    }

    fun saveParts() {
        val serviceId = _uiState.value.partsServiceId ?: return
        if (_uiState.value.isSavingParts) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingParts = true, errorMessage = null, actionMessage = null) }
            try {
                val request = UpdateDetailServisRequest(
                    detailServis = _uiState.value.selectedParts.map {
                        DetailServisInputDto(it.sparepartId, it.quantity, it.unitPrice)
                    }
                )
                val response = apiService.updateServisParts(serviceId, request)
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    _uiState.update {
                        it.copy(
                            isSavingParts = false,
                            partsServiceId = null,
                            selectedParts = emptyList(),
                            currentLaborCost = null,
                            actionMessage = "Pemakaian sparepart tersimpan. Total biaya servis dihitung ulang."
                        )
                    }
                    loadDashboard(showLoading = false)
                } else {
                    _uiState.update {
                        it.copy(
                            isSavingParts = false,
                            errorMessage = body?.message ?: "Pemakaian sparepart gagal disimpan."
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isSavingParts = false,
                        errorMessage = "Tidak dapat terhubung ke server. Pemakaian sparepart belum tersimpan."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingParts = false,
                        errorMessage = "Terjadi kesalahan saat menyimpan pemakaian sparepart."
                    )
                }
            }
        }
    }

    private suspend fun loadDashboard(showLoading: Boolean) {
        _uiState.update { it.copy(isLoading = showLoading, errorMessage = null, accessDenied = false) }
        try {
            coroutineScope {
                val profileRequest = async { apiService.getProfile() }
                val statsRequest = async { apiService.getCurrentMechanicStats() }
                val ordersRequest = async { apiService.getCurrentMechanicServis() }

                // Role dari server menjadi sumber otorisasi; nilai lokal saja tidak cukup.
                val profileResponse = profileRequest.await()
                val profileBody = profileResponse.body()
                val profile = profileBody?.data
                if (!profileResponse.isSuccessful || profileBody?.success != true || profile == null) {
                    statsRequest.cancel()
                    ordersRequest.cancel()
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "Tidak dapat memverifikasi akun mekanik.")
                    }
                    return@coroutineScope
                }
                if (!profile.role.equals("mekanik", ignoreCase = true)) {
                    statsRequest.cancel()
                    ordersRequest.cancel()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            accessDenied = true,
                            mechanicName = null,
                            summary = null,
                            orders = emptyList()
                        )
                    }
                    return@coroutineScope
                }

                val statsResponse = statsRequest.await()
                val statsBody = statsResponse.body()
                val summary = statsBody?.data?.ringkasan
                if (!statsResponse.isSuccessful || statsBody?.success != true || summary == null) {
                    ordersRequest.cancel()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = statsBody?.message ?: "Ringkasan pekerjaan belum dapat dimuat."
                        )
                    }
                    return@coroutineScope
                }

                val ordersResponse = ordersRequest.await()
                val ordersBody = ordersResponse.body()
                val assignedOrders = if (ordersResponse.isSuccessful && ordersBody?.success == true) {
                    ordersBody.data.orEmpty()
                } else if (ordersResponse.code() == 404 || ordersResponse.code() == 405) {
                    // Backward compatibility while a running backend still exposes only GET /servis.
                    // That endpoint scopes mechanic results to req.user.id; keep only active work here.
                    val legacyResponse = apiService.getServis(limit = 100)
                    val legacyBody = legacyResponse.body()
                    if (!legacyResponse.isSuccessful || legacyBody?.success != true) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = legacyBody?.message
                                    ?: "Antrean mekanik belum tersedia. Restart backend agar rute antrean terbaru dimuat."
                            )
                        }
                        return@coroutineScope
                    }
                    legacyBody.data.orEmpty()
                        .filter { it.status.equals("menunggu", true) || it.status.equals("proses", true) }
                        .map { service ->
                            MechanicServisDto(
                                id = service.id,
                                nomorServis = service.nomorServis,
                                status = service.status,
                                keluhan = service.keluhan,
                                tanggalMasuk = service.tanggalMasuk,
                                merk = service.merk,
                                model = service.model,
                                nomorPolisi = service.nomorPolisi,
                                pelangganNama = service.pelangganNama,
                                pelangganTelepon = service.pelangganTelepon
                            )
                        }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = ordersBody?.message
                                ?: "Antrean pesanan gagal dimuat (HTTP ${ordersResponse.code()})."
                        )
                    }
                    return@coroutineScope
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        mechanicName = profile.nama,
                        summary = summary,
                        orders = assignedOrders,
                        accessDenied = false
                    )
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Tidak dapat terhubung ke server. Periksa koneksi backend."
                )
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
