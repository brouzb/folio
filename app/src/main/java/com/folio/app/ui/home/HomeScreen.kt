/**
 * Home landing screen featuring permissionless Photo Picker launch, security diagnostics, and guide.
 * Refreshes readiness state on resume and adheres to iOS inset grouped list styling.
 */
package com.folio.app.ui.home

import android.content.ContentResolver
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.app.GalleryActivity
import com.folio.app.R
import com.folio.app.core.session.SessionManager
import com.folio.app.core.storage.ImageImporter
import com.folio.app.ui.components.IosCard
import com.folio.app.ui.components.LargeTitle
import com.folio.app.ui.components.StatusRow
import com.folio.app.ui.theme.IosCardShape
import com.folio.app.ui.theme.IosSystemGreen
import com.folio.app.ui.theme.IosSystemOrange
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val extendedColors = LocalExtendedColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { pickedUris ->
        val validUris = pickedUris.filter {
            it.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)
        }
        if (validUris.isEmpty()) return@rememberLauncherForActivityResult

        SessionManager.setSessionUris(validUris)
        val galleryIntent = Intent(context, GalleryActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            clipData = ImageImporter.buildShareClipData(validUris)
        }
        try {
            context.startActivity(galleryIntent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(context, GalleryActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {
                SessionManager.clearSession(context)
                Toast.makeText(context, R.string.no_photos_received, Toast.LENGTH_SHORT).show()
            }
        }
    }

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
            title = stringResource(R.string.app_display_name),
            subtitle = stringResource(R.string.home_subtitle),
            trailingAction = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = extendedColors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.isSystemFullyReady) {
                item {
                    IosCard(
                        modifier = Modifier.clickable(onClick = onNavigateToOnboarding),
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = IosSystemOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.home_setup_incomplete_banner),
                                style = MaterialTheme.typography.bodyMedium,
                                color = extendedColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = extendedColors.textTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Primary Action: Permissionless Android Photo Picker
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            try {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    R.string.no_photos_received,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = IosCardShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extendedColors.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.select_photos_btn),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.select_photos_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Security Status Card
            item {
                Text(
                    text = stringResource(R.string.system_security_status),
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.textSecondary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
                )
                IosCard(contentPadding = 0.dp) {
                    Column {
                        StatusRow(
                            title = stringResource(R.string.device_admin_title),
                            subtitle = if (uiState.isDeviceAdminActive) {
                                stringResource(R.string.status_active)
                            } else {
                                stringResource(R.string.status_inactive)
                            },
                            icon = Icons.Rounded.AdminPanelSettings,
                            iconTint = if (uiState.isDeviceAdminActive) IosSystemGreen else IosSystemOrange,
                            isCompleted = uiState.isDeviceAdminActive,
                            showChevron = !uiState.isDeviceAdminActive,
                            showDivider = true,
                            onClick = onNavigateToOnboarding
                        )
                        StatusRow(
                            title = stringResource(R.string.screen_pinning_title),
                            subtitle = stringResource(R.string.screen_pinning_tap_to_configure),
                            icon = Icons.Rounded.Pin,
                            iconTint = extendedColors.accent,
                            isCompleted = false,
                            showChevron = true,
                            showDivider = true,
                            onClick = onNavigateToOnboarding
                        )
                        StatusRow(
                            title = stringResource(R.string.screen_lock_title),
                            subtitle = if (uiState.isDeviceSecure) {
                                stringResource(R.string.status_active)
                            } else if (uiState.hasCustomPin) {
                                stringResource(R.string.backup_pin_configured)
                            } else {
                                stringResource(R.string.status_inactive)
                            },
                            icon = Icons.Rounded.Lock,
                            iconTint = if (uiState.isDeviceSecure || uiState.hasCustomPin) {
                                IosSystemGreen
                            } else {
                                IosSystemOrange
                            },
                            isCompleted = uiState.isDeviceSecure || uiState.hasCustomPin,
                            showChevron = !(uiState.isDeviceSecure || uiState.hasCustomPin),
                            showDivider = false,
                            onClick = onNavigateToOnboarding
                        )
                    }
                }
            }

            // How It Works Card
            item {
                Text(
                    text = stringResource(R.string.how_it_works_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = extendedColors.textSecondary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
                )
                IosCard(contentPadding = 0.dp) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        HowToStepItem(
                            title = stringResource(R.string.step_1_title),
                            desc = stringResource(R.string.step_1_desc),
                            showDivider = true
                        )
                        HowToStepItem(
                            title = stringResource(R.string.step_2_title),
                            desc = stringResource(R.string.step_2_desc),
                            showDivider = true
                        )
                        HowToStepItem(
                            title = stringResource(R.string.step_3_title),
                            desc = stringResource(R.string.step_3_desc),
                            showDivider = false
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HowToStepItem(
    title: String,
    desc: String,
    showDivider: Boolean
) {
    val extendedColors = LocalExtendedColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = extendedColors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                thickness = 0.5.dp,
                color = extendedColors.separator
            )
        }
    }
}