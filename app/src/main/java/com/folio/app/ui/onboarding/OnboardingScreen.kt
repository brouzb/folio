/**
 * Onboarding and security setup guide screen.
 * Walks the owner through Device Admin, screen pinning, screen lock, and DND notification hiding.
 */
package com.folio.app.ui.onboarding

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.app.R
import com.folio.app.core.lock.DndController
import com.folio.app.core.lock.PinningController
import com.folio.app.core.lock.ScreenLocker
import com.folio.app.ui.components.IosCard
import com.folio.app.ui.components.LargeTitle
import com.folio.app.ui.home.HomeViewModel
import com.folio.app.ui.theme.IosSystemGreen
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun OnboardingScreen(
    viewModel: HomeViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val extendedColors = LocalExtendedColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val screenLocker = remember(context) { ScreenLocker(context) }
    val pinningController = remember { PinningController() }
    val dndController = remember(context) { DndController(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LargeTitle(
            title = stringResource(R.string.onboarding_title),
            subtitle = stringResource(R.string.onboarding_subtitle),
            trailingAction = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_back),
                        tint = extendedColors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isSystemFullyReady) {
                item {
                    IosCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = IosSystemGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.onboarding_all_ready),
                                style = MaterialTheme.typography.titleMedium,
                                color = extendedColors.textPrimary
                            )
                        }
                    }
                }
            }

            // Step 1: Device Admin
            item {
                SetupStepCard(
                    title = stringResource(R.string.onboarding_step1_title),
                    description = stringResource(R.string.onboarding_step1_desc),
                    isCompleted = uiState.isDeviceAdminActive,
                    actionButtonText = stringResource(R.string.onboarding_step1_btn),
                    onActionClick = {
                        val intent = screenLocker.createAddDeviceAdminIntent(
                            fromActivity = context is Activity
                        )
                        launchSettingsSafely(context, intent, fallbackToGeneralSettings = false)
                    }
                )
            }

            // Step 2: Screen Pinning
            item {
                SetupStepCard(
                    title = stringResource(R.string.onboarding_step2_title),
                    description = stringResource(R.string.onboarding_step2_desc),
                    isCompleted = false,
                    actionButtonText = stringResource(R.string.onboarding_step2_btn),
                    onActionClick = {
                        val intent = pinningController.createSecuritySettingsIntent().apply {
                            if (context is Activity) {
                                flags = flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
                            }
                        }
                        launchSettingsSafely(context, intent, fallbackToGeneralSettings = true)
                    },
                    extraContent = {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.onboarding_step2_instructions),
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.onboarding_step2_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary
                        )
                    }
                )
            }

            // Step 3: Screen Lock
            item {
                val isSecure = uiState.isDeviceSecure || uiState.hasCustomPin
                SetupStepCard(
                    title = stringResource(R.string.onboarding_step3_title),
                    description = stringResource(R.string.onboarding_step3_desc),
                    isCompleted = isSecure,
                    actionButtonText = if (!isSecure) {
                        stringResource(R.string.onboarding_step3_btn)
                    } else {
                        null
                    },
                    onActionClick = {
                        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                            if (context !is Activity) {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        launchSettingsSafely(context, intent, fallbackToGeneralSettings = true)
                    }
                )
            }

            // Step 4: Hide Notifications (Do Not Disturb)
            item {
                SetupStepCard(
                    title = stringResource(R.string.onboarding_step4_title),
                    description = stringResource(R.string.onboarding_step4_desc),
                    isCompleted = uiState.hasDndAccess,
                    actionButtonText = stringResource(R.string.onboarding_step4_btn),
                    onActionClick = {
                        val intent = dndController.createDndAccessIntent(
                            fromActivity = context is Activity
                        )
                        launchSettingsSafely(context, intent, fallbackToGeneralSettings = true)
                    }
                )
            }

            // How It Works
            item {
                SetupStepCard(
                    title = stringResource(R.string.how_it_works_title),
                    description = stringResource(R.string.step_1_desc) + "\n\n" +
                        stringResource(R.string.step_2_desc) + "\n\n" +
                        stringResource(R.string.step_3_desc),
                    isCompleted = true
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun launchSettingsSafely(
    context: Context,
    intent: Intent,
    fallbackToGeneralSettings: Boolean
) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        if (fallbackToGeneralSettings) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallback)
                return
            } catch (_: Exception) {
                // Fall through to toast
            }
        }
        Toast.makeText(context, R.string.settings_open_failed, Toast.LENGTH_SHORT).show()
    }
}