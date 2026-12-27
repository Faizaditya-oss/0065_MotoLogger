package com.faizaditya.motolog.ui.screens.pelanggan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.KendaraanDto
import com.faizaditya.motolog.data.remote.dto.PelangganDto

@Composable
fun CustomerManagementScreen(apiService: ApiService, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val vm: CustomerManagementViewModel = viewModel(
        factory = remember(apiService, context) { CustomerManagementViewModelFactory(apiService, context) }
    )
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<PelangganDto?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PelangganDto?>(null) }
    var statusTarget by remember { mutableStateOf<PelangganDto?>(null) }
    var addingVehicle by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<KendaraanDto?>(null) }
    var deletingVehicle by remember { mutableStateOf<KendaraanDto?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(vm::selectVehiclePhoto)
    }

    CustomerManagementContent(
        state = state,
        onBack = onBack,
        onSearch = vm::onSearchChanged,
        onRefresh = vm::refresh,
        onAdd = { adding = true },
        onEdit = { editing = it },
        onDelete = { deleting = it },
        onToggleStatus = { statusTarget = it },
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
    statusTarget?.let { customer ->
        val activating = !customer.isActive
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) statusTarget = null },
            title = { Text(if (activating) "Aktifkan pelanggan?" else "Nonaktifkan pelanggan?") },
            text = {
                Text(
                    if (activating) "Akun data pelanggan ${customer.nama} akan diaktifkan kembali. Kendaraan dan riwayat servisnya tetap tersedia."
                    else "Pelanggan ${customer.nama} tidak dapat membuka profil, kendaraan, atau riwayat servisnya selama dinonaktifkan. Data kendaraan dan riwayat servis tidak dihapus."
                )
            },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = {
                    vm.setCustomerActive(customer, activating)
                    statusTarget = null
                }) { Text(if (activating) "Aktifkan" else "Nonaktifkan") }
            },
            dismissButton = { TextButton(enabled = !state.isSaving, onClick = { statusTarget = null }) { Text("Batal") } }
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
            onEdit = { editingVehicle = it },
            onDelete = { deletingVehicle = it },
            dismiss = { addingVehicle = false; editingVehicle = null; deletingVehicle = null; vm.closeVehicles() }
        )
        if (addingVehicle || editingVehicle != null) {
            VehicleFormDialog(
                customerId = customer.id,
                customerName = customer.nama,
                initial = editingVehicle,
                saving = state.isSaving,
                photoPath = state.vehiclePhotoPath ?: editingVehicle?.foto,
                photoSaving = state.isSavingVehiclePhoto,
                error = state.error,
                onPickPhoto = { photoPicker.launch("image/*") },
                dismiss = { if (!state.isSaving && !state.isSavingVehiclePhoto) { addingVehicle = false; editingVehicle = null; vm.discardVehiclePhoto(); vm.clearMessages() } },
                save = { vehicle ->
                    if (editingVehicle == null) vm.createVehicle(vehicle) { addingVehicle = false }
                    else vm.updateVehicle(vehicle, editingVehicle?.foto) { editingVehicle = null }
                }
            )
        }
        deletingVehicle?.let { vehicle ->
            AlertDialog(
                onDismissRequest = { if (!state.isSaving) deletingVehicle = null },
                title = { Text("Hapus kendaraan?") },
                text = { Text("Kendaraan " + vehicle.platNomor + " akan dihapus jika tidak memiliki riwayat servis.") },
                confirmButton = { TextButton(enabled = !state.isSaving, onClick = {
                    vm.deleteVehicle(vehicle) { deletingVehicle = null }
                }) { Text("Hapus") } },
                dismissButton = { TextButton(enabled = !state.isSaving, onClick = { deletingVehicle = null; vm.clearMessages() }) { Text("Batal") } }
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
    onToggleStatus: (PelangganDto) -> Unit,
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
                                Text(
                                    if (customer.isActive) "Status: Aktif" else "Status: Nonaktif",
                                    color = if (customer.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text("Telepon: ${customer.noHp}")
                                Text("Alamat: ${customer.alamat}")
                                customer.email?.takeIf(String::isNotBlank)?.let { Text("Email: $it") }
                                Text("Kendaraan: ${customer.jumlahKendaraan ?: 0} · ${if (customer.userId == null) "Pelanggan walk-in" else "Akun aplikasi terhubung"}", style = MaterialTheme.typography.bodySmall)
                                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onVehicles(customer) }) { Text("Kendaraan") }
                                        TextButton(onClick = { onEdit(customer) }) { Text("Ubah") }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onToggleStatus(customer) }) {
                                            Text(if (customer.isActive) "Nonaktifkan" else "Aktifkan")
                                        }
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
}

