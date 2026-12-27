package com.faizaditya.motolog.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.CustomerKendaraanDto
import com.faizaditya.motolog.data.remote.dto.CustomerServisDto
import com.faizaditya.motolog.ui.screens.pelanggan.VehiclePhotoPreview
import com.faizaditya.motolog.data.local.toInvoiceData
import com.faizaditya.motolog.ui.screens.invoice.InvoiceExportButton
import com.faizaditya.motolog.ui.screens.invoice.LocalInvoicesScreen

@Composable
fun CustomerDashboardScreen(
    apiService: ApiService,
    sessionKey: String?,
    onLogout: () -> Unit
) {
    val dashboardViewModel: CustomerDashboardViewModel = viewModel(
        key = "customer-dashboard:${sessionKey.orEmpty()}",
        factory = CustomerDashboardViewModelFactory(apiService)
    )
    val state by dashboardViewModel.uiState.collectAsState()
    var showInvoices by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(dashboardViewModel) {
        while (true) {
            delay(15_000)
            dashboardViewModel.refresh(silent = true)
        }
    }

    if (showInvoices) {
        LocalInvoicesScreen(
            onBack = { showInvoices = false },
            customerId = state.profile?.id,
            legacyServiceIds = state.serviceHistory.map { it.id }.toSet()
        )
        return
    }
    CustomerDashboardContent(
        api = apiService,
        state = state,
        onRefresh = { dashboardViewModel.refresh() },
        onOpenInvoices = { showInvoices = true },
        onLogout = onLogout
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerDashboardContent(
    api: ApiService,
    state: CustomerDashboardUiState,
    onRefresh: () -> Unit,
    onOpenInvoices: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard Pelanggan") },
                actions = { TextButton(onClick = onLogout) { Text("Keluar") } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    state.profile?.nama?.let { "Halo, $it" } ?: "Ringkasan kendaraan Anda",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "Lihat kendaraan dan perkembangan servis yang terhubung ke akun Anda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onOpenInvoices, enabled = state.profile != null, modifier = Modifier.fillMaxWidth()) {
                Text("Nota PDF lokal")
            }

            when {
                state.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator() }

                state.accessDenied -> Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Akses dashboard pelanggan ditolak. Akun ini bukan akun pelanggan.",
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                state.errorMessage != null -> Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRefresh) { Text("Coba lagi") }
                    }
                }

                else -> {
                    CustomerOverview(
                        vehicleCount = state.vehicles.size,
                        activeServiceCount = state.serviceHistory.count {
                            it.status.equals("menunggu", ignoreCase = true) ||
                                it.status.equals("proses", ignoreCase = true)
                        }
                    )
                    CustomerVehicleSection(state.vehicles)
                    CustomerServiceHistory(state.serviceHistory, state.profile?.id, state.profile?.nama, api)
                }
            }
        }
    }
}

@Composable
private fun CustomerOverview(vehicleCount: Int, activeServiceCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OverviewCard("Kendaraan", vehicleCount, Modifier.weight(1f))
        OverviewCard("Servis aktif", activeServiceCount, Modifier.weight(1f))
    }
}

@Composable
private fun OverviewCard(label: String, count: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CustomerVehicleSection(vehicles: List<CustomerKendaraanDto>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Kendaraan saya", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (vehicles.isEmpty()) {
            EmptyCustomerCard("Belum ada kendaraan yang terhubung ke akun ini.")
        } else {
            vehicles.forEach { vehicle -> CustomerVehicleCard(vehicle) }
        }
    }
}

@Composable
private fun CustomerVehicleCard(vehicle: CustomerKendaraanDto) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VehiclePhotoPreview(vehicle.foto, "Foto kendaraan ${vehicle.nomorPolisi}")
            Text(vehicle.nomorPolisi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(vehicle.merk, vehicle.model, vehicle.tahun?.toString()).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium
            )
            vehicle.warna?.takeIf(String::isNotBlank)?.let {
                Text("Warna: $it", style = MaterialTheme.typography.bodySmall)
            }
            vehicle.kmTerakhir?.let {
                Text("Kilometer terakhir: $it km", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CustomerServiceHistory(services: List<CustomerServisDto>, customerId: String?, customerName: String?, api: ApiService) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Riwayat dan status servis", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (services.isEmpty()) {
            EmptyCustomerCard("Belum ada riwayat servis untuk kendaraan Anda.")
        } else {
            services.forEach { service -> key(service.id) { CustomerServiceCard(service, customerId, customerName, api) } }
        }
    }
}

@Composable
private fun CustomerServiceCard(service: CustomerServisDto, customerId: String?, customerName: String?, api: ApiService) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(service.nomorServis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    customerStatusLabel(service.status),
                    color = customerStatusColor(service.status),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Text(
                listOfNotNull(service.nomorPolisi, service.merk, service.model).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium
            )
            Text("Keluhan: ${service.keluhan}", style = MaterialTheme.typography.bodyMedium)
            Text("Tanggal masuk: ${service.tanggalMasuk.take(10)}", style = MaterialTheme.typography.bodySmall)
            service.tanggalSelesai?.take(10)?.let { Text("Selesai: $it", style = MaterialTheme.typography.bodySmall) }
            InvoiceExportButton {
                val response = api.getMyServis()
                val body = response.body()
                if (!response.isSuccessful || body?.success != true) error(body?.message ?: "Riwayat servis gagal dimuat.")
                val latest = body.data.orEmpty().firstOrNull { it.id == service.id }
                    ?: error("Servis tidak ditemukan pada riwayat terbaru.")
                latest.toInvoiceData(requireNotNull(customerId) { "Profil pelanggan belum tersedia." }, customerName)
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun EmptyCustomerCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(message, modifier = Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun customerStatusColor(status: String) = when (status.lowercase()) {
    "menunggu" -> MaterialTheme.colorScheme.tertiary
    "proses" -> MaterialTheme.colorScheme.primary
    "selesai", "diambil" -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.error
}

private fun customerStatusLabel(status: String) = when (status.lowercase()) {
    "menunggu" -> "Menunggu"
    "proses" -> "Dikerjakan"
    "selesai" -> "Selesai"
    "diambil" -> "Sudah diambil"
    "batal" -> "Dibatalkan"
    else -> status
}
