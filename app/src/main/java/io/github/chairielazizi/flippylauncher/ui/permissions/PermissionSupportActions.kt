package io.github.chairielazizi.flippylauncher.ui.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton

/**
 * Support actions rendered inside [PermissionsScreen] offering fallback shortcuts to Android's
 * App Info settings screen ([onOpenAppSettings]) and manual permission re-polling ([onRefresh]).
 */
@Composable
internal fun PermissionSupportActions(
    onOpenAppSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "More actions",
            style = OneUITheme.typography.labelMedium,
            color = OneUITheme.colors.textSecondary
        )
        OneUISecondaryButton(
            onClick = onOpenAppSettings,
            modifier = Modifier
                .fillMaxWidth()
                .coverMinimumTouchTarget()
        ) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = null,
                tint = OneUITheme.colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text("Open app settings", maxLines = 1)
        }
        OneUISecondaryButton(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .coverMinimumTouchTarget()
        ) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                tint = OneUITheme.colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text("Refresh status", maxLines = 1)
        }
    }
}
