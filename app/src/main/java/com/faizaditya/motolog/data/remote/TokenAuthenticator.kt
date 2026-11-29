package com.faizaditya.motolog.data.remote

import com.faizaditya.motolog.data.local.TokenManager
import com.faizaditya.motolog.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * TokenAuthenticator — Menangani HTTP 401 Unauthorized dengan melakukan
 * auto refresh token menggunakan POST /auth/refresh.
 *
 * Fitur pencegahan infinite loop:
 * - Jika response sebelumnya sudah menggunakan refresh token (header X-Refresh),
 *   atau refresh token juga 401, langsung return null (logout).
 * - Jika refresh berhasil, simpan token baru dan retry request asli.
 */
class TokenAuthenticator(
    private val tokenManager: TokenManager,
    private val apiService: ApiService
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Cegah infinite loop: jika sudah pernah di-refresh pada request ini, stop
        if (response.request.header("X-Refresh") != null) return null

        // Ambil refresh token dari DataStore secara blocking
        val refreshToken = runBlocking { tokenManager.getRefreshToken() } ?: return null

        // Lakukan refresh token (blocking, dalam Authenticator)
        val newTokens = runBlocking {
            try {
                val refreshResponse = apiService.refreshToken(RefreshTokenRequest(refreshToken))
                if (refreshResponse.isSuccessful) {
                    val body = refreshResponse.body()
                    if (body != null) {
                        tokenManager.saveTokens(body.accessToken, body.refreshToken)
                        body
                    } else null
                } else {
                    // Refresh gagal (401/403) → paksa logout
                    tokenManager.clearAll()
                    null
                }
            } catch (e: Exception) {
                null
            }
        } ?: return null

        // Retry request asli dengan access token baru + tandai header X-Refresh
        return response.request.newBuilder()
            .header("Authorization", "Bearer ${newTokens.accessToken}")
            .header("X-Refresh", "true")
            .build()
    }
}
