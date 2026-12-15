package com.faizaditya.motolog.ui.screens.pelanggan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.KendaraanDto
import com.faizaditya.motolog.data.remote.dto.PelangganDto

@Composable
fun CustomerManagementScreen(apiService: ApiService, onBack: () -> Unit) {
    val vm: CustomerManagementViewModel = viewModel(factory = CustomerManagementViewModelFactory(apiService))
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<PelangganDto?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PelangganDto?>(null) }
    var addingVehicle by remember { mutableStateOf(false) }

    CustomerManagementContent(
        state = state,
        onBack = onBack,
        onSearch = vm::onSearchChanged,
        onRefresh = vm::refresh,
        onAdd = { adding = true },
        onEdit = { editing = it },
        onDelete = { deleting = it },
        onVehicles = vm::openVehicles,
        onDismissMessage = vm::clearMessages
    )

    if (adding || editing != null) {
        CustomerFormDialog(
            customer = editing,
            saving = state.isSaving,
            error = state.error,
            onDismiss = { if (!state.isSaving) { adding = false; editing = null; vm.clearMessages() } },
            onSave = { customer, isCreate ->
                vm.save(customer, isCreate) { adding = false; editing = null }
            }
        )
    }
    deleting?.let { customer ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus pelanggan?") },
            text = { Text("Data ${customer.nama} akan dihapus. Penghapusan ditolak jika pelanggan masih memiliki servis aktif atau kendaraan.") },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = { vm.delete(customer); deleting = null }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }
    state.selectedCustomer?.let { customer ->
        CustomerVehiclesDialog(
            customer = customer,
            vehicles = state.vehicles,
            loading = state.isLoadingVehicles,
            saving = state.isSaving,
            error = state.error,
            addVehicle = { addingVehicle = true },
            dismiss = { addingVehicle = false; vm.closeVehicles() }
        )
        if (addingVehicle) {
            VehicleFormDialog(
                customer = customer,
                saving = state.isSaving,
                error = state.error,
                dismiss = { if (!state.isSaving) { addingVehicle = false; vm.clearMessages() } },
                save = { vehicle -> vm.createVehicle(vehicle) { addingVehicle = false } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerManagementContent(
    state: CustomerManagementState,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (PelangganDto) -> Unit,
    onDelete: (PelangganDto) -> Unit,
    onVehicles: (PelangganDto) -> Unit,
    onDismissMessage: () -> Unit
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Data Pelanggan") }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = state.search,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari nama atau nomor telepon") },
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("Tambah pelanggan") }
                OutlinedButton(onClick = onRefresh) { Text("Muat ulang") }
            }
            state.notice?.let { Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary) } }
            state.error?.let { Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onDismissMessage) { Text("Tutup") }
                }
            } }
            when {
                state.isLoading -> CircularProgressIndicator()
                state.accessDenied -> Text("Akses ditolak. Hanya Admin yang dapat mengelola pelanggan.", color = MaterialTheme.colorScheme.error)
                state.customers.isEmpty() -> Text("Belum ada pelanggan yang cocok.")
                else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.customers, key = { it.id }) { customer ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(customer.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Telepon: ${customer.noHp}")
                                Text("Alamat: ${customer.alamat}")
                                customer.email?.takeIf(String::isNotBlank)?.let { Text("Email: $it") }
                                Text("Kendaraan: ${customer.jumlahKendaraan ?: 0} · ${if (customer.userId == null) "Pelanggan walk-in" else "Akun aplikasi terhubung"}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onVehicles(customer) }) { Text("Kendaraan") }
                                    TextButton(onClick = { onEdit(customer) }) { Text("Ubah") }
                                    TextButton(onClick = { onDelete(customer) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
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
private fun CustomerVehiclesDialog(
    customer: PelangganDto,
    vehicles: List<KendaraanDto>,
    loading: Boolean,
    saving: Boolean,
    error: String?,
    addVehicle: () -> Unit,
    dismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!saving) dismiss() },
        title = { Text("Kendaraan · ${customer.nama}") },
        text = {
            Column(Modifier.height(360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (customer.userId != null) "Kendaraan yang ditambahkan Admin akan muncul di menu Kendaraan Saya pada akun pelanggan ini."
                    else "Pelanggan ini belum memiliki akun aplikasi. Kendaraan tercatat di dashboard Admin, tetapi belum muncul di dashboard pelanggan.",
                    style = MaterialTheme.typography.bodySmall
                )
                when {
                    loading -> CircularProgressIndicator()
                    vehicles.isEmpty() -> Text("Belum ada kendaraan untuk pelanggan ini.")
                    else -> vehicles.forEach { vehicle ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(vehicle.platNomor, fontWeight = FontWeight.SemiBold)
                                Text(listOfNotNull(vehicle.merk, vehicle.tipe, vehicle.tahun?.toString()).joinToString(" · "))
                                vehicle.warna?.takeIf(String::isNotBlank)?.let { Text("Warna: $it") }
                                vehicle.kmTerakhir?.let { Text("Kilometer terakhir: $it km") }
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = addVehicle) { Text("Tambah kendaraan") } },
        dismissButton = { TextButton(enabled = !saving, onClick = dismiss) { Text("Tutup") } }
    )
}

@Composable
private fun VehicleFormDialog(
    customer: PelangganDto,
    saving: Boolean,
    error: String?,
    dismiss: () -> Unit,
    save: (KendaraanDto) -> Unit
) {
    var plate by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("0") }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Tambah kendaraan") },
        text = {
            Column(Modifier.height(430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pemilik: ${customer.nama}")
                OutlinedTextField(plate, { plate = it.uppercase(); validation = null }, Modifier.fillMaxWidth(), label = { Text("Nomor polisi *") }, singleLine = true)
                OutlinedTextField(make, { make = it; validation = null }, Modifier.fillMaxWidth(), label = { Text("Merek *") }, singleLine = true)
                OutlinedTextField(model, { model = it; validation = null }, Modifier.fillMaxWidth(), label = { Text("Tipe / model *") }, singleLine = true)
                OutlinedTextField(year, { year = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Tahun (opsional)") }, singleLine = true)
                OutlinedTextField(color, { color = it }, Modifier.fillMaxWidth(), label = { Text("Warna") }, singleLine = true)
                OutlinedTextField(mileage, { mileage = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Kilometer terakhir") }, singleLine = true)
                Text("Foto kendaraan dapat ditambahkan melalui penyimpanan foto lokal sesuai tahap REQ-12.", style = MaterialTheme.typography.bodySmall)
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                val parsedYear = year.toIntOrNull()
                val parsedMileage = mileage.toIntOrNull()
                if (plate.isBlank() || make.isBlank() || model.isBlank()) validation = "Nomor polisi, merek, dan tipe wajib diisi."
                else if (year.isNotBlank() && parsedYear == null) validation = "Tahun tidak valid."
                else if (parsedMileage == null) validation = "Kilometer harus berupa angka."
                else save(KendaraanDto(
                    id = "", pelangganId = customer.id, platNomor = plate.trim(), merk = make.trim(), tipe = model.trim(),
                    tahun = parsedYear, warna = color.trim(), kmTerakhir = parsedMileage, foto = null, isActive = true
                ))
            }) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = dismiss) { Text("Batal") } }
    )
}

@Composable
private fun CustomerFormDialog(
    customer: PelangganDto?,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (PelangganDto, Boolean) -> Unit
) {
    val isCreate = customer == null
    var name by remember(customer?.id) { mutableStateOf(customer?.nama.orEmpty()) }
    var phone by remember(customer?.id) { mutableStateOf(customer?.noHp.orEmpty()) }
    var address by remember(customer?.id) { mutableStateOf(customer?.alamat.orEmpty()) }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCreate) "Tambah pelanggan" else "Ubah data pelanggan") },
        text = {
            Column(Modifier.height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isCreate) Text("Pelanggan walk-in tidak memerlukan akun aplikasi. Pelanggan yang mendaftar sendiri sudah tercatat otomatis.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(name, { name = it; validation = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Nama lengkap *") }, singleLine = true)
                OutlinedTextField(phone, { phone = it; validation = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Nomor telepon *") }, singleLine = true)
                OutlinedTextField(address, { address = it; validation = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Alamat *") }, minLines = 2)
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                if (name.isBlank() || phone.isBlank() || address.isBlank()) {
                    validation = "Nama, nomor telepon, dan alamat wajib diisi."
                } else {
                    onSave(PelangganDto(
                        id = customer?.id.orEmpty(), userId = customer?.userId,
                        nama = name.trim(), noHp = phone.trim(), email = customer?.email,
                        alamat = address.trim(), jumlahKendaraan = customer?.jumlahKendaraan
                    ), isCreate)
                }
            }) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal") } }
    )
}
