package com.beatmygames.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.beatmygames.R
import com.beatmygames.data.ra.RaLoadState
import com.beatmygames.ui.components.BladeLabel
import com.beatmygames.ui.components.DashboardLoader
import com.beatmygames.ui.theme.ShelfColors

@Composable
fun RetroAchievementsSection(state: RaLoadState, modifier: Modifier = Modifier) {
    if (state is RaLoadState.Hidden) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BladeLabel(stringResource(R.string.ra_title))
        when (state) {
            RaLoadState.Hidden -> Unit
            RaLoadState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardLoader()
                    Text(stringResource(R.string.ra_loading), color = ShelfColors.mist)
                }
            }
            is RaLoadState.Message -> {
                Text(state.text, color = ShelfColors.mist, style = MaterialTheme.typography.bodyMedium)
            }
            is RaLoadState.Ready -> {
                val progress = state.progress
                Text(
                    text = stringResource(
                        R.string.ra_progress,
                        progress.earnedCount,
                        progress.totalCount,
                        progress.completion.ifBlank { "0%" }
                    ),
                    color = ShelfColors.aero,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (progress.consoleName.isNotBlank()) {
                    Text(progress.consoleName, color = ShelfColors.mist, style = MaterialTheme.typography.bodySmall)
                }
                if (progress.achievements.isEmpty()) {
                    Text(stringResource(R.string.ra_none_earned), color = ShelfColors.mist)
                } else {
                    progress.achievements.forEach { achievement ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ShelfColors.blade.copy(alpha = 0.45f))
                                .border(1.dp, ShelfColors.line, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = achievement.badgeUrl,
                                contentDescription = achievement.title,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ShelfColors.ink),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(achievement.title, style = MaterialTheme.typography.titleMedium, color = ShelfColors.parchment)
                                Text(achievement.description, style = MaterialTheme.typography.bodySmall, color = ShelfColors.mist)
                                Text(
                                    text = buildString {
                                        append(stringResource(R.string.ra_points, achievement.points))
                                        if (achievement.hardcore) append(" · ").append(stringResource(R.string.ra_hardcore))
                                        if (achievement.earnedAt.isNotBlank()) append(" · ").append(achievement.earnedAt)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ShelfColors.xbox
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
