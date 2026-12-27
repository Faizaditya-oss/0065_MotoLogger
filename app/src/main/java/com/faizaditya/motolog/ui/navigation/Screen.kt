package com.faizaditya.motolog.ui.navigation

/**
 * Screen — Sealed class yang mendefinisikan seluruh rute navigasi MotoLog.
 *
 * Konvensi penamaan rute: "fitur/aksi" (lowercase, tanpa spasi).
 * Argumen navigasi menggunakan query string atau path parameter.
 */
sealed class Screen(val route: String) {

    // ── Auth ──────────────────────────────────────────────────────────────────
    object Login : Screen("auth/login")
    object Register : Screen("auth/register")

    // ── Dashboard ─────────────────────────────────────────────────────────────
    object Dashboard : Screen("dashboard/admin")
    object MechanicDashboard : Screen("dashboard/mekanik")
    object CustomerDashboard : Screen("dashboard/pelanggan")
    object AccessRestricted : Screen("dashboard/access-restricted")

    // ── Pelanggan ─────────────────────────────────────────────────────────────
    object PelangganList   : Screen("pelanggan/list")
    object PelangganDetail : Screen("pelanggan/detail/{pelangganId}") {
        fun createRoute(pelangganId: String) = "pelanggan/detail/$pelangganId"
    }
    object PelangganForm   : Screen("pelanggan/form?pelangganId={pelangganId}") {
        fun createRoute(pelangganId: String? = null) =
            if (pelangganId != null) "pelanggan/form?pelangganId=$pelangganId"
            else "pelanggan/form"
    }

    // ── Kendaraan ─────────────────────────────────────────────────────────────
    object AdminVehicleManagement : Screen("admin/kendaraan")
    object KendaraanList   : Screen("kendaraan/list?pelangganId={pelangganId}") {
        fun createRoute(pelangganId: String? = null) =
            if (pelangganId != null) "kendaraan/list?pelangganId=$pelangganId"
            else "kendaraan/list"
    }
    object KendaraanDetail : Screen("kendaraan/detail/{kendaraanId}") {
        fun createRoute(kendaraanId: String) = "kendaraan/detail/$kendaraanId"
    }
    object KendaraanForm   : Screen("kendaraan/form?kendaraanId={kendaraanId}") {
        fun createRoute(kendaraanId: String? = null) =
            if (kendaraanId != null) "kendaraan/form?kendaraanId=$kendaraanId"
            else "kendaraan/form"
    }

    // ── Servis ───────────────────────────────────────────────────────────────
    object ServisList   : Screen("servis/list?kendaraanId={kendaraanId}") {
        fun createRoute(kendaraanId: String? = null) =
            if (kendaraanId != null) "servis/list?kendaraanId=$kendaraanId"
            else "servis/list"
    }
    object AdminServiceManagement : Screen("admin/pesanan-servis")
    object ServisDetail : Screen("servis/detail/{servisId}") {
        fun createRoute(servisId: String) = "servis/detail/$servisId"
    }
    object ServisForm   : Screen("servis/form?servisId={servisId}") {
        fun createRoute(servisId: String? = null) =
            if (servisId != null) "servis/form?servisId=$servisId"
            else "servis/form"
    }

    // ── Sparepart ─────────────────────────────────────────────────────────────
    object SparepartList : Screen("sparepart/list")
    object SparepartForm : Screen("sparepart/form?sparepartId={sparepartId}") {
        fun createRoute(sparepartId: String? = null) =
            if (sparepartId != null) "sparepart/form?sparepartId=$sparepartId"
            else "sparepart/form"
    }

    // ── Users / Mekanik ───────────────────────────────────────────────────────
    object UserList : Screen("users/list")
    object UserForm : Screen("users/form?userId={userId}") {
        fun createRoute(userId: String? = null) =
            if (userId != null) "users/form?userId=$userId"
            else "users/form"
    }

    // ── Invoice / Nota PDF ────────────────────────────────────────────────────
    object InvoiceDetail : Screen("invoice/{servisId}") {
        fun createRoute(servisId: String) = "invoice/$servisId"
    }
}
