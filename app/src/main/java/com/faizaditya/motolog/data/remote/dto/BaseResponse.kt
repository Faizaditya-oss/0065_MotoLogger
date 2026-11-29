package com.faizaditya.motolog.data.remote.dto

import com.google.gson.annotations.SerializedName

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

data class LoginResponse(
    @SerializedName("access_token")  val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("user_id")       val userId: Int,
    @SerializedName("role")          val role: String
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("access_token")  val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String
)

// ── User ─────────────────────────────────────────────────────────────────────

data class UserDto(
    @SerializedName("id")          val id: Int,
    @SerializedName("nama")        val nama: String,
    @SerializedName("email")       val email: String,
    @SerializedName("role")        val role: String,          // admin | mekanik | pelanggan
    @SerializedName("foto_profil") val fotoProfil: String?,
    @SerializedName("is_active")   val isActive: Boolean
)

// ── Pelanggan ─────────────────────────────────────────────────────────────────

data class PelangganDto(
    @SerializedName("id")      val id: Int,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("nama")    val nama: String,
    @SerializedName("no_hp")   val noHp: String,
    @SerializedName("alamat")  val alamat: String
)

// ── Kendaraan ─────────────────────────────────────────────────────────────────

data class KendaraanDto(
    @SerializedName("id")            val id: Int,
    @SerializedName("pelanggan_id")  val pelangganId: Int,
    @SerializedName("plat_nomor")    val platNomor: String,
    @SerializedName("merk")          val merk: String,
    @SerializedName("tipe")          val tipe: String,
    @SerializedName("tahun")         val tahun: Int,
    @SerializedName("warna")         val warna: String,
    @SerializedName("km_terakhir")   val kmTerakhir: Int,
    @SerializedName("foto")          val foto: String?,       // path lokal
    @SerializedName("is_active")     val isActive: Boolean
)

// ── Sparepart ─────────────────────────────────────────────────────────────────

data class SparepartDto(
    @SerializedName("id")          val id: Int,
    @SerializedName("kode")        val kode: String,
    @SerializedName("nama")        val nama: String,
    @SerializedName("kategori")    val kategori: String,
    @SerializedName("stok")        val stok: Int,
    @SerializedName("harga_beli")  val hargaBeli: Long,
    @SerializedName("harga_jual")  val hargaJual: Long,
    @SerializedName("is_active")   val isActive: Boolean
)

// ── Servis ───────────────────────────────────────────────────────────────────

data class ServisDto(
    @SerializedName("id")              val id: Int,
    @SerializedName("kendaraan_id")    val kendaraanId: Int,
    @SerializedName("mekanik_id")      val mekanikId: Int,
    @SerializedName("tanggal_masuk")   val tanggalMasuk: String,  // ISO 8601
    @SerializedName("keluhan")         val keluhan: String,
    @SerializedName("status")          val status: String,         // Menunggu|Dikerjakan|Selesai|Dibatalkan
    @SerializedName("km_saat_servis")  val kmSaatServis: Int,
    @SerializedName("biaya_jasa")      val biayaJasa: Long,
    @SerializedName("total_biaya")     val totalBiaya: Long
)

// ── DetailServis ──────────────────────────────────────────────────────────────

data class DetailServisDto(
    @SerializedName("id")            val id: Int,
    @SerializedName("servis_id")     val servisId: Int,
    @SerializedName("sparepart_id")  val sparepartId: Int,
    @SerializedName("jumlah")        val jumlah: Int,
    @SerializedName("harga_satuan")  val hargaSatuan: Long
)
