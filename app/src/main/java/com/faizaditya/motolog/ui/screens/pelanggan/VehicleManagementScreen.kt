package com.faizaditya.motolog.ui.screens.pelanggan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.KendaraanDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleManagementScreen(api: ApiService, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val vm: CustomerManagementViewModel = viewModel(
        factory = remember(api, context) { CustomerManagementViewModelFactory(api, context) }
    )
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<KendaraanDto?>(null) }
    var deleting by remember { mutableStateOf<KendaraanDto?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { it?.let(vm::selectVehiclePhoto) }
    LaunchedEffect(vm) { vm.reloadVehicleResults() }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Kelola kendaraan") }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(state.vehicleSearch, vm::searchVehicles, Modifier.fillMaxWidth(),
                label = { Text("Cari plat, merek, atau tipe") }, singleLine = true)
            TextButton(onClick = vm::reloadVehicleResults) { Text("Muat ulang") }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            when {
                state.vehicleResultsLoading -> CircularProgressIndicator()
                state.vehicleResults.isEmpty() -> Text("Tidak ada kendaraan yang cocok.")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.vehicleResults, key = { it.id }) { vehicle ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(vehicle.platNomor, style = MaterialTheme.typography.titleMedium)
                                Text(vehicle.merk + " " + vehicle.tipe)
                                Text("Pemilik: " + (vehicle.pelangganNama ?: "Tidak tersedia"))
                                Text("Kilometer: " + (vehicle.kmTerakhir?.toString() ?: "Belum tersedia"))
                                VehiclePhotoPreview(vehicle.foto, "Foto kendaraan")
                                Row {
                                    TextButton(onClick = { vm.clearMessages(); editing = vehicle }) { Text("Ubah") }
                                    TextButton(onClick = { vm.clearMessages(); deleting = vehicle }) { Text("Hapus") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { vehicle ->
        VehicleFormDialog(
            customerId = vehicle.pelangganId, customerName = vehicle.pelangganNama ?: "Pemilik kendaraan",
            initial = vehicle, saving = state.isSaving, photoPath = state.vehiclePhotoPath ?: vehicle.foto,
            photoSaving = state.isSavingVehiclePhoto, error = state.error, onPickPhoto = { picker.launch("image/*") },
            dismiss = {
                if (!state.isSaving && !state.isSavingVehiclePhoto) {
                    vm.discardVehiclePhoto(); vm.clearMessages(); editing = null
                }
            },
            save = { updated -> vm.updateVehicle(updated, vehicle.foto) { editing = null; vm.reloadVehicleResults() } }
        )
    }
    deleting?.let { vehicle ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) deleting = null },
            title = { Text("Hapus kendaraan?") },
            text = { Column { Text("Hapus " + vehicle.platNomor + "? Kendaraan dengan riwayat servis tidak dapat dihapus.")
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) } } },
            confirmButton = { TextButton(enabled = !state.isSaving, onClick = {
                vm.deleteVehicle(vehicle) { deleting = null; vm.reloadVehicleResults() }
            }) { Text("Hapus") } },
            dismissButton = { TextButton(enabled = !state.isSaving, onClick = { deleting = null; vm.clearMessages() }) { Text("Batal") } }
        )
    }
}
