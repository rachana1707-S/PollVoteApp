package com.rachana.pollvoteapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rachana.pollvoteapp.R

/** The app's logo (the launcher icon artwork) in a rounded tile. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 56.dp) {
    Box(
        modifier
            .size(size)
            .clip(MaterialTheme.shapes.large)
            .background(Color(0xFF006A66)),
        contentAlignment = Alignment.Center
    ) {
        // The adaptive-icon foreground keeps its artwork in the central 72 of 108 units,
        // so draw it 1.5x larger and let the tile clip the empty margin.
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = "PollVote",
            modifier = Modifier.requiredSize(size * 1.5f)
        )
    }
}
