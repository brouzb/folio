/**
 * Viewer host activity managing the full-screen window, session guard, DND shield, and timer.
 * Reads shared content:// URIs directly with zero disk copies while enforcing strict lockdown.
 */
package com.folio.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.folio.app.core.auth.OwnerAuthenticator
import com.folio.app.core.auth.PinStore
import com.folio.app.core.lock.ScreenLocker
import com.folio.app.core.session.SessionGuard
import com.folio.app.core.session.SessionManager
import com.folio.app.core.session.SessionTimer
import com.folio.app.core.storage.ImageImporter
import com.folio.app.data.AppSettings
import com.folio.app.data.SettingsRepository
import com.folio.app.data.ThemePreference
import com.folio.app.ui.gallery.GalleryScreen
import com.folio.app.ui.theme.FolioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryActivity : FragmentActivity() {

    private lateinit var sessionGuard: SessionGuard
    private lateinit var sessionTimer: SessionTimer
    private lateinit var sessionManager: SessionManager
    private lateinit var authenticator: OwnerAuthenticator
    private lateinit var screenLocker: ScreenLocker
    private lateinit var pinStore: PinStore

    private var imagesState by mutableStateOf<List<Uri>>(emptyList())
    private var settingsState by mutableStateOf(AppSettings())
    private var isAdminActiveState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Fail-closed: block screenshots & recents before the first frame renders
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        makeImmersive()

        screenLocker = ScreenLocker(this)
        pinStore = PinStore(this)
        sessionManager = SessionManager(this)
        sessionGuard = SessionGuard(this, screenLocker = screenLocker)
        sessionTimer = SessionTimer(lifecycleScope)
        authenticator = OwnerAuthenticator(this) { inGrace ->
            sessionGuard.setGracePeriod(inGrace)
        }

        // Prevent guest from exiting via system Back button/gesture
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally blocked during guest session
            }
        })

        val initialUris = resolveSessionUris(intent)
        if (initialUris.isEmpty()) {
            finishAndRemoveTask()
            return
        }

        imagesState = initialUris
        isAdminActiveState = screenLocker.isDeviceAdminActive()
        sessionGuard.startSession()
        loadSettingsAndStartTimer()

        setContent {
            val isDark = when (settingsState.themePreference) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            FolioTheme(isDarkTheme = isDark) {
                var showPinFallback by remember { mutableStateOf(false) }

                GalleryScreen(
                    images = imagesState,
                    isDarkTheme = isDark,
                    isAdminActive = isAdminActiveState,
                    showRemainingTime = settingsState.showRemainingTime,
                    remainingSecondsFlow = sessionTimer.remainingSeconds,
                    onExitClick = {
                        authenticator.authenticate(
                            onSuccess = { sessionGuard.performSafeOwnerExit() },
                            onFailure = { /* Guest cancelled or failed; stay locked */ },
                            onPinFallback = { showPinFallback = true }
                        )
                    },
                    showPinFallback = showPinFallback,
                    onVerifyPin = { entered ->
                        val valid = withContext(Dispatchers.Default) {
                            pinStore.verifyPin(entered)
                        }
                        if (valid) {
                            showPinFallback = false
                            sessionGuard.performSafeOwnerExit()
                        }
                        valid
                    },
                    onDismissPinFallback = {
                        showPinFallback = false
                        sessionGuard.setGracePeriod(false)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val refreshedUris = resolveSessionUris(intent)
        if (refreshedUris.isEmpty()) {
            sessionGuard.performSafeOwnerExit()
            return
        }
        imagesState = refreshedUris
        isAdminActiveState = screenLocker.isDeviceAdminActive()
        loadSettingsAndStartTimer()
    }

    private fun resolveSessionUris(sourceIntent: Intent?): List<Uri> {
        val fromMemory = sessionManager.getSessionUris()
        if (fromMemory.isNotEmpty()) return fromMemory
        val fromIntent = sourceIntent?.let { ImageImporter.extractUrisFromIntent(it) }.orEmpty()
        if (fromIntent.isNotEmpty()) {
            sessionManager.setSessionUris(fromIntent)
        }
        return fromIntent
    }

    private fun loadSettingsAndStartTimer() {
        lifecycleScope.launch {
            val settings = SettingsRepository(this@GalleryActivity).settingsFlow.first()
            settingsState = settings
            applyWindowSettings(settings)
            sessionGuard.applyNotificationShield(settings.hideNotifications)
            sessionTimer.start(
                durationMinutes = settings.sessionDurationMinutes,
                onTick = { sessionGuard.checkPinningIntegrity() },
                onExpire = { sessionGuard.handleTimerExpired() }
            )
        }
    }

    private fun makeImmersive() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun applyWindowSettings(settings: AppSettings) {
        if (settings.blockScreenshots) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onStart() {
        super.onStart()
        if (::sessionGuard.isInitialized) {
            sessionGuard.handleActivityStart()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::screenLocker.isInitialized) {
            isAdminActiveState = screenLocker.isDeviceAdminActive()
        }
        if (::sessionGuard.isInitialized) {
            sessionGuard.handleActivityResume()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            makeImmersive()
        }
        if (::sessionGuard.isInitialized) {
            sessionGuard.handleWindowFocusChanged(hasFocus)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (::sessionGuard.isInitialized) {
            sessionGuard.handleUserLeaveHint()
        }
    }

    override fun onStop() {
        super.onStop()
        if (::sessionGuard.isInitialized) {
            sessionGuard.handleActivityStop()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::sessionTimer.isInitialized) {
            sessionTimer.stop()
        }
        if (::authenticator.isInitialized) {
            authenticator.cleanup()
        }
        if (::sessionGuard.isInitialized) {
            sessionGuard.cleanupOnDestroy()
        }
    }
}