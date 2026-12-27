/**
 * Modular step card for the security onboarding checklist.
 * Renders step instructions, action buttons, and success badges in iOS card styling.
 */
package com.folio.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.folio.app.ui.components.IosCard
import com.folio.app.ui.theme.IosButtonShape
import com.folio.app.ui.theme.IosSystemGreen
import com.folio.app.ui.theme.LocalExtendedColors

@Composable
fun SetupStepCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    actionButtonText: String? = null,
    onActionClick: (() -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    val extendedColors = LocalExtendedColors.current

    IosCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )

                if (isCompleted) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(IosSystemGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.textSecondary
            )

            extraContent?.invoke()

            if (!isCompleted && actionButtonText != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onActionClick,
                    shape = IosButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extendedColors.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = actionButtonText, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
