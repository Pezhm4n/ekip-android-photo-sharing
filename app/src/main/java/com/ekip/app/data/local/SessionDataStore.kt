package com.ekip.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Encrypted session store using EncryptedSharedPreferences (AES-256 GCM).
 * Replaces the old DataStore-based implementation for better security.
 * Exposes the same Flow-based API for backward compatibility.
 */
class SessionDataStore(private val context: Context) {

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    companion object {
        private const val PREFS_NAME = "ekip_session_encrypted"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
    }

    /**
     * Flow that emits the current access token (or null) on every change.
     */
    val accessToken: Flow<String?> = prefsFlow { it.getString(KEY_ACCESS_TOKEN, null) }

    /**
     * Flow that emits the current refresh token (or null) on every change.
     */
    val refreshToken: Flow<String?> = prefsFlow { it.getString(KEY_REFRESH_TOKEN, null) }

    /**
     * Flow that emits the current user ID (or null) on every change.
     */
    val userId: Flow<String?> = prefsFlow { it.getString(KEY_USER_ID, null) }

    /**
     * Save all session credentials atomically.
     */
    suspend fun saveSession(accessToken: String, refreshToken: String?, userId: String) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER_ID, userId)
            .apply()
    }

    suspend fun saveAccessToken(accessToken: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, accessToken).apply()
    }

    suspend fun saveRefreshToken(refreshToken: String) {
        prefs.edit().putString(KEY_REFRESH_TOKEN, refreshToken).apply()
    }

    /**
     * Clear all session data (used on logout).
     */
    suspend fun clearSession() {
        prefs.edit()
            .clear()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .apply()
    }

    /**
     * Check if the user has a stored access token (i.e., is logged in).
     */
    suspend fun isLoggedIn(): Boolean = prefs.getString(KEY_ACCESS_TOKEN, null) != null

    /**
     * Create a Flow from SharedPreferences using OnSharedPreferenceChangeListener.
     * Emits the current value on subscribe and on every change.
     */
    private fun prefsFlow(reader: (SharedPreferences) -> String?): Flow<String?> = callbackFlow {
        // Emit current value immediately
        trySend(reader(prefs))

        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_ACCESS_TOKEN || key == KEY_REFRESH_TOKEN || key == KEY_USER_ID) {
                trySend(reader(prefs))
            }
        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        awaitClose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
}
