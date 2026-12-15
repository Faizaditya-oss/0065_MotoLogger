package com.faizaditya.motolog.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.MechanicServisDto
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import com.faizaditya.motolog.data.remote.dto.SparepartDto
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MechanicDashboardScreen(
    apiService: ApiService,
    onLogout: () -> Unit
) {
    val dashboardViewModel: MechanicDashboardViewModel = viewModel(
        factory = MechanicDashboardViewModelFactory(apiService)
    )
    val state by dashboardViewModel.uiState.collectAsState()
    LaunchedEffect(dashboardViewModel) {
        while (true) {
            delay(15_000)
            dashboardViewModel.refresh(silent = true)
        }
    }

    MechanicDashboardContent(
        state = state,
        onRefresh = { dashboardViewModel.refresh() },
        onUpdateStatus = dashboardViewModel::updateStatus,
        onManageParts = dashboardViewModel::manageParts,
        onAddPart = dashboardViewModel::addPart,
        onChangePartQuantity = dashboardViewModel::changePartQuantity,
        onSaveParts = dashboardViewModel::saveParts,
        onClosePartsEditor = dashboardViewModel::closePartsEditor,
        onLogout = onLogout
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MechanicDashboardContent(
    state: MechanicDashboardUiState,
    onRefresh: () -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onManageParts: (String) -> Unit,
    onAddPart: (String) -> Unit,
    onChangePartQuantity: (String, Int) -> Unit,
    onSaveParts: () -> Unit,
    onClosePartsEditor: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard Mekanik") },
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
                    state.mechanicName?.let { "Halo, $it" } ?: "Ruang kerja mekanik",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "Pantau pesanan yang ditugaskan kepada Anda dan perbarui status pengerjaannya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when {
                state.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator() }

                state.accessDenied -> Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Akses dashboard mekanik ditolak. Akun ini bukan akun mekanik.",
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
                    if (state.summary != null) {
                        MechanicStatusSummary(state.summary)
                    }
                    state.actionMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Antrean tugas saya", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (state.orders.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Belum ada pesanan aktif yang ditugaskan kepada Anda.",
                                modifier = Modifier.padding(20.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        state.orders.forEach { service ->
                            MechanicServiceCard(
                                service = service,
                                isUpdating = state.updatingServiceId == service.id,
                                anyUpdateInProgress = state.updatingServiceId != null,
                                canManageParts = service.status.equals("proses", ignoreCase = true),
                                onUpdateStatus = onUpdateStatus,
                                onManageParts = onManageParts
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.partsServiceId != null) {
        MechanicPartsDialog(
            state = state,
            onAdd = onAddPart,
            onChangeQuantity = onChangePartQuantity,
            onSave = onSaveParts,
            onDismiss = onClosePartsEditor
        )
    }
}

@Composable
private fun MechanicStatusSummary(summary: ServiceSummaryDto) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MechanicMetric("Menunggu", summary.menunggu ?: 0, Modifier.weight(1f))
        MechanicMetric("Dikerjakan", summary.proses ?: 0, Modifier.weight(1f))
        MechanicMetric("Selesai", (summary.selesai ?: 0) + (summary.diambil ?: 0), Modifier.weight(1f))
    }
}

@Composable
private fun MechanicMetric(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun MechanicServiceCard(
    service: MechanicServisDto,
    isUpdating: Boolean,
    anyUpdateInProgress: Boolean,
    canManageParts: Boolean,
    onUpdateStatus: (String, String) -> Unit,
    onManageParts: (String) -> Unit
) {
    val nextStatus = when (service.status.lowercase()) {
        "menunggu" -> "proses"
        "proses" -> "selesai"
        else -> null
    }
    val nextStatusLabel = when (nextStatus) {
        "proses" -> "Mulai pengerjaan"
        "selesai" -> "Tandai selesai"
        else -> null
    }
    val vehicle = listOfNotNull(service.merk, service.model).joinToString(" ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(service.nomorServis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(statusLabel(service.status), style = MaterialTheme.typography.labelLarge, color = statusColor(service.status))
            }
            Text(
                listOfNotNull(service.nomorPolisi, vehicle.takeIf(String::isNotBlank)).joinToString(" • ")
                    .ifBlank { "Kendaraan" },
                style = MaterialTheme.typography.bodyMedium
            )
            Text("Pelanggan: ${service.pelangganNama ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("Keluhan: ${service.keluhan}", style = MaterialTheme.typography.bodyMedium)
            Text("Masuk: ${service.tanggalMasuk.take(10)}", style = MaterialTheme.typography.bodySmall)

            if (nextStatus != null && nextStatusLabel != null) {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = { onUpdateStatus(service.id, nextStatus) },
                    enabled = !anyUpdateInProgress,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp).padding(end = 4.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(nextStatusLabel)
                }
            }
            if (canManageParts) {
                OutlinedButton(
                    onClick = { onManageParts(service.id) },
                    enabled = !anyUpdateInProgress,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Catat sparepart") }
            }
        }
    }
}

@Composable
private fun MechanicPartsDialog(
    state: MechanicDashboardUiState,
    onAdd: (String) -> Unit,
    onChangeQuantity: (String, Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val partsById = state.availableParts.associateBy { it.id }
    val totalParts = state.selectedParts.fold(java.math.BigDecimal.ZERO) { runningTotal, selection ->
        val price = selection.unitPrice ?: partsById[selection.sparepartId]?.hargaJual ?: java.math.BigDecimal.ZERO
        runningTotal.add(price.multiply(java.math.BigDecimal(selection.quantity)))
    }
    val totalServiceCost = (state.currentLaborCost ?: java.math.BigDecimal.ZERO).add(totalParts)

    AlertDialog(
        onDismissRequest = { if (!state.isSavingParts) onDismiss() },
        title = { Text("Sparepart yang digunakan") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.isLoadingParts) {
                    CircularProgressIndicator()
                } else {
                    Text("Item terpilih", style = MaterialTheme.typography.titleSmall)
                    if (state.selectedParts.isEmpty()) Text("Belum ada sparepart yang dicatat.")
                    state.selectedParts.forEach { selection ->
                        val part = partsById[selection.sparepartId]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(part?.nama ?: "Sparepart tidak tersedia")
                                val unitPrice = selection.unitPrice ?: part?.hargaJual
                                Text("${formatRupiah(unitPrice)} × ${selection.quantity}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { onChangeQuantity(selection.sparepartId, -1) }) { Text("−") }
                            Text(selection.quantity.toString())
                            TextButton(onClick = { onChangeQuantity(selection.sparepartId, 1) }) { Text("+") }
                        }
                    }
                    Text("Biaya jasa: ${formatRupiah(state.currentLaborCost)}")
                    Text("Subtotal sparepart: ${formatRupiah(totalParts)}")
                    Text("Perkiraan total servis: ${formatRupiah(totalServiceCost)}", style = MaterialTheme.typography.titleSmall)
                    Text("Pilih atau tambah jumlah sparepart", style = MaterialTheme.typography.titleSmall)
                    state.availableParts.forEach { part ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${part.nama} (${part.kode})")
                                Text("Stok ${part.stok} • ${formatRupiah(part.hargaJual)}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(enabled = part.stok > 0, onClick = { onAdd(part.id) }) { Text("Tambah") }
                        }
                    }
                }
                state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !state.isLoadingParts && !state.isSavingParts, onClick = onSave) {
                Text(if (state.isSavingParts) "Menyimpan…" else "Simpan pemakaian")
            }
        },
        dismissButton = {
            TextButton(enabled = !state.isSavingParts, onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun formatRupiah(amount: java.math.BigDecimal?): String =
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(amount ?: java.math.BigDecimal.ZERO)

@Composable
private fun statusColor(status: String) = when (status.lowercase()) {
    "menunggu" -> MaterialTheme.colorScheme.tertiary
    "proses" -> MaterialTheme.colorScheme.primary
    "selesai", "diambil" -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.error
}

private fun statusLabel(status: String) = when (status.lowercase()) {
    "menunggu" -> "Menunggu"
    "proses" -> "Dikerjakan"
    "selesai" -> "Selesai"
    "diambil" -> "Sudah diambil"
    "batal" -> "Dibatalkan"
    else -> status
}
