package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * AuthInterceptor — Menyisipkan header "Authorization: Bearer <access_token>"
 * pada setiap request HTTP secara otomatis.
 *
 * Digunakan oleh OkHttpClient di RetrofitClient.
 */
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenManager.getAccessToken() }

        val request = if (token != null) {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }

        return chain.proceed(request)
    }
}
