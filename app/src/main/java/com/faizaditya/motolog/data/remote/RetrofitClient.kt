package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.BuildConfig
import com.faizaditya.motolog.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * RetrofitClient — Singleton builder untuk Retrofit + OkHttp.
 *
 * Base URL dibaca dari BuildConfig agar dapat diatur per mesin melalui local.properties.
 */
object RetrofitClient {

    private val baseUrl = BuildConfig.API_BASE_URL
    // Batas waktu mengikuti SRS agar permintaan jaringan tidak menggantung terlalu lama.
    private const val TIMEOUT_SECS = 15L

    /**
     * Buat instance ApiService.
     * Dipanggil sekali dari Application atau via DI manual.
     */
    fun create(tokenManager: TokenManager): ApiService {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            // Jangan merekam body atau header autentikasi pada log aplikasi.
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val authInterceptor = AuthInterceptor(tokenManager)

        // Buat ApiService sementara (tanpa authenticator) untuk digunakan TokenAuthenticator
        val baseClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .build()

        val baseApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(baseClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)

        // Client utama dengan AuthInterceptor + TokenAuthenticator
        val authenticatedClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .authenticator(TokenAuthenticator(tokenManager, baseApi))
            .connectTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
