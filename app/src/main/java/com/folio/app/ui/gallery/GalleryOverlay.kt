/**
 * Floating HUD overlay for the gallery viewer.
 * Hosts the accessible owner exit button, page indicator pill, and non-blocking admin warning.
 */
package com.folio.app.ui.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.ui.components.PagePill
import com.folio.app.ui.theme.IosCardShape
import com.folio.app.ui.theme.IosPillShape
import com.folio.app.ui.theme.IosSystemOrange
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun GalleryOverlay(
    isVisible: Boolean,
    isDarkTheme: Boolean,
    pageText: String,
    remainingTimeText: String?,
    isAdminActive: Boolean,
    onExitClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val pillBg = extendedColors.pillBackground
    val pillBorder = if (isDarkTheme) Color(0x26FFFFFF) else Color(0x1F000000)
    val iconTint = if (isDarkTheme) Color.White else extendedColors.textPrimary
    val warningBg = if (isDarkTheme) Color(0xCC1C1C1E) else Color(0xE6FFFFFF)
    val warningText = if (isDarkTheme) IosSystemOrange else Color(0xFFB45309)

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // Top Bar: Accessible 48dp Exit button (leading) & Page pill (trailing)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExitClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(IosPillShape)
                            .background(pillBg)
                            .border(0.5.dp, pillBorder, IosPillShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.exit_guest_mode),
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                PagePill(
                    pageText = pageText,
                    remainingTimeText = remainingTimeText,
                    isDarkTheme = isDarkTheme
                )
            }

            // Non-blocking warning banner if Device Admin is inactive
            if (!isAdminActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 16.dp)
                        .clip(IosCardShape)
                        .background(warningBg)
                        .border(0.5.dp, pillBorder, IosCardShape)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.admin_warning_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = warningText
                    )
                }
            }
        }
    }
}