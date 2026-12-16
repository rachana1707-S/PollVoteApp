package com.rachana.pollvoteapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.rachana.pollvoteapp.data.model.PollStatus

/** Small rounded label. */
@Composable
fun Pill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    showLock: Boolean = false
) {
    Surface(color = containerColor, contentColor = contentColor, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showLock) Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun StatusPill(status: PollStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        PollStatus.ACTIVE -> colors.primaryContainer to colors.onPrimaryContainer
        PollStatus.EXPIRED -> colors.tertiaryContainer to colors.onTertiaryContainer
        PollStatus.CLOSED -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Pill(text = status.label, containerColor = container, contentColor = content, modifier = modifier)
}

@Composable
fun CategoryPill(label: String, modifier: Modifier = Modifier) {
    Pill(
        text = label,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
    )
}

@Composable
fun PrivatePill(modifier: Modifier = Modifier) {
    Pill(
        text = "Private",
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        showLock = true,
        modifier = modifier
    )
}
