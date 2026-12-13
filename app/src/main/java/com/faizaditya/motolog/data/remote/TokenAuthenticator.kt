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

    override fun authenticate(route: Route?, response: Response): Request? {
        // Cegah infinite loop: request hanya boleh diulang satu kali setelah refresh.
        if (responseCount(response) >= 2) {
            runBlocking { tokenManager.clearInvalidSession() }
            return null
        }

        // Ambil refresh token dari DataStore secara blocking
        val refreshToken = runBlocking { tokenManager.getRefreshToken() }
        if (refreshToken == null) {
            if (runBlocking { tokenManager.getRole() } != null) {
                runBlocking { tokenManager.clearInvalidSession() }
            }
            return null
        }

        // Lakukan refresh token (blocking, dalam Authenticator)
        val newTokens = runBlocking {
            try {
                val refreshResponse = apiService.refreshToken(RefreshTokenRequest(refreshToken))
                if (refreshResponse.isSuccessful) {
                    val body = refreshResponse.body()?.data
                    if (body != null) {
                        tokenManager.saveTokens(body.accessToken, body.refreshToken)
                        body
                    } else {
                        tokenManager.clearInvalidSession()
                        null
                    }
                } else {
                    // Hapus sesi hanya jika refresh token ditolak; galat server/jaringan
                    // sementara tidak seharusnya menghapus sesi pengguna.
                    if (refreshResponse.code() == 401 || refreshResponse.code() == 403) {
                        tokenManager.clearInvalidSession()
                    }
                    null
                }
            } catch (e: Exception) {
                null
            }
        } ?: return null

        // Ulangi request asli dengan access token baru.
        return response.request.newBuilder()
            .header("Authorization", "Bearer ${newTokens.accessToken}")
            .build()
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
