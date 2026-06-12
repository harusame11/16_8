package com.example.fastingguardian.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class UserPreferences(private val context: Context) {

    companion object {
        val KEY_FASTING_MODE = stringPreferencesKey("fasting_mode")
        val KEY_EATING_START_TIME = stringPreferencesKey("eating_start_time") // "HH:mm"
        val KEY_EATING_END_TIME = stringPreferencesKey("eating_end_time")     // "HH:mm"
        val KEY_GUARD_ENABLED = booleanPreferencesKey("guard_enabled")
        val KEY_COOLDOWN_SECONDS = intPreferencesKey("cooldown_seconds")
        val KEY_SUPERVISOR_PASSWORD_ENABLED = booleanPreferencesKey("supervisor_password_enabled")
        val KEY_NOTIFICATION_ENABLED = booleanPreferencesKey("notification_enabled")
        val KEY_FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val KEY_PERMISSION_DENIED = booleanPreferencesKey("permission_denied")
    }

    val settingsFlow: Flow<UserSettingsData> = context.dataStore.data.map { prefs ->
        UserSettingsData(
            fastingMode = prefs[KEY_FASTING_MODE] ?: "16:8",
            eatingStartTime = prefs[KEY_EATING_START_TIME] ?: "12:00",
            eatingEndTime = prefs[KEY_EATING_END_TIME] ?: "20:00",
            guardEnabled = prefs[KEY_GUARD_ENABLED] ?: false,
            cooldownSeconds = prefs[KEY_COOLDOWN_SECONDS] ?: 60,
            supervisorPasswordEnabled = prefs[KEY_SUPERVISOR_PASSWORD_ENABLED] ?: false,
            notificationEnabled = prefs[KEY_NOTIFICATION_ENABLED] ?: true,
            firstLaunch = prefs[KEY_FIRST_LAUNCH] ?: true,
            permissionDenied = prefs[KEY_PERMISSION_DENIED] ?: false
        )
    }

    suspend fun setEatingTimes(startTime: String, endTime: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EATING_START_TIME] = startTime
            prefs[KEY_EATING_END_TIME] = endTime
        }
    }

    suspend fun setFastingMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FASTING_MODE] = mode
        }
    }

    suspend fun setGuardEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GUARD_ENABLED] = enabled
        }
    }

    suspend fun setCooldownSeconds(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_COOLDOWN_SECONDS] = seconds
        }
    }

    suspend fun setSupervisorPasswordEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SUPERVISOR_PASSWORD_ENABLED] = enabled
        }
    }

    suspend fun setNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun setFirstLaunch(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FIRST_LAUNCH] = completed
        }
    }

    suspend fun setPermissionDenied(denied: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PERMISSION_DENIED] = denied
        }
    }
}

data class UserSettingsData(
    val fastingMode: String = "16:8",
    val eatingStartTime: String = "12:00",
    val eatingEndTime: String = "20:00",
    val guardEnabled: Boolean = false,
    val cooldownSeconds: Int = 60,
    val supervisorPasswordEnabled: Boolean = false,
    val notificationEnabled: Boolean = true,
    val firstLaunch: Boolean = true,
    val permissionDenied: Boolean = false
)