@Composable
private fun CustomerVehiclesDialog(
    customer: PelangganDto,
    vehicles: List<KendaraanDto>,
    loading: Boolean,
    saving: Boolean,
    error: String?,
    addVehicle: () -> Unit,
    onEdit: (KendaraanDto) -> Unit,
    onDelete: (KendaraanDto) -> Unit,
    dismiss: () -> Unit
) {
    var search by remember(customer.id) { mutableStateOf("") }
    val filtered = vehicles.filter {
        listOf(it.platNomor, it.merk, it.tipe).any { value -> value.contains(search.trim(), ignoreCase = true) }
    }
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
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                    label = { Text("Cari plat, merek, atau tipe") }, singleLine = true)
                when {
                    loading -> CircularProgressIndicator()
                    filtered.isEmpty() -> Text("Tidak ada kendaraan yang cocok.")
                    else -> filtered.forEach { vehicle ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(vehicle.platNomor, fontWeight = FontWeight.SemiBold)
                                VehiclePhotoPreview(vehicle.foto, "Foto kendaraan ${vehicle.platNomor}")
                                Text(listOfNotNull(vehicle.merk, vehicle.tipe, vehicle.tahun?.toString()).joinToString(" · "))
                                vehicle.warna?.takeIf(String::isNotBlank)?.let { Text("Warna: $it") }
                                vehicle.kmTerakhir?.let { Text("Kilometer terakhir: $it km") }
                                Row {
                                    TextButton(onClick = { onEdit(vehicle) }) { Text("Ubah") }
                                    TextButton(onClick = { onDelete(vehicle) }) { Text("Hapus") }
                                }
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (customer.isActive) TextButton(onClick = addVehicle) { Text("Tambah kendaraan") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = dismiss) { Text("Tutup") } }
    )
}

@Composable
internal fun VehicleFormDialog(
    customerId: String,
    customerName: String,
    initial: KendaraanDto?,
    saving: Boolean,
    photoPath: String?,
    photoSaving: Boolean,
    error: String?,
    onPickPhoto: () -> Unit,
    dismiss: () -> Unit,
    save: (KendaraanDto) -> Unit
) {
    var plate by remember(initial?.id) { mutableStateOf(initial?.platNomor.orEmpty()) }
    var make by remember(initial?.id) { mutableStateOf(initial?.merk.orEmpty()) }
    var model by remember(initial?.id) { mutableStateOf(initial?.tipe.orEmpty()) }
    var year by remember(initial?.id) { mutableStateOf(initial?.tahun?.toString().orEmpty()) }
    var color by remember(initial?.id) { mutableStateOf(initial?.warna.orEmpty()) }
    var mileage by remember(initial?.id) { mutableStateOf(initial?.kmTerakhir?.toString() ?: "0") }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (initial == null) "Tambah kendaraan" else "Ubah kendaraan") },
        text = {
            Column(Modifier.height(480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pemilik: $customerName")
                OutlinedTextField(plate, { plate = it.uppercase(); validation = null }, Modifier.fillMaxWidth(), label = { Text("Nomor polisi *") }, singleLine = true)
                OutlinedTextField(make, { make = it; validation = null }, Modifier.fillMaxWidth(), label = { Text("Merek *") }, singleLine = true)
                OutlinedTextField(model, { model = it; validation = null }, Modifier.fillMaxWidth(), label = { Text("Tipe / model *") }, singleLine = true)
                OutlinedTextField(year, { year = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Tahun (opsional)") }, singleLine = true)
                OutlinedTextField(color, { color = it }, Modifier.fillMaxWidth(), label = { Text("Warna") }, singleLine = true)
                OutlinedTextField(mileage, { mileage = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Kilometer terakhir") }, singleLine = true)
                OutlinedButton(enabled = !photoSaving && !saving, onClick = onPickPhoto) {
                    Text(if (photoSaving) "Menyimpan foto…" else if (photoPath == null) "Pilih foto kendaraan" else "Ganti foto kendaraan")
                }
                VehiclePhotoPreview(photoPath, "Pratinjau foto kendaraan")
                Text("Foto dikompres dan disimpan privat di Context.filesDir pada perangkat ini.", style = MaterialTheme.typography.bodySmall)
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving && !photoSaving, onClick = {
                val parsedYear = year.toIntOrNull()
                val parsedMileage = mileage.toIntOrNull()
                if (plate.isBlank() || make.isBlank() || model.isBlank()) validation = "Nomor polisi, merek, dan tipe wajib diisi."
                else if (year.isNotBlank() && parsedYear == null) validation = "Tahun tidak valid."
                else if (parsedMileage == null) validation = "Kilometer harus berupa angka."
                else save(KendaraanDto(
                    id = initial?.id.orEmpty(), pelangganId = customerId, platNomor = plate.trim(), merk = make.trim(), tipe = model.trim(),
                    tahun = parsedYear, warna = color.trim(), kmTerakhir = parsedMileage, foto = photoPath, isActive = initial?.isActive ?: true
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
