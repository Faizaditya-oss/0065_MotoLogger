package com.faizaditya.motolog.ui.screens.sparepart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import com.faizaditya.motolog.data.remote.dto.UpdateStokRequest
import com.faizaditya.motolog.data.remote.dto.UpdateInventoryRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.Response

data class InventoryState(
    val items: List<SparepartDto> = emptyList(),
    val search: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class InventoryViewModel(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(InventoryState())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    init { reload() }

    fun search(value: String) {
        _state.value = _state.value.copy(search = value, error = null)
        loadJob?.cancel()
        loadJob = viewModelScope.launch { delay(300); load() }
    }

    fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load() }
    }

    private suspend fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        try {
            val result = mutableListOf<SparepartDto>()
            for (active in listOf(true, false)) {
                var page = 1
                while (true) {
                    val response = api.getInventory(page, 100, _state.value.search.trim().takeIf { it.isNotEmpty() }, active)
                    if (!response.isSuccessful || response.body()?.success != true) {
                        _state.value = _state.value.copy(loading = false, error = message(response, "Daftar sparepart gagal dimuat."))
                        return
                    }
                    val batch = response.body()?.data.orEmpty()
                    result.addAll(batch)
                    if (batch.size < 100) break
                    page++
                }
            }
            _state.value = _state.value.copy(items = result.sortedBy { it.nama.lowercase() }, loading = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(loading = false, error = "Koneksi gagal saat memuat inventaris.")
        }
    }

    fun save(part: SparepartDto, onDone: () -> Unit) = viewModelScope.launch {
        mutate(onDone, "Sparepart tersimpan.") {
            if (part.id.isEmpty()) api.createSparepart(part) else api.updateInventory(part.id,
                UpdateInventoryRequest(part.kode, part.nama, part.kategori, part.hargaBeli, part.hargaJual, part.isActive))
        }
    }

    fun addStock(part: SparepartDto, amount: Int, onDone: () -> Unit) = viewModelScope.launch {
        mutate(onDone, "Stok masuk tersimpan.") { api.updateStok(part.id, UpdateStokRequest(amount, "tambah")) }
    }

    fun remove(part: SparepartDto, onDone: () -> Unit) = viewModelScope.launch {
        mutate(onDone, "Sparepart dihapus atau dinonaktifkan.") { api.deleteSparepart(part.id) }
    }

    private suspend fun mutate(onDone: () -> Unit, notice: String, action: suspend () -> Response<*>) {
        if (_state.value.saving) return
        _state.value = _state.value.copy(saving = true, error = null, notice = null)
        try {
            val response = action()
            val body = response.body() as? com.faizaditya.motolog.data.remote.dto.BaseResponse<*>
            if (!response.isSuccessful || body?.success != true) {
                _state.value = _state.value.copy(saving = false, error = message(response, "Perubahan gagal disimpan."))
                return
            }
            _state.value = _state.value.copy(saving = false, notice = body.message ?: notice)
            onDone()
            reload()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            _state.value = _state.value.copy(saving = false, error = "Koneksi gagal saat menyimpan perubahan.")
        }
    }

    private fun message(response: Response<*>, fallback: String): String =
        (response.body() as? com.faizaditya.motolog.data.remote.dto.BaseResponse<*>)?.message
            ?: runCatching { JSONObject(response.errorBody()?.string().orEmpty()).optString("message") }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
}

class InventoryViewModelFactory(private val api: ApiService) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = InventoryViewModel(api) as T
}
