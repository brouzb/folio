/**
 * Corner shape definitions for Folio modeled after iOS squircle-style radii.
 * Inset cards use 14dp corners while controls and indicators use full pill rounding.
 */
package com.folio.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val IosCardShape = RoundedCornerShape(14.dp)
val IosCardLargeShape = RoundedCornerShape(16.dp)
val IosPillShape = RoundedCornerShape(24.dp)
val IosButtonShape = RoundedCornerShape(12.dp)
val IosBadgeShape = RoundedCornerShape(8.dp)

val AppShapes = Shapes(
    small = IosBadgeShape,
    medium = IosButtonShape,
    large = IosCardShape,
    extraLarge = IosCardLargeShape
)
