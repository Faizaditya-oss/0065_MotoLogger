# MotoLog 🏍️

**Sistem Manajemen Bengkel Motor & Pemantauan Riwayat Servis**

Aplikasi Android native untuk bengkel motor yang memungkinkan pencatatan data pelanggan, kendaraan, servis, sparepart, serta pembuatan nota PDF secara lokal.

Project akhir mata kuliah Pengembangan Aplikasi Mobile 2026.

| Identitas | Nilai |
|---|---|
| Nama | Faiz Aditya |
| NIM | 20240140065 |
| Kelas | C |

### Tujuan

- Mencatat data pelanggan, kendaraan, servis, dan stok sparepart secara terpusat.
- Menyediakan riwayat servis yang dapat ditelusuri per kendaraan.
- Memberi rekomendasi servis berikutnya berdasarkan data riwayat.

### Peran Pengguna

| Peran | Hak akses |
|---|---|
| Admin | Mengelola data bengkel, pengguna, pelanggan, servis, dan sparepart. |
| Mekanik | Melihat servis yang ditugaskan dan memperbarui pengerjaannya. |
| Pelanggan | Melihat kendaraan dan riwayat servis miliknya. |

Otorisasi dilakukan berdasarkan peran; layar admin tidak ditampilkan untuk akun mekanik atau pelanggan.

### Matriks Hak Akses Acuan SRS

SRS `D:\README.md` menjadi acuan hak akses aplikasi. Jika ringkasan README backend berbeda, pembatasan pada SRS yang berlaku sampai SRS direvisi secara eksplisit.

| Peran | Hak akses yang dikerjakan di aplikasi |
|---|---|
| **Admin** | CRUDS penuh untuk akun staf (Admin/Mekanik), sparepart, pelanggan, kendaraan, dan transaksi servis. Dapat melihat seluruh servis, menetapkan mekanik, serta mengelola detail servis dan tagihan. |
| **Mekanik** | Hanya membaca antrean/detail servis yang ditugaskan kepadanya; mengubah status servis dan mencatat sparepart pada servis tersebut. Boleh melihat konteks kendaraan yang diperlukan untuk pekerjaan. Tidak mengelola CRUDS master pelanggan, kendaraan, akun, atau inventaris. Stok hanya berubah melalui pencatatan detail servis sesuai aturan transaksi. |
| **Pelanggan** | Read-only untuk profil, kendaraan, progres/riwayat servis miliknya sendiri; melihat rekomendasi servis serta membaca/mengekspor nota lokal. Tidak dapat membaca atau mengubah data pelanggan lain. |

Pembatasan harus ditegakkan pada UI **dan** setiap endpoint backend. Role pada token menentukan akses; ID yang dikirim klien tidak boleh memperluas cakupan data.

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
> Token JWT (access + refresh) disimpan sebagai ciphertext AES-GCM di **DataStore Preferences**; kunci enkripsi berada di **Android Keystore**.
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
| Storage Token | DataStore Preferences (AES-GCM + Android Keystore) |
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
2. **Atur alamat backend** pada `local.properties` di root proyek (file ini tidak masuk Git):
   ```properties
   MOTOLOG_API_BASE_URL=http://10.0.2.2:3000/api/
   ```
   Untuk emulator Android Studio gunakan `10.0.2.2` jika backend berjalan di komputer yang sama. Untuk MuMuPlayer atau perangkat fisik, gunakan IPv4 komputer pada jaringan yang dapat dijangkau emulator/perangkat; alamat IP dapat berubah dan perlu diperbarui.
3. **Jalankan Gradle Sync** (File → Sync Project with Gradle Files)
4. Pastikan backend sudah aktif dan endpoint API sesuai dengan `ApiService.kt`.
5. **Run** aplikasi ke emulator atau perangkat Android (▶)

> `10.0.2.2` adalah alias emulator Android untuk `localhost` host machine.

Backend Express berada di `D:\StrukturBackend_MotoLogger\0065_API_MotoLog` dan memakai konfigurasi PostgreSQL dari `.env` backend. API menggunakan prefix `/api`; kontrak login, registrasi, dan refresh sudah diselaraskan dengan klien Android. Migrasi `001_customer_registration.sql` menyiapkan relasi akun pelanggan. Migrasi `002_customer_deactivation.sql` menambahkan dukungan aktif/nonaktif untuk REQ-9 dan harus dijalankan dengan akun pemilik tabel `pelanggan` atau administrator database melalui `npm run db:migrate:customer-deactivation`. Jangan jalankan `database/schema.sql` pada database berisi data karena file tersebut memiliki perintah `DROP TABLE`.

