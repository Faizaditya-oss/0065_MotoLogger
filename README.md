# MotoLog 🏍️

**Sistem Manajemen Bengkel Motor & Pemantauan Riwayat Servis**

Aplikasi Android native untuk bengkel motor yang memungkinkan pencatatan data pelanggan, kendaraan, servis, sparepart, serta pembuatan nota PDF secara lokal.

---

## Arsitektur

```
MVVM + Jetpack Compose + PostgreSQL REST API
```

```
┌─────────────────────────────────────────────────────────┐
│                      UI Layer                           │
│  Jetpack Compose (Material 3) + Navigation Compose      │
│  ViewModel (StateFlow) ← Lifecycle-aware                │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Domain / Repository                   │
│  *Repository.kt → abstraksi data                        │
└──────────┬─────────────────────────┬────────────────────┘
           │                         │
┌──────────▼──────────┐   ┌──────────▼──────────┐
│   Remote (Retrofit) │   │  Local (DataStore +  │
│  ApiService.kt      │   │  filesDir)           │
│  OkHttp + JWT Auth  │   │  TokenManager.kt     │
│  DTO ↔ Model        │   │  LocalFileHelper.kt  │
└─────────────────────┘   └─────────────────────┘
           │
┌──────────▼──────────┐
│  PostgreSQL REST API │
│  http://10.0.2.2:   │
│  PORT/ (emulator)   │
└─────────────────────┘
```

> **Tidak ada Room/SQLite.** Semua data master berasal dari REST API.  
> Token JWT (access + refresh) disimpan di **DataStore Preferences**.  
> Foto kendaraan & PDF nota disimpan di **Context.filesDir** (penyimpanan internal).

---

## Stack Teknologi

| Komponen | Library |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Navigasi | Navigation Compose |
| State | ViewModel + StateFlow |
| Network | Retrofit 2 + OkHttp 3 + Gson |
| Auth | JWT (Access + Refresh Token) |
| Storage Token | DataStore Preferences |
| Foto Kendaraan | Coil Compose + filesDir |
| PDF Nota | filesDir/invoices/ |
| Backend | PostgreSQL + REST API |

---

## Struktur Package

```
com.faizaditya.motolog/
├── data/
│   ├── local/
│   │   ├── TokenManager.kt         ← DataStore: access_token, refresh_token, user_id, role
│   │   └── LocalFileHelper.kt      ← Simpan/baca foto & PDF ke filesDir
│   ├── remote/
│   │   ├── AuthInterceptor.kt      ← Sisipkan Bearer token ke setiap request
│   │   ├── TokenAuthenticator.kt   ← Auto-refresh saat 401, cegah infinite loop
│   │   ├── RetrofitClient.kt       ← Singleton OkHttp + Retrofit builder
│   │   ├── ApiService.kt           ← Interface semua endpoint REST
│   │   └── dto/
│   │       └── BaseResponse.kt     ← Generic response + semua DTO entitas
│   └── repository/                 ← (akan diisi per fitur)
├── ui/
│   ├── navigation/
│   │   ├── Screen.kt               ← Sealed class semua rute layar
│   │   └── AppNavGraph.kt          ← NavHost utama
│   ├── components/
│   │   └── CommonComponents.kt     ← LoadingIndicator, EmptyStateView, ConfirmDeleteDialog
│   ├── screens/
│   │   ├── auth/                   ← LoginScreen (Tahap 2)
│   │   ├── dashboard/              ← DashboardScreen (Tahap 2)
│   │   ├── pelanggan/              ← CRUDS Pelanggan (Tahap 3)
│   │   ├── kendaraan/              ← CRUDS Kendaraan + Foto (Tahap 4)
│   │   ├── servis/                 ← CRUDS Servis + Detail (Tahap 5)
│   │   ├── sparepart/              ← CRUDS Sparepart (Tahap 6)
│   │   ├── users/                  ← CRUDS User/Mekanik (Tahap 7)
│   │   └── invoice/                ← Nota PDF (Tahap 8)
│   └── theme/
│       ├── Color.kt                ← Brand colors MotoLog (orange + steel)
│       ├── Type.kt                 ← Material 3 typography
│       └── Theme.kt                ← MotoLogTheme composable
└── MainActivity.kt                 ← Entry point, AppNavGraph()
```

---

## Cara Menjalankan

### Prasyarat
- Android Studio Ladybug (2024.2.1) atau lebih baru
- JDK 11+
- Backend REST API berjalan di `localhost:PORT`
- Android Emulator (API 24+)

### Langkah
1. **Clone / buka proyek** di Android Studio
2. **Sesuaikan BASE_URL** di `RetrofitClient.kt`:
   ```kotlin
   private const val BASE_URL = "http://10.0.2.2:8000/"
   // Ganti 8000 dengan port backend Anda
   ```
3. **Jalankan Gradle Sync** (File → Sync Project with Gradle Files)
4. **Run** aplikasi ke emulator (▶)

> `10.0.2.2` adalah alias emulator Android untuk `localhost` host machine.

---

## Checklist Status Fitur

| # | Fitur | Status |
|---|-------|--------|
| 1 | 🔐 Autentikasi & Role-Based UI (Admin / Mekanik / Pelanggan) | ⬜ Belum |
| 2 | 👥 CRUDS Pelanggan | ⬜ Belum |
| 3 | 🏍️ CRUDS Kendaraan & Foto Lokal | ⬜ Belum |
| 4 | 🔧 CRUDS Servis & DetailServis | ⬜ Belum |
| 5 | 🔩 CRUDS Sparepart | ⬜ Belum |
| 6 | 👨‍🔧 CRUDS User / Mekanik | ⬜ Belum |
| 7 | 📄 Rekomendasi Servis Berkala & Nota PDF Lokal | ⬜ Belum |

---

## Entitas Data

| Entitas | Field Utama |
|---|---|
| **User** | id, nama, email, role, foto_profil, is_active |
| **Pelanggan** | id, user_id, nama, no_hp, alamat |
| **Kendaraan** | id, pelanggan_id, plat_nomor, merk, tipe, tahun, warna, km_terakhir, foto, is_active |
| **Servis** | id, kendaraan_id, mekanik_id, tanggal_masuk, keluhan, status, km_saat_servis, biaya_jasa, total_biaya |
| **Sparepart** | id, kode, nama, kategori, stok, harga_beli, harga_jual, is_active |
| **DetailServis** | id, servis_id, sparepart_id, jumlah, harga_satuan |

---

## Rencana Pengembangan Bertahap

```
Commit 1 (saat ini) → Foundation: deps, struktur MVVM, network, token, nav
Commit 2            → Autentikasi (Login, JWT, Role-Based routing)
Commit 3            → Fitur Pelanggan
Commit 4            → Fitur Kendaraan + Foto
Commit 5            → Fitur Servis + DetailServis
Commit 6            → Fitur Sparepart
Commit 7            → Fitur User/Mekanik
Commit 8            → Rekomendasi Berkala + Nota PDF
```

---

*MotoLog © 2026 — Faiz Aditya*
