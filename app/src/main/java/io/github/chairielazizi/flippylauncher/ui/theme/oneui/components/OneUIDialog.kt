package io.github.chairielazizi.flippylauncher.ui.theme.oneui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme

/**
 * Three-zone One UI dialog shell with clear visual separation between:
 * - Elevated **Header** ([OneUITheme.colors.cardSurfaceVariant]) containing title, subtitle, and optional search field
 * - Recessed **Content** container ([OneUITheme.colors.canvasBackground]) for grids or selectable option cards
 * - Elevated **Footer** ([OneUITheme.colors.cardSurfaceVariant]) containing status text and pill buttons
 */
@Composable
fun OneUIDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerExtra: (@Composable ColumnScope.() -> Unit)? = null,
    footerLeading: (@Composable RowScope.() -> Unit)? = null,
    footerActions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OneUITheme.colors
    val headerFooterFill = colors.cardSurfaceVariant
    val dividerColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.canvasBackground,
            border = BorderStroke(
                width = 1.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
            ),
            shadowElevation = 16.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header band (visually distinct from scrollable content & search field)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerFooterFill)
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = OneUITheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = OneUITheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    headerExtra?.invoke(this)
                }

                HorizontalDivider(thickness = 1.dp, color = dividerColor)

                // Recessed content container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.canvasBackground)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    content = content
                )

                HorizontalDivider(thickness = 1.dp, color = dividerColor)

                // Footer band matching Header band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerFooterFill)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            footerLeading?.invoke(this)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = footerActions
                    )
                }
            }
        }
    }
}

/**
 * Distinct pill search input designed to sit inside [OneUIDialog]'s header band with its own
 * recessed [OneUITheme.colors.canvasBackground] container so it contrasts cleanly against both
 * the header surface and the content grid below.
 */
@Composable
fun OneUIDialogSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search apps"
) {
    val colors = OneUITheme.colors
    val focusManager = LocalFocusManager.current
    val inputSurface = if (colors.isDark) colors.canvasBackground else colors.cardSurface

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textSecondary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null,
        singleLine = true,
        textStyle = OneUITheme.typography.bodyLarge.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary
        ),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = inputSurface,
            unfocusedContainerColor = inputSurface,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = if (colors.isDark) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.Black.copy(alpha = 0.10f)
            },
            cursorColor = colors.accent
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier.fillMaxWidth()
    )
}