---

## Checklist Status Fitur

Pembaruan: **15 Desember 2026**. Status membedakan kode yang sudah tersedia dari fitur yang sudah diuji langsung di emulator.

| # | Fitur / SRS | Status implementasi | Pekerjaan tersisa |
|---|---|---|---|
| 1 | 🔐 Autentikasi & Dashboard per Peran (REQ-1–5) | 🟡 Login/register dan dashboard terpisah sudah berjalan; pengguna pernah menguji login/register dan akses dashboard berdasarkan role. | Uji regresi token kedaluwarsa/refresh, pengalihan sesi tidak valid, dan seluruh batas akses API/UI. |
| 2 | 👥 CRUDS Pelanggan (REQ-6–10) | 🟡 Admin dapat melihat, mencari, menambah walk-in, mengubah kontak, menonaktifkan/mengaktifkan kembali, dan menghapus permanen bila aman; data kendaraan/servis dipertahankan saat nonaktif. | Jalankan migrasi `002_customer_deactivation.sql`, restart backend, lalu uji REQ-9 dan CRUDS/pencarian pada emulator/API. Penghapusan permanen ditolak jika masih ada servis aktif atau kendaraan terkait. |
| 3 | 🏍️ CRUDS Kendaraan & Foto Lokal (REQ-11–16) | 🟡 Admin dapat menambah, mengubah, menghapus, dan mencari kendaraan. Foto disimpan dan dibaca dari `Context.filesDir`; API mengirim metadata path relatif. | Verifikasi runtime pada perangkat/emulator dan hasil penghapusan dengan riwayat servis. Foto lokal tidak tersinkron sebagai berkas ke perangkat lain. |
| 4 | 🔧 Work Order, Status & DetailServis (REQ-17–22) | 🟡 Admin dan Mekanik dapat mengubah status dan mengelola item sparepart beserta jumlah serta harga satuan transaksi. Backend menghitung ulang total dan menyesuaikan stok. Mekanik mencatat sparepart pada tugas yang sedang dikerjakan. | Verifikasi runtime status lintas peran, koreksi item dan harga, stok/total biaya, hapus, pencarian, serta filter status Admin. |
| 5 | 🔩 CRUDS Sparepart (REQ-23–27) | 🟡 Layar Admin menyediakan daftar, form tambah/ubah, pencarian, stok masuk, hapus/nonaktif, serta indikator stok ≤ 5. | Uji integrasi API, validasi stok, dan relasi servis pada perangkat dan database. |
| 6 | 👨‍🔧 CRUDS User / Mekanik (REQ-28–32) | 🟡 Layar Admin untuk daftar, pencarian, tambah, ubah, dan nonaktifkan akun staf sudah dibuat. | Uji tiap operasi, pilihan role Admin/Mekanik, penolakan akses role lain, serta perlindungan akun Admin aktif. |
| 7 | 📄 Rekomendasi Servis & Nota PDF Lokal (REQ-33–35) | 🟡 REQ-33 mengikuti Gambar 13 dengan target km servis terakhir + 2.000 atau target awal tersimpan, serta tanggal + 60 hari. REQ-34 dan REQ-35 tersedia. | Jalankan migrasi rekomendasi backend dan uji pengingat, ekspor, serta pembacaan pada perangkat. |
| 8 | ✅ Verifikasi akhir SRS & dokumentasi | ⬜ Belum selesai. | Uji integrasi semua role di emulator dan API, uji skenario gagal/relasi, periksa tampilan/performa, dokumentasikan langkah menjalankan dan hasil uji. |

---

## Entitas Data

> Kontrak registrasi saat ini memakai `POST /api/auth/register` dengan field `nama`, `email`, `password`, `no_hp`, dan `alamat`. Backend menetapkan role `pelanggan` dan membuat profil akun. Database yang belum mempunyai kolom relasi akun perlu menjalankan migrasi pelanggan terlebih dahulu.

Dashboard pelanggan memakai endpoint `GET /api/pelanggan/me`, `GET /api/kendaraan/me`, dan `GET /api/servis/me`. Backend mengambil relasi data dari identitas pada access token, bukan dari ID pelanggan yang dikirim aplikasi.

