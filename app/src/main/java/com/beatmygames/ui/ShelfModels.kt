package com.beatmygames.ui

import com.beatmygames.data.CoverCandidate
import com.beatmygames.data.Game
import com.beatmygames.data.GameStatus
import com.beatmygames.data.ra.RaLoadState
import java.text.Collator
import java.util.Locale

enum class ShelfTab {
    PLAYING,
    BACKLOG,
    BEAT
}

enum class LibraryView {
    GRID,
    LIST
}

object Platforms {
    val presets = listOf(
        "PC",
        "PlayStation 5",
        "PlayStation 4",
        "Xbox Series",
        "Xbox One",
        "Nintendo Switch",
        "Switch 2",
        "Steam Deck",
        "Mobile"
    )
}

data class UiMessage(val id: Long, val text: String)

data class CoverSearchState(
    val query: String = "",
    val loading: Boolean = false,
    val applyingId: String? = null,
    val results: List<CoverCandidate> = emptyList(),
    val error: String? = null,
    val searched: Boolean = false
)

data class GamePageState(
    val gameId: Long,
    val notes: String = "",
    val rating: Int = 0,
    val downloadUrl: String = "",
    val backupLinks: String = "",
    val newBackupLink: String = "",
    val saving: Boolean = false,
    val linkError: Boolean = false
)

data class EditorState(
    val gameId: Long? = null,
    val title: String = "",
    val platform: String = "PC",
    val customPlatform: Boolean = false,
    val customPlatformText: String = "",
    val status: GameStatus = GameStatus.BACKLOG,
    val notes: String = "",
    val savedCover: String? = null,
    val stagedCover: String? = null,
    val removeCover: Boolean = false,
    val saving: Boolean = false,
    val showErrors: Boolean = false,
    val coverSearch: CoverSearchState? = null
) {
    val editing: Boolean get() = gameId != null

    fun resolvedPlatform(): String =
        if (customPlatform) customPlatformText.trim() else platform.trim()
}

data class ShelfUiState(
    val games: List<Game> = emptyList(),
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
) {
    val selectedGame: Game? get() = games.firstOrNull { it.id == selectedGameId }
    val pageGame: Game? get() = games.firstOrNull { it.id == page?.gameId }
    val pendingDropGame: Game? get() = games.firstOrNull { it.id == pendingDropId }

    val playingCount: Int
        get() = games.count { it.status == GameStatus.PLAYING || it.status == GameStatus.PAUSED }
    val backlogCount: Int get() = games.count { it.status == GameStatus.BACKLOG }
    val beatCount: Int get() = games.count { it.status == GameStatus.BEATEN }

    fun tabGames(): List<Game> = when (tab) {
        ShelfTab.PLAYING -> games
            .filter { it.status == GameStatus.PLAYING || it.status == GameStatus.PAUSED }
        ShelfTab.BACKLOG -> games
            .filter { it.status == GameStatus.BACKLOG }
        ShelfTab.BEAT -> games
            .filter { it.status == GameStatus.BEATEN }
    }.sortedWith(alphabeticalByTitle())

    fun platformsInTab(): List<String> =
        tabGames().map { it.platform }.distinct().sortedBy { it.lowercase() }

    fun visibleGames(): List<Game> {
        val platform = platformFilter
        val needle = query.trim()
        return tabGames()
            .filter { platform == null || it.platform == platform }
            .filter { game ->
                needle.isEmpty() ||
                    game.title.contains(needle, ignoreCase = true) ||
                    game.platform.contains(needle, ignoreCase = true) ||
                    game.notes.contains(needle, ignoreCase = true) ||
                    game.downloadUrl.contains(needle, ignoreCase = true) ||
                    game.backupLinks.contains(needle, ignoreCase = true)
            }
    }

    companion object {
        private fun alphabeticalByTitle(): Comparator<Game> {
            val collator = Collator.getInstance(Locale.getDefault()).apply {
                strength = Collator.PRIMARY
            }
            return Comparator { left, right ->
                val byTitle = collator.compare(left.title, right.title)
                if (byTitle != 0) byTitle else left.id.compareTo(right.id)
            }
        }
    }
}
