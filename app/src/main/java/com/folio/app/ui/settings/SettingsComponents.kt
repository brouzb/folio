/**
 * Reusable helper rows and section headers for Folio's Settings screen.
 * Keeps individual screen files lightweight and strictly modular.
 */
package com.folio.app.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.folio.app.ui.components.StatusRow
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = LocalExtendedColors.current.textSecondary,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
    )
}

@Composable
fun ThemeOptionRow(
    label: String,
    isSelected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    StatusRow(
        title = label,
        showDivider = showDivider,
        onClick = onClick,
        trailingContent = {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = extendedColors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}
