/**
 * ViewModel managing Home and Onboarding security diagnostics and readiness checks.
 * Emits reactive state for Device Admin, Keyguard lock, backup PIN, and DND access.
 */
package com.folio.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.folio.app.core.auth.PinStore
import com.folio.app.core.lock.DndController
import com.folio.app.core.lock.ScreenLocker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val isDeviceAdminActive: Boolean = false,
    val isDeviceSecure: Boolean = false,
    val hasCustomPin: Boolean = false,
    val hasDndAccess: Boolean = false,
    val isSystemFullyReady: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val screenLocker = ScreenLocker(application)
    private val pinStore = PinStore(application)
    private val dndController = DndController(application)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refreshStatus() {
        viewModelScope.launch {
            val adminActive = screenLocker.isDeviceAdminActive()
            val deviceSecure = screenLocker.isDeviceSecure()
            val pinConfigured = pinStore.hasPin()
            val dndGranted = dndController.hasDndAccess()
            val fullyReady = adminActive && (deviceSecure || pinConfigured)

            _uiState.value = HomeUiState(
                isDeviceAdminActive = adminActive,
                isDeviceSecure = deviceSecure,
                hasCustomPin = pinConfigured,
                hasDndAccess = dndGranted,
                isSystemFullyReady = fullyReady
            )
        }
    }
}