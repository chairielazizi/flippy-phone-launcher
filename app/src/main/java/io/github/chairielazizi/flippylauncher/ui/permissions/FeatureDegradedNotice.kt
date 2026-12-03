package io.github.chairielazizi.flippylauncher.ui.permissions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton

/**
 * OneUI-styled banner surfaced when missing required permissions limit cover-screen functionality.
 *
 * Displays [message], a touch-target-safe `"Review permissions"` action invoking [onPermissions],
 * and an optional close button when [onDismiss] is supplied.
 *
 * @param message Plain-English explanation naming which permissions are still missing.
 * @param onPermissions Opens the Permissions tab so the user can finish setup.
 * @param onDismiss Optional callback to hide the notice; when `null`, the close icon is omitted.
 */
@Composable
fun FeatureDegradedNotice(
    message: String,
    onPermissions: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Limited features",
                    style = MaterialTheme.typography.titleSmall,
                    color = OneUITheme.colors.textPrimary
                )
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Dismiss notice",
                            tint = OneUITheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = OneUITheme.colors.textSecondary
            )
            OneUISecondaryButton(
                onClick = onPermissions,
                compact = true,
                accentTinted = true,
                modifier = Modifier.coverMinimumTouchTarget()
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Review permissions", maxLines = 1, softWrap = false)
            }
        }
    }
}
