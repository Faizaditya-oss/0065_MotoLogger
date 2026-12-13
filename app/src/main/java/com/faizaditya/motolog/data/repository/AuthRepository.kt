package com.faizaditya.motolog.data.repository

import com.faizaditya.motolog.data.local.TokenManager
import com.faizaditya.motolog.data.remote.ApiService
import com.faizaditya.motolog.data.remote.dto.LoginRequest
import com.faizaditya.motolog.data.remote.dto.RegisterRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException

data class AuthSession(val userId: String, val role: String)

sealed interface AuthOutcome {
    data class Success(val session: AuthSession) : AuthOutcome
    data class Failure(val message: String) : AuthOutcome
}

sealed interface RegistrationOutcome {
    data object Success : RegistrationOutcome
    data class Failure(val message: String) : RegistrationOutcome
}

class AuthRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) {
    suspend fun login(email: String, password: String): AuthOutcome {
        return try {
            val response = apiService.login(LoginRequest(email.trim(), password))
            val body = response.body()
            val payload = body?.data

            if (!response.isSuccessful || body?.success != true || payload == null) {
                AuthOutcome.Failure(
                    body?.message?.takeIf(String::isNotBlank)
                        ?: when (response.code()) {
                            400 -> "Data masuk belum valid. Periksa kembali formulir."
                            401 -> "Email atau kata sandi salah."
                            403 -> "Akun ini tidak diizinkan untuk masuk."
                            else -> "Login gagal (HTTP ${response.code()}). Coba lagi."
                        }
                )
            } else {
                val role = payload.role.trim().lowercase()
                if (role !in SUPPORTED_ROLES) {
                    AuthOutcome.Failure("Peran akun tidak dikenali. Hubungi administrator bengkel.")
                } else {
                    tokenManager.saveTokens(payload.accessToken, payload.refreshToken)
                    tokenManager.saveUserId(payload.userId)
                    tokenManager.saveRole(role)
                    AuthOutcome.Success(AuthSession(payload.userId, role))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            AuthOutcome.Failure("Tidak dapat terhubung ke server. Periksa koneksi dan alamat API.")
        } catch (_: Exception) {
            AuthOutcome.Failure("Terjadi kesalahan saat login. Silakan coba kembali.")
        }
    }

    suspend fun register(
        nama: String,
        email: String,
        password: String,
        noHp: String,
        alamat: String
    ): RegistrationOutcome {
        return try {
            val response = apiService.register(
                RegisterRequest(
                    nama = nama.trim(),
                    email = email.trim(),
                    password = password,
                    noHp = noHp.trim(),
                    alamat = alamat.trim()
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                RegistrationOutcome.Success
            } else {
                RegistrationOutcome.Failure(
                    body?.message?.takeIf(String::isNotBlank)
                        ?: when (response.code()) {
                            400 -> "Data pendaftaran belum valid. Periksa kembali formulir."
                            409 -> "Email tersebut sudah terdaftar."
                            else -> "Pendaftaran gagal (HTTP ${response.code()}). Coba lagi."
                        }
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            RegistrationOutcome.Failure("Tidak dapat terhubung ke server. Periksa koneksi dan alamat API.")
        } catch (_: Exception) {
            RegistrationOutcome.Failure("Terjadi kesalahan saat mendaftar. Silakan coba kembali.")
        }
    }

    suspend fun logout() {
        try {
            apiService.logout()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Sesi lokal tetap dihapus meski server sedang tidak dapat dihubungi.
        } finally {
            withContext(NonCancellable) { tokenManager.clearAll() }
        }
    }

    private companion object {
        val SUPPORTED_ROLES = setOf("admin", "mekanik", "pelanggan")
    }
}
