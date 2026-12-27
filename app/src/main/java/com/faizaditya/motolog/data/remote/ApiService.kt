package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * ApiService — Daftar seluruh endpoint REST API MotoLog.
 *
 * Base URL diatur di RetrofitClient (default emulator: http://10.0.2.2:3000/api/).
 * Implementasi endpoint penuh akan ditambahkan bertahap per fitur.
 */
interface ApiService {

    // ── Auth ─────────────────────────────────────────────────────────────────

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<BaseResponse<LoginResponse>>

    // Request registrasi mengikuti kontrak endpoint backend /api/auth/register.
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<BaseResponse<RegisterResponse>>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<BaseResponse<RefreshTokenResponse>>

    @POST("auth/logout")
    suspend fun logout(): Response<BaseResponse<Unit>>

    @GET("auth/profile")
    suspend fun getProfile(): Response<BaseResponse<UserProfileDto>>

    // ── Users ─────────────────────────────────────────────────────────────────

    @GET("users")
    suspend fun getUsers(
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<BaseResponse<List<UserDto>>>

    @GET("users/{id}")
    suspend fun getUserById(@Path("id") id: String): Response<BaseResponse<UserDto>>

    @GET("users/mekanik")
    suspend fun getMekanikList(): Response<BaseResponse<List<MechanicDto>>>

    @POST("users")
    suspend fun createUser(@Body user: UserDto): Response<BaseResponse<UserDto>>

    @PUT("users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body user: UserDto): Response<BaseResponse<UserDto>>

    @DELETE("users/{id}")
    suspend fun deleteUser(@Path("id") id: String): Response<BaseResponse<Unit>>

    // ── Pelanggan ─────────────────────────────────────────────────────────────

    @GET("pelanggan/me")
    suspend fun getMyPelanggan(): Response<BaseResponse<CustomerProfileDto>>

    @GET("pelanggan")
    suspend fun getPelanggan(
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<BaseResponse<List<PelangganDto>>>

    @GET("pelanggan/{id}")
    suspend fun getPelangganById(@Path("id") id: String): Response<BaseResponse<PelangganDto>>

    @POST("pelanggan")
    suspend fun createPelanggan(@Body pelanggan: PelangganDto): Response<BaseResponse<PelangganDto>>

    @PUT("pelanggan/{id}")
    suspend fun updatePelanggan(@Path("id") id: String, @Body pelanggan: PelangganDto): Response<BaseResponse<PelangganDto>>

    @PATCH("pelanggan/{id}/status")
    suspend fun updatePelangganStatus(
        @Path("id") id: String,
        @Body request: UpdatePelangganStatusRequest
    ): Response<BaseResponse<PelangganDto>>

    @DELETE("pelanggan/{id}")
    suspend fun deletePelanggan(@Path("id") id: String): Response<BaseResponse<Unit>>

    // ── Kendaraan ─────────────────────────────────────────────────────────────

    @GET("kendaraan/me")
    suspend fun getMyKendaraan(): Response<BaseResponse<List<CustomerKendaraanDto>>>

    @GET("kendaraan")
    suspend fun getKendaraan(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("search") search: String? = null
    ): Response<BaseResponse<List<KendaraanDto>>>

    @GET("kendaraan/{id}")
    suspend fun getKendaraanById(@Path("id") id: String): Response<BaseResponse<KendaraanDto>>

    @GET("kendaraan/pelanggan/{pelangganId}")
    suspend fun getKendaraanByPelanggan(@Path("pelangganId") pelangganId: String): Response<BaseResponse<List<KendaraanDto>>>

    @POST("kendaraan")
    suspend fun createKendaraan(@Body kendaraan: KendaraanDto): Response<BaseResponse<KendaraanDto>>

    @PUT("kendaraan/{id}")
    suspend fun updateKendaraan(@Path("id") id: String, @Body kendaraan: KendaraanDto): Response<BaseResponse<KendaraanDto>>

    @DELETE("kendaraan/{id}")
    suspend fun deleteKendaraan(@Path("id") id: String): Response<BaseResponse<Unit>>

    // ── Sparepart ─────────────────────────────────────────────────────────────

    @GET("sparepart")
    suspend fun getSparepart(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<BaseResponse<List<SparepartDto>>>

    @GET("sparepart")
    suspend fun getInventory(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("search") search: String?,
        @Query("is_active") active: Boolean
    ): Response<BaseResponse<List<SparepartDto>>>

    @GET("sparepart/kategori")
    suspend fun getKategoriSparepart(): Response<BaseResponse<List<String>>>

    @GET("sparepart/{id}")
    suspend fun getSparepartById(@Path("id") id: String): Response<BaseResponse<SparepartDto>>

    @POST("sparepart")
    suspend fun createSparepart(@Body sparepart: SparepartDto): Response<BaseResponse<SparepartDto>>

    @PUT("sparepart/{id}")
    suspend fun updateSparepart(@Path("id") id: String, @Body sparepart: SparepartDto): Response<BaseResponse<SparepartDto>>

    @PUT("sparepart/{id}")
    suspend fun updateInventory(@Path("id") id: String, @Body request: com.faizaditya.motolog.data.remote.dto.UpdateInventoryRequest): Response<BaseResponse<SparepartDto>>

    @PATCH("sparepart/{id}/stok")
    suspend fun updateStok(
        @Path("id") id: String,
        @Body request: UpdateStokRequest
    ): Response<BaseResponse<StockUpdateResponse>>

    @DELETE("sparepart/{id}")
    suspend fun deleteSparepart(@Path("id") id: String): Response<BaseResponse<Any>>

    // ── Servis ───────────────────────────────────────────────────────────────

    @GET("servis/me")
    suspend fun getMyServis(): Response<BaseResponse<List<CustomerServisDto>>>

    @GET("servis")
    suspend fun getServis(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<BaseResponse<List<ServisDto>>>

    @GET("servis/mekanik/saya")
    suspend fun getCurrentMechanicServis(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<BaseResponse<List<MechanicServisDto>>>

    @GET("servis/mekanik/ringkasan")
    suspend fun getCurrentMechanicStats(): Response<BaseResponse<ServiceStatsDto>>

    @GET("servis/stats")
    suspend fun getServisStats(): Response<BaseResponse<ServiceStatsDto>>

    @GET("servis/{id}")
    suspend fun getServisById(@Path("id") id: String): Response<BaseResponse<ServisDto>>

    @GET("servis")
    suspend fun getServisByKendaraan(@Query("kendaraan_id") kendaraanId: String): Response<BaseResponse<List<ServisDto>>>

    @POST("servis")
    suspend fun createServis(@Body servis: ServisDto): Response<BaseResponse<ServisDto>>

    @PUT("servis/{id}")
    suspend fun updateServis(@Path("id") id: String, @Body servis: ServisDto): Response<BaseResponse<ServisDto>>

    @PUT("servis/{id}")
    suspend fun updateServisParts(
        @Path("id") id: String,
        @Body request: UpdateDetailServisRequest
    ): Response<BaseResponse<ServisDto>>

    @PATCH("servis/{id}/status")
    suspend fun updateStatus(
        @Path("id") id: String,
        @Body request: UpdateStatusRequest
    ): Response<BaseResponse<ServiceStatusResponse>>

    @DELETE("servis/{id}")
    suspend fun deleteServis(@Path("id") id: String): Response<BaseResponse<Unit>>

}
