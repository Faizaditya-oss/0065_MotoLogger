package com.faizaditya.motolog.ui.screens.dashboard.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardErrorCard
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardHeader
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardLoading
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardMessageCard
import com.faizaditya.motolog.ui.screens.dashboard.components.DashboardTopBar
import com.faizaditya.motolog.ui.screens.invoice.LocalInvoicesScreen
import kotlinx.coroutines.delay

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

@Composable
private fun CustomerDashboardContent(
    api: ApiService,
    state: CustomerDashboardUiState,
    onRefresh: () -> Unit,
    onOpenInvoices: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(topBar = { DashboardTopBar("Dashboard Pelanggan", onLogout) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DashboardHeader(
                title = state.profile?.nama?.let { "Halo, $it" } ?: "Ringkasan kendaraan Anda",
                subtitle = "Lihat kendaraan dan perkembangan servis yang terhubung ke akun Anda."
            )
            Button(
                onClick = onOpenInvoices,
                enabled = state.profile != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Nota PDF lokal")
            }

            when {
                state.isLoading -> DashboardLoading()

                state.accessDenied -> DashboardMessageCard(
                    message = "Akses dashboard pelanggan ditolak. Akun ini bukan akun pelanggan.",
                    color = MaterialTheme.colorScheme.error
                )

                state.profile == null && state.errorMessage != null -> {
                    DashboardErrorCard(message = state.errorMessage, onRetry = onRefresh)
                }

                else -> {
                    state.errorMessage?.let { DashboardErrorCard(message = it, onRetry = onRefresh) }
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
        CustomerOverviewCard("Kendaraan", vehicleCount, Modifier.weight(1f))
        CustomerOverviewCard("Servis aktif", activeServiceCount, Modifier.weight(1f))
    }
}

@Composable
private fun CustomerOverviewCard(label: String, count: Int, modifier: Modifier = Modifier) {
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
