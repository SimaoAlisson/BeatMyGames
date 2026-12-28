package com.beatmygames.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beatmygames.R
import com.beatmygames.data.Game
import com.beatmygames.data.GameStatus
import com.beatmygames.data.ra.RaLoadState
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.GhostButton
import com.beatmygames.ui.components.StatusPill
import com.beatmygames.ui.localizedLabel
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.statusColor
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailSheet(
    game: Game,
    cover: File?,
    ra: RaLoadState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onOpenPage: () -> Unit,
    onStatus: (GameStatus) -> Unit,
    onDrop: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ShelfColors.inkRaised,
        contentColor = ShelfColors.parchment,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = ShelfColors.aero.copy(alpha = 0.7f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CoverImage(
                file = cover,
                title = game.title,
                modifier = Modifier
                    .size(width = 156.dp, height = 208.dp)
                    .border(2.dp, ShelfColors.xbox.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                corner = 10.dp
            )
            Text(
                text = game.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = game.platform,
                style = MaterialTheme.typography.bodyMedium,
                color = ShelfColors.mist
            )
            StatusPill(text = game.status.localizedLabel(), color = statusColor(game.status))
            if (game.rating > 0) {
                Text(
                    text = stringResource(R.string.rating_value, game.rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShelfColors.xbox
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ShelfColors.blade.copy(alpha = 0.45f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.field_notes),
                    style = MaterialTheme.typography.labelLarge,
                    color = ShelfColors.aero
                )
                Text(
                    text = game.notes.ifBlank { stringResource(R.string.no_notes) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (game.notes.isBlank()) ShelfColors.mist else ShelfColors.parchment
                )
            }

            RetroAchievementsSection(state = ra, modifier = Modifier.padding(top = 8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (game.status) {
                    GameStatus.PLAYING -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GhostButton(stringResource(R.string.action_pause), onClick = { onStatus(GameStatus.PAUSED) }, modifier = Modifier.weight(1f))
                            AccentButton(stringResource(R.string.action_finish), onClick = { onStatus(GameStatus.BEATEN) }, modifier = Modifier.weight(1f))
                        }
                        GhostButton(stringResource(R.string.action_move_backlog), onClick = { onStatus(GameStatus.BACKLOG) }, modifier = Modifier.fillMaxWidth())
                    }
                    GameStatus.PAUSED -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GhostButton(stringResource(R.string.action_resume), onClick = { onStatus(GameStatus.PLAYING) }, modifier = Modifier.weight(1f))
                            AccentButton(stringResource(R.string.action_finish), onClick = { onStatus(GameStatus.BEATEN) }, modifier = Modifier.weight(1f))
                        }
                        GhostButton(stringResource(R.string.action_move_backlog), onClick = { onStatus(GameStatus.BACKLOG) }, modifier = Modifier.fillMaxWidth())
                    }
                    GameStatus.BACKLOG -> {
                        AccentButton(stringResource(R.string.action_start), onClick = { onStatus(GameStatus.PLAYING) }, modifier = Modifier.fillMaxWidth())
                        GhostButton(stringResource(R.string.action_already_beaten), onClick = { onStatus(GameStatus.BEATEN) }, modifier = Modifier.fillMaxWidth())
                    }
                    GameStatus.BEATEN -> {
                        AccentButton(stringResource(R.string.action_play_again), onClick = { onStatus(GameStatus.PLAYING) }, modifier = Modifier.fillMaxWidth())
                        GhostButton(stringResource(R.string.action_move_backlog), onClick = { onStatus(GameStatus.BACKLOG) }, modifier = Modifier.fillMaxWidth())
                    }
                }
                HorizontalDivider(color = ShelfColors.line)
                AccentButton(
                    text = stringResource(R.string.open_game_page),
                    onClick = onOpenPage,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = onDrop, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_drop), color = ShelfColors.danger)
                }
                TextButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_edit), color = ShelfColors.parchment)
                }
            }
        }
    }
}
