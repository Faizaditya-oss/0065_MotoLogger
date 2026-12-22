package com.faizaditya.motolog.ui.screens.servis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.KendaraanDto
import com.faizaditya.motolog.data.remote.dto.MechanicDto
import com.faizaditya.motolog.data.remote.dto.ServisDto
import com.faizaditya.motolog.data.local.toInvoiceData
import com.faizaditya.motolog.ui.screens.invoice.InvoiceExportButton
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.text.NumberFormat
import java.util.Locale

private val serviceStatuses = listOf(
    "menunggu" to "Menunggu",
    "proses" to "Dikerjakan",
    "selesai" to "Selesai",
    "batal" to "Dibatalkan",
    "diambil" to "Diambil"
)

@Composable
fun ServiceManagementScreen(api: ApiService, onBack: () -> Unit) {
    val vm: ServiceManagementViewModel = viewModel(factory = ServiceManagementViewModelFactory(api))
    val state by vm.state.collectAsState()
    LaunchedEffect(vm) {
        while (true) {
            delay(15_000)
            vm.refresh(silent = true)
        }
    }
    var editor by remember { mutableStateOf<ServisDto?>(null) }
    var creating by remember { mutableStateOf(false) }
    var statusTarget by remember { mutableStateOf<ServisDto?>(null) }
    var deleteTarget by remember { mutableStateOf<ServisDto?>(null) }

    ServiceManagementContent(
        api = api,
        state = state,
        onBack = onBack,
        onSearch = vm::onSearchChanged,
        onRefresh = { vm.refresh() },
        onCreate = { editor = null; creating = true },
        onEdit = { editor = it; creating = false },
        onStatus = { statusTarget = it },
        onParts = { vm.openParts(it) },
        onDelete = { deleteTarget = it }
    )

    if (state.partsServiceId != null) {
        ServicePartsDialog(
            parts = state.availableParts,
            selections = state.selectedParts,
            laborCost = state.partsLaborCost,
            loading = state.partsLoading,
            saving = state.partsSaving,
            canSave = state.partsLoaded,
            error = state.partsError,
            onAdd = vm::addPart,
            onQuantity = vm::changePartQuantity,
            onPrice = vm::changePartPrice,
            onSave = { vm.saveParts() },
            onDismiss = vm::closeParts
        )
    }

    if (creating || editor != null) {
        ServiceEditorDialog(
            initial = editor,
            vehicles = state.vehicles,
            mechanics = state.mechanics,
            saving = state.saving,
            onDismiss = { creating = false; editor = null },
            onSave = { vm.save(it, creating); creating = false; editor = null }
        )
    }
    statusTarget?.let { service ->
        AlertDialog(
            onDismissRequest = { statusTarget = null },
            title = { Text("Ubah status pesanan") },
            text = {
                Column {
                    serviceStatuses.forEach { (value, label) ->
                        TextButton(enabled = !state.saving, onClick = { vm.changeStatus(service, value); statusTarget = null }) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { statusTarget = null }) { Text("Tutup") } }
        )
    }
    deleteTarget?.let { service ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus pesanan?") },
            text = { Text("Pesanan ${service.nomorServis} hanya dapat dihapus jika statusnya menunggu atau dibatalkan. Stok sparepart akan dikembalikan.") },
            confirmButton = {
                TextButton(enabled = !state.saving, onClick = { vm.delete(service); deleteTarget = null }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceManagementContent(
    api: ApiService,
    state: ServiceManagementState,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (ServisDto) -> Unit,
    onStatus: (ServisDto) -> Unit,
    onParts: (ServisDto) -> Unit,
    onDelete: (ServisDto) -> Unit
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Pesanan Servis") }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.accessDenied) {
                Text("Akses ditolak. Pengelolaan pesanan hanya tersedia untuk Admin.", color = MaterialTheme.colorScheme.error)
                return@Column
            }
            OutlinedTextField(
                value = state.search,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari nomor servis, plat, nama pelanggan, atau keluhan") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreate) { Text("Pesanan baru") }
                OutlinedButton(onClick = onRefresh) { Text("Muat ulang") }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.loading) {
                CircularProgressIndicator()
            } else if (state.services.isEmpty()) {
                Text("Belum ada pesanan yang cocok.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.services, key = { it.id }) { service ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(service.nomorServis, style = MaterialTheme.typography.titleMedium)
                                Text("${service.nomorPolisi ?: "Plat belum tersedia"} • ${listOfNotNull(service.merk, service.model).joinToString(" ")}")
                                Text("Pelanggan: ${service.pelangganNama ?: "—"} • Mekanik: ${service.mekanikNama ?: "Belum ditugaskan"}")
                                Text("Tanggal masuk: ${service.tanggalMasuk.take(10)}")
                                Text("Status: ${statusLabel(service.status)}")
                                Text("Keluhan: ${service.keluhan}")
                                Text("Kilometer saat servis: ${service.kmSaatServis?.let { "$it km" } ?: "Belum tersedia"}")
                                Text("Biaya jasa: ${formatCurrency(service.biayaJasa)}")
                                Text("Total biaya servis: ${formatCurrency(service.totalBiaya)}")
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onEdit(service) }) { Text("Koreksi") }
                                    TextButton(onClick = { onStatus(service) }) { Text("Ubah status") }
                                    if (service.status == "menunggu" || service.status == "batal") {
                                        TextButton(onClick = { onDelete(service) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                                TextButton(onClick = { onParts(service) }) { Text("Kelola sparepart") }
                                InvoiceExportButton {
                                    val response = api.getServisById(service.id)
                                    val body = response.body()
                                    if (!response.isSuccessful || body?.success != true || body.data == null) {
                                        error(body?.message ?: "Detail servis gagal dimuat.")
                                    }
                                    body.data.toInvoiceData()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceEditorDialog(
    initial: ServisDto?,
    vehicles: List<KendaraanDto>,
    mechanics: List<MechanicDto>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ServisDto) -> Unit
) {
    var selectedVehicleId by remember(initial) { mutableStateOf(initial?.kendaraanId.orEmpty()) }
    var selectedMechanicId by remember(initial) { mutableStateOf(initial?.mekanikId.orEmpty())
    }
    var dateText by remember(initial) { mutableStateOf(initial?.tanggalMasuk?.take(10) ?: LocalDate.now().toString()) }
    var complaint by remember(initial) { mutableStateOf(initial?.keluhan.orEmpty()) }
    var kmText by remember(initial) { mutableStateOf(initial?.kmSaatServis?.toString().orEmpty()) }
    var costText by remember(initial) {
        mutableStateOf(initial?.biayaJasa?.stripTrailingZeros()?.toPlainString() ?: "0")
    }
    var picker by remember { mutableStateOf("") }
    var validation by remember { mutableStateOf<String?>(null) }
    val isCreate = initial == null
    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
    val selectedMechanic = mechanics.firstOrNull { it.id == selectedMechanicId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCreate) "Buat Pesanan Servis" else "Koreksi Pesanan ${initial?.nomorServis}") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { picker = "vehicle" }) {
                    Text(selectedVehicle?.let {
                        val account = if (it.pelangganUserId == null) "akun pelanggan belum terhubung" else "akun pelanggan terhubung"
                        "Kendaraan: ${it.platNomor} • ${it.merk} ${it.tipe} — ${it.pelangganNama ?: "Pemilik tidak diketahui"} ($account)"
                    } ?: "Pilih kendaraan dan pastikan nama pemiliknya benar")
                }
                TextButton(onClick = { picker = "mechanic" }) {
                    Text(selectedMechanic?.let { "Mekanik: ${it.nama}" } ?: "Pilih mekanik")
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Tanggal masuk servis (YYYY-MM-DD)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = complaint,
                    onValueChange = { complaint = it },
                    label = { Text("Keluhan pelanggan") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it.filter(Char::isDigit) },
                    label = { Text("Kilometer saat servis") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter(Char::isDigit) },
                    label = { Text("Biaya jasa (Rp, tanpa titik pemisah)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Text("Contoh: masukkan 25000 untuk Rp25.000. Total biaya servis dihitung dari biaya jasa dan sparepart.", style = MaterialTheme.typography.bodySmall)
                if (!isCreate) Text("Status saat ini: ${statusLabel(initial!!.status)}. Ubah status dari menu pesanan.")
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                val parsedDate = try { LocalDate.parse(dateText.trim()) } catch (_: DateTimeParseException) { null }
                val km = kmText.toIntOrNull()
                val cost = costText.toBigDecimalOrNull()
                validation = when {
                    selectedVehicleId.isBlank() -> "Pilih kendaraan terlebih dahulu."
                    selectedMechanicId.isBlank() -> "Pilih mekanik yang ditugaskan."
                    parsedDate == null -> "Tanggal harus berformat YYYY-MM-DD."
                    complaint.trim().length < 5 -> "Keluhan minimal 5 karakter."
                    km == null -> "Kilometer harus berupa angka."
                    cost == null || cost < BigDecimal.ZERO -> "Masukkan biaya jasa dalam angka rupiah tanpa pemisah."
                    else -> null
                }
                if (validation == null) {
                    onSave(ServisDto(
                        id = initial?.id.orEmpty(), nomorServis = initial?.nomorServis.orEmpty(),
                        kendaraanId = selectedVehicleId, mekanikId = selectedMechanicId,
                        tanggalMasuk = "${parsedDate}T00:00:00.000Z", keluhan = complaint.trim(),
                        status = initial?.status ?: "menunggu", kmSaatServis = km, biayaJasa = cost,
                        totalBiaya = initial?.totalBiaya, detailServis = null,
                        diagnosa = initial?.diagnosa, catatan = initial?.catatan
                    ))
                }
            }) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )

    when (picker) {
        "vehicle" -> OptionDialog(
            title = "Pilih kendaraan",
            options = vehicles.map {
                val owner = it.pelangganNama ?: "Pemilik tidak diketahui"
                val phone = it.pelangganTelepon?.takeIf(String::isNotBlank)?.let { value -> " • $value" }.orEmpty()
                val account = if (it.pelangganUserId == null) " — belum terhubung ke akun aplikasi" else " — akun terhubung"
                it.id to "${it.platNomor} • ${it.merk} ${it.tipe} — $owner$phone$account"
            },
            onSelect = { selectedVehicleId = it; picker = "" },
            onDismiss = { picker = "" }
        )
        "mechanic" -> OptionDialog(
            title = "Pilih mekanik",
            options = mechanics.map { it.id to "${it.nama} (@${it.username})" },
            onSelect = { selectedMechanicId = it; picker = "" },
            onDismiss = { picker = "" }
        )
    }
}

@Composable
private fun OptionDialog(title: String, options: List<Pair<String, String>>, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                options.forEach { (id, label) -> TextButton(onClick = { onSelect(id) }) { Text(label) } }
                if (options.isEmpty()) Text("Data pilihan belum tersedia.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

private fun statusLabel(status: String): String = serviceStatuses.firstOrNull { it.first == status }?.second ?: status

private fun formatCurrency(value: BigDecimal?): String = value?.let {
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(it)
} ?: "Belum tersedia"
