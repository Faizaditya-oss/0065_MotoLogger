# Progress MotoLogger

Pembaruan terakhir: **18 Desember 2026**

Dokumen ini mencatat posisi pengerjaan berdasarkan `D:\Semester 5\PAM\Project-Akhir\System.MD`, kode Android di repositori ini, dan backend di `D:\StrukturBackend_MotoLogger\0065_API_MotoLog`.

## Posisi saat ini

- Aplikasi Android sudah terhubung ke REST API PostgreSQL.
- Pengguna mengonfirmasi registrasi/login berhasil dan dashboard dibatasi berdasarkan role.
- Fitur yang masih berstatus parsial belum dianggap lulus sebelum skenario emulator/API diuji.

## Fitur dan kebutuhan SRS

| Modul | Status sekarang | Yang masih perlu dikerjakan |
|---|---|---|
| Autentikasi & dashboard (REQ-1–5) | Login, registrasi, penyimpanan sesi, dan dashboard per role tersedia. Login/register serta akses dashboard pernah dikonfirmasi pengguna. | Uji regresi refresh token/sesi kedaluwarsa dan seluruh larangan akses lintas role. |
| Pelanggan (REQ-6–10) | Admin dapat melihat, mencari nama/telepon, menambah pelanggan walk-in, mengubah kontak, menghapus permanen bila tidak memiliki relasi, serta menonaktifkan/mengaktifkan kembali profil dengan konfirmasi. Endpoint status dibatasi untuk Admin; data kendaraan dan servis dipertahankan saat nonaktif. | Migrasi belum diterapkan: `npm run db:migrate:customer-deactivation` harus dijalankan dengan akun pemilik tabel `pelanggan` atau administrator database. Setelah itu restart backend dan uji nonaktif/aktif, blokir akses pelanggan nonaktif, dan pesan penghapusan saat servis aktif. |
| Kendaraan & foto (REQ-11–16) | Admin dapat menambah, mengubah, menghapus, dan mencari kendaraan. Foto dapat dipilih dari galeri, dikompres, disimpan pada `Context.filesDir`, dan dibaca kembali pada kartu kendaraan. Path relatif dikirim sebagai metadata. | Uji edit/foto, pencarian, penolakan hapus ketika ada riwayat servis, serta tampilan pelanggan di perangkat. Foto lokal tidak tersedia otomatis pada instalasi lain. |
| Work order & status (REQ-17–22) | Admin dan Mekanik dapat mengubah status serta mengelola item sparepart pada servis. Editor mencatat ID, jumlah, dan harga satuan transaksi. Backend memperbarui stok dan total biaya. Mekanik mencatat sparepart pada tugas yang sedang dikerjakan. | Verifikasi runtime perubahan item, harga, stok, total biaya, status lintas peran, create/correction/delete/search dan filter status Admin. |
| Antrean Mekanik (UC-08) | Pengguna telah menguji bahwa tugas yang ditugaskan ke Mekanik 1 atau Mekanik 2 muncul di dashboard mekanik yang dipilih. Backend `GET /api/servis/mekanik/saya` membatasi antrean ke mekanik login dan status aktif. | Uji pemindahan tugas setelah pesanan dibuat dan pastikan tugas hilang dari antrean lama; uji status Selesai/Batal keluar dari antrean aktif. Ringkasan statistik kini memakai endpoint khusus per mekanik; perubahan ini belum diuji di runtime. |
| Sparepart (REQ-23–27) | Layar Admin menyediakan daftar, form tambah/ubah, pencarian, stok masuk, hapus/nonaktif, dan indikator stok ≤ 5. | Restart backend, lalu uji operasi inventaris, relasi servis, dan sinkronisasi stok pada perangkat dan database. |
| Akun staf (REQ-28–32) | Layar Admin untuk daftar, cari, tambah, ubah, dan nonaktifkan akun staf tersedia. | Uji CRUDS dan batas akses; pastikan Admin aktif tidak dapat menonaktifkan/menghapus dirinya sendiri sesuai SRS. |
| Rekomendasi & nota PDF (REQ-33–35) | Mengikuti Gambar 13, target memakai `km_saat_servis + 2.000` dan `tanggal_masuk` servis selesai terakhir + 60 hari. Tanpa riwayat, target awal memakai kilometer saat pencatatan dan tanggal awal + 60 hari. Pengingat aktif ketika kilometer atau tanggal mencapai target. REQ-34 dan REQ-35 tersedia. | Jalankan migrasi `003_service_recommendation.sql` melalui `npm run db:migrate:service-recommendation`, lalu restart backend dan uji pada perangkat. Target awal kendaraan lama dibuat saat migrasi. Verifikasi ekspor dan pembacaan PDF. |
| Penghapusan item servis (REQ-19–21) | Editor menyediakan hapus item sebelum menyimpan. Backend mengembalikan stok item lama, menerapkan daftar baru, dan menghitung ulang total dalam transaksi. | Tes PostgreSQL dengan tabel sementara berhasil untuk hapus, tambah, stok kurang dengan rollback, dan hapus ulang. Uji dari UI perangkat masih diperlukan. |
| Verifikasi akhir | APK dan APK tes UI berhasil dibangun. Tes unit rekomendasi berhasil. PostgreSQL dapat diakses dan 7 dari 7 sampel kendaraan dengan servis selesai cocok untuk target tanggal dan km. | Tes UI emulator dan alur end-to-end seluruh role masih perlu diselesaikan. AVD terdeteksi ADB tetapi shell dan pemasangan APK mengalami timeout. Tes UI tersedia dan belum dijalankan. |

## Urutan kerja berikutnya

1. Jalankan ulang backend agar endpoint antrean khusus Mekanik terdaftar, lalu uji penugasan dengan dua akun Mekanik.
2. Selesaikan CRUDS Admin sesuai urutan roadmap README: akun staf, inventaris sparepart, pelanggan, kendaraan/foto, lalu work order/detail servis.
3. Uji transisi status Admin → Mekanik → tampilan status Pelanggan, termasuk kalkulasi biaya dan stok.
4. Verifikasi REQ-33 serta ekspor dan pembacaan REQ-34–REQ-35 pada perangkat setelah backend dimulai ulang.
5. Jalankan verifikasi lintas role, uji skenario gagal/relasi, periksa responsivitas, dan perbarui dokumentasi hasil uji.

## Catatan penting

- SRS menyatakan pelanggan hanya membaca kendaraan miliknya; pembuatan dan perubahan data kendaraan dilakukan Admin.
- Antrean Mekanik seharusnya hanya berisi pesanan aktif yang ditugaskan kepadanya.
- Status modul pada tabel di atas berarti **kode sudah tersedia sebagian**, bukan otomatis berarti sudah lulus pengujian pengguna.
- Base URL emulator berada di `app/local.properties`; jangan menyimpan kredensial database di Android.
