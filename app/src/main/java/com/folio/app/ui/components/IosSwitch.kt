/**
 * iOS-styled animated toggle switch component with 48dp accessible touch target.
 * Adapts inactive track colors to light and dark themes and exposes Switch semantics.
 */
package com.folio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.folio.app.ui.theme.IosSystemGreen

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = IosSystemGreen
) {
    val trackWidth = 50.dp
    val trackHeight = 30.dp
    val thumbSize = 26.dp
    val thumbPadding = 2.dp
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val inactiveTrackColor = if (isDark) Color(0xFF39393D) else Color(0xFFE9E9EA)
    val disabledTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFD1D1D6)

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> disabledTrackColor
            checked -> activeColor
            else -> inactiveTrackColor
        },
        label = "switchTrackColor"
    )

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (trackWidth - thumbSize - thumbPadding * 2) else 0.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "switchThumbOffset"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 50.dp, minHeight = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(RoundedCornerShape(15.dp))
                .background(trackColor)
                .padding(thumbPadding),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .shadow(elevation = 2.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}