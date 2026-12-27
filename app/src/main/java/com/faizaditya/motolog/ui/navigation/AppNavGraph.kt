package com.faizaditya.motolog.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.faizaditya.motolog.data.local.TokenManager
import com.faizaditya.motolog.data.remote.RetrofitClient
import com.faizaditya.motolog.data.repository.AuthRepository
import com.faizaditya.motolog.ui.screens.auth.LoginScreen
import com.faizaditya.motolog.ui.screens.auth.LoginViewModel
import com.faizaditya.motolog.ui.screens.auth.LoginViewModelFactory
import com.faizaditya.motolog.ui.screens.auth.RegisterScreen
import com.faizaditya.motolog.ui.screens.auth.RegisterViewModel
import com.faizaditya.motolog.ui.screens.auth.RegisterViewModelFactory
import com.faizaditya.motolog.ui.screens.dashboard.AccessRestrictedScreen
import com.faizaditya.motolog.ui.screens.dashboard.admin.AdminDashboardScreen
import com.faizaditya.motolog.ui.screens.dashboard.mechanic.MechanicDashboardScreen
import com.faizaditya.motolog.ui.screens.dashboard.customer.CustomerDashboardScreen
import com.faizaditya.motolog.ui.screens.users.UserManagementScreen
import com.faizaditya.motolog.ui.screens.servis.ServiceManagementScreen
import com.faizaditya.motolog.ui.screens.pelanggan.CustomerManagementScreen
import com.faizaditya.motolog.ui.screens.pelanggan.VehicleManagementScreen
import com.faizaditya.motolog.ui.screens.sparepart.InventoryScreen
import kotlinx.coroutines.launch

