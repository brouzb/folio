/**
 * Grouped inset card container mimicking iOS settings and widget cards.
 * Provides consistent rounded corners, background coloring, and optional border strokes.
 */
package com.folio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.folio.app.ui.theme.IosCardShape
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun IosCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalExtendedColors.current.cardBackground,
    shape: Shape = IosCardShape,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .padding(contentPadding),
        content = content
    )
}
