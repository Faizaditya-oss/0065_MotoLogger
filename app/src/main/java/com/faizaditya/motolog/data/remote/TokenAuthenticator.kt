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
 * - Membatasi satu kali retry untuk setiap request agar tidak terjadi loop.
 * - Jika refresh berhasil, simpan token baru dan retry request asli.
 */
class TokenAuthenticator(
    private val tokenManager: TokenManager,
    private val apiService: ApiService
) : Authenticator {

    // Request paralel yang sama-sama kena 401 berbagi satu refresh, bukan saling menimpa token.
    private val refreshLock = Any()

    companion object {
        internal fun shouldRetryWithCurrentToken(
            failedAuthHeader: String?,
            currentAccessToken: String?
        ): Boolean = failedAuthHeader != null &&
            currentAccessToken != null &&
            "Bearer $currentAccessToken" != failedAuthHeader
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.endsWith("/auth/login")) return null
        synchronized(refreshLock) {
            return runBlocking { refreshAndRetry(response) }
        }
    }

    private suspend fun refreshAndRetry(response: Response): Request? {
        val failedAuth = response.request.header("Authorization")
        val storedRefreshToken = tokenManager.getRefreshToken()

        // Cegah infinite loop: request hanya boleh diulang satu kali setelah refresh.
        if (responseCount(response) >= 2) {
            tokenManager.clearInvalidSession(storedRefreshToken)
            return null
        }

        val currentAccessToken = tokenManager.getAccessToken()
        if (shouldRetryWithCurrentToken(failedAuth, currentAccessToken)) {
            // Request lain sudah memperbarui token saat request ini menunggu giliran refresh.
            return response.request.newBuilder()
                .header("Authorization", "Bearer $currentAccessToken")
                .build()
        }

        if (storedRefreshToken == null) {
            tokenManager.clearInvalidSession()
            return null
        }

        return try {
            val refreshResponse = apiService.refreshToken(RefreshTokenRequest(storedRefreshToken))
            if (refreshResponse.isSuccessful) {
                val body = refreshResponse.body()?.data
                if (body != null) {
                    val saved = tokenManager.saveRefreshedTokens(
                        body.accessToken,
                        body.refreshToken,
                        storedRefreshToken
                    )
                    if (saved) {
                        response.request.newBuilder()
                            .header("Authorization", "Bearer ${body.accessToken}")
                            .build()
                    } else {
                        null
                    }
                } else {
                    tokenManager.clearInvalidSession(storedRefreshToken)
                    null
                }
            } else {
                // Hapus sesi hanya jika refresh token ditolak; galat server/jaringan
                // sementara tidak seharusnya menghapus sesi pengguna.
                if (refreshResponse.code() == 401 || refreshResponse.code() == 403) {
                    tokenManager.clearInvalidSession(storedRefreshToken)
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
