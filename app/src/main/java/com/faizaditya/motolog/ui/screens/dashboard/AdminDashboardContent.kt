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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.ServiceSummaryDto
import com.faizaditya.motolog.ui.screens.invoice.LocalInvoicesScreen
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    apiService: ApiService,
    onLogout: () -> Unit,
    onManageUsers: () -> Unit,
    onManageServices: () -> Unit,
    onManageCustomers: () -> Unit
) {
    val dashboardViewModel: AdminDashboardViewModel = viewModel(
        factory = AdminDashboardViewModelFactory(apiService)
    )
    val state by dashboardViewModel.uiState.collectAsState()
    var showInvoices by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(dashboardViewModel) {
        while (true) {
            delay(15_000)
            dashboardViewModel.refresh()
        }
    }

    if (showInvoices) {
        LocalInvoicesScreen(onBack = { showInvoices = false }, showAll = true)
        return
    }
    AdminDashboardContent(
        state = state,
        onRefresh = dashboardViewModel::refresh,
        onLogout = onLogout,
        onManageUsers = onManageUsers,
        onManageServices = onManageServices,
        onManageCustomers = onManageCustomers,
        onOpenInvoices = { showInvoices = true }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDashboardContent(
    state: AdminDashboardUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onManageUsers: () -> Unit,
    onManageServices: () -> Unit,
    onManageCustomers: () -> Unit,
    onOpenInvoices: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard Admin") },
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
                Text("Ringkasan bengkel", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Status servis diperbarui otomatis setiap 15 detik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onManageServices, modifier = Modifier.weight(1f)) { Text("Pesanan servis") }
                Button(onClick = onManageUsers, modifier = Modifier.weight(1f)) { Text("Akun staf") }
            }
            Button(onClick = onManageCustomers, modifier = Modifier.fillMaxWidth()) { Text("Kelola pelanggan") }
            Button(onClick = onOpenInvoices, modifier = Modifier.fillMaxWidth()) { Text("Nota PDF lokal") }

            when {
                state.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }

                state.accessDenied -> Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Akses dashboard admin ditolak. Akun ini tidak memiliki peran admin.",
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

                state.summary != null -> {
                    state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = onRefresh) { Text("Perbarui status sekarang") }
                    AdminServiceSummary(state.summary)
                }
            }
        }
    }
}

@Composable
private fun AdminServiceSummary(summary: ServiceSummaryDto) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Total servis", summary.totalServis ?: 0, Modifier.weight(1f))
            MetricCard("Menunggu", summary.menunggu ?: 0, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Dikerjakan", summary.proses ?: 0, Modifier.weight(1f))
            MetricCard("Selesai", summary.selesai ?: 0, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Diambil", summary.diambil ?: 0, Modifier.weight(1f))
            MetricCard("Dibatalkan", summary.batal ?: 0, Modifier.weight(1f))
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Pendapatan dari servis selesai", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    formatRupiah(summary.totalPendapatan),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatRupiah(value: String?): String {
    val amount = runCatching { BigDecimal(value ?: "0") }.getOrDefault(BigDecimal.ZERO)
    return NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(amount)
}
