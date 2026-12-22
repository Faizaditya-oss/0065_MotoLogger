package com.faizaditya.motolog.ui.screens.servis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.KendaraanDto
import com.faizaditya.motolog.data.remote.dto.MechanicDto
import com.faizaditya.motolog.data.remote.dto.ServisDto
import com.faizaditya.motolog.data.remote.dto.UpdateStatusRequest
import com.faizaditya.motolog.data.remote.dto.DetailServisInputDto
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import com.faizaditya.motolog.data.remote.dto.UpdateDetailServisRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ServiceManagementState(
    val services: List<ServisDto> = emptyList(),
    val vehicles: List<KendaraanDto> = emptyList(),
    val mechanics: List<MechanicDto> = emptyList(),
    val partsServiceId: String? = null,
    val availableParts: List<SparepartDto> = emptyList(),
    val selectedParts: List<ServicePartSelection> = emptyList(),
    val partsLaborCost: java.math.BigDecimal? = null,
    val partsLoading: Boolean = false,
    val partsLoaded: Boolean = false,
    val partsSaving: Boolean = false,
    val partsError: String? = null,
    val search: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val accessDenied: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class ServiceManagementViewModel(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(ServiceManagementState())
    val state: StateFlow<ServiceManagementState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { api.getProfile() }.onSuccess { profile ->
                if (!profile.isSuccessful || !profile.body()?.data?.role.equals("admin", true)) {
                    _state.value = _state.value.copy(loading = false, accessDenied = true)
                } else {
                    loadAll()
                }
            }.onFailure {
                _state.value = _state.value.copy(loading = false, error = "Tidak dapat memverifikasi akun Admin.")
            }
        }
    }

    fun onSearchChanged(value: String) {
        _state.value = _state.value.copy(search = value, error = null)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadServices(value)
        }
    }

    fun refresh(silent: Boolean = false) = viewModelScope.launch {
        if (silent) loadServices(_state.value.search, showLoading = false) else loadAll()
    }

    fun openParts(service: ServisDto) = viewModelScope.launch {
        _state.value = _state.value.copy(partsServiceId = service.id, partsLoading = true, partsLoaded = false, partsError = null)
        val result = runCatching { api.getServisById(service.id) to api.getSparepart() }.getOrNull()
        if (_state.value.partsServiceId != service.id) return@launch
        val detail = result?.first?.body()
        val parts = result?.second?.body()
        if (result == null || !result.first.isSuccessful || !result.second.isSuccessful ||
            detail?.success != true || detail.data == null || parts?.success != true) {
            _state.value = _state.value.copy(partsLoading = false, partsError = "Detail servis atau daftar sparepart gagal dimuat.")
            return@launch
        }
        _state.value = _state.value.copy(
            partsLoading = false, partsLoaded = true, availableParts = parts.data.orEmpty(),
            selectedParts = detail.data.detailServis.orEmpty().map {
                ServicePartSelection(it.sparepartId, it.jumlah, it.hargaSatuan.asPriceText())
            },
            partsLaborCost = detail.data.biayaJasa
        )
    }

    fun addPart(id: String) {
        val state = _state.value
        val existing = state.selectedParts.firstOrNull { it.sparepartId == id }
        val updated = if (existing != null) state.selectedParts.map {
            if (it.sparepartId == id) it.copy(quantity = it.quantity + 1) else it
        } else state.selectedParts + ServicePartSelection(id, 1, state.availableParts.firstOrNull { it.id == id }?.hargaJual.asPriceText())
        _state.value = state.copy(selectedParts = updated, partsError = null)
    }

    fun changePartQuantity(id: String, delta: Int) {
        _state.value = _state.value.copy(selectedParts = _state.value.selectedParts.mapNotNull {
            if (it.sparepartId != id) it else it.copy(quantity = it.quantity + delta).takeIf { item -> item.quantity > 0 }
        })
    }

    fun changePartPrice(id: String, price: String) {
        _state.value = _state.value.copy(selectedParts = _state.value.selectedParts.map {
            if (it.sparepartId == id) it.copy(priceText = price) else it
        })
    }

    fun closeParts() {
        if (!_state.value.partsSaving) _state.value = _state.value.copy(partsServiceId = null, partsLoaded = false, selectedParts = emptyList(), partsError = null)
    }

    fun saveParts() = viewModelScope.launch {
        val state = _state.value
        val id = state.partsServiceId ?: return@launch
        if (!state.partsLoaded || state.partsSaving || state.selectedParts.any { !it.validPrice }) return@launch
        _state.value = state.copy(partsSaving = true, partsError = null)
        val request = UpdateDetailServisRequest(state.selectedParts.map {
            DetailServisInputDto(it.sparepartId, it.quantity, it.unitPrice)
        })
        val response = runCatching { api.updateServisParts(id, request) }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(partsSaving = false, partsError = response?.body()?.message ?: "Sparepart gagal disimpan. Periksa koneksi atau stok.")
            return@launch
        }
        _state.value = _state.value.copy(partsSaving = false, partsServiceId = null, selectedParts = emptyList(), notice = "Sparepart tersimpan. Total servis diperbarui.")
        loadServices(_state.value.search, showLoading = false)
    }

    fun save(service: ServisDto, isCreate: Boolean) = viewModelScope.launch {
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        val result = runCatching {
            if (isCreate) api.createServis(service) else api.updateServis(service.id, service)
        }
        val response = result.getOrNull()
        if (response == null) {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
            return@launch
        }

        val body = response.body()
        if (!response.isSuccessful || body?.success != true) {
            _state.value = _state.value.copy(saving = false, error = body?.message ?: "Pesanan gagal disimpan (${response.code()}).")
            return@launch
        }

        val savedLaborCost = body.data?.biayaJasa
        val expectedLaborCost = service.biayaJasa
        val savedMileage = body.data?.kmSaatServis
        val expectedMileage = service.kmSaatServis
        if (savedLaborCost == null || expectedLaborCost == null || savedLaborCost.compareTo(expectedLaborCost) != 0 ||
            savedMileage == null || expectedMileage == null || savedMileage != expectedMileage
        ) {
            loadServices(_state.value.search)
            _state.value = _state.value.copy(
                saving = false,
                notice = null,
                error = "Backend belum mengonfirmasi kilometer dan biaya jasa yang baru. Restart backend agar perubahan API termuat, lalu muat ulang pesanan."
            )
            return@launch
        }

        _state.value = _state.value.copy(saving = false, notice = if (isCreate) "Pesanan servis berhasil dibuat." else "Pesanan servis berhasil diperbarui.")
        loadServices(_state.value.search)
    }

    fun changeStatus(service: ServisDto, status: String) = viewModelScope.launch {
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        runCatching { api.updateStatus(service.id, UpdateStatusRequest(status)) }.onSuccess { response ->
            if (response.isSuccessful && response.body()?.success == true) {
                _state.value = _state.value.copy(saving = false, notice = "Status ${service.nomorServis} diperbarui.")
                loadServices(_state.value.search)
            } else {
                _state.value = _state.value.copy(saving = false, error = response.body()?.message ?: "Status gagal diperbarui (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal saat memperbarui status.")
        }
    }

    fun delete(service: ServisDto) = viewModelScope.launch {
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        runCatching { api.deleteServis(service.id) }.onSuccess { response ->
            if (response.isSuccessful && response.body()?.success == true) {
                _state.value = _state.value.copy(saving = false, notice = "Pesanan ${service.nomorServis} berhasil dihapus.")
                loadServices(_state.value.search)
            } else {
                _state.value = _state.value.copy(saving = false, error = response.body()?.message ?: "Hanya pesanan menunggu atau batal yang dapat dihapus (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal saat menghapus pesanan.")
        }
    }

    private suspend fun loadAll() {
        _state.value = _state.value.copy(loading = true, error = null)
        val vehicles = runCatching { api.getKendaraan() }.getOrNull()
        val mechanics = runCatching { api.getMekanikList() }.getOrNull()
        _state.value = _state.value.copy(
            vehicles = vehicles?.body()?.data.orEmpty(),
            mechanics = mechanics?.body()?.data.orEmpty()
        )
        loadServices(_state.value.search)
    }

    private suspend fun loadServices(search: String = _state.value.search, showLoading: Boolean = true) {
        _state.value = _state.value.copy(loading = showLoading, error = null)
        runCatching { api.getServis(search = search.takeIf(String::isNotBlank)) }.onSuccess { response ->
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(services = body.data.orEmpty(), loading = false)
            } else {
                _state.value = _state.value.copy(loading = false, error = body?.message ?: "Gagal memuat pesanan (${response.code()}).")
            }
        }.onFailure {
            _state.value = _state.value.copy(loading = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
        }
    }
}

class ServiceManagementViewModelFactory(private val api: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(ServiceManagementViewModel::class.java)) error("ViewModel tidak dikenal")
        return ServiceManagementViewModel(api) as T
    }
}