Alur work order mengikuti REQ-17–REQ-20: Admin membuat dan mengoreksi transaksi servis; Mekanik hanya mengubah status serta mencatat sparepart pada servis yang ditugaskan; Pelanggan hanya membaca progres dan riwayat miliknya. Form Admin mengisi `tanggal_masuk` dan `biaya_jasa`; `total_biaya` dihitung dari biaya jasa ditambah pemakaian sparepart, bukan diinput sebagai harga total.

| Entitas | Field Utama |
|---|---|
| **User** | id, nama, email, role, foto_profil, is_active |
| **Pelanggan** | id, user_id, nama, no_hp, alamat |
| **Kendaraan** | id, pelanggan_id, plat_nomor, merk, tipe, tahun, warna, km_terakhir, foto, is_active |
| **Servis** | id, kendaraan_id, mekanik_id, tanggal_masuk, keluhan, status, km_saat_servis, biaya_jasa, total_biaya |
| **Sparepart** | id, kode, nama, kategori, stok, harga_beli, harga_jual, is_active |
| **DetailServis** | id, servis_id, sparepart_id, jumlah, harga_satuan |

### Relasi

- Pelanggan 1 : N Kendaraan
- Kendaraan 1 : N Servis
- User (mekanik) 1 : N Servis
- Servis N : M Sparepart melalui DetailServis

ERD lengkap akan ditambahkan setelah diagram final tersedia.

---

## Rencana Pengembangan Bertahap

Pengerjaan dibagi menjadi perubahan kecil yang dapat ditinjau dan dicatat dengan commit bermakna. Target tata kelola SRS adalah minimal 30 commit bertahap selama seluruh pengembangan; satu commit tidak mewakili satu modul besar. Status fitur pada tabel di atas diperbarui berkala.

### Urutan implementasi berdasarkan SRS dan dependensi data

Pengerjaan diselesaikan per peran: tuntaskan seluruh fitur peran aktif sebelum berpindah peran. Urutan modul Admin mengikuti alur UC-03 sampai UC-07 pada SRS agar data prasyarat transaksi tersedia:

1. **Admin — CRUDS penuh:** (a) akun Admin/Mekanik (REQ-28–32), (b) inventaris sparepart (REQ-23–27), (c) pelanggan termasuk pelanggan walk-in (REQ-6–10), (d) kendaraan dan foto lokal (REQ-11–16), (e) work order/detail servis (REQ-17–22). Untuk setiap modul, implementasikan dan verifikasi Create, Read, Update, Delete, Search sebelum melanjutkan modul berikutnya.
2. **Mekanik — operasional servis:** antrean dan detail hanya untuk servis yang ditugaskan (UC-08), pembaruan status dan pemakaian sparepart (UC-09–10), termasuk validasi stok dan hitung biaya. Tidak diberi CRUDS penuh atas data master.
3. **Pelanggan — pemantauan mandiri:** hanya data milik akun aktif (UC-11–12), rekomendasi berkala (UC-13), serta ekspor dan pembacaan nota lokal (UC-14); fitur data server bersifat read-only.
4. **Verifikasi lintas peran:** uji penolakan akses di API dan navigasi/UI untuk setiap modul sebelum menandai tahap selesai.

Dashboard merupakan fondasi, bukan penyelesaian CRUDS. Status berikutnya adalah menuntaskan modul Admin sesuai urutan di atas—terutama Kendaraan, Inventaris Sparepart, dan Work Order beserta verifikasi—lalu menyelesaikan alur Mekanik dan Pelanggan serta pengujian lintas role.

---

### Minggu 1 - Fondasi Aplikasi Android

**Status** Kode dasar tersedia. Daftar ini mencatat komponen yang ada di repositori saat ini. Pengujian pada perangkat tetap perlu dicatat terpisah.

#### Struktur proyek

- [x] Menyiapkan modul `app` untuk aplikasi Android dan direktori `app/src/main` untuk kode serta sumber daya.
- [x] Memisahkan pengujian JVM di `app/src/test` dan pengujian perangkat di `app/src/androidTest`.

#### Konfigurasi Gradle

- [x] Menggunakan Kotlin DSL pada `settings.gradle.kts` dan `app/build.gradle.kts`.
- [x] Menyimpan versi dependensi dan plugin pada katalog `gradle/libs.versions.toml` agar konfigurasi modul konsisten.

