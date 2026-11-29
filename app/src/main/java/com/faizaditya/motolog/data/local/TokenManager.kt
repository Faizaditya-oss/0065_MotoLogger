package com.faizaditya.motolog.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Extension property untuk DataStore instance (singleton per Context)
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "motolog_prefs")

/**
 * TokenManager — Menyimpan dan mengelola Access Token (JWT), Refresh Token,
 * User ID, dan Role pengguna menggunakan Jetpack DataStore Preferences.
 *
 * Tidak ada Room/SQLite. Semua data autentikasi disimpan di DataStore.
 */
class TokenManager(private val context: Context) {

    companion object {
        private val KEY_ACCESS_TOKEN  = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_USER_ID       = intPreferencesKey("user_id")
        private val KEY_ROLE          = stringPreferencesKey("role")
    }

    // ── Simpan ───────────────────────────────────────────────────────────────

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN]  = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun saveUserId(userId: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
        }
    }

    suspend fun saveRole(role: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ROLE] = role
        }
    }

    // ── Baca (Flow) ──────────────────────────────────────────────────────────

    val accessTokenFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_ACCESS_TOKEN] }

    val refreshTokenFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_REFRESH_TOKEN] }

    val userIdFlow: Flow<Int?> = context.dataStore.data
        .map { prefs -> prefs[KEY_USER_ID] }

    val roleFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_ROLE] }

    // ── Baca (suspend, sekali jalan) ─────────────────────────────────────────

    suspend fun getAccessToken(): String?  = accessTokenFlow.first()
    suspend fun getRefreshToken(): String? = refreshTokenFlow.first()
    suspend fun getUserId(): Int?          = userIdFlow.first()
    suspend fun getRole(): String?         = roleFlow.first()

    // ── Hapus (Logout) ───────────────────────────────────────────────────────

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
