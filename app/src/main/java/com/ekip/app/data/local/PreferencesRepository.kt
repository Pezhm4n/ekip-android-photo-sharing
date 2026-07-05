package com.ekip.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ekip_preferences")

class PreferencesRepository(private val context: Context) {

    companion object {
        private val IS_PERSIAN = booleanPreferencesKey("is_persian")
        private val IS_DARK = booleanPreferencesKey("is_dark")
    }

    val isPersian: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_PERSIAN] ?: false
    }

    val isDark: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_DARK] ?: false
    }

    suspend fun setIsPersian(value: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_PERSIAN] = value
        }
    }

    suspend fun setIsDark(value: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_DARK] = value
        }
    }
}
