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

    // ── Dashboard ─────────────────────────────────────────────────────────────
    object Dashboard : Screen("dashboard")

    // ── Pelanggan ─────────────────────────────────────────────────────────────
    object PelangganList   : Screen("pelanggan/list")
    object PelangganDetail : Screen("pelanggan/detail/{pelangganId}") {
        fun createRoute(pelangganId: Int) = "pelanggan/detail/$pelangganId"
    }
    object PelangganForm   : Screen("pelanggan/form?pelangganId={pelangganId}") {
        fun createRoute(pelangganId: Int? = null) =
            if (pelangganId != null) "pelanggan/form?pelangganId=$pelangganId"
            else "pelanggan/form"
    }

    // ── Kendaraan ─────────────────────────────────────────────────────────────
    object KendaraanList   : Screen("kendaraan/list?pelangganId={pelangganId}") {
        fun createRoute(pelangganId: Int? = null) =
            if (pelangganId != null) "kendaraan/list?pelangganId=$pelangganId"
            else "kendaraan/list"
    }
    object KendaraanDetail : Screen("kendaraan/detail/{kendaraanId}") {
        fun createRoute(kendaraanId: Int) = "kendaraan/detail/$kendaraanId"
    }
    object KendaraanForm   : Screen("kendaraan/form?kendaraanId={kendaraanId}") {
        fun createRoute(kendaraanId: Int? = null) =
            if (kendaraanId != null) "kendaraan/form?kendaraanId=$kendaraanId"
            else "kendaraan/form"
    }

    // ── Servis ───────────────────────────────────────────────────────────────
    object ServisList   : Screen("servis/list?kendaraanId={kendaraanId}") {
        fun createRoute(kendaraanId: Int? = null) =
            if (kendaraanId != null) "servis/list?kendaraanId=$kendaraanId"
            else "servis/list"
    }
    object ServisDetail : Screen("servis/detail/{servisId}") {
        fun createRoute(servisId: Int) = "servis/detail/$servisId"
    }
    object ServisForm   : Screen("servis/form?servisId={servisId}") {
        fun createRoute(servisId: Int? = null) =
            if (servisId != null) "servis/form?servisId=$servisId"
            else "servis/form"
    }

    // ── Sparepart ─────────────────────────────────────────────────────────────
    object SparepartList : Screen("sparepart/list")
    object SparepartForm : Screen("sparepart/form?sparepartId={sparepartId}") {
        fun createRoute(sparepartId: Int? = null) =
            if (sparepartId != null) "sparepart/form?sparepartId=$sparepartId"
            else "sparepart/form"
    }

    // ── Users / Mekanik ───────────────────────────────────────────────────────
    object UserList : Screen("users/list")
    object UserForm : Screen("users/form?userId={userId}") {
        fun createRoute(userId: Int? = null) =
            if (userId != null) "users/form?userId=$userId"
            else "users/form"
    }

    // ── Invoice / Nota PDF ────────────────────────────────────────────────────
    object InvoiceDetail : Screen("invoice/{servisId}") {
        fun createRoute(servisId: Int) = "invoice/$servisId"
    }
}
