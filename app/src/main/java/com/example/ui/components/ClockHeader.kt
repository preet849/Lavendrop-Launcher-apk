package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalLavendropTokens
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClockHeader(
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLavendropTokens.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(millisToNextMinute.coerceAtLeast(1_000L))
        }
    }

    val zoned = remember(nowMillis) {
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()) }

    val timeText = remember(zoned) { zoned.format(timeFormatter) }
    val dateText = remember(zoned) { zoned.format(dateFormatter) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.dockSurface.copy(alpha = 0.42f))
                .border(0.75.dp, tokens.dockBorder.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    shadow = Shadow(
                        color = tokens.homeTextShadow,
                        offset = Offset(0f, 3f),
                        blurRadius = 10f
                    )
                ),
                color = tokens.homeTextColor
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(
                        color = tokens.homeTextShadow,
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                color = tokens.homeTextColor.copy(alpha = 0.92f)
            )
        }

        IconButton(
            onClick = onOpenSetup,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(tokens.dockSurface.copy(alpha = 0.65f))
                .border(0.75.dp, tokens.dockBorder, CircleShape)
                .testTag("home_setup_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.cd_open_setup),
                tint = tokens.homeTextColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
