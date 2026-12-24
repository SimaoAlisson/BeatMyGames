package com.beatmygames.ui.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beatmygames.R
import com.beatmygames.data.CoverCandidate
import com.beatmygames.ui.CoverSearchState
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.DashboardLoader
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.theme.ShelfColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverSearchSheet(
    state: CoverSearchState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPick: (CoverCandidate) -> Unit,
    onDismiss: () -> Unit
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.cover_search_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.cover_search_help),
                style = MaterialTheme.typography.bodyMedium,
                color = ShelfColors.mist
            )
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.hint_game_name)) },
                singleLine = true,
                enabled = state.applyingId == null,
                trailingIcon = {
                    IconButton(onClick = onSearch, enabled = state.applyingId == null && !state.loading) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search), tint = ShelfColors.aero)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                shape = RoundedCornerShape(8.dp),
                colors = dashboardFieldColors()
            )

            when {
                state.loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DashboardLoader()
                    }
                }
                state.error != null && state.results.isEmpty() -> {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShelfColors.danger,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                state.results.isNotEmpty() -> {
                    if (state.error != null) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ShelfColors.danger
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(108.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(state.results, key = { it.id }) { candidate ->
                            CoverChoice(
                                candidate = candidate,
                                applying = state.applyingId == candidate.id,
                                enabled = state.applyingId == null,
                                onClick = { onPick(candidate) }
                            )
                        }
                    }
                }
                state.searched -> {
                    Text(
                        text = stringResource(R.string.cover_none_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShelfColors.mist,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.cover_search_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShelfColors.mist,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverChoice(
    candidate: CoverCandidate,
    applying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box {
            CoverImage(
                file = null,
                title = candidate.title,
                remoteUrl = candidate.previewUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .border(
                        width = if (hovered || applying) 2.dp else 1.dp,
                        color = if (applying) ShelfColors.xbox else if (hovered) ShelfColors.aero else ShelfColors.line,
                        shape = RoundedCornerShape(10.dp)
                    ),
                corner = 10.dp
            )
            if (applying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DashboardLoader()
                }
            }
        }
        Text(
            text = candidate.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = candidate.subtitle,
            style = MaterialTheme.typography.labelLarge,
            color = ShelfColors.aero,
            maxLines = 1
        )
    }
}
