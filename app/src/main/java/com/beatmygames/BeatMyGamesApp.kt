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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beatmygames.ui.ShelfViewModel
import com.beatmygames.ui.cloud.CloudHost
import com.beatmygames.ui.cloud.CloudScreen
import com.beatmygames.ui.cloud.CloudViewModel
import com.beatmygames.ui.cloud.SocialScreen
import com.beatmygames.ui.detail.GameDetailSheet
import com.beatmygames.ui.detail.GamePageScreen
import com.beatmygames.ui.editor.EditorScreen
import com.beatmygames.ui.home.ShelfScreen
import com.beatmygames.ui.settings.SettingsScreen
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.update.AppUpdateHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BeatMyGamesApp(viewModel: ShelfViewModel, cloudViewModel: CloudViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cloud by cloudViewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message
    val app = LocalContext.current.applicationContext as BeatMyGamesApplication
    val themeSettings by app.theme.settings.collectAsStateWithLifecycle()
    val raSettings by app.raStore.settings.collectAsStateWithLifecycle()
    var settingsOpen by remember { mutableStateOf(false) }
    var raBusy by remember { mutableStateOf(false) }
    var raMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    AppUpdateHost(app.updater)

    LaunchedEffect(message?.id) {
        val text = message?.text ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }
    LaunchedEffect(cloud.message) {
        val text = cloud.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        cloudViewModel.consumeMessage()
    }
    LaunchedEffect(cloud.loggedIn) {
        if (cloud.loggedIn) cloudViewModel.syncQuiet()
    }
    LaunchedEffect(state.games.map { it.updatedAt to it.dirty }) {
        if (cloud.loggedIn && state.games.any { it.dirty }) {
            kotlinx.coroutines.delay(800)
            cloudViewModel.syncQuiet()
        }
    }

    val editor = state.editor
    val page = state.page
    val pageGame = state.pageGame
    if (cloud.screen != CloudScreen.NONE) {
        CloudHost(cloud, snackbarHostState, cloudViewModel)
    } else if (settingsOpen) {
        SettingsScreen(
            settings = themeSettings,
            background = app.theme.backgroundFile(),
            raSettings = raSettings,
            raBusy = raBusy,
            raMessage = raMessage,
            onBack = { settingsOpen = false },
            onAccount = {
                settingsOpen = false
                cloudViewModel.open(if (cloud.loggedIn) CloudScreen.PROFILE else CloudScreen.AUTH)
            },
            onDark = app.theme::setDark,
            onPalette = app.theme::setPalette,
            onPickBackground = app.theme::setBackground,
            onClearBackground = app.theme::clearBackground,
            onSaveRa = { enabled, username, apiKey ->
                scope.launch {
                    raBusy = true
                    raMessage = null
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            if (enabled) {
                                if (username.isBlank()) error("username")
                                if (apiKey.isBlank()) error("apikey")
                                val resolved = app.ra.validate(username, apiKey)
                                app.raStore.save(true, resolved, apiKey)
                            } else {
                                app.raStore.save(false, username, apiKey)
                            }
                        }
                    }
                    raBusy = false
                    raMessage = result.fold(
                        onSuccess = {
                            viewModel.refreshRetroAchievements()
                            context.getString(
                                if (enabled) R.string.ra_saved else R.string.ra_disabled
                            )
                        },
                        onFailure = {
                            context.getString(
                                when (it.message) {
                                    "username" -> R.string.ra_username_required
                                    "apikey" -> R.string.ra_api_key_required
                                    else -> R.string.ra_save_failed
                                }
                            )
                        }
                    )
                }
            }
        )
    } else if (editor != null) {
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
            ra = state.ra,
            snackbarHostState = snackbarHostState,
            onChange = viewModel::updateGamePage,
            onSave = viewModel::saveGamePage,
            onCopied = viewModel::notifyLinkCopied,
            onInvalidLink = viewModel::notifyInvalidLink,
            onEdit = { viewModel.openEdit(pageGame) },
            onClose = viewModel::closeGamePage
        )
    } else if (state.socialOpen) {
        SocialScreen(
            state = cloud,
            snackbarHostState = snackbarHostState,
            viewModel = cloudViewModel,
            libraryTab = state.tab,
            onTab = viewModel::selectTab,
            onSocial = viewModel::openSocial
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
            onPlatform = viewModel::setPlatformFilter,
            onSocial = viewModel::openSocial,
            onAccount = { settingsOpen = true },
            socialSelected = state.socialOpen
        )
        state.selectedGame?.let { game ->
            GameDetailSheet(
                game = game,
                cover = viewModel.coverOf(game),
                ra = state.ra,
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

    if (cloud.needsSyncChoice) {
        CloudHost(cloud, snackbarHostState, cloudViewModel)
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
