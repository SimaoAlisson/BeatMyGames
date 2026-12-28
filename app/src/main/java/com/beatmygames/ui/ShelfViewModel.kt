package com.beatmygames.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beatmygames.R
import com.beatmygames.data.CoverCandidate
import com.beatmygames.data.Game
import com.beatmygames.data.GameRepository
import com.beatmygames.data.GameStatus
import com.beatmygames.data.SaveGame
import com.beatmygames.data.ra.RaLoadState
import com.beatmygames.data.ra.RaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ShelfViewModel(
    application: Application,
    private val repository: GameRepository,
    private val raRepository: RaRepository
) : AndroidViewModel(application) {

    private data class Controls(
        val tab: ShelfTab = ShelfTab.PLAYING,
        val selectedGameId: Long? = null,
        val page: GamePageState? = null,
        val editor: EditorState? = null,
        val message: UiMessage? = null,
        val pendingDropId: Long? = null,
        val query: String = "",
        val view: LibraryView = LibraryView.GRID,
        val platformFilter: String? = null,
        val socialOpen: Boolean = false,
        val ra: RaLoadState = RaLoadState.Hidden
    )

    private val controls = MutableStateFlow(Controls())
    private var coverSearchJob: Job? = null

    val state: StateFlow<ShelfUiState> = repository.observeGames()
        .combine(controls) { games, current ->
            ShelfUiState(
                games = games,
                tab = current.tab,
                selectedGameId = current.selectedGameId,
                page = current.page,
                editor = current.editor,
                message = current.message,
                pendingDropId = current.pendingDropId,
                query = current.query,
                view = current.view,
                platformFilter = current.platformFilter,
                socialOpen = current.socialOpen,
                ra = current.ra
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShelfUiState())

    fun selectTab(tab: ShelfTab) {
        controls.update { it.copy(tab = tab, platformFilter = null, socialOpen = false) }
    }

    fun openSocial() {
        controls.update { it.copy(socialOpen = true, selectedGameId = null, page = null) }
    }

    fun setQuery(query: String) {
        controls.update { it.copy(query = query.take(80)) }
    }

    fun setView(view: LibraryView) {
        controls.update { it.copy(view = view) }
    }

    fun setPlatformFilter(platform: String?) {
        controls.update { it.copy(platformFilter = platform) }
    }

    fun openGame(id: Long) {
        controls.update { it.copy(selectedGameId = id, page = null) }
        viewModelScope.launch {
            val game = state.value.games.firstOrNull { it.id == id } ?: return@launch
            loadRetroAchievements(game)
        }
    }

    fun closeGame() {
        controls.update { it.copy(selectedGameId = null, pendingDropId = null, ra = RaLoadState.Hidden) }
    }

    fun openGamePage(game: Game) {
        controls.update {
            it.copy(
                selectedGameId = null,
                page = GamePageState(
                    gameId = game.id,
                    notes = game.notes,
                    rating = game.rating,
                    downloadUrl = game.downloadUrl,
                    backupLinks = game.backupLinks
                )
            )
        }
        loadRetroAchievements(game)
    }

    fun closeGamePage() {
        controls.update { it.copy(page = null, ra = RaLoadState.Hidden) }
    }

    fun refreshRetroAchievements() {
        val game = state.value.selectedGame ?: state.value.pageGame ?: return
        loadRetroAchievements(game)
    }

    private fun loadRetroAchievements(game: Game) {
        if (!raRepository.settings().configured) {
            controls.update { it.copy(ra = RaLoadState.Hidden) }
            return
        }
        controls.update { it.copy(ra = RaLoadState.Loading) }
        viewModelScope.launch {
            val next = runCatching { withContext(Dispatchers.IO) { raRepository.loadProgress(game) } }.fold(
                onSuccess = { RaLoadState.Ready(it) },
                onFailure = { error ->
                    Log.e(TAG, "RetroAchievements load failed: ${error.javaClass.simpleName}: ${error.message}")
                    val text = when (error.message) {
                        "not_found" -> getApplication<Application>().getString(R.string.ra_not_found)
                        "unauthorized" -> getApplication<Application>().getString(R.string.ra_invalid_key)
                        else -> getApplication<Application>().getString(R.string.ra_failed)
                    }
                    RaLoadState.Message(text)
                }
            )
            controls.update { current ->
                val stillOpen = current.selectedGameId == game.id || current.page?.gameId == game.id
                if (stillOpen) current.copy(ra = next) else current
            }
        }
    }

    fun updateGamePage(page: GamePageState) {
        controls.update { current ->
            if (current.page == null) current else current.copy(page = page)
        }
    }

    fun saveGamePage() {
        val page = controls.value.page ?: return
        if (page.saving) return
        val download = page.downloadUrl.trim()
        val normalizedDownload = if (download.isEmpty()) "" else normalizePageUrl(download)
        if (download.isNotEmpty() && normalizedDownload == null) {
            updateGamePage(page.copy(linkError = true))
            postMessage(R.string.link_invalid)
            return
        }
        val pendingBackup = page.newBackupLink.trim()
        val extra = if (pendingBackup.isEmpty()) {
            page.backupLinks
        } else {
            val normalizedBackup = normalizePageUrl(pendingBackup)
            if (normalizedBackup == null) {
                updateGamePage(page.copy(linkError = true))
                postMessage(R.string.link_invalid)
                return
            }
            (page.backupLinks.lineSequence().map { it.trim() }.filter { it.isNotEmpty() } + normalizedBackup)
                .distinct()
                .joinToString("\n")
        }
        viewModelScope.launch {
            updateGamePage(page.copy(saving = true, linkError = false))
            try {
                repository.updatePage(
                    id = page.gameId,
                    notes = page.notes,
                    rating = page.rating,
                    downloadUrl = normalizedDownload.orEmpty(),
                    backupLinks = extra
                )
                controls.update {
                    it.copy(
                        page = null,
                        message = UiMessage(System.nanoTime(), text(R.string.game_page_saved))
                    )
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao salvar a página do jogo", thrown)
                val current = controls.value.page
                if (current != null) updateGamePage(current.copy(saving = false))
                postMessage(R.string.save_failed)
            }
        }
    }

    fun notifyLinkCopied() {
        postMessage(R.string.link_copied)
    }

    fun notifyInvalidLink() {
        postMessage(R.string.link_invalid)
    }

    fun openCreate() {
        val status = when (controls.value.tab) {
            ShelfTab.PLAYING -> GameStatus.PLAYING
            ShelfTab.BACKLOG -> GameStatus.BACKLOG
            ShelfTab.BEAT -> GameStatus.BEATEN
        }
        controls.update {
            it.copy(editor = EditorState(status = status), selectedGameId = null, page = null)
        }
    }

    fun openEdit(game: Game) {
        val custom = game.platform !in Platforms.presets
        controls.update {
            it.copy(
                selectedGameId = null,
                page = null,
                editor = EditorState(
                    gameId = game.id,
                    title = game.title,
                    platform = if (custom) Platforms.presets.first() else game.platform,
                    customPlatform = custom,
                    customPlatformText = if (custom) game.platform else "",
                    status = game.status,
                    notes = game.notes,
                    savedCover = game.coverFileName
                )
            )
        }
    }

    fun closeEditor() {
        coverSearchJob?.cancel()
        val staged = controls.value.editor?.stagedCover
        controls.update { it.copy(editor = null) }
        if (staged != null) {
            viewModelScope.launch { repository.discardStaged(staged) }
        }
    }

    fun updateEditor(newState: EditorState) {
        controls.update { current ->
            if (current.editor == null) current else current.copy(editor = newState)
        }
    }

    fun onImagePicked(uri: Uri) {
        viewModelScope.launch {
            val previous = controls.value.editor?.stagedCover
            try {
                val staged = repository.stageCover(uri)
                val editor = controls.value.editor
                if (editor == null) {
                    repository.discardStaged(staged)
                    return@launch
                }
                if (previous != null && previous != staged) repository.discardStaged(previous)
                controls.update {
                    it.copy(editor = editor.copy(stagedCover = staged, removeCover = false))
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao preparar a capa", thrown)
                postMessage(R.string.image_use_failed)
            }
        }
    }

    fun openCoverSearch() {
        val editor = controls.value.editor ?: return
        val query = editor.title.trim()
        controls.update {
            it.copy(
                editor = editor.copy(
                    coverSearch = CoverSearchState(query = query, loading = query.length >= 2)
                )
            )
        }
        if (query.length >= 2) searchCovers()
    }

    fun closeCoverSearch() {
        coverSearchJob?.cancel()
        val editor = controls.value.editor ?: return
        controls.update { it.copy(editor = editor.copy(coverSearch = null)) }
    }

    fun updateCoverSearchQuery(query: String) {
        val editor = controls.value.editor ?: return
        val search = editor.coverSearch ?: return
        controls.update {
            it.copy(editor = editor.copy(coverSearch = search.copy(query = query.take(120), error = null)))
        }
    }

    fun searchCovers() {
        val editor = controls.value.editor ?: return
        val search = editor.coverSearch ?: return
        val query = search.query.trim()
        if (query.length < 2) {
            controls.update {
                it.copy(
                    editor = editor.copy(
                        coverSearch = search.copy(
                            loading = false,
                            searched = true,
                            results = emptyList(),
                            error = text(R.string.cover_need_name)
                        )
                    )
                )
            }
            return
        }
        coverSearchJob?.cancel()
        controls.update {
            it.copy(
                editor = editor.copy(
                    coverSearch = search.copy(query = query, loading = true, error = null, searched = true)
                )
            )
        }
        coverSearchJob = viewModelScope.launch {
            try {
                val results = repository.searchCovers(query)
                val current = controls.value.editor ?: return@launch
                val currentSearch = current.coverSearch ?: return@launch
                controls.update {
                    it.copy(
                        editor = current.copy(
                            coverSearch = currentSearch.copy(
                                loading = false,
                                results = results,
                                error = if (results.isEmpty()) {
                                    text(R.string.cover_none_found)
                                } else {
                                    null
                                }
                            )
                        )
                    )
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao buscar capas", thrown)
                val current = controls.value.editor ?: return@launch
                val currentSearch = current.coverSearch ?: return@launch
                controls.update {
                    it.copy(
                        editor = current.copy(
                            coverSearch = currentSearch.copy(
                                loading = false,
                                results = emptyList(),
                                error = text(R.string.cover_search_failed)
                            )
                        )
                    )
                }
            }
        }
    }

    fun pickRemoteCover(candidate: CoverCandidate) {
        val editor = controls.value.editor ?: return
        val search = editor.coverSearch ?: return
        if (search.applyingId != null) return
        controls.update {
            it.copy(editor = editor.copy(coverSearch = search.copy(applyingId = candidate.id, error = null)))
        }
        viewModelScope.launch {
            val previous = controls.value.editor?.stagedCover
            try {
                val staged = repository.stageCoverFromUrl(candidate.downloadUrl)
                val current = controls.value.editor
                if (current == null) {
                    repository.discardStaged(staged)
                    return@launch
                }
                if (previous != null && previous != staged) repository.discardStaged(previous)
                coverSearchJob?.cancel()
                controls.update {
                    it.copy(
                        editor = current.copy(
                            stagedCover = staged,
                            removeCover = false,
                            coverSearch = null
                        )
                    )
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao baixar a capa", thrown)
                val current = controls.value.editor ?: return@launch
                val currentSearch = current.coverSearch ?: return@launch
                controls.update {
                    it.copy(
                        editor = current.copy(
                            coverSearch = currentSearch.copy(
                                applyingId = null,
                                error = text(R.string.cover_use_failed)
                            )
                        )
                    )
                }
            }
        }
    }

    fun removeCover() {
        val editor = controls.value.editor ?: return
        val staged = editor.stagedCover
        controls.update {
            it.copy(editor = editor.copy(stagedCover = null, removeCover = true))
        }
        if (staged != null) {
            viewModelScope.launch { repository.discardStaged(staged) }
        }
    }

    fun cameraUri(): Uri = repository.cameraUri()

    fun coverPreview(editor: EditorState): File? = repository.coverFile(
        staged = editor.stagedCover,
        saved = editor.savedCover,
        removed = editor.removeCover
    )

    fun coverOf(game: Game): File? = repository.permanentCover(game.coverFileName)

    fun save() {
        val editor = controls.value.editor ?: return
        if (editor.saving) return
        val title = editor.title.trim()
        val platform = editor.resolvedPlatform()
        if (title.isEmpty() || platform.isEmpty()) {
            updateEditor(editor.copy(showErrors = true))
            return
        }
        viewModelScope.launch {
            updateEditor(editor.copy(title = title, saving = true, showErrors = false))
            try {
                repository.save(
                    SaveGame(
                        id = editor.gameId,
                        title = title,
                        platform = platform,
                        status = editor.status,
                        notes = editor.notes,
                        savedCover = editor.savedCover,
                        stagedCover = editor.stagedCover,
                        removeCover = editor.removeCover
                    )
                )
                controls.update {
                    it.copy(editor = null, message = UiMessage(System.nanoTime(), text(R.string.game_saved)))
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao salvar jogo", thrown)
                val current = controls.value.editor
                if (current != null) updateEditor(current.copy(saving = false))
                postMessage(R.string.save_failed)
            }
        }
    }

    fun setStatus(game: Game, status: GameStatus) {
        viewModelScope.launch {
            repository.updateStatus(game.id, status)
            val message = when (status) {
                GameStatus.PAUSED -> text(R.string.status_paused_msg)
                GameStatus.BEATEN -> text(R.string.status_beaten_msg)
                GameStatus.PLAYING -> text(R.string.status_playing_msg)
                GameStatus.BACKLOG -> text(R.string.status_backlog_msg)
            }
            controls.update {
                it.copy(
                    selectedGameId = null,
                    message = UiMessage(System.nanoTime(), message)
                )
            }
        }
    }

    fun askDrop(id: Long) {
        controls.update { it.copy(pendingDropId = id) }
    }

    fun cancelDrop() {
        controls.update { it.copy(pendingDropId = null) }
    }

    fun confirmDrop() {
        val id = controls.value.pendingDropId ?: return
        viewModelScope.launch {
            repository.drop(id)
            controls.update {
                it.copy(
                    pendingDropId = null,
                    selectedGameId = null,
                    page = null,
                    message = UiMessage(System.nanoTime(), text(R.string.game_removed))
                )
            }
        }
    }

    fun consumeMessage() {
        controls.update { it.copy(message = null) }
    }

    private fun postMessage(@StringRes id: Int) {
        controls.update { it.copy(message = UiMessage(System.nanoTime(), text(id))) }
    }

    private fun text(@StringRes id: Int): String = getApplication<Application>().getString(id)

    private fun normalizePageUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return null
        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
        val host = withScheme.substringAfter("://").substringBefore('/').substringBefore('?')
        return if (host.contains('.')) withScheme else null
    }

    companion object {
        private const val TAG = "BeatMyGames"

        fun factory(
            application: Application,
            repository: GameRepository,
            raRepository: RaRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ShelfViewModel(application, repository, raRepository) as T
                }
            }
    }
}
