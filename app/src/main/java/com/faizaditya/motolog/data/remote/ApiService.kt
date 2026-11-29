package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * ApiService — Daftar seluruh endpoint REST API MotoLog.
 *
 * Base URL diatur di RetrofitClient (http://10.0.2.2:PORT/).
 * Implementasi endpoint penuh akan ditambahkan bertahap per fitur.
 */
interface ApiService {

    // ── Auth ─────────────────────────────────────────────────────────────────

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<BaseResponse<LoginResponse>>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshTokenResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<BaseResponse<Unit>>

    // ── Users ─────────────────────────────────────────────────────────────────

    @GET("users")
    suspend fun getUsers(): Response<BaseResponse<List<UserDto>>>

    @GET("users/{id}")
    suspend fun getUserById(@Path("id") id: Int): Response<BaseResponse<UserDto>>

    @POST("users")
    suspend fun createUser(@Body user: UserDto): Response<BaseResponse<UserDto>>

    @PUT("users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body user: UserDto): Response<BaseResponse<UserDto>>

    @DELETE("users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<BaseResponse<Unit>>

    // ── Pelanggan ─────────────────────────────────────────────────────────────

    @GET("pelanggan")
    suspend fun getPelanggan(): Response<BaseResponse<List<PelangganDto>>>

    @GET("pelanggan/{id}")
    suspend fun getPelangganById(@Path("id") id: Int): Response<BaseResponse<PelangganDto>>

    @POST("pelanggan")
    suspend fun createPelanggan(@Body pelanggan: PelangganDto): Response<BaseResponse<PelangganDto>>

    @PUT("pelanggan/{id}")
    suspend fun updatePelanggan(@Path("id") id: Int, @Body pelanggan: PelangganDto): Response<BaseResponse<PelangganDto>>

    @DELETE("pelanggan/{id}")
    suspend fun deletePelanggan(@Path("id") id: Int): Response<BaseResponse<Unit>>

    // ── Kendaraan ─────────────────────────────────────────────────────────────

    @GET("kendaraan")
    suspend fun getKendaraan(): Response<BaseResponse<List<KendaraanDto>>>

    @GET("kendaraan/{id}")
    suspend fun getKendaraanById(@Path("id") id: Int): Response<BaseResponse<KendaraanDto>>

    @GET("kendaraan/pelanggan/{pelangganId}")
    suspend fun getKendaraanByPelanggan(@Path("pelangganId") pelangganId: Int): Response<BaseResponse<List<KendaraanDto>>>

    @POST("kendaraan")
    suspend fun createKendaraan(@Body kendaraan: KendaraanDto): Response<BaseResponse<KendaraanDto>>

    @PUT("kendaraan/{id}")
    suspend fun updateKendaraan(@Path("id") id: Int, @Body kendaraan: KendaraanDto): Response<BaseResponse<KendaraanDto>>

    @DELETE("kendaraan/{id}")
    suspend fun deleteKendaraan(@Path("id") id: Int): Response<BaseResponse<Unit>>

    // ── Sparepart ─────────────────────────────────────────────────────────────

    @GET("sparepart")
    suspend fun getSparepart(): Response<BaseResponse<List<SparepartDto>>>

    @GET("sparepart/{id}")
    suspend fun getSparepartById(@Path("id") id: Int): Response<BaseResponse<SparepartDto>>

    @POST("sparepart")
    suspend fun createSparepart(@Body sparepart: SparepartDto): Response<BaseResponse<SparepartDto>>

    @PUT("sparepart/{id}")
    suspend fun updateSparepart(@Path("id") id: Int, @Body sparepart: SparepartDto): Response<BaseResponse<SparepartDto>>

    @DELETE("sparepart/{id}")
    suspend fun deleteSparepart(@Path("id") id: Int): Response<BaseResponse<Unit>>

    // ── Servis ───────────────────────────────────────────────────────────────

    @GET("servis")
    suspend fun getServis(): Response<BaseResponse<List<ServisDto>>>

    @GET("servis/{id}")
    suspend fun getServisById(@Path("id") id: Int): Response<BaseResponse<ServisDto>>

    @GET("servis/kendaraan/{kendaraanId}")
    suspend fun getServisByKendaraan(@Path("kendaraanId") kendaraanId: Int): Response<BaseResponse<List<ServisDto>>>

    @POST("servis")
    suspend fun createServis(@Body servis: ServisDto): Response<BaseResponse<ServisDto>>

    @PUT("servis/{id}")
    suspend fun updateServis(@Path("id") id: Int, @Body servis: ServisDto): Response<BaseResponse<ServisDto>>

    @DELETE("servis/{id}")
    suspend fun deleteServis(@Path("id") id: Int): Response<BaseResponse<Unit>>

    // ── Detail Servis ─────────────────────────────────────────────────────────

    @GET("servis/{servisId}/detail")
    suspend fun getDetailServis(@Path("servisId") servisId: Int): Response<BaseResponse<List<DetailServisDto>>>

    @POST("servis/{servisId}/detail")
    suspend fun addDetailServis(@Path("servisId") servisId: Int, @Body detail: DetailServisDto): Response<BaseResponse<DetailServisDto>>

    @PUT("servis/{servisId}/detail/{detailId}")
    suspend fun updateDetailServis(
        @Path("servisId") servisId: Int,
        @Path("detailId") detailId: Int,
        @Body detail: DetailServisDto
    ): Response<BaseResponse<DetailServisDto>>

    @DELETE("servis/{servisId}/detail/{detailId}")
    suspend fun deleteDetailServis(
        @Path("servisId") servisId: Int,
        @Path("detailId") detailId: Int
    ): Response<BaseResponse<Unit>>
}
