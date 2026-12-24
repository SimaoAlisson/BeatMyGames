package com.beatmygames

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beatmygames.ui.ShelfViewModel
import com.beatmygames.ui.detail.GameDetailSheet
import com.beatmygames.ui.detail.GamePageScreen
import com.beatmygames.ui.editor.EditorScreen
import com.beatmygames.ui.home.ShelfScreen
import com.beatmygames.ui.theme.ShelfColors

@Composable
fun BeatMyGamesApp(viewModel: ShelfViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message

    LaunchedEffect(message?.id) {
        val text = message?.text ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    val editor = state.editor
    val page = state.page
    val pageGame = state.pageGame
    if (editor != null) {
        EditorScreen(
            state = editor,
            preview = viewModel.coverPreview(editor),
            snackbarHostState = snackbarHostState,
            onChange = viewModel::updateEditor,
            onImagePicked = viewModel::onImagePicked,
            onRemoveCover = viewModel::removeCover,
            onCameraUri = viewModel::cameraUri,
            onOpenCoverSearch = viewModel::openCoverSearch,
            onCoverSearchQuery = viewModel::updateCoverSearchQuery,
            onSearchCovers = viewModel::searchCovers,
            onPickRemoteCover = viewModel::pickRemoteCover,
            onCloseCoverSearch = viewModel::closeCoverSearch,
            onSave = viewModel::save,
            onClose = viewModel::closeEditor
        )
    } else if (page != null && pageGame != null) {
        GamePageScreen(
            game = pageGame,
            page = page,
            cover = viewModel.coverOf(pageGame),
            snackbarHostState = snackbarHostState,
            onChange = viewModel::updateGamePage,
            onSave = viewModel::saveGamePage,
            onCopied = viewModel::notifyLinkCopied,
            onInvalidLink = viewModel::notifyInvalidLink,
            onEdit = { viewModel.openEdit(pageGame) },
            onClose = viewModel::closeGamePage
        )
    } else {
        ShelfScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            coverOf = viewModel::coverOf,
            onTab = viewModel::selectTab,
            onAdd = viewModel::openCreate,
            onOpen = { viewModel.openGame(it.id) },
            onOpenPage = viewModel::openGamePage,
            onQuery = viewModel::setQuery,
            onView = viewModel::setView,
            onPlatform = viewModel::setPlatformFilter
        )
        state.selectedGame?.let { game ->
            GameDetailSheet(
                game = game,
                cover = viewModel.coverOf(game),
                onDismiss = viewModel::closeGame,
                onEdit = { viewModel.openEdit(game) },
                onOpenPage = { viewModel.openGamePage(game) },
                onStatus = { viewModel.setStatus(game, it) },
                onDrop = { viewModel.askDrop(game.id) }
            )
        }
    }

    state.pendingDropGame?.let { game ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDrop,
            containerColor = ShelfColors.inkRaised,
            titleContentColor = ShelfColors.parchment,
            textContentColor = ShelfColors.mist,
            shape = RoundedCornerShape(12.dp),
            title = { Text(stringResource(R.string.drop_title, game.title)) },
            text = { Text(stringResource(R.string.drop_body)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDrop) {
                    Text(stringResource(R.string.action_drop), color = ShelfColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDrop) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.parchment)
                }
            }
        )
    }
}

@Composable
fun DashboardSnackbarHost(hostState: SnackbarHostState) {
    androidx.compose.material3.SnackbarHost(hostState) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = ShelfColors.blade,
            contentColor = ShelfColors.parchment,
            actionColor = ShelfColors.xbox,
            shape = RoundedCornerShape(8.dp)
        )
    }
}
