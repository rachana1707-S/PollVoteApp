package com.rachana.pollvoteapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rachana.pollvoteapp.domain.OptionResult
import com.rachana.pollvoteapp.domain.PollResults

/**
 * Results with animated bars. Bars grow from zero when first shown and glide to new values
 * whenever the live vote counts change.
 */
@Composable
fun PollResultsView(
    results: PollResults,
    userVoteOptionId: String?,
    isFinal: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (isFinal) "Final results" else "Results", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            if (!isFinal) LiveIndicator()
        }
        Text(
            text = when {
                !results.hasVotes -> "No votes yet. Results appear here as soon as people vote."
                results.isTie -> "${votesLabel(results.totalVotes)} · ${results.leaders.size}-way tie for first"
                else -> "${votesLabel(results.totalVotes)} · ${results.leaders.first().option.text} ${if (isFinal) "won" else "is leading"}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        results.options.forEach { result ->
            ResultBar(
                result = result,
                isUserVote = result.option.id == userVoteOptionId,
                isTie = results.isTie,
                isFinal = isFinal
            )
        }
    }
}

@Composable
private fun ResultBar(result: OptionResult, isUserVote: Boolean, isTie: Boolean, isFinal: Boolean) {
    // Start at 0 so the bar animates in on first composition, then follow live updates.
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(result.fraction) { target = result.fraction }
    val fraction by animateFloatAsState(targetValue = target, animationSpec = tween(durationMillis = 700), label = "resultBar")

    val colors = MaterialTheme.colorScheme
    val barColor = if (result.isLeading) colors.primary else colors.primary.copy(alpha = 0.35f)
    val leaderLabel = when {
        !result.isLeading -> null
        isTie -> "Tied"
        isFinal -> "Winner"
        else -> "Leading"
    }
    val description = buildString {
        append("${result.option.text}: ${result.percent} percent, ${votesLabel(result.option.voteCount)}")
        leaderLabel?.let { append(", $it") }
        if (isUserVote) append(", your vote")
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    result.option.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (result.isLeading) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isUserVote) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                }
                if (leaderLabel != null) {
                    Pill(text = leaderLabel, containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer)
                    if (!isTie) Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                "${result.percent}%",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(MaterialTheme.shapes.small)
                .background(colors.surfaceContainerHighest)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(MaterialTheme.shapes.small)
                    .background(barColor)
            )
        }
        Text(
            votesLabel(result.option.voteCount),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun LiveIndicator() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(8.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.primary)
        )
        Text("Live", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
