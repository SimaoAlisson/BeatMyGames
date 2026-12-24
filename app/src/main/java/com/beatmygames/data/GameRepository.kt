package com.beatmygames.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SaveGame(
    val id: Long?,
    val title: String,
    val platform: String,
    val status: GameStatus,
    val notes: String,
    val savedCover: String?,
    val stagedCover: String?,
    val removeCover: Boolean
)

class GameRepository(
    private val dao: GameDao,
    private val covers: CoverStorage,
    private val coverSearch: CoverSearch
) {
    fun observeGames() = dao.observeAll()

    suspend fun stageCover(uri: Uri): String = withContext(Dispatchers.IO) {
        covers.import(uri)
    }

    suspend fun stageCoverFromUrl(url: String): String = withContext(Dispatchers.IO) {
        covers.importFromUrl(url)
    }

    suspend fun searchCovers(query: String): List<CoverCandidate> = coverSearch.search(query)

    suspend fun discardStaged(name: String) = withContext(Dispatchers.IO) {
        covers.discardStaged(name)
    }

    fun cameraUri(): Uri = covers.newCameraUri()

    fun coverFile(staged: String?, saved: String?, removed: Boolean): File? {
        if (staged != null) return covers.stagedFile(staged)
        if (removed) return null
        return covers.permanentFile(saved)
    }

    fun permanentCover(fileName: String?): File? = covers.permanentFile(fileName)

    suspend fun save(command: SaveGame) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val title = command.title.trim()
        val platform = command.platform.trim()
        val notes = command.notes.trim()
        if (command.id == null) {
            val cover = command.stagedCover?.let { covers.promote(it) }
            try {
                dao.insert(
                    Game(
                        title = title,
                        platform = platform,
                        status = command.status,
                        notes = notes,
                        coverFileName = cover,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } catch (thrown: Throwable) {
                covers.deletePermanent(cover)
                throw thrown
            }
        } else {
            val existing = dao.getById(command.id) ?: return@withContext
            val promoted = command.stagedCover?.let { covers.promote(it) }
            val newCover = when {
                promoted != null -> promoted
                command.removeCover -> null
                else -> existing.coverFileName
            }
            try {
                dao.update(
                    existing.copy(
                        title = title,
                        platform = platform,
                        status = command.status,
                        notes = notes,
                        coverFileName = newCover,
                        updatedAt = now
                    )
                )
            } catch (thrown: Throwable) {
                if (promoted != null) covers.deletePermanent(promoted)
                throw thrown
            }
            if (existing.coverFileName != newCover) {
                covers.deletePermanent(existing.coverFileName)
            }
        }
    }

    suspend fun updateStatus(id: Long, status: GameStatus) = withContext(Dispatchers.IO) {
        val game = dao.getById(id) ?: return@withContext
        dao.update(game.copy(status = status, updatedAt = System.currentTimeMillis()))
    }

    suspend fun updatePage(
        id: Long,
        notes: String,
        rating: Int,
        downloadUrl: String,
        backupLinks: String
    ) = withContext(Dispatchers.IO) {
        val game = dao.getById(id) ?: return@withContext
        dao.update(
            game.copy(
                notes = notes.trim(),
                rating = rating.coerceIn(0, 5),
                downloadUrl = downloadUrl.trim(),
                backupLinks = backupLinks.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun drop(id: Long) = withContext(Dispatchers.IO) {
        val game = dao.getById(id) ?: return@withContext
        dao.delete(game)
        covers.deletePermanent(game.coverFileName)
    }
}
