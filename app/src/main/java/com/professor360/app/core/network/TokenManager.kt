package com.professor360.app.core.network

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.professor360.app.core.model.InstitutionDto
import com.professor360.app.core.model.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "professor360_prefs")

class TokenManager(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    companion object {
        private val KEY_ACCESS = stringPreferencesKey("access_token")
        private val KEY_REFRESH = stringPreferencesKey("refresh_token")
        private val KEY_USER = stringPreferencesKey("user_json")
        private val KEY_INSTITUTION = stringPreferencesKey("institution_json")
        private val KEY_IQAC_CREATED = booleanPreferencesKey("iqac_created_flag")
        private val KEY_NOTIF_ALERTS = booleanPreferencesKey("notif_alerts_enabled")
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACCESS] }
    val userFlow: Flow<UserDto?> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER]?.let { runCatching { json.decodeFromString<UserDto>(it) }.getOrNull() }
    }
    val institutionFlow: Flow<InstitutionDto?> = context.dataStore.data.map { prefs ->
        prefs[KEY_INSTITUTION]?.let { runCatching { json.decodeFromString<InstitutionDto>(it) }.getOrNull() }
    }
    val iqacCreatedFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_IQAC_CREATED] ?: false }
    val notifAlertsFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_NOTIF_ALERTS] ?: true }

    suspend fun getAccessToken(): String? = context.dataStore.data.first()[KEY_ACCESS]
    suspend fun getRefreshToken(): String? = context.dataStore.data.first()[KEY_REFRESH]

    suspend fun saveSession(access: String, refresh: String, user: UserDto?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS] = access
            if (refresh.isNotBlank()) prefs[KEY_REFRESH] = refresh
            if (user != null) prefs[KEY_USER] = json.encodeToString(user)
        }
    }

    suspend fun updateAccessToken(access: String) {
        context.dataStore.edit { prefs -> prefs[KEY_ACCESS] = access }
    }

    suspend fun saveUser(user: UserDto) {
        context.dataStore.edit { prefs -> prefs[KEY_USER] = json.encodeToString(user) }
    }

    suspend fun saveInstitution(institution: InstitutionDto?) {
        context.dataStore.edit { prefs ->
            if (institution != null) {
                prefs[KEY_INSTITUTION] = json.encodeToString(institution)
            } else {
                prefs.remove(KEY_INSTITUTION)
            }
        }
    }

    suspend fun markIqacCreated(created: Boolean) {
        context.dataStore.edit { prefs -> prefs[KEY_IQAC_CREATED] = created }
    }

    suspend fun setNotifAlerts(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[KEY_NOTIF_ALERTS] = enabled }
    }

    suspend fun clearAuth() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_ACCESS)
            prefs.remove(KEY_REFRESH)
            prefs.remove(KEY_USER)
        }
    }
}
