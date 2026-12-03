package io.github.chairielazizi.flippylauncher.ui.appshell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.ui.dashboard.DashboardState
import io.github.chairielazizi.flippylauncher.ui.dashboard.DashboardStatus
import io.github.chairielazizi.flippylauncher.ui.dashboard.DashboardStatusDetails
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme

private val StatusEmerald = Color(0xFF34D399)
private val StatusAmber = Color(0xFFFBBF24)
private val StatusCoral = Color(0xFFF87171)

/**
 * Compact One UI status pill rendered in the top app bar to summarize [DashboardState.status].
 *
 * Tapping the pill opens a One UI [ModalBottomSheet] displaying full [DashboardStatusDetails].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarStatusChip(state: DashboardState) {
    var showDetails by remember { mutableStateOf(false) }
    val colors = OneUITheme.colors
    val statusColor = when (state.status) {
        DashboardStatus.ACTIVE -> StatusEmerald
        DashboardStatus.SETUP_NEEDED -> StatusAmber
        DashboardStatus.STOPPED -> StatusCoral
    }
    val labelText = when (state.status) {
        DashboardStatus.ACTIVE -> "Active"
        DashboardStatus.SETUP_NEEDED -> "Setup"
        DashboardStatus.STOPPED -> "Paused"
    }

    Surface(
        shape = CircleShape,
        color = statusColor.copy(alpha = if (colors.isDark) 0.14f else 0.12f),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .clip(CircleShape)
            .clickable { showDetails = true }
            .semantics { contentDescription = "Runtime status: ${state.title}" }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = labelText,
                style = OneUITheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (colors.isDark) colors.textPrimary else statusColor,
                maxLines = 1
            )
        }
    }

    if (showDetails) {
        ModalBottomSheet(
            onDismissRequest = { showDetails = false },
            shape = OneUITheme.shapes.bottomSheet,
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary,
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = colors.textSecondary.copy(alpha = 0.45f))
            }
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = state.title,
                    style = OneUITheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                DashboardStatusDetails(state)
            }
        }
    }
}
