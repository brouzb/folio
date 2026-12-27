/**
 * Primary locked gallery viewer composable.
 * Streams unlimited shared photo URIs lazily with HorizontalPager (constant memory footprint).
 */
package com.folio.app.ui.gallery

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.folio.app.R
import com.folio.app.core.session.SessionTimer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun GalleryScreen(
    images: List<Uri>,
    isDarkTheme: Boolean,
    isAdminActive: Boolean,
    showRemainingTime: Boolean,
    remainingSecondsFlow: StateFlow<Long>,
    onExitClick: () -> Unit,
    showPinFallback: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onDismissPinFallback: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.background

    if (images.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.no_photos_received),
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { images.size })
    var isOverlayVisible by remember { mutableStateOf(true) }

    // Auto-hide overlay after 2.5 seconds unless the PIN dialog is open
    LaunchedEffect(isOverlayVisible, pagerState.currentPage, showPinFallback) {
        if (isOverlayVisible && !showPinFallback) {
            delay(2500L)
            isOverlayVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { index -> "${index}_${images[index]}" },
            modifier = Modifier.fillMaxSize()
        ) { page ->
            ZoomableImage(
                uri = images[page],
                isCurrentPage = pagerState.currentPage == page,
                onTap = { isOverlayVisible = !isOverlayVisible }
            )
        }

        val pageText = stringResource(
            R.string.page_indicator_format,
            pagerState.currentPage + 1,
            images.size
        )

        GalleryOverlayHost(
            isVisible = isOverlayVisible,
            isDarkTheme = isDarkTheme,
            pageText = pageText,
            showRemainingTime = showRemainingTime,
            remainingSecondsFlow = remainingSecondsFlow,
            isAdminActive = isAdminActive,
            onExitClick = onExitClick
        )

        if (showPinFallback) {
            PinVerifyDialog(
                onVerify = onVerifyPin,
                onDismiss = onDismissPinFallback
            )
        }
    }
}

@Composable
private fun GalleryOverlayHost(
    isVisible: Boolean,
    isDarkTheme: Boolean,
    pageText: String,
    showRemainingTime: Boolean,
    remainingSecondsFlow: StateFlow<Long>,
    isAdminActive: Boolean,
    onExitClick: () -> Unit
) {
    val remainingSeconds by remainingSecondsFlow.collectAsStateWithLifecycle()
    val timeText = if (showRemainingTime && remainingSeconds > 0L) {
        SessionTimer.formatRemainingTime(remainingSeconds)
    } else {
        null
    }

    GalleryOverlay(
        isVisible = isVisible,
        isDarkTheme = isDarkTheme,
        pageText = pageText,
        remainingTimeText = timeText,
        isAdminActive = isAdminActive,
        onExitClick = onExitClick
    )
}

@Composable
private fun PinVerifyDialog(
    onVerify: suspend (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSecondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSecondsLeft) {
        if (lockoutSecondsLeft > 0) {
            delay(1000L)
            lockoutSecondsLeft -= 1
        }
    }

    fun submitPin() {
        if (isVerifying || lockoutSecondsLeft > 0 || enteredPin.length < 4) return
        val candidate = enteredPin
        isVerifying = true
        scope.launch {
            val valid = onVerify(candidate)
            isVerifying = false
            if (!valid) {
                enteredPin = ""
                isError = true
                failedAttempts += 1
                if (failedAttempts >= MAX_PIN_ATTEMPTS) {
                    failedAttempts = 0
                    lockoutSecondsLeft = LOCKOUT_SECONDS
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.enter_pin_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.enter_pin_prompt),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { value ->
                        isError = false
                        if (value.length <= 6 && value.all { c -> c.isDigit() }) {
                            enteredPin = value
                        }
                    },
                    enabled = !isVerifying && lockoutSecondsLeft == 0,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitPin() }),
                    isError = isError || lockoutSecondsLeft > 0,
                    singleLine = true,
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (lockoutSecondsLeft > 0) {
                    Text(
                        text = stringResource(R.string.pin_locked_out, lockoutSecondsLeft),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else if (isError) {
                    Text(
                        text = stringResource(R.string.pin_incorrect),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isVerifying && lockoutSecondsLeft == 0 && enteredPin.length >= 4,
                onClick = { submitPin() }
            ) {
                Text(stringResource(R.string.dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

private const val MAX_PIN_ATTEMPTS = 5
private const val LOCKOUT_SECONDS = 30