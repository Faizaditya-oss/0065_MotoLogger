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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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

    // Cache sesi di memori agar interceptor tidak membaca DataStore + dekripsi Keystore tiap request.
    private val tokenMutex = Mutex()
    private var cacheLoaded = false
    private var cachedAccessToken: String? = null
    private var cachedRefreshToken: String? = null
    private var cachedUserId: String? = null
    private var cachedRole: String? = null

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

        internal fun shouldInvalidateSession(
            currentRefreshToken: String?,
            failedRefreshToken: String?,
            hasSessionData: Boolean
        ): Boolean {
            if (!hasSessionData) return false
            if (failedRefreshToken == null) return currentRefreshToken == null
            return currentRefreshToken == null || currentRefreshToken == failedRefreshToken
        }
    }

    // ── Simpan ───────────────────────────────────────────────────────────────

    suspend fun saveSession(accessToken: String, refreshToken: String, userId: String, role: String) {
        writeTokens(accessToken, refreshToken, userId, role)
    }

    // Hanya menyimpan hasil refresh jika sesi belum logout/berganti akun selama request berjalan.
    suspend fun saveRefreshedTokens(
        accessToken: String,
        refreshToken: String,
        expectedRefreshToken: String
    ): Boolean = writeTokens(
        accessToken,
        refreshToken,
        expectedRefreshToken = expectedRefreshToken
    )

    // Enkripsi Keystore + tulis DataStore dijalankan di IO agar login tidak membekukan UI.
    private suspend fun writeTokens(
        accessToken: String,
        refreshToken: String,
        userId: String? = null,
        role: String? = null,
        expectedRefreshToken: String? = null
    ): Boolean = tokenMutex.withLock {
        loadCacheLocked()
        if (expectedRefreshToken != null && cachedRefreshToken != expectedRefreshToken) {
            return@withLock false
        }
        withContext(Dispatchers.IO) {
            val encryptedAccessToken = encrypt(accessToken)
            val encryptedRefreshToken = encrypt(refreshToken)
            context.dataStore.edit { prefs ->
                prefs[KEY_ACCESS_TOKEN]  = encryptedAccessToken
                prefs[KEY_REFRESH_TOKEN] = encryptedRefreshToken
                if (userId != null) prefs[KEY_USER_ID] = userId
                if (role != null) prefs[KEY_ROLE] = role
            }
        }
        cachedAccessToken = accessToken
        cachedRefreshToken = refreshToken
        if (userId != null) cachedUserId = userId
        if (role != null) cachedRole = role
        true
    }

    private suspend fun loadCacheLocked() {
        if (cacheLoaded) return
        val prefs = context.dataStore.data.first()
        cachedAccessToken = prefs[KEY_ACCESS_TOKEN]?.let(::decryptOrNull)
        cachedRefreshToken = prefs[KEY_REFRESH_TOKEN]?.let(::decryptOrNull)
        cachedUserId = prefs[KEY_USER_ID]
        cachedRole = prefs[KEY_ROLE]
        cacheLoaded = true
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

    // Role dan user ID dibaca dari edit DataStore yang sama agar tidak pernah tampak setengah sesi.
    val sessionIdentityFlow: Flow<Pair<String?, String?>> = context.dataStore.data
        .map { prefs -> prefs[KEY_ROLE] to prefs[KEY_USER_ID] }

    // ── Baca (suspend, sekali jalan) ─────────────────────────────────────────

    suspend fun getAccessToken(): String?  = tokenMutex.withLock { loadCacheLocked(); cachedAccessToken }
    suspend fun getRefreshToken(): String? = tokenMutex.withLock { loadCacheLocked(); cachedRefreshToken }
    suspend fun getUserId(): String?       = tokenMutex.withLock { loadCacheLocked(); cachedUserId }
    suspend fun getRole(): String?         = tokenMutex.withLock { loadCacheLocked(); cachedRole }

    // ── Hapus (Logout) ───────────────────────────────────────────────────────

    suspend fun clearAll() {
        tokenMutex.withLock {
            context.dataStore.edit { it.clear() }
            cacheLoaded = true
            cachedAccessToken = null
            cachedRefreshToken = null
            cachedUserId = null
            cachedRole = null
        }
    }

    // Pemeriksaan + penghapusan dikunci bersama penulisan sesi agar 401 lama tidak menghapus sesi baru.
    suspend fun clearInvalidSession(failedRefreshToken: String? = null) {
        val cleared = tokenMutex.withLock {
            loadCacheLocked()
            val hasSessionData = cachedRefreshToken != null || cachedAccessToken != null || cachedRole != null
            if (!shouldInvalidateSession(cachedRefreshToken, failedRefreshToken, hasSessionData)) {
                return@withLock false
            }
            context.dataStore.edit { it.clear() }
            cachedAccessToken = null
            cachedRefreshToken = null
            cachedUserId = null
            cachedRole = null
            true
        }
        if (cleared) _sessionInvalidated.emit(Unit)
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
