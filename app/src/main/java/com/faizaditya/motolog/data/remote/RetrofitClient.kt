package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * RetrofitClient — Singleton builder untuk Retrofit + OkHttp.
 *
 * Base URL default: http://10.0.2.2:8000/ (emulator → localhost host).
 * Ganti BASE_URL sesuai port backend PostgreSQL REST API.
 */
object RetrofitClient {

    private const val BASE_URL     = "http://10.0.2.2:8000/"
    private const val TIMEOUT_SECS = 30L

    /**
     * Buat instance ApiService.
     * Dipanggil sekali dari Application atau via DI manual.
     */
    fun create(tokenManager: TokenManager): ApiService {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val authInterceptor = AuthInterceptor(tokenManager)

        // Buat ApiService sementara (tanpa authenticator) untuk digunakan TokenAuthenticator
        val baseClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECS, TimeUnit.SECONDS)
            .build()

        val baseApi = Retrofit.Builder()
            .baseUrl(BASE_URL)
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
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(authenticatedClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