#### Konfigurasi SDK

- [x] Menetapkan `minSdk` 26 dan `targetSdk` 35 pada modul aplikasi. Konfigurasi kompilasi menggunakan SDK 37.
- [ ] Saat menyiapkan perangkat uji, pastikan versi Android memenuhi versi minimum dan SDK kompilasi terpasang di Android Studio.

#### Titik masuk Android

- [x] Mendaftarkan `MainActivity` sebagai aktivitas peluncur pada `app/src/main/AndroidManifest.xml`.
- [x] Menggunakan `MainActivity.kt` untuk memulai antarmuka aplikasi.

#### Tema antarmuka

- [x] Menempatkan warna, tipografi, dan tema Compose pada paket `ui/theme`.
- [x] Menggunakan tema aplikasi sebagai dasar tampilan layar dan komponen.

#### Navigasi

- [x] Menempatkan alur perpindahan layar pada `ui/navigation/AppNavGraph.kt`.
- [ ] Periksa perpindahan dari layar awal ke formulir login dan registrasi saat pengujian perangkat.

#### Model data

- [x] Menempatkan model respons API pada `data/remote/dto` dan model perhitungan aplikasi pada `domain`.
- [ ] Saat menambah endpoint, cocokkan nama dan tipe bidang respons dengan model Kotlin.

#### Integrasi API

- [x] Mendefinisikan operasi API pada `data/remote/ApiService.kt` dan membuat klien melalui `RetrofitClient.kt`.
- [ ] Untuk pengujian lokal, jalankan backend dan pastikan alamat API pada konfigurasi Gradle dapat dijangkau perangkat.

#### Konfigurasi alamat API

- [x] Membaca `MOTOLOG_API_BASE_URL` dari `local.properties` di root proyek melalui konfigurasi Gradle.
- [x] Menyediakan alamat bawaan emulator Android pada konfigurasi aplikasi. Sesuaikan alamat dengan jaringan perangkat sebelum membangun ulang.

#### Formulir akun

- [x] Menyediakan `LoginScreen.kt` dan `RegisterScreen.kt` beserta ViewModel pada paket `ui/screens/auth`.
- [ ] Uji pengisian formulir, pesan hasil, dan perpindahan layar menggunakan akun uji.

#### Sesi aplikasi

- [x] Menempatkan pengelolaan sesi lokal pada `data/local/TokenManager.kt`.
- [ ] Uji keluar dari akun dan masuk kembali dengan akun berbeda untuk memastikan tampilan mengikuti akun aktif.

#### Dashboard per peran

- [x] Memisahkan layar Admin, Mekanik, dan Pelanggan pada paket `ui/screens/dashboard`.
- [ ] Uji navigasi setiap peran dengan akun yang sesuai dan catat hasilnya pada pengujian integrasi.

#### Verifikasi fondasi

- [x] Menyediakan pengujian JVM dan pengujian Android pada direktori pengujian proyek.
- [ ] Jalankan `.\gradlew.bat :app:testDebugUnitTest` untuk pengujian JVM.
- [ ] Jalankan `.\gradlew.bat :app:assembleDebug` untuk membangun APK debug, lalu periksa aplikasi pada perangkat atau emulator.

Hasil pengujian aktual dan kendala dicatat pada `PROGRESS.md`.

---

### 📅 Minggu 2 (Target) - Testing & Documentation
**Status: ⏳ SELESAI**

- [x] Verifikasi integrasi dan responsivitas dashboard
- [x] Membuat dashboard admin dan mekanik
- [x] Membuat dashboard pelanggan dan endpoint data milik akun
- [x] Memisahkan tampilan dashboard berdasarkan peran akun

---

### 📅 Minggu 3 (Target) - Advanced Features
**Status: ⏳ SELESAI**

- [x] Membuat status dashboard admin dengan mekanik responsive 
- [x] Membuat dashboard pelanggan sesuai yang di pesan
- [x] Membuat dashboard admin sesuai pesanan pelanggan

---

### 📅 Minggu 4 (Target) - Production Ready
**Status: ⏳ BELUM MULAI**

- [x] Membuat ekspor nota pdf admin dan pelanggan
- [x] Membuat kelola sparepart admin 
- [x] Membuat Tampilan UI clean 


---

*MotoLog © 2026 — Faiz Aditya*
