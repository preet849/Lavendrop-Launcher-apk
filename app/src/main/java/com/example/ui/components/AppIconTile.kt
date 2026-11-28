package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconCache
import com.example.data.model.InstalledApp
import com.example.ui.theme.LocalLavendropTokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledApp,
    iconCache: AppIconCache,
    showLabel: Boolean,
    isHighlighted: Boolean,
    onWallpaperSurface: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp,
    testTagPrefix: String = "app_tile"
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalLavendropTokens.current

    val iconBitmap by produceState(
        initialValue = iconCache.getCached(app.componentKey),
        key1 = app.componentKey
    ) {
        if (value == null) {
            value = iconCache.loadIcon(app.packageName, app.className)
        }
    }

    val tileShape = RoundedCornerShape(18.dp)
    val iconShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(tileShape)
            .then(
                if (isHighlighted) {
                    Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, tileShape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("${testTagPrefix}_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(iconShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tokens.dropletAccentStart.copy(alpha = 0.24f),
                            tokens.dropletAccentEnd.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(
                    width = 0.75.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = iconShape
                ),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = iconBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = stringResource(R.string.cd_app_icon_format, app.label),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.homeTextColor
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.let { base ->
                    if (onWallpaperSurface) {
                        base.copy(
                            shadow = Shadow(
                                color = tokens.homeTextShadow,
                                offset = Offset(0f, 2f),
                                blurRadius = 6f
                            )
                        )
                    } else {
                        base
                    }
                },
                color = if (onWallpaperSurface) {
                    tokens.homeTextColor
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 78.dp)
            )
        }
    }
}
