package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "ekip_session")

class SessionDataStore(private val context: Context) {
    companion object {
        private val ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val USER_ID = stringPreferencesKey("user_id")
    }

    val accessToken: Flow<String?> = context.sessionDataStore.data.map { it[ACCESS_TOKEN] }
    val refreshToken: Flow<String?> = context.sessionDataStore.data.map { it[REFRESH_TOKEN] }
    val userId: Flow<String?> = context.sessionDataStore.data.map { it[USER_ID] }

    suspend fun saveSession(accessToken: String, refreshToken: String?, userId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[ACCESS_TOKEN] = accessToken
            if (refreshToken != null) prefs[REFRESH_TOKEN] = refreshToken
            prefs[USER_ID] = userId
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { it.clear() }
    }

    suspend fun isLoggedIn(): Boolean = context.sessionDataStore.data.first()[ACCESS_TOKEN] != null
}
