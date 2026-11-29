package com.faizaditya.motolog.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/**
 * AppNavGraph — NavHost utama aplikasi MotoLog.
 *
 * Layar-layar masih berupa placeholder (TODO) dan akan diisi bertahap per fitur.
 * Rute awal: Screen.Login.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Login.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // ── Auth ──────────────────────────────────────────────────────────────
        composable(Screen.Login.route) {
            // TODO: LoginScreen(navController)
        }

        // ── Dashboard ─────────────────────────────────────────────────────────
        composable(Screen.Dashboard.route) {
            // TODO: DashboardScreen(navController)
        }

        // ── Pelanggan ─────────────────────────────────────────────────────────
        composable(Screen.PelangganList.route) {
            // TODO: PelangganListScreen(navController)
        }
        composable(Screen.PelangganDetail.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")?.toIntOrNull()
            // TODO: PelangganDetailScreen(navController, pelangganId)
        }
        composable(Screen.PelangganForm.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")?.toIntOrNull()
            // TODO: PelangganFormScreen(navController, pelangganId)
        }

        // ── Kendaraan ─────────────────────────────────────────────────────────
        composable(Screen.KendaraanList.route) { backStackEntry ->
            val pelangganId = backStackEntry.arguments?.getString("pelangganId")?.toIntOrNull()
            // TODO: KendaraanListScreen(navController, pelangganId)
        }
        composable(Screen.KendaraanDetail.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")?.toIntOrNull()
            // TODO: KendaraanDetailScreen(navController, kendaraanId)
        }
        composable(Screen.KendaraanForm.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")?.toIntOrNull()
            // TODO: KendaraanFormScreen(navController, kendaraanId)
        }

        // ── Servis ────────────────────────────────────────────────────────────
        composable(Screen.ServisList.route) { backStackEntry ->
            val kendaraanId = backStackEntry.arguments?.getString("kendaraanId")?.toIntOrNull()
            // TODO: ServisListScreen(navController, kendaraanId)
        }
        composable(Screen.ServisDetail.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")?.toIntOrNull()
            // TODO: ServisDetailScreen(navController, servisId)
        }
        composable(Screen.ServisForm.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")?.toIntOrNull()
            // TODO: ServisFormScreen(navController, servisId)
        }

        // ── Sparepart ─────────────────────────────────────────────────────────
        composable(Screen.SparepartList.route) {
            // TODO: SparepartListScreen(navController)
        }
        composable(Screen.SparepartForm.route) { backStackEntry ->
            val sparepartId = backStackEntry.arguments?.getString("sparepartId")?.toIntOrNull()
            // TODO: SparepartFormScreen(navController, sparepartId)
        }

        // ── Users / Mekanik ───────────────────────────────────────────────────
        composable(Screen.UserList.route) {
            // TODO: UserListScreen(navController)
        }
        composable(Screen.UserForm.route) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId")?.toIntOrNull()
            // TODO: UserFormScreen(navController, userId)
        }

        // ── Invoice ───────────────────────────────────────────────────────────
        composable(Screen.InvoiceDetail.route) { backStackEntry ->
            val servisId = backStackEntry.arguments?.getString("servisId")?.toIntOrNull()
            // TODO: InvoiceDetailScreen(navController, servisId)
        }
    }
}
