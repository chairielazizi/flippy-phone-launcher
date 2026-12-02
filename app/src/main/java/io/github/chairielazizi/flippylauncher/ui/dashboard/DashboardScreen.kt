package io.github.chairielazizi.flippylauncher.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.BuildConfig
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettingsStore
import io.github.chairielazizi.flippylauncher.ui.appshell.CustomizeCategory
import io.github.chairielazizi.flippylauncher.ui.appshell.TopBarStatusChip
import io.github.chairielazizi.flippylauncher.ui.permissions.FeatureDegradedNotice
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUICardGroup
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUINowPill
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIScaffold

/**
 * Primary Galaxy Studio dashboard hosted inside a [OneUIScaffold] with a live Z Flip 5 cover bezel
 * preview, two-column status bento tiles, quick-customize shortcuts, and collapsible diagnostics.
 */
@Composable
fun DashboardScreen(
    state: DashboardState,
    onPermissions: () -> Unit,
    onToggleService: () -> Boolean,
    modifier: Modifier = Modifier,
    onOpenCategory: (CustomizeCategory) -> Unit = {},
    topBarActions: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val settingsStore = remember(context.applicationContext) {
        LauncherSettingsStore(context.applicationContext)
    }
    val settings by settingsStore.settings.collectAsState(initial = LauncherSettings())
    // True when tapping Start failed (e.g., missing required permissions), showing an error hint.
    var startBlocked by remember { mutableStateOf(false) }
    // Remembers if the user dismissed the "Limited features" warning banner across rotation/folding.
    var noticeDismissed by rememberSaveable { mutableStateOf(false) }

    OneUIScaffold(
        title = "Flippy Studio",
        subtitle = if (state.runtime.serviceActive) "Active • Galaxy Z Flip Cover Display" else "Paused • Tap Start to enable",
        actions = {
            topBarActions()
            TopBarStatusChip(state)
        },
        nowPill = {
            OneUINowPill(
                text = if (state.runtime.serviceActive) "Cover Active" else "Cover Paused",
                icon = Icons.Filled.FiberManualRecord,
                iconTint = if (state.runtime.serviceActive) Color(0xFF34D399) else Color(0xFFFBBF24),
                onClick = { startBlocked = !onToggleService() }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GalaxyStudioHeroCard(
                    state = state,
                    settings = settings,
                    onToggleService = { startBlocked = !onToggleService() }
                )
            }

            // Surfaced when ForegroundServiceHelper refuses to start due to incomplete prerequisites.
            if (startBlocked) {
                item {
                    Text(
                        "Start blocked: grant required permissions first.",
                        color = MaterialTheme.colorScheme.error,
                        style = OneUITheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            if (state.permissions.missing.isNotEmpty() && !noticeDismissed) {
                item {
                    val missingList = state.permissions.missing
                    val verb = if (missingList.size == 1) "is" else "are"
                    FeatureDegradedNotice(
                        message = "Cover launcher unavailable until ${missingList.joinToString()} $verb enabled. " +
                            "You can still use the other tabs.",
                        onPermissions = onPermissions,
                        onDismiss = { noticeDismissed = true }
                    )
                }
            }

            item {
                GalaxyStudioBentoRow(
                    state = state,
                    settings = settings,
                    onPermissions = onPermissions,
                    onMediaSettings = { onOpenCategory(CustomizeCategory.DOCK) }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Customize",
                        style = OneUITheme.typography.labelMedium,
                        color = OneUITheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    GalaxyStudioShortcutsCard(
                        settings = settings,
                        onOpenCategory = onOpenCategory
                    )
                }
            }

            // Restrict the raw overlay event stream card to debug builds.
            if (BuildConfig.DEBUG) {
                item {
                    OneUICardGroup(header = "Recent Activity") {
                        RecentActivityCard(state.runtime.events)
                    }
                }
            }

            item {
                OneUICardGroup(header = "Tips & Guidance") {
                    TipsCarousel()
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Light and OLED Dark Mode Compose previews for [DashboardScreen] in an active, fully granted state.
 */
@Preview(name = "Light Mode", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(name = "OLED Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun DashboardScreenPreview() {
    OneUITheme {
        DashboardScreen(
            state = DashboardState(
                permissions = DashboardPermissions(
                    notifications = true,
                    launcherAccessibility = true,
                    notificationListener = true,
                    batteryExemption = true,
                    inputAccessibility = true
                ),
                runtime = io.github.chairielazizi.flippylauncher.overlay.RuntimeSnapshot(
                    serviceActive = true,
                    launcherHostActive = true,
                    overlayActive = true,
                    events = emptyList()
                )
            ),
            onPermissions = {},
            onToggleService = { true }
        )
    }
}
