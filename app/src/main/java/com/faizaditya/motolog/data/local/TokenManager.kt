package com.faizaditya.motolog.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Extension property untuk DataStore instance (singleton per Context)
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "motolog_prefs")

/**
 * TokenManager — Menyimpan token sebagai ciphertext AES-GCM di DataStore Preferences.
 * Kunci AES disimpan di Android Keystore; User ID dan Role disimpan sebagai preferensi biasa.
 *
 * Tidak ada Room/SQLite. Token tidak pernah disimpan dalam bentuk teks biasa.
 */
class TokenManager(private val context: Context) {
    private val _sessionInvalidated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionInvalidated = _sessionInvalidated.asSharedFlow()

    companion object {
        private val KEY_ACCESS_TOKEN  = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        // Key baru karena backend memakai UUID (versi sebelumnya menyimpan Int).
        private val KEY_USER_ID       = stringPreferencesKey("user_id_uuid")
        private val KEY_ROLE          = stringPreferencesKey("role")

        private const val KEY_ALIAS = "motolog_session_tokens_v1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val FORMAT_VERSION = "v1"
        private const val KEY_SIZE_BITS = 256
        private const val TAG_LENGTH_BITS = 128
        private val keystoreLock = Any()
    }

    // ── Simpan ───────────────────────────────────────────────────────────────

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val encryptedAccessToken = encrypt(accessToken)
        val encryptedRefreshToken = encrypt(refreshToken)
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN]  = encryptedAccessToken
            prefs[KEY_REFRESH_TOKEN] = encryptedRefreshToken
        }
    }

    suspend fun saveUserId(userId: String) {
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
        .map { prefs -> prefs[KEY_ACCESS_TOKEN]?.let(::decryptOrNull) }

    val refreshTokenFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_REFRESH_TOKEN]?.let(::decryptOrNull) }

    val userIdFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_USER_ID] }

    val roleFlow: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_ROLE] }

    // ── Baca (suspend, sekali jalan) ─────────────────────────────────────────

    suspend fun getAccessToken(): String?  = accessTokenFlow.first()
    suspend fun getRefreshToken(): String? = refreshTokenFlow.first()
    suspend fun getUserId(): String?       = userIdFlow.first()
    suspend fun getRole(): String?         = roleFlow.first()

    // ── Hapus (Logout) ───────────────────────────────────────────────────────

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun clearInvalidSession() {
        clearAll()
        _sessionInvalidated.emit(Unit)
    }

    private fun encrypt(value: String): String = synchronized(keystoreLock) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val payload = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        "$FORMAT_VERSION.$iv.$payload"
    }

    private fun decryptOrNull(value: String): String? = synchronized(keystoreLock) {
        try {
            val parts = value.split('.', limit = 3)
            if (parts.size != 3 || parts[0] != FORMAT_VERSION) return@synchronized null

            val iv = Base64.decode(parts[1], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[2], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            // Data lama atau ciphertext yang tidak lagi dapat dibuka diperlakukan sebagai sesi tidak valid.
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        )
        return generator.generateKey()
    }
}
