/**
 * Authenticates the device owner using BiometricPrompt or Keyguard device credentials.
 * Handles API 24-35 compat, race-free grace period signaling, and fallback to in-app PIN.
 */
package com.folio.app.core.auth

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.folio.app.R

class OwnerAuthenticator(
    private val activity: FragmentActivity,
    private val onGracePeriodRequested: (Boolean) -> Unit
) {
    private val keyguardManager =
        activity.applicationContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    private val pinStore = PinStore(activity.applicationContext)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isAuthenticating = false
    private var pendingOnSuccess: (() -> Unit)? = null
    private var pendingOnFailure: (() -> Unit)? = null
    private var pendingOnPinFallback: (() -> Unit)? = null
    private var pendingGraceRelease: Runnable? = null

    private val credentialLauncher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            isAuthenticating = false
            val onSuccess = pendingOnSuccess
            val onFailure = pendingOnFailure
            clearPendingCallbacks()

            if (result.resultCode == Activity.RESULT_OK) {
                cancelPendingGraceRelease()
                onSuccess?.invoke()
                onGracePeriodRequested(false)
            } else {
                releaseGracePeriodSafely()
                onFailure?.invoke()
            }
        }

    fun authenticate(
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
        onPinFallback: () -> Unit
    ) {
        if (isAuthenticating) return

        val isDeviceSecure = keyguardManager?.isDeviceSecure == true
        if (!isDeviceSecure) {
            // In-app PIN dialog runs inside this Activity; no grace period needed.
            if (pinStore.hasPin()) {
                onPinFallback()
            } else {
                onSuccess()
            }
            return
        }

        isAuthenticating = true
        pendingOnSuccess = onSuccess
        pendingOnFailure = onFailure
        pendingOnPinFallback = onPinFallback
        cancelPendingGraceRelease()
        onGracePeriodRequested(true)

        val biometricManager = BiometricManager.from(activity)
        val canUseBiometricPrompt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }

        if (!canUseBiometricPrompt) {
            launchDeviceCredentialFallback()
            return
        }

        launchBiometricPrompt()
    }

    private fun launchBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                isAuthenticating = false
                val onSuccess = pendingOnSuccess
                clearPendingCallbacks()
                cancelPendingGraceRelease()
                onSuccess?.invoke()
                onGracePeriodRequested(false)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                val shouldTryCredentialFallback =
                    errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS ||
                        errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT ||
                        errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE ||
                        errorCode == BiometricPrompt.ERROR_LOCKOUT ||
                        errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT

                if (shouldTryCredentialFallback) {
                    launchDeviceCredentialFallback()
                    return
                }

                isAuthenticating = false
                val onFailure = pendingOnFailure
                val onPinFallback = pendingOnPinFallback
                clearPendingCallbacks()
                releaseGracePeriodSafely()

                val isUserCancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED

                if (!isUserCancelled && pinStore.hasPin()) {
                    onPinFallback?.invoke()
                } else {
                    onFailure?.invoke()
                }
            }
        }

        try {
            val biometricPrompt = BiometricPrompt(activity, executor, callback)
            val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.auth_prompt_title))
                .setSubtitle(activity.getString(R.string.auth_prompt_subtitle))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                promptInfoBuilder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                promptInfoBuilder.setDeviceCredentialAllowed(true)
            }

            biometricPrompt.authenticate(promptInfoBuilder.build())
        } catch (_: Exception) {
            launchDeviceCredentialFallback()
        }
    }

    @Suppress("DEPRECATION")
    private fun launchDeviceCredentialFallback() {
        val intent = keyguardManager?.createConfirmDeviceCredentialIntent(
            activity.getString(R.string.auth_prompt_title),
            activity.getString(R.string.auth_prompt_subtitle)
        )
        if (intent != null) {
            try {
                credentialLauncher.launch(intent)
                return
            } catch (_: Exception) {
                // Fall through to failure / backup PIN handling
            }
        }

        isAuthenticating = false
        val onFailure = pendingOnFailure
        val onPinFallback = pendingOnPinFallback
        clearPendingCallbacks()
        releaseGracePeriodSafely()

        if (pinStore.hasPin()) {
            onPinFallback?.invoke()
        } else {
            onFailure?.invoke()
        }
    }

    /**
     * Defers grace period release briefly so normal Activity restart (onStart/onResume)
     * completes after credential cancellation, while still locking if the guest escaped.
     */
    private fun releaseGracePeriodSafely() {
        cancelPendingGraceRelease()
        val runnable = Runnable {
            pendingGraceRelease = null
            onGracePeriodRequested(false)
        }
        pendingGraceRelease = runnable
        mainHandler.postDelayed(runnable, GRACE_RELEASE_DELAY_MS)
    }

    private fun cancelPendingGraceRelease() {
        pendingGraceRelease?.let { mainHandler.removeCallbacks(it) }
        pendingGraceRelease = null
    }

    private fun clearPendingCallbacks() {
        pendingOnSuccess = null
        pendingOnFailure = null
        pendingOnPinFallback = null
    }

    fun cleanup() {
        cancelPendingGraceRelease()
        clearPendingCallbacks()
        isAuthenticating = false
    }

    companion object {
        const val REQUEST_CODE_CREDENTIAL = 9001
        private const val GRACE_RELEASE_DELAY_MS = 350L
    }
}