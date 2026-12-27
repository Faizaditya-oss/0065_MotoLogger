package com.faizaditya.motolog.ui.screens.pelanggan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.local.VehiclePhotoStorage
import com.faizaditya.motolog.data.remote.dto.PelangganDto
import com.faizaditya.motolog.data.remote.dto.KendaraanDto
import com.faizaditya.motolog.data.remote.dto.UpdatePelangganStatusRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class CustomerManagementState(
    val customers: List<PelangganDto> = emptyList(),
    val selectedCustomer: PelangganDto? = null,
    val vehicles: List<KendaraanDto> = emptyList(),
    val vehicleResults: List<KendaraanDto> = emptyList(),
    val vehicleSearch: String = "",
    val vehicleResultsLoading: Boolean = false,
    val isLoadingVehicles: Boolean = false,
    val vehiclePhotoPath: String? = null,
    val isSavingVehiclePhoto: Boolean = false,
    val search: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val accessDenied: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class CustomerManagementViewModel(private val api: ApiService, private val appContext: Context) : ViewModel() {
    private val _state = MutableStateFlow(CustomerManagementState())
    val state: StateFlow<CustomerManagementState> = _state.asStateFlow()
    private var searchJob: Job? = null
    private var vehicleSearchJob: Job? = null

    fun searchVehicles(search: String) {
        _state.value = _state.value.copy(vehicleSearch = search)
        vehicleSearchJob?.cancel()
        vehicleSearchJob = viewModelScope.launch {
            delay(300)
            loadVehicleResults(search)
        }
    }

    fun reloadVehicleResults() {
        vehicleSearchJob?.cancel()
        vehicleSearchJob = viewModelScope.launch { loadVehicleResults(_state.value.vehicleSearch) }
    }

    private suspend fun loadVehicleResults(search: String) {
        _state.value = _state.value.copy(vehicleResultsLoading = true, error = null)
        try {
            val results = mutableListOf<KendaraanDto>()
            var page = 1
            while (true) {
                val response = api.getKendaraan(page, 100, search.takeIf(String::isNotBlank))
                if (!response.isSuccessful || response.body()?.success != true) {
                    _state.value = _state.value.copy(vehicleResultsLoading = false, error = response.body()?.message ?: "Daftar kendaraan gagal dimuat.")
                    return
                }
                val batch = response.body()?.data.orEmpty()
                results.addAll(batch)
                if (batch.size < 100) break
                page++
            }
            _state.value = _state.value.copy(vehicleResults = results, vehicleResultsLoading = false)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(vehicleResultsLoading = false, error = "Daftar kendaraan gagal dimuat.")
        }
    }

    init {
        viewModelScope.launch {
            runCatching { api.getProfile() }.onSuccess { response ->
                if (!response.isSuccessful || !response.body()?.data?.role.equals("admin", true)) {
                    _state.value = _state.value.copy(isLoading = false, accessDenied = true)
                } else {
                    loadCustomers()
                }
            }.onFailure {
                _state.value = _state.value.copy(isLoading = false, error = "Tidak dapat memverifikasi akun Admin.")
            }
        }
    }

    fun onSearchChanged(value: String) {
        _state.value = _state.value.copy(search = value, error = null)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadCustomers(value)
        }
    }

    fun refresh() = viewModelScope.launch { loadCustomers(_state.value.search) }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, notice = null)
    }

    fun openVehicles(customer: PelangganDto) = viewModelScope.launch {
        _state.value = _state.value.copy(selectedCustomer = customer, vehicles = emptyList(), isLoadingVehicles = true, error = null)
        loadVehicles(customer)
    }

    fun closeVehicles() {
        discardVehiclePhoto()
        _state.value = _state.value.copy(selectedCustomer = null, vehicles = emptyList(), error = null)
    }

    fun selectVehiclePhoto(uri: Uri) = viewModelScope.launch {
        _state.value = _state.value.copy(isSavingVehiclePhoto = true, error = null)
        val previousPath = _state.value.vehiclePhotoPath
        val result = runCatching { VehiclePhotoStorage.saveCompressed(appContext, uri) }
        val savedPath = result.getOrNull()
        if (savedPath == null) {
            _state.value = _state.value.copy(
                isSavingVehiclePhoto = false,
                error = result.exceptionOrNull()?.message ?: "Foto gagal disimpan ke penyimpanan lokal."
            )
            return@launch
        }
        if (previousPath != null) VehiclePhotoStorage.delete(appContext, previousPath)
        _state.value = _state.value.copy(
            vehiclePhotoPath = savedPath,
            isSavingVehiclePhoto = false,
            notice = "Foto berhasil dikompres dan disimpan di penyimpanan lokal."
        )
    }

    fun discardVehiclePhoto() {
        val path = _state.value.vehiclePhotoPath ?: return
        _state.value = _state.value.copy(vehiclePhotoPath = null, isSavingVehiclePhoto = false)
        viewModelScope.launch { VehiclePhotoStorage.delete(appContext, path) }
    }

    fun createVehicle(vehicle: KendaraanDto, onCreated: () -> Unit = {}) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null)
        val response = runCatching { api.createKendaraan(vehicle.copy(foto = _state.value.vehiclePhotoPath)) }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(
                isSaving = false,
                error = response?.body()?.message ?: responseError(response?.errorBody()?.string()) ?: "Kendaraan gagal ditambahkan. Periksa data dan koneksi backend."
            )
            return@launch
        }
        _state.value = _state.value.copy(isSaving = false, notice = "Kendaraan berhasil ditambahkan untuk ${_state.value.selectedCustomer?.nama.orEmpty()}.")
        _state.value = _state.value.copy(vehiclePhotoPath = null)
        onCreated()
        _state.value.selectedCustomer?.let { loadVehicles(it) }
        loadCustomers(_state.value.search)
    }

    fun updateVehicle(vehicle: KendaraanDto, originalPhoto: String?, onSaved: () -> Unit) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null)
        val stagedPhoto = _state.value.vehiclePhotoPath
        val response = runCatching {
            api.updateKendaraan(vehicle.id, vehicle.copy(foto = stagedPhoto ?: vehicle.foto))
        }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(isSaving = false,
                error = response?.body()?.message ?: responseError(response?.errorBody()?.string()) ?: "Kendaraan gagal diperbarui.")
            return@launch
        }
        _state.value = _state.value.copy(isSaving = false, vehiclePhotoPath = null, notice = "Kendaraan berhasil diperbarui.")
        if (stagedPhoto != null && originalPhoto != stagedPhoto) VehiclePhotoStorage.delete(appContext, originalPhoto)
        onSaved()
        _state.value.selectedCustomer?.let { loadVehicles(it) }
    }

    fun deleteVehicle(vehicle: KendaraanDto, onDeleted: () -> Unit) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null)
        val response = runCatching { api.deleteKendaraan(vehicle.id) }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(isSaving = false,
                error = response?.body()?.message ?: responseError(response?.errorBody()?.string()) ?: "Kendaraan gagal dihapus.")
            return@launch
        }
        _state.value = _state.value.copy(isSaving = false, notice = "Kendaraan berhasil dihapus.")
        VehiclePhotoStorage.delete(appContext, vehicle.foto)
        onDeleted()
        _state.value.selectedCustomer?.let { loadVehicles(it) }
        loadCustomers(_state.value.search)
    }

    fun save(customer: PelangganDto, isCreate: Boolean, onSaved: () -> Unit = {}) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null, notice = null)
        val result = runCatching {
            if (isCreate) api.createPelanggan(customer) else api.updatePelanggan(customer.id, customer)
        }
        val response = result.getOrNull()
        if (response == null) {
            _state.value = _state.value.copy(isSaving = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
            return@launch
        }
        if (!response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(isSaving = false, error = response.body()?.message ?: responseError(response.errorBody()?.string()) ?: "Data pelanggan gagal disimpan (${response.code()}).")
            return@launch
        }
        _state.value = _state.value.copy(isSaving = false, notice = if (isCreate) "Pelanggan berhasil ditambahkan." else "Data pelanggan berhasil diperbarui.")
        onSaved()
        loadCustomers(_state.value.search)
    }

    fun delete(customer: PelangganDto) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null, notice = null)
        val result = runCatching { api.deletePelanggan(customer.id) }
        val response = result.getOrNull()
        if (response == null) {
            _state.value = _state.value.copy(isSaving = false, error = "Koneksi gagal saat menghapus pelanggan.")
            return@launch
        }
        if (!response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(isSaving = false, error = response.body()?.message ?: responseError(response.errorBody()?.string()) ?: "Pelanggan tidak dapat dihapus (${response.code()}).")
            return@launch
        }
        _state.value = _state.value.copy(isSaving = false, notice = "Pelanggan ${customer.nama} berhasil dihapus.")
        loadCustomers(_state.value.search)
    }

    fun setCustomerActive(customer: PelangganDto, isActive: Boolean) = viewModelScope.launch {
        _state.value = _state.value.copy(isSaving = true, error = null, notice = null)
        val response = runCatching {
            api.updatePelangganStatus(customer.id, UpdatePelangganStatusRequest(isActive))
        }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(
                isSaving = false,
                error = response?.body()?.message ?: responseError(response?.errorBody()?.string())
                    ?: "Status pelanggan gagal diubah (${response?.code() ?: "koneksi"})."
            )
            return@launch
        }
        _state.value = _state.value.copy(
            isSaving = false,
            notice = if (isActive) "Pelanggan ${customer.nama} berhasil diaktifkan kembali." else
                "Pelanggan ${customer.nama} dinonaktifkan. Kendaraan dan riwayat servis tetap tersimpan."
        )
        loadCustomers(_state.value.search)
    }

    private suspend fun loadCustomers(search: String = _state.value.search) {
        _state.value = _state.value.copy(isLoading = true, error = null)
        val result = runCatching { api.getPelanggan(search = search.takeIf(String::isNotBlank)) }
        val response = result.getOrNull()
        if (response == null) {
            _state.value = _state.value.copy(isLoading = false, error = "Koneksi gagal. Periksa backend lalu coba lagi.")
            return
        }
        val body = response.body()
        if (!response.isSuccessful || body?.success != true) {
            _state.value = _state.value.copy(isLoading = false, error = body?.message ?: responseError(response.errorBody()?.string()) ?: "Daftar pelanggan gagal dimuat (${response.code()}).")
            return
        }
        _state.value = _state.value.copy(customers = body.data.orEmpty(), isLoading = false)
    }

    private suspend fun loadVehicles(customer: PelangganDto) {
        val response = runCatching { api.getKendaraanByPelanggan(customer.id) }.getOrNull()
        if (response == null || !response.isSuccessful || response.body()?.success != true) {
            _state.value = _state.value.copy(
                isLoadingVehicles = false,
                error = response?.body()?.message ?: responseError(response?.errorBody()?.string()) ?: "Kendaraan pelanggan gagal dimuat."
            )
            return
        }
        _state.value = _state.value.copy(vehicles = response.body()?.data.orEmpty(), isLoadingVehicles = false)
    }

    private fun responseError(raw: String?): String? = runCatching {
        JSONObject(raw ?: return null).optString("message").takeIf(String::isNotBlank)
    }.getOrNull()
}

class CustomerManagementViewModelFactory(private val api: ApiService, context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(CustomerManagementViewModel::class.java)) error("ViewModel tidak dikenal")
        return CustomerManagementViewModel(api, appContext) as T
    }
}
