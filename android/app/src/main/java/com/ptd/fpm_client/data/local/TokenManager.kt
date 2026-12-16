package com.ptd.fpm_client.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sessions")

class TokenManager(private val context: Context) {
    companion object {
        private val JWT_TOKEN_KEY = stringPreferencesKey("jwt_token")
        private val JWT_REFRESH_TOKEN_KEY = stringPreferencesKey("jwt_refresh_token")
        private val JWT_USER_ID_KEY = stringPreferencesKey("jwt_user_id")
    }

    fun getToken(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[JWT_TOKEN_KEY]
        }
    }

    fun getRefreshToken(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[JWT_REFRESH_TOKEN_KEY]
        }
    }

    fun getUserId(): Flow<String?> {
        return context.dataStore.data.map { preferences ->
            preferences[JWT_USER_ID_KEY]
        }
    }

    suspend fun saveToken(token: String, refreshToken: String? = null, userId: String) {
        context.dataStore.edit { preferences ->
            preferences[JWT_TOKEN_KEY] = token
            if (refreshToken != null) {
                preferences[JWT_REFRESH_TOKEN_KEY] = refreshToken
            }
            preferences[JWT_USER_ID_KEY] = userId
        }
    }

    suspend fun saveToken(token: String, userId: String) {
        saveToken(token, null, userId)
    }

    suspend fun clearToken() {
        context.dataStore.edit { preferences ->
            preferences.remove(JWT_TOKEN_KEY)
            preferences.remove(JWT_REFRESH_TOKEN_KEY)
            preferences.remove(JWT_USER_ID_KEY)
        }
    }
}
