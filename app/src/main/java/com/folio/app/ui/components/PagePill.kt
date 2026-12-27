/**
 * Translucent pill overlay displaying current photo position and optional countdown.
 * Adapts cleanly to both dark and light viewer themes with subtle edge contrast.
 */
package com.folio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.ui.theme.IosPillShape
import com.folio.app.ui.theme.IosSystemOrange
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun PagePill(
    pageText: String,
    modifier: Modifier = Modifier,
    remainingTimeText: String? = null,
    isDarkTheme: Boolean = true
) {
    val extendedColors = LocalExtendedColors.current
    val backgroundColor = extendedColors.pillBackground
    val borderColor = if (isDarkTheme) Color(0x26FFFFFF) else Color(0x1F000000)
    val primaryTextColor = if (isDarkTheme) Color.White else extendedColors.textPrimary
    val dotColor = if (isDarkTheme) Color(0x99FFFFFF) else extendedColors.textSecondary
    val timerColor = if (isDarkTheme) IosSystemOrange else Color(0xFFC26400)

    Row(
        modifier = modifier
            .clip(IosPillShape)
            .background(backgroundColor)
            .border(0.5.dp, borderColor, IosPillShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = pageText,
            color = primaryTextColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )

        if (remainingTimeText != null) {
            Text(
                text = "•",
                color = dotColor,
                fontSize = 12.sp
            )
            Text(
                text = remainingTimeText,
                color = timerColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}