# Pemeriksaan System.MD MotoLogger

Sumber kebutuhan ialah System.MD yang diberikan pengguna. Pemeriksaan ini membandingkan kode Android dan backend yang tersedia. Belum ada pengujian langsung pada HP atau PostgreSQL dalam pemeriksaan ini.

**Ada** berarti jalur implementasi terlihat di kode dan masih memerlukan uji. **Partial** berarti ada bagian yang belum sesuai atau belum terlihat lengkap. **Fail** berarti implementasi fitur pada UI belum ditemukan. **Belum diperiksa** berarti belum ada kesimpulan. Tidak ada status PASS tanpa bukti pengujian.

| REQ | Status | Bukti atau temuan |
|---|---|---|
| 1–5 | Belum diperiksa | Alur autentikasi, sesi, dan pembatasan akses memerlukan pemeriksaan tersendiri. Gejala perpindahan dashboard yang dilaporkan sebelumnya belum dinyatakan selesai. |
| 6 | Ada | Form pelanggan menyediakan data walk-in. |
| 7 | Ada | Daftar pelanggan menampilkan jumlah kendaraan. |
| 8 | Ada | Form edit nama, telepon, alamat. |
| 9 | Ada | Dialog hapus dan nonaktif/aktif tersedia. Perlu uji relasi servis aktif pada database. |
| 10 | Ada | Pencarian nama/telepon pada layar pelanggan. |
| 11 | Ada | Form tambah kendaraan memilih pemilik dan mengisi data kendaraan. |
| 12 | Ada | Pemilih galeri, penyimpanan foto lokal, dan pratinjau tersedia. |
| 13 | Ada | Daftar kendaraan dan pemilik tersedia. Pembatasan hasil aktual per pelanggan belum diuji. |
| 14 | Ada | Form edit kendaraan dan penggantian foto tersedia pada daftar kendaraan Admin. Uji penyimpanan di perangkat masih diperlukan. |
| 15 | Ada | Dialog hapus tersedia. Backend menolak penghapusan kendaraan dengan riwayat servis. |
| 16 | Ada | Pencarian kendaraan berdasarkan plat, merek, tipe, atau nama pemilik tersedia. |
| 17 | Ada | Form pesanan memilih kendaraan dan mekanik serta mengisi tanggal, keluhan, kilometer, biaya jasa. |
| 18 | Ada | Layar Admin, Mekanik, dan Pelanggan mempunyai jalur pemuatan servis masing-masing. Hasil lintas akun belum terverifikasi. |
| 19 | Ada | Editor status dan detail sparepart tersedia untuk Admin dan Mekanik. |
| 20 | Ada | Backend memeriksa stok, memperbarui pemakaian dan menghitung total. Uji perubahan dan transaksi bersamaan masih diperlukan. |
| 21 | Partial | Penghapusan mengembalikan stok. Pembatalan melalui perubahan status perlu ditinjau karena alur status tidak terlihat mengembalikan stok. |
| 22 | Ada | Pencarian servis tersedia di UI dan backend untuk plat, nama, dan status. |
| 23–27 | Ada | Dashboard inventaris Admin menyediakan daftar, form tambah/ubah, pencarian, indikator stok ≤ 5, stok masuk, hapus dan nonaktif. Uji integrasi API dan database masih diperlukan. |
| 28–30 | Ada | Layar akun staf menyediakan tambah, daftar, dan ubah profil/role. |
| 31 | Partial | UI menyediakan nonaktif akun. Ketentuan perlindungan akun Admin aktif belum dinilai. |
| 32 | Ada | Kolom pencarian akun tersedia. |
| 33 | Fail | Perhitungan dan tampilan pengingat kilometer/tanggal belum ditemukan pada detail kendaraan. |
| 34 | Ada | Pembuat PDF dan penyimpanan lokal tersedia dari riwayat pelanggan serta pesanan Admin. |
| 35 | Ada | Daftar nota lokal dan pemampil PDF tersedia dengan navigasi halaman. |

## Aturan umum

- Compose, Material 3, Scaffold, TopAppBar, ViewModel, StateFlow, Retrofit, OkHttp, Coil, dan PdfDocument terlihat dalam proyek. SDK minimum 26 dan target 35.
- NavigationBar sesuai role dan Snackbar yang konsisten belum terlihat pada layar yang diperiksa. Beberapa layar menampilkan pesan langsung dalam konten.
- Pemilih galeri tersedia. Pengambilan foto melalui kamera belum terlihat pada form kendaraan.
- Indikator loading dan pesan kosong tersedia pada sejumlah layar. Batas waktu API 15 detik dan waktu navigasi di bawah 500 ms belum diukur.
- Pemeriksaan runtime, hasil API, database, serta persyaratan keamanan memerlukan verifikasi terpisah.

## Prioritas

1. Selesaikan pengujian alur akun dan dashboard yang sebelumnya dilaporkan bermasalah.
2. Uji REQ-14–16 pada kendaraan.
3. Uji UI inventaris REQ-23–27 dengan API dan database.
4. Lengkapi pengingat REQ-33 dan verifikasi pembatalan serta stok REQ-21.
5. Verifikasi ekspor dan pembacaan PDF pada perangkat serta kesesuaian komponen UI umum.
