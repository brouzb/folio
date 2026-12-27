/**
 * Settings screen displaying grouped preferences for theme, timer, security, DND shield, and about info.
 * Includes one-tap Device Admin deactivation for smooth uninstalls, GitHub link, and live permission checks.
 */
package com.folio.app.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.app.BuildConfig
import com.folio.app.R
import com.folio.app.core.lock.DndController
import com.folio.app.core.lock.ScreenLocker
import com.folio.app.data.ThemePreference
import com.folio.app.ui.components.IosCard
import com.folio.app.ui.components.IosSlider
import com.folio.app.ui.components.IosSwitch
import com.folio.app.ui.components.LargeTitle
import com.folio.app.ui.components.StatusRow
import com.folio.app.ui.theme.IosSystemRed
import com.folio.app.ui.theme.LocalExtendedColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSetup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val extendedColors = LocalExtendedColors.current
    val dndController = remember(context) { DndController(context) }
    val screenLocker = remember(context) { ScreenLocker(context) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showDeactivateAdminDialog by remember { mutableStateOf(false) }
    var hasDndAccess by remember { mutableStateOf(dndController.hasDndAccess()) }
    var isDeviceAdminActive by remember { mutableStateOf(screenLocker.isDeviceAdminActive()) }
    var sliderValue by remember(settings.sessionDurationMinutes) {
        mutableFloatStateOf(settings.sessionDurationMinutes.toFloat())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasDndAccess = dndController.hasDndAccess()
                isDeviceAdminActive = screenLocker.isDeviceAdminActive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openDndAccessSettings() {
        try {
            context.startActivity(
                dndController.createDndAccessIntent(fromActivity = context is Activity)
            )
        } catch (_: Exception) {
            onNavigateToSetup()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LargeTitle(
            title = stringResource(R.string.settings_title),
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance Section
            item {
                SectionHeader(stringResource(R.string.settings_appearance))
                IosCard(contentPadding = 0.dp) {
                    Column {
                        ThemeOptionRow(
                            label = stringResource(R.string.theme_dark),
                            isSelected = settings.themePreference == ThemePreference.DARK,
                            showDivider = true
                        ) { viewModel.setTheme(ThemePreference.DARK) }
                        ThemeOptionRow(
                            label = stringResource(R.string.theme_light),
                            isSelected = settings.themePreference == ThemePreference.LIGHT,
                            showDivider = true
                        ) { viewModel.setTheme(ThemePreference.LIGHT) }
                        ThemeOptionRow(
                            label = stringResource(R.string.theme_system),
                            isSelected = settings.themePreference == ThemePreference.SYSTEM,
                            showDivider = false
                        ) { viewModel.setTheme(ThemePreference.SYSTEM) }
                    }
                }
            }

            // Security & Timer Section
            item {
                SectionHeader(stringResource(R.string.settings_security_timer))
                IosCard {
                    IosSlider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            viewModel.setSessionDuration(sliderValue.roundToInt())
                        },
                        valueRange = 1f..100f,
                        title = stringResource(R.string.session_timer_title),
                        valueLabel = stringResource(
                            R.string.session_timer_format,
                            sliderValue.roundToInt()
                        )
                    )
                }
            }

            // Controls Section
            item {
                IosCard(contentPadding = 0.dp) {
                    Column {
                        StatusRow(
                            title = stringResource(R.string.keep_screen_on_title),
                            subtitle = stringResource(R.string.keep_screen_on_desc),
                            showDivider = true,
                            trailingContent = {
                                IosSwitch(
                                    checked = settings.keepScreenOn,
                                    onCheckedChange = { viewModel.setKeepScreenOn(it) }
                                )
                            }
                        )
                        StatusRow(
                            title = stringResource(R.string.block_screenshots_title),
                            subtitle = stringResource(R.string.block_screenshots_desc),
                            showDivider = true,
                            trailingContent = {
                                IosSwitch(
                                    checked = settings.blockScreenshots,
                                    onCheckedChange = { viewModel.setBlockScreenshots(it) }
                                )
                            }
                        )
                        StatusRow(
                            title = stringResource(R.string.hide_notifications_title),
                            subtitle = if (hasDndAccess) {
                                stringResource(R.string.hide_notifications_desc)
                            } else {
                                stringResource(R.string.hide_notifications_needs_access)
                            },
                            showDivider = true,
                            onClick = if (!hasDndAccess) ({ openDndAccessSettings() }) else null,
                            trailingContent = {
                                IosSwitch(
                                    checked = settings.hideNotifications && hasDndAccess,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !hasDndAccess) {
                                            viewModel.setHideNotifications(true)
                                            openDndAccessSettings()
                                        } else {
                                            viewModel.setHideNotifications(enabled)
                                        }
                                    }
                                )
                            }
                        )
                        StatusRow(
                            title = stringResource(R.string.show_remaining_time_title),
                            subtitle = stringResource(R.string.show_remaining_time_desc),
                            showDivider = false,
                            trailingContent = {
                                IosSwitch(
                                    checked = settings.showRemainingTime,
                                    onCheckedChange = { viewModel.setShowRemainingTime(it) }
                                )
                            }
                        )
                    }
                }
            }

            // Setup, Backup PIN & Admin Deactivation
            item {
                SectionHeader(stringResource(R.string.settings_setup_status))
                IosCard(contentPadding = 0.dp) {
                    Column {
                        StatusRow(
                            title = stringResource(R.string.settings_setup_status),
                            subtitle = stringResource(R.string.settings_setup_status_desc),
                            showChevron = true,
                            showDivider = true,
                            onClick = onNavigateToSetup
                        )
                        StatusRow(
                            title = stringResource(R.string.backup_pin_title),
                            subtitle = if (settings.hasCustomPin) {
                                stringResource(R.string.backup_pin_configured)
                            } else {
                                stringResource(R.string.backup_pin_not_set)
                            },
                            showChevron = true,
                            showDivider = isDeviceAdminActive,
                            onClick = { showPinDialog = true }
                        )
                        if (isDeviceAdminActive) {
                            StatusRow(
                                title = stringResource(R.string.deactivate_admin_title),
                                subtitle = stringResource(R.string.deactivate_admin_desc),
                                showChevron = true,
                                showDivider = false,
                                onClick = { showDeactivateAdminDialog = true }
                            )
                        }
                    }
                }
            }

            // About
            item {
                val githubUrl = stringResource(R.string.about_github_url)
                SectionHeader(stringResource(R.string.settings_about))
                IosCard(contentPadding = 0.dp) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.titleMedium,
                                color = extendedColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.about_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textSecondary
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = extendedColors.separator
                        )
                        StatusRow(
                            title = stringResource(R.string.about_github_title),
                            subtitle = stringResource(R.string.about_github_url_display),
                            showChevron = true,
                            showDivider = false,
                            onClick = {
                                try {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(githubUrl)
                                    ).apply {
                                        if (context !is Activity) {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, githubUrl, Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            hasExistingPin = settings.hasCustomPin,
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                viewModel.savePin(pin) { saved ->
                    if (saved) {
                        Toast.makeText(context, R.string.pin_saved_success, Toast.LENGTH_SHORT).show()
                    }
                }
                showPinDialog = false
            },
            onClear = {
                viewModel.clearPin()
                showPinDialog = false
            }
        )
    }

    if (showDeactivateAdminDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateAdminDialog = false },
            title = { Text(text = stringResource(R.string.deactivate_admin_dialog_title)) },
            text = { Text(text = stringResource(R.string.deactivate_admin_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val removed = screenLocker.deactivateDeviceAdmin()
                        showDeactivateAdminDialog = false
                        if (removed) {
                            isDeviceAdminActive = false
                            Toast.makeText(
                                context,
                                R.string.deactivate_admin_done,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.deactivate_admin_confirm),
                        color = IosSystemRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateAdminDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}