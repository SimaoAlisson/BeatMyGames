package com.beatmygames.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beatmygames.data.CoverCandidate
import com.beatmygames.data.Game
import com.beatmygames.data.GameRepository
import com.beatmygames.data.GameStatus
import com.beatmygames.data.SaveGame
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ShelfViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private data class Controls(
        val tab: ShelfTab = ShelfTab.PLAYING,
        val selectedGameId: Long? = null,
        val editor: EditorState? = null,
        val message: UiMessage? = null,
        val pendingDropId: Long? = null,
        val query: String = "",
        val view: LibraryView = LibraryView.GRID,
        val platformFilter: String? = null
    )

    private val controls = MutableStateFlow(Controls())
    private var coverSearchJob: Job? = null

    val state: StateFlow<ShelfUiState> = repository.observeGames()
        .combine(controls) { games, current ->
            ShelfUiState(
                games = games,
                tab = current.tab,
                selectedGameId = current.selectedGameId,
                editor = current.editor,
                message = current.message,
                pendingDropId = current.pendingDropId,
                query = current.query,
                view = current.view,
                platformFilter = current.platformFilter
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShelfUiState())

    fun selectTab(tab: ShelfTab) {
        controls.update { it.copy(tab = tab, platformFilter = null) }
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
        controls.update { it.copy(selectedGameId = id) }
    }

    fun closeGame() {
        controls.update { it.copy(selectedGameId = null, pendingDropId = null) }
    }

    fun openCreate() {
        val status = when (controls.value.tab) {
            ShelfTab.PLAYING -> GameStatus.PLAYING
            ShelfTab.BACKLOG -> GameStatus.BACKLOG
            ShelfTab.BEAT -> GameStatus.BEATEN
        }
        controls.update {
            it.copy(editor = EditorState(status = status), selectedGameId = null)
        }
    }

    fun openEdit(game: Game) {
        val custom = game.platform !in Platforms.presets
        controls.update {
            it.copy(
                selectedGameId = null,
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
                postMessage("Não foi possível usar essa imagem.")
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
                            error = "Digite o nome do jogo para buscar a capa."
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
                                    "Nenhuma capa encontrada. Tente outro nome."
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
                                error = "Não foi possível buscar capas agora. Confira a internet."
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
                                error = "Não foi possível usar essa capa. Tente outra."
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
                    it.copy(editor = null, message = UiMessage(System.nanoTime(), "Jogo salvo."))
                }
            } catch (thrown: Throwable) {
                Log.e(TAG, "Falha ao salvar jogo", thrown)
                val current = controls.value.editor
                if (current != null) updateEditor(current.copy(saving = false))
                postMessage("Não foi possível salvar.")
            }
        }
    }

    fun setStatus(game: Game, status: GameStatus) {
        viewModelScope.launch {
            repository.updateStatus(game.id, status)
            val text = when (status) {
                GameStatus.PAUSED -> "Pausado. Continua em Jogando."
                GameStatus.BEATEN -> "Finalizado. Foi para Beat."
                GameStatus.PLAYING -> "Agora está em Jogando."
                GameStatus.BACKLOG -> "De volta para a backlog."
            }
            controls.update {
                it.copy(
                    selectedGameId = null,
                    message = UiMessage(System.nanoTime(), text)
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
                    message = UiMessage(System.nanoTime(), "Jogo removido.")
                )
            }
        }
    }

    fun consumeMessage() {
        controls.update { it.copy(message = null) }
    }

    private fun postMessage(text: String) {
        controls.update { it.copy(message = UiMessage(System.nanoTime(), text)) }
    }

    companion object {
        private const val TAG = "BeatMyGames"

        fun factory(repository: GameRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ShelfViewModel(repository) as T
                }
            }
    }
}
