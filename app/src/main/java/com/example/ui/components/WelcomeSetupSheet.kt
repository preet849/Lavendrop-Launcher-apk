package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DisplayRefreshInfo
import com.example.data.model.LauncherPrefs
import com.example.ui.theme.LocalLavendropTokens

@Composable
fun WelcomeSetupSheet(
    isDefaultHome: Boolean,
    prefs: LauncherPrefs,
    displayRefreshInfo: DisplayRefreshInfo,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onGridSizeChange: (columns: Int, rows: Int) -> Unit,
    onPageCountChange: (pages: Int) -> Unit,
    onResetLayout: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLavendropTokens.current

    BackHandler(onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        tokens.dropletAccentStart,
                                        tokens.dropletAccentEnd
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.welcome_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.launcher_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("setup_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Text(
                text = stringResource(R.string.welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Default Home App Card
            SetupCard(
                icon = if (isDefaultHome) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                title = stringResource(
                    if (isDefaultHome) {
                        R.string.welcome_status_default
                    } else {
                        R.string.welcome_status_not_default
                    }
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isDefaultHome) {
                        Button(
                            onClick = onRequestDefaultHome,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_set_default_home_button")
                        ) {
                            Text(stringResource(R.string.welcome_set_default_cta))
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenHomeSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_open_home_settings_button")
                    ) {
                        Text(stringResource(R.string.welcome_open_home_settings))
                    }
                }
            }

            // Live Screen Refresh Rate Inspection Card
            SetupCard(
                icon = Icons.Rounded.Speed,
                title = stringResource(R.string.display_info_title)
            ) {
                Text(
                    text = stringResource(
                        R.string.display_info_current,
                        displayRefreshInfo.currentHz
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(
                        R.string.display_info_supported,
                        displayRefreshInfo.supportedRatesHz.joinToString(", ") { "${it} Hz" }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Adjustable Grid & Pages Card
            SetupCard(
                icon = Icons.Rounded.GridView,
                title = stringResource(R.string.layout_grid_title)
            ) {
                Text(
                    text = stringResource(R.string.layout_grid_columns, prefs.gridColumns),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (cols in LauncherPrefs.MIN_COLUMNS..LauncherPrefs.MAX_COLUMNS) {
                        FilterChip(
                            selected = prefs.gridColumns == cols,
                            onClick = { onGridSizeChange(cols, prefs.gridRows) },
                            label = { Text("${cols} cols") },
                            modifier = Modifier.testTag("grid_cols_$cols")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.layout_grid_rows, prefs.gridRows),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rows in LauncherPrefs.MIN_ROWS..LauncherPrefs.MAX_ROWS) {
                        FilterChip(
                            selected = prefs.gridRows == rows,
                            onClick = { onGridSizeChange(prefs.gridColumns, rows) },
                            label = { Text("${rows} rows") },
                            modifier = Modifier.testTag("grid_rows_$rows")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.layout_pages_title, prefs.pageCount),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (pages in LauncherPrefs.MIN_PAGES..LauncherPrefs.MAX_PAGES) {
                        FilterChip(
                            selected = prefs.pageCount == pages,
                            onClick = { onPageCountChange(pages) },
                            label = { Text("$pages") },
                            modifier = Modifier.testTag("grid_pages_$pages")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResetLayout,
                    modifier = Modifier.testTag("setup_reset_layout_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.layout_reset_button))
                }
            }

            // Vivo Funtouch OS Helper Card
            SetupCard(
                icon = Icons.Rounded.PhoneAndroid,
                title = stringResource(R.string.vivo_guide_title)
            ) {
                Text(
                    text = stringResource(R.string.vivo_guide_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    modifier = Modifier.testTag("setup_vivo_battery_button")
                ) {
                    Text(stringResource(R.string.vivo_open_battery_settings))
                }
            }

            // Privacy-First Card
            SetupCard(
                icon = Icons.Rounded.Shield,
                title = stringResource(R.string.welcome_privacy_title)
            ) {
                Text(
                    text = stringResource(R.string.welcome_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_continue_button"),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    text = stringResource(R.string.welcome_continue_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SetupCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}