/**
 * AppNavGraph — NavHost utama aplikasi MotoLog.
 *
 * Layar fitur dihubungkan bertahap setelah modulnya tersedia.
 * Rute awal: Screen.Login.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route
) {
    val context = LocalContext.current.applicationContext
    val tokenManager = remember(context) { TokenManager(context) }
    val apiService = remember(tokenManager) { RetrofitClient.create(tokenManager) }
    val authRepository = remember(apiService, tokenManager) { AuthRepository(apiService, tokenManager) }
    val loginViewModel: LoginViewModel = viewModel(
        factory = remember(authRepository) { LoginViewModelFactory(authRepository) }
    )
    val registerViewModel: RegisterViewModel = viewModel(
        factory = remember(authRepository) { RegisterViewModelFactory(authRepository) }
    )
    val loginState by loginViewModel.uiState.collectAsState()
    val registerState by registerViewModel.uiState.collectAsState()
    val savedSession by tokenManager.sessionIdentityFlow.collectAsState(initial = null)
    // Role null berarti sesi belum terbaca / sudah dibersihkan, bukan akses ditolak.
    val currentRole = loginState.role ?: savedSession?.first
    val sessionKey = loginState.userId ?: savedSession?.second
    val coroutineScope = rememberCoroutineScope()

    fun navigateForRole(role: String?) {
        val destination = when (role?.lowercase()) {
            "admin" -> Screen.Dashboard.route
            "mekanik" -> Screen.MechanicDashboard.route
            "pelanggan" -> Screen.CustomerDashboard.route
            else -> Screen.Login.route
        }
        navController.navigate(destination) {
            popUpTo(navController.graph.startDestinationId) { inclusive = true }
            launchSingleTop = true
        }
    }

    val logout: () -> Unit = {
        loginViewModel.resetSession()
        coroutineScope.launch {
            authRepository.clearSession()
            navController.navigate(Screen.Login.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
            authRepository.logout()
        }
    }

    LaunchedEffect(tokenManager, startDestination) {
        if (startDestination == Screen.Login.route && tokenManager.getAccessToken() != null) {
            val role = tokenManager.getRole()
            if (role == null) {
                tokenManager.clearAll()
            } else {
                navigateForRole(role)
            }
        }
    }

    LaunchedEffect(loginState.loggedIn, loginState.role) {
        if (loginState.loggedIn) {
            navigateForRole(loginState.role)
        }
    }

    LaunchedEffect(registerState.registered) {
        if (registerState.registered) {
            // Bawa email yang baru didaftarkan ke form login, tanpa menyimpan password.
            loginViewModel.onEmailChanged(registerState.email)
            registerViewModel.reset()
            navController.navigate(Screen.Login.route) {
                popUpTo(Screen.Register.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(tokenManager, navController) {
        tokenManager.sessionInvalidated.collect {
            loginViewModel.onSessionExpired()
            navController.navigate(Screen.Login.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // ── Auth ──────────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(
                state = loginState,
                onEmailChanged = loginViewModel::onEmailChanged,
                onPasswordChanged = loginViewModel::onPasswordChanged,
                onLogin = loginViewModel::login,
                onOpenRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                state = registerState,
                onNamaChanged = registerViewModel::onNamaChanged,
                onEmailChanged = registerViewModel::onEmailChanged,
                onNoHpChanged = registerViewModel::onNoHpChanged,
                onAlamatChanged = registerViewModel::onAlamatChanged,
                onPasswordChanged = registerViewModel::onPasswordChanged,
                onConfirmPasswordChanged = registerViewModel::onConfirmPasswordChanged,
                onRegister = registerViewModel::register,
                onBackToLogin = {
                    registerViewModel.reset()
                    navController.popBackStack()
                }
            )
        }

        // ── Dashboard ─────────────────────────────────────────────────────────
        composable(Screen.Dashboard.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("admin", ignoreCase = true) -> AdminDashboardScreen(
                    apiService = apiService,
                    sessionKey = sessionKey,
                    onLogout = logout,
                    onManageUsers = { navController.navigate(Screen.UserList.route) },
                    onManageServices = { navController.navigate(Screen.AdminServiceManagement.route) },
                    onManageCustomers = { navController.navigate(Screen.PelangganList.route) },
                    onManageVehicles = { navController.navigate(Screen.AdminVehicleManagement.route) },
                    onManageInventory = { navController.navigate(Screen.SparepartList.route) }
                )
                // Pemeriksaan ini juga melindungi rute jika dibuka secara langsung.
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }

        composable(Screen.MechanicDashboard.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("mekanik", ignoreCase = true) ->
                    MechanicDashboardScreen(apiService = apiService, sessionKey = sessionKey, onLogout = logout)
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }

        composable(Screen.CustomerDashboard.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("pelanggan", ignoreCase = true) ->
                    CustomerDashboardScreen(apiService = apiService, sessionKey = sessionKey, onLogout = logout)
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }

        composable(Screen.AccessRestricted.route) {
            if (currentRole == null) {
                SessionLoadingScreen()
            } else {
                AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }

        // ── Pelanggan ─────────────────────────────────────────────────────────
        composable(Screen.PelangganList.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("admin", ignoreCase = true) ->
                    CustomerManagementScreen(apiService = apiService, onBack = { navController.popBackStack() })
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }
        composable(Screen.PelangganDetail.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")
            // TODO: PelangganDetailScreen(navController, pelangganId)
        }
        composable(Screen.PelangganForm.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")
            // TODO: PelangganFormScreen(navController, pelangganId)
        }

        // ── Kendaraan ─────────────────────────────────────────────────────────
        composable(Screen.KendaraanList.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")
            // TODO: KendaraanListScreen(navController, pelangganId)
        }
        composable(Screen.KendaraanDetail.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")
            // TODO: KendaraanDetailScreen(navController, kendaraanId)
        }
        composable(Screen.KendaraanForm.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")
            // TODO: KendaraanFormScreen(navController, kendaraanId)
        }

        // ── Servis ────────────────────────────────────────────────────────────
        composable(Screen.AdminServiceManagement.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("admin", ignoreCase = true) ->
                    ServiceManagementScreen(api = apiService, onBack = { navController.popBackStack() })
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }
        composable(Screen.ServisList.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")
            // Daftar khusus kendaraan akan dihubungkan ke modul servis terpisah.
        }
        composable(Screen.ServisDetail.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")
            // TODO: ServisDetailScreen(navController, servisId)
        }
        composable(Screen.ServisForm.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")
            // TODO: ServisFormScreen(navController, servisId)
        }

        // ── Sparepart ─────────────────────────────────────────────────────────
        composable(Screen.AdminVehicleManagement.route) {
            if (currentRole.equals("admin", ignoreCase = true)) {
                VehicleManagementScreen(apiService) { navController.popBackStack() }
            } else AccessRestrictedScreen(role = currentRole, onLogout = logout)
        }
        composable(Screen.SparepartList.route) {
            if (currentRole.equals("admin", ignoreCase = true)) {
                InventoryScreen(apiService) { navController.popBackStack() }
            } else AccessRestrictedScreen(role = currentRole, onLogout = logout)
        }
        composable(Screen.SparepartForm.route) { backStackEntry ->
            val sparepartId = backStackEntry.arguments?.getString("sparepartId")
            // TODO: SparepartFormScreen(navController, sparepartId)
        }

        // ── Users / Mekanik ───────────────────────────────────────────────────
        composable(Screen.UserList.route) {
            when {
                currentRole == null -> SessionLoadingScreen()
                currentRole.equals("admin", ignoreCase = true) ->
                    UserManagementScreen(api = apiService, onBack = { navController.popBackStack() })
                else -> AccessRestrictedScreen(role = currentRole, onLogout = logout)
            }
        }
        composable(Screen.UserForm.route) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId")
            // TODO: UserFormScreen(navController, userId)
        }

        // ── Invoice ───────────────────────────────────────────────────────────
        composable(Screen.InvoiceDetail.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")
            // TODO: InvoiceDetailScreen(navController, servisId)
        }
    }
}

@Composable
private fun SessionLoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
