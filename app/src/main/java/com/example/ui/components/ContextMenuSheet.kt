package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContextMenuTarget
import com.example.data.model.HomeGridItem
import com.example.data.model.InstalledApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextMenuSheet(
    target: ContextMenuTarget,
    onDismiss: () -> Unit,
    onMoveHomeItem: (HomeGridItem) -> Unit,
    onRemoveHomeItem: (HomeGridItem) -> Unit,
    onAddDrawerAppToHome: (InstalledApp) -> Unit,
    onPinDrawerAppToDock: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    val app = when (target) {
        is ContextMenuTarget.HomeItem -> target.item.app
        is ContextMenuTarget.DrawerApp -> target.app
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(4.dp))

            when (target) {
                is ContextMenuTarget.HomeItem -> {
                    ContextActionRow(
                        icon = Icons.Rounded.OpenWith,
                        label = stringResource(R.string.action_move),
                        testTag = "context_action_move",
                        onClick = { onMoveHomeItem(target.item) }
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.action_remove_from_home),
                        testTag = "context_action_remove",
                        onClick = { onRemoveHomeItem(target.item) }
                    )
                }

                is ContextMenuTarget.DrawerApp -> {
                    ContextActionRow(
                        icon = Icons.Rounded.AddToHomeScreen,
                        label = stringResource(R.string.action_add_to_home),
                        testTag = "context_action_add_home",
                        onClick = { onAddDrawerAppToHome(target.app) }
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.PushPin,
                        label = stringResource(R.string.action_add_to_dock),
                        testTag = "context_action_pin_dock",
                        onClick = { onPinDrawerAppToDock(target.app) }
                    )
                }
            }

            ContextActionRow(
                icon = Icons.Rounded.Info,
                label = stringResource(R.string.action_app_info),
                testTag = "context_action_app_info",
                onClick = {
                    onDismiss()
                    onOpenAppInfo(app.packageName)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
