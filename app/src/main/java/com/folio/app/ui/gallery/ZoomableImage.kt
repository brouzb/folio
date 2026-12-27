/**
 * Interactive zero-copy image viewer streaming directly from content:// URIs via Coil.
 * Downsamples on-the-fly in memory with RGB_565, supports pinch/double-tap zoom, and handles corrupt images safely.
 */
package com.folio.app.ui.gallery

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.folio.app.R
import com.folio.app.ui.theme.LocalExtendedColors
import kotlin.math.abs

@Composable
fun ZoomableImage(
    uri: Uri,
    isCurrentPage: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val context = LocalContext.current
    val extendedColors = LocalExtendedColors.current
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }
    var loadFailed by remember(uri) { mutableStateOf(false) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    val maxDecodePx = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null && (am.isLowRamDevice || am.memoryClass <= 128)) 1440 else 2048
    }

    val imageRequest = remember(uri, maxDecodePx) {
        ImageRequest.Builder(context)
            .data(uri)
            .size(maxDecodePx, maxDecodePx)
            .scale(Scale.FIT)
            .precision(Precision.INEXACT)
            .diskCachePolicy(CachePolicy.DISABLED)
            .networkCachePolicy(CachePolicy.DISABLED)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uri) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tapOffset ->
                        if (loadFailed) return@detectTapGestures
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            val targetScale = 2.5f
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            val maxX = (size.width * (targetScale - 1f)) / 2f
                            val maxY = (size.height * (targetScale - 1f)) / 2f
                            val targetX = ((centerX - tapOffset.x) * (targetScale - 1f))
                                .coerceIn(-maxX, maxX)
                            val targetY = ((centerY - tapOffset.y) * (targetScale - 1f))
                                .coerceIn(-maxY, maxY)
                            scale = targetScale
                            offset = Offset(targetX, targetY)
                        }
                    }
                )
            }
            .pointerInput(uri) {
                awaitEachGesture {
                    var zoomAccum = 1f
                    var panAccum = Offset.Zero
                    var pastTouchSlop = false
                    val touchSlop = viewConfiguration.touchSlop

                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (!canceled && !loadFailed) {
                            val pressedCount = event.changes.count { it.pressed }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()

                            if (!pastTouchSlop) {
                                zoomAccum *= zoomChange
                                panAccum += panChange
                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                val zoomMotion = abs(1f - zoomAccum) * centroidSize
                                val panMotion = panAccum.getDistance()

                                if (pressedCount > 1 ||
                                    zoomMotion > touchSlop ||
                                    (scale > 1.01f && panMotion > touchSlop)
                                ) {
                                    pastTouchSlop = true
                                }
                            }

                            if (pastTouchSlop && (pressedCount > 1 || scale > 1.01f)) {
                                val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                                val maxX = (size.width * (newScale - 1f)) / 2f
                                val maxY = (size.height * (newScale - 1f)) / 2f

                                val atHorizontalEdge = pressedCount == 1 &&
                                    newScale == scale &&
                                    abs(panChange.x) > abs(panChange.y) &&
                                    ((offset.x >= maxX - 1f && panChange.x > 0f) ||
                                        (offset.x <= -maxX + 1f && panChange.x < 0f))

                                if (!atHorizontalEdge) {
                                    val newX = (offset.x + panChange.x).coerceIn(-maxX, maxX)
                                    val newY = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                    scale = newScale
                                    offset = if (newScale <= 1.01f) {
                                        scale = 1f
                                        Offset.Zero
                                    } else {
                                        Offset(newX, newY)
                                    }
                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) {
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        }
                    } while (!canceled && event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (loadFailed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BrokenImage,
                    contentDescription = null,
                    tint = extendedColors.textSecondary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.photo_load_failed),
                    color = extendedColors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onError = { loadFailed = true },
                onSuccess = { loadFailed = false },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
    }
}