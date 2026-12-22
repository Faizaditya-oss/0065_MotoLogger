# Progress MotoLogger

Pembaruan terakhir: **18 Desember 2026**

Dokumen ini mencatat posisi pengerjaan berdasarkan SRS di `D:\README.md`, kode Android di repositori ini, dan backend di `D:\StrukturBackend_MotoLogger\0065_API_MotoLog`.

## Posisi saat ini

- Aplikasi Android sudah terhubung ke REST API PostgreSQL.
- Pengguna mengonfirmasi registrasi/login berhasil dan dashboard dibatasi berdasarkan role.
- Fitur yang masih berstatus parsial belum dianggap lulus sebelum skenario emulator/API diuji.

## Fitur dan kebutuhan SRS

| Modul | Status sekarang | Yang masih perlu dikerjakan |
|---|---|---|
| Autentikasi & dashboard (REQ-1–5) | Login, registrasi, penyimpanan sesi, dan dashboard per role tersedia. Login/register serta akses dashboard pernah dikonfirmasi pengguna. | Uji regresi refresh token/sesi kedaluwarsa dan seluruh larangan akses lintas role. |
| Pelanggan (REQ-6–10) | Admin dapat melihat, mencari nama/telepon, menambah pelanggan walk-in, mengubah kontak, menghapus permanen bila tidak memiliki relasi, serta menonaktifkan/mengaktifkan kembali profil dengan konfirmasi. Endpoint status dibatasi untuk Admin; data kendaraan dan servis dipertahankan saat nonaktif. | Migrasi belum diterapkan: `npm run db:migrate:customer-deactivation` harus dijalankan dengan akun pemilik tabel `pelanggan` atau administrator database. Setelah itu restart backend dan uji nonaktif/aktif, blokir akses pelanggan nonaktif, dan pesan penghapusan saat servis aktif. |
| Kendaraan & foto (REQ-11–16) | Admin dapat menambahkan kendaraan untuk pelanggan. Foto dapat dipilih dari galeri, dikompres, disimpan pada `Context.filesDir`, dan dibaca kembali pada kartu kendaraan Admin serta Pelanggan. Path relatif dikirim sebagai metadata ke backend; API kendaraan pelanggan menyertakan field `foto`. | Verifikasi runtime pada perangkat/emulator, termasuk foto yang tidak tersedia pada instalasi lain; update, delete, pencarian, dan uji isolasi kendaraan antar pelanggan. |
| Work order & status (REQ-17–22) | Admin dan Mekanik dapat mengubah status serta mengelola item sparepart pada servis. Editor mencatat ID, jumlah, dan harga satuan transaksi. Backend memperbarui stok dan total biaya. Mekanik mencatat sparepart pada tugas yang sedang dikerjakan. | Verifikasi runtime perubahan item, harga, stok, total biaya, status lintas peran, create/correction/delete/search dan filter status Admin. |
| Antrean Mekanik (UC-08) | Pengguna telah menguji bahwa tugas yang ditugaskan ke Mekanik 1 atau Mekanik 2 muncul di dashboard mekanik yang dipilih. Backend `GET /api/servis/mekanik/saya` membatasi antrean ke mekanik login dan status aktif. | Uji pemindahan tugas setelah pesanan dibuat dan pastikan tugas hilang dari antrean lama; uji status Selesai/Batal keluar dari antrean aktif. Ringkasan statistik kini memakai endpoint khusus per mekanik; perubahan ini belum diuji di runtime. |
| Sparepart (REQ-23–27) | Endpoint backend tersedia dan layar Mekanik dapat mencatat sparepart pada tugasnya. | Buat layar Admin untuk list/peringatan stok menipis, create, update harga/stok, delete/nonaktif, dan search; uji validasi serta sinkronisasi stok. |
| Akun staf (REQ-28–32) | Layar Admin untuk daftar, cari, tambah, ubah, dan nonaktifkan akun staf tersedia. | Uji CRUDS dan batas akses; pastikan Admin aktif tidak dapat menonaktifkan/menghapus dirinya sendiri sesuai SRS. |
| Rekomendasi & nota PDF (REQ-33–35) | REQ-34 dan REQ-35 tersedia. Nota disimpan di Context.filesDir/invoices, dapat disalin, dan dibaca melalui daftar PDF lokal dengan navigasi halaman. Daftar Pelanggan memuat nota miliknya. | Verifikasi ekspor dan pembacaan pada perangkat; rekomendasi servis +2.000 km/+60 hari. |
| Verifikasi akhir | Kompilasi Android terakhir berhasil: `:app:compileDebugKotlin`. Pemeriksaan sintaks Node untuk controller dan routes servis berhasil. | Belum ada verifikasi end-to-end seluruh role di emulator; uji UI, relasi, error, performa, dokumentasi penggunaan, dan keamanan sebelum rilis. |

## Urutan kerja berikutnya

1. Jalankan ulang backend agar endpoint antrean khusus Mekanik terdaftar, lalu uji penugasan dengan dua akun Mekanik.
2. Selesaikan CRUDS Admin sesuai urutan roadmap README: akun staf, inventaris sparepart, pelanggan, kendaraan/foto, lalu work order/detail servis.
3. Uji transisi status Admin → Mekanik → tampilan status Pelanggan, termasuk kalkulasi biaya dan stok.
4. Verifikasi REQ-34–REQ-35 pada perangkat dan implementasikan REQ-33 untuk rekomendasi servis.
5. Jalankan verifikasi lintas role, uji skenario gagal/relasi, periksa responsivitas, dan perbarui dokumentasi hasil uji.

## Catatan penting

- SRS menyatakan pelanggan hanya membaca kendaraan miliknya; pembuatan dan perubahan data kendaraan dilakukan Admin.
- Antrean Mekanik seharusnya hanya berisi pesanan aktif yang ditugaskan kepadanya.
- Status modul pada tabel di atas berarti **kode sudah tersedia sebagian**, bukan otomatis berarti sudah lulus pengujian pengguna.
- Base URL emulator berada di `app/local.properties`; jangan menyimpan kredensial database di Android.
