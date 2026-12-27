/**
 * Repository managing persistent application preferences using Jetpack DataStore.
 * Uses applicationContext safely and exposes a reactive state flow of user settings.
 */
package com.folio.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_settings")

class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext

    private object PreferencesKeys {
        val THEME = stringPreferencesKey("theme_preference")
        val DURATION_MINUTES = intPreferencesKey("session_duration_minutes")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val HIDE_NOTIFICATIONS = booleanPreferencesKey("hide_notifications")
        val SHOW_REMAINING_TIME = booleanPreferencesKey("show_remaining_time")
        val HAS_CUSTOM_PIN = booleanPreferencesKey("has_custom_pin")
    }

    val settingsFlow: Flow<AppSettings> = appContext.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val themeStr = preferences[PreferencesKeys.THEME] ?: ThemePreference.DARK.name
            val theme = try {
                ThemePreference.valueOf(themeStr)
            } catch (_: Exception) {
                ThemePreference.DARK
            }
            val duration = (preferences[PreferencesKeys.DURATION_MINUTES] ?: 10).coerceIn(1, 100)
            AppSettings(
                themePreference = theme,
                sessionDurationMinutes = duration,
                keepScreenOn = preferences[PreferencesKeys.KEEP_SCREEN_ON] ?: true,
                blockScreenshots = preferences[PreferencesKeys.BLOCK_SCREENSHOTS] ?: true,
                hideNotifications = preferences[PreferencesKeys.HIDE_NOTIFICATIONS] ?: true,
                showRemainingTime = preferences[PreferencesKeys.SHOW_REMAINING_TIME] ?: true,
                hasCustomPin = preferences[PreferencesKeys.HAS_CUSTOM_PIN] ?: false
            )
        }

    suspend fun setThemePreference(theme: ThemePreference) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME] = theme.name
        }
    }

    suspend fun setSessionDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 100)
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DURATION_MINUTES] = clamped
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setBlockScreenshots(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLOCK_SCREENSHOTS] = enabled
        }
    }

    suspend fun setHideNotifications(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HIDE_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setShowRemainingTime(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SHOW_REMAINING_TIME] = enabled
        }
    }

    suspend fun setHasCustomPin(hasPin: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_CUSTOM_PIN] = hasPin
        }
    }
}