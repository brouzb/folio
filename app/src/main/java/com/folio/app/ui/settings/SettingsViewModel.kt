/**
 * ViewModel managing user preferences state and persistence for Folio.
 * Syncs backup PIN state directly with PinStore and runs PBKDF2 hashing off the main thread.
 */
package com.folio.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.folio.app.core.auth.PinStore
import com.folio.app.data.AppSettings
import com.folio.app.data.SettingsRepository
import com.folio.app.data.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    private val pinStore = PinStore(application)
    private val hasPinFlow = MutableStateFlow(pinStore.hasPin())

    val settings: StateFlow<AppSettings> = combine(
        repository.settingsFlow,
        hasPinFlow
    ) { storedSettings, hasPin ->
        storedSettings.copy(hasCustomPin = hasPin)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings(hasCustomPin = hasPinFlow.value)
    )

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    fun setSessionDuration(minutes: Int) {
        viewModelScope.launch {
            repository.setSessionDurationMinutes(minutes)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            repository.setKeepScreenOn(enabled)
        }
    }

    fun setBlockScreenshots(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBlockScreenshots(enabled)
        }
    }

    fun setHideNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHideNotifications(enabled)
        }
    }

    fun setShowRemainingTime(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowRemainingTime(enabled)
        }
    }

    fun savePin(pin: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.Default) {
                pinStore.savePin(pin)
            }
            if (success) {
                hasPinFlow.value = true
                repository.setHasCustomPin(true)
            }
            onComplete(success)
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            pinStore.clearPin()
            hasPinFlow.value = false
            repository.setHasCustomPin(false)
        }
    }
}