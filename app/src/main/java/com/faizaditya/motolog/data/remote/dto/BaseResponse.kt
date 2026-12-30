package com.faizaditya.motolog.data.remote.dto

import com.google.gson.annotations.SerializedName
import java.math.BigDecimal

// ── Generic wrapper response dari API ────────────────────────────────────────

data class BaseResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data")    val data: T?
)

// ── Auth ─────────────────────────────────────────────────────────────────────

data class LoginRequest(
    @SerializedName("email")    val email: String,
    @SerializedName("password") val password: String
)

data class RegisterRequest(
    @SerializedName("nama") val nama: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("no_hp") val noHp: String,
    @SerializedName("alamat") val alamat: String
)

data class RegisterResponse(
    @SerializedName("user_id") val userId: String? = null
)

data class LoginResponse(
    @SerializedName("access_token")  val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("user_id")       val userId: String,
    @SerializedName("role")          val role: String
)

data class UserProfileDto(
    @SerializedName("id") val id: String?,
    @SerializedName("username") val username: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("role") val role: String?,
    @SerializedName("nama_lengkap") val nama: String?,
    @SerializedName("no_telepon") val noTelepon: String?
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("access_token")  val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String
)

data class UpdateStokRequest(
    @SerializedName("jumlah") val jumlah: Int,
    @SerializedName("tipe") val tipe: String
)

data class UpdateStatusRequest(
    @SerializedName("status") val status: String
)

// ── User ─────────────────────────────────────────────────────────────────────

data class UserDto(
    @SerializedName("id")          val id: String,
    @SerializedName("username")    val username: String,
    @SerializedName("nama_lengkap") val nama: String,
    @SerializedName("email")       val email: String,
    @SerializedName("role")        val role: String,          // admin | mekanik | pelanggan
    @SerializedName("foto_profil") val fotoProfil: String?,
    @SerializedName("no_telepon") val noTelepon: String?,
    @SerializedName("is_active")   val isActive: Boolean,
    @SerializedName("password")    val password: String? = null
)

data class MechanicDto(
    @SerializedName("id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("nama_lengkap") val nama: String,
    @SerializedName("no_telepon") val noTelepon: String?
)

data class StockUpdateResponse(
    @SerializedName("id") val id: String,
    @SerializedName("kode_sparepart") val kode: String,
    @SerializedName("nama_sparepart") val nama: String,
    @SerializedName("stok") val stok: Int
)

data class ServiceStatusResponse(
    @SerializedName("id") val id: String,
    @SerializedName("nomor_servis") val nomorServis: String,
    @SerializedName("status") val status: String,
    @SerializedName("tanggal_masuk") val tanggalMasuk: String?,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String?,
    @SerializedName("tanggal_diambil") val tanggalDiambil: String?,
    @SerializedName("nomor_polisi") val nomorPolisi: String?,
    @SerializedName("pelanggan_nama") val pelangganNama: String?
)

data class ServiceStatsDto(
    @SerializedName("ringkasan") val ringkasan: ServiceSummaryDto?,
    @SerializedName("bulanan") val bulanan: List<ServiceMonthDto> = emptyList()
)

data class ServiceSummaryDto(
    @SerializedName("total_servis") val totalServis: Int?,
    @SerializedName("menunggu") val menunggu: Int?,
    @SerializedName("proses") val proses: Int?,
    @SerializedName("selesai") val selesai: Int?,
    @SerializedName("diambil") val diambil: Int?,
    @SerializedName("batal") val batal: Int?,
    @SerializedName("total_pendapatan") val totalPendapatan: String?
)

data class ServiceMonthDto(
    @SerializedName("bulan") val bulan: String?,
    @SerializedName("jumlah_servis") val jumlahServis: Int?,
    @SerializedName("pendapatan") val pendapatan: String?
)

data class MechanicServisDto(
    @SerializedName("id") val id: String,
    @SerializedName("nomor_servis") val nomorServis: String,
    @SerializedName("status") val status: String,
    @SerializedName("keluhan") val keluhan: String,
    @SerializedName("tanggal_masuk") val tanggalMasuk: String,
    @SerializedName("merk") val merk: String?,
    @SerializedName("model") val model: String?,
    @SerializedName("nomor_polisi") val nomorPolisi: String?,
    @SerializedName("pelanggan_nama") val pelangganNama: String?,
    @SerializedName("pelanggan_telepon") val pelangganTelepon: String?
)

data class CustomerKendaraanDto(
    @SerializedName("id") val id: String,
    @SerializedName("pelanggan_id") val pelangganId: String,
    @SerializedName("merk") val merk: String,
    @SerializedName("model") val model: String,
    @SerializedName("tahun") val tahun: Int?,
    @SerializedName("nomor_polisi") val nomorPolisi: String,
    @SerializedName("warna") val warna: String?,
    @SerializedName("km_terakhir") val kmTerakhir: Int? = null,
    @SerializedName("foto") val foto: String? = null,
    @SerializedName("tanggal_servis_terakhir") val tanggalServisTerakhir: String? = null,
    @SerializedName("km_servis_terakhir") val kmServisTerakhir: Int? = null,
    @SerializedName("km_awal_rekomendasi") val kmAwalRekomendasi: Int? = null,
    @SerializedName("tanggal_awal_rekomendasi") val tanggalAwalRekomendasi: String? = null
)

data class CustomerProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("user_id") val userId: String?,
    @SerializedName("nama_lengkap") val nama: String,
    @SerializedName("no_telepon") val noTelepon: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("alamat") val alamat: String?
)

data class CustomerServisDto(
    @SerializedName("id") val id: String,
    @SerializedName("nomor_servis") val nomorServis: String,
    @SerializedName("status") val status: String,
    @SerializedName("keluhan") val keluhan: String,
    @SerializedName("total_biaya") val totalBiaya: BigDecimal?,
    @SerializedName("tanggal_masuk") val tanggalMasuk: String,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String?,
    @SerializedName("tanggal_diambil") val tanggalDiambil: String?,
    @SerializedName("kendaraan_id") val kendaraanId: String,
    @SerializedName("nomor_polisi") val nomorPolisi: String?,
    @SerializedName("merk") val merk: String?,
    @SerializedName("model") val model: String?,
    @SerializedName("biaya_jasa") val biayaJasa: BigDecimal? = null,
    @SerializedName("detail_servis") val detailServis: List<DetailServisDto>? = null
)

// ── Pelanggan ─────────────────────────────────────────────────────────────────

data class PelangganDto(
    @SerializedName("id")      val id: String,
    @SerializedName("user_id") val userId: String?,
    @SerializedName("nama_lengkap") val nama: String,
    @SerializedName("no_telepon") val noHp: String,
    @SerializedName("email") val email: String?,
    @SerializedName("alamat")  val alamat: String,
    @SerializedName("jumlah_kendaraan") val jumlahKendaraan: Int? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class UpdatePelangganStatusRequest(
    @SerializedName("is_active") val isActive: Boolean
)

// ── Kendaraan ─────────────────────────────────────────────────────────────────

data class KendaraanDto(
    @SerializedName("id")            val id: String,
    @SerializedName("pelanggan_id")  val pelangganId: String,
    @SerializedName("nomor_polisi")  val platNomor: String,
    @SerializedName("merk")          val merk: String,
    @SerializedName("model")         val tipe: String,
    @SerializedName("tahun")         val tahun: Int?,
    @SerializedName("warna")         val warna: String,
    @SerializedName("km_terakhir")   val kmTerakhir: Int?,
    @SerializedName("foto")          val foto: String?,
    @SerializedName("is_active")     val isActive: Boolean?,
    @SerializedName("pelanggan_nama") val pelangganNama: String? = null,
    @SerializedName("pelanggan_telepon") val pelangganTelepon: String? = null,
    @SerializedName("pelanggan_user_id") val pelangganUserId: String? = null
)

// ── Sparepart ─────────────────────────────────────────────────────────────────

data class SparepartDto(
    @SerializedName("id")          val id: String,
    @SerializedName("kode_sparepart") val kode: String,
    @SerializedName("nama_sparepart") val nama: String,
    @SerializedName("kategori")    val kategori: String,
    @SerializedName("stok")        val stok: Int,
    @SerializedName("harga_beli")  val hargaBeli: BigDecimal,
    @SerializedName("harga_jual")  val hargaJual: BigDecimal,
    @SerializedName("is_active")   val isActive: Boolean
)

data class UpdateInventoryRequest(
    @SerializedName("kode_sparepart") val kode: String,
    @SerializedName("nama_sparepart") val nama: String,
    @SerializedName("kategori") val kategori: String,
    @SerializedName("harga_beli") val hargaBeli: BigDecimal,
    @SerializedName("harga_jual") val hargaJual: BigDecimal,
    @SerializedName("is_active") val isActive: Boolean
)

// ── Servis ───────────────────────────────────────────────────────────────────

data class ServisDto(
    @SerializedName("id")              val id: String,
    @SerializedName("nomor_servis")    val nomorServis: String,
    @SerializedName("kendaraan_id")    val kendaraanId: String,
    @SerializedName("mekanik_id")      val mekanikId: String?,
    @SerializedName("tanggal_masuk")   val tanggalMasuk: String,  // ISO 8601
    @SerializedName("keluhan")         val keluhan: String,
    @SerializedName("status")          val status: String,         // Menunggu|Dikerjakan|Selesai|Dibatalkan
    @SerializedName("km_saat_servis")  val kmSaatServis: Int?,
    @SerializedName("biaya_jasa")      val biayaJasa: BigDecimal?,
    @SerializedName("total_biaya")     val totalBiaya: BigDecimal?,
    @SerializedName("detail_servis")   val detailServis: List<DetailServisDto>?,
    @SerializedName("diagnosa")        val diagnosa: String? = null,
    @SerializedName("catatan")         val catatan: String? = null,
    @SerializedName("nomor_polisi")    val nomorPolisi: String? = null,
    @SerializedName("merk")            val merk: String? = null,
    @SerializedName("model")           val model: String? = null,
    @SerializedName("pelanggan_id")    val pelangganId: String? = null,
    @SerializedName("pelanggan_nama")  val pelangganNama: String? = null,
    @SerializedName("pelanggan_telepon") val pelangganTelepon: String? = null,
    @SerializedName("mekanik_nama")    val mekanikNama: String? = null
)

// ── DetailServis ──────────────────────────────────────────────────────────────

data class DetailServisDto(
    @SerializedName("id")            val id: String,
    @SerializedName("servis_id")     val servisId: String?,
    @SerializedName("sparepart_id")  val sparepartId: String,
    @SerializedName("jumlah")        val jumlah: Int,
    @SerializedName("harga_satuan")  val hargaSatuan: BigDecimal,
    @SerializedName("subtotal")      val subtotal: BigDecimal?,
    @SerializedName("kode_sparepart") val kodeSparepart: String?,
    @SerializedName("nama_sparepart") val namaSparepart: String?
)

data class DetailServisInputDto(
    @SerializedName("sparepart_id") val sparepartId: String,
    @SerializedName("jumlah") val jumlah: Int,
    @SerializedName("harga_satuan") val hargaSatuan: BigDecimal? = null
)

data class UpdateDetailServisRequest(
    @SerializedName("detail_servis") val detailServis: List<DetailServisInputDto>
)
