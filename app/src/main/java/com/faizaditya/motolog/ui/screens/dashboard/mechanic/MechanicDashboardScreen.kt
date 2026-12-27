package com.faizaditya.motolog.ui.screens.dashboard.mechanic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.faizaditya.motolog.ui.screens.servis.ServicePartsDialog
import kotlinx.coroutines.delay

@Composable
fun MechanicDashboardScreen(
    apiService: ApiService,
    sessionKey: String?,
    onLogout: () -> Unit
) {
    val dashboardViewModel: MechanicDashboardViewModel = viewModel(
        key = "mechanic-dashboard:${sessionKey.orEmpty()}",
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
        onChangePartPrice = dashboardViewModel::changePartPrice,
        onSaveParts = dashboardViewModel::saveParts,
        onClosePartsEditor = dashboardViewModel::closePartsEditor,
        onLogout = onLogout
    )
}

@Composable
private fun MechanicDashboardContent(
    state: MechanicDashboardUiState,
    onRefresh: () -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onManageParts: (String) -> Unit,
    onAddPart: (String) -> Unit,
    onChangePartQuantity: (String, Int) -> Unit,
    onChangePartPrice: (String, String) -> Unit,
    onSaveParts: () -> Unit,
    onClosePartsEditor: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(topBar = { DashboardTopBar("Dashboard Mekanik", onLogout) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DashboardHeader(
                title = state.mechanicName?.let { "Halo, $it" } ?: "Ruang kerja mekanik",
                subtitle = "Pantau pesanan yang ditugaskan kepada Anda dan perbarui status pengerjaannya."
            )

            when {
                state.isLoading -> DashboardLoading()

                state.accessDenied -> DashboardMessageCard(
                    message = "Akses dashboard mekanik ditolak. Akun ini bukan akun mekanik.",
                    color = MaterialTheme.colorScheme.error
                )

                !state.hasContent && state.errorMessage != null -> {
                    DashboardErrorCard(message = state.errorMessage, onRetry = onRefresh)
                }

                else -> {
                    state.errorMessage?.let { DashboardErrorCard(message = it, onRetry = onRefresh) }
                    state.summary?.let { MechanicStatusSummary(it) }
                    state.actionMessage?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        "Antrean tugas saya",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (state.orders.isEmpty()) {
                        DashboardMessageCard("Belum ada pesanan aktif yang ditugaskan kepada Anda.")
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
        ServicePartsDialog(
            parts = state.availableParts,
            selections = state.selectedParts,
            laborCost = state.currentLaborCost,
            loading = state.isLoadingParts,
            saving = state.isSavingParts,
            error = state.errorMessage,
            onAdd = onAddPart,
            onQuantity = onChangePartQuantity,
            onPrice = onChangePartPrice,
            onSave = onSaveParts,
            onDismiss = onClosePartsEditor
        )
    }
}
