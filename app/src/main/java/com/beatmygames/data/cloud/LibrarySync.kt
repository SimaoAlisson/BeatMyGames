package com.beatmygames.data.cloud

import com.beatmygames.data.CoverStorage
import com.beatmygames.data.Game
import com.beatmygames.data.GameRepository
import com.beatmygames.data.GameStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LibrarySync(
    private val repository: GameRepository,
    private val covers: CoverStorage,
    private val api: CloudApi,
    private val session: SessionStore
) {
    suspend fun sync(): SyncOutcome {
        if (!session.loggedIn) return SyncOutcome.Skipped
        for (game in repository.gamesForSync()) {
            if (game.cloudId.isNullOrBlank()) {
                repository.upsertFromCloud(game.copy(id = game.id, cloudId = java.util.UUID.randomUUID().toString(), dirty = true))
            }
        }
        val current = repository.gamesForSync()
        val cloud = api.pullLibrary().getJSONArray("games")
        val cloudById = mutableMapOf<String, JSONObject>()
        for (index in 0 until cloud.length()) {
            val item = cloud.getJSONObject(index)
            cloudById[item.getString("id")] = item
        }
        val localIds = current.mapNotNull { it.cloudId }.toSet()
        val cloudIds = cloudById.keys
        val firstSync = session.lastSyncAt == 0L
        if (firstSync && current.any { it.deletedAt == null } && cloudById.values.any { it.isNull("deletedAt") }) {
            val overlap = current.any { localGame ->
                localGame.deletedAt == null && cloudById.values.any { remote ->
                    remote.isNull("deletedAt") &&
                        remote.getString("title").equals(localGame.title, ignoreCase = true) &&
                        remote.getString("platform").equals(localGame.platform, ignoreCase = true) &&
                        remote.getString("id") != localGame.cloudId
                }
            }
            if (overlap || (localIds.intersect(cloudIds).isEmpty() && current.isNotEmpty() && cloudIds.isNotEmpty())) {
                return SyncOutcome.NeedsChoice
            }
        }
        pushAndPull(current, cloudById, preferLocal = true)
        return SyncOutcome.Done
    }

    suspend fun resolve(choice: SyncChoice) {
        val current = repository.gamesForSync()
        val cloud = api.pullLibrary().getJSONArray("games")
        val cloudById = mutableMapOf<String, JSONObject>()
        for (index in 0 until cloud.length()) {
            val item = cloud.getJSONObject(index)
            cloudById[item.getString("id")] = item
        }
        when (choice) {
            SyncChoice.KEEP_LOCAL -> {
                for (remote in cloudById.values) {
                    if (remote.isNull("deletedAt")) {
                        api.pushLibrary(JSONArray().put(remote.toLocalPayload(deletedAt = System.currentTimeMillis())))
                    }
                }
                pushAndPull(current, emptyMap(), preferLocal = true)
            }
            SyncChoice.KEEP_CLOUD -> {
                for (game in current.filter { it.deletedAt == null && gameIsLocalOnly(it, cloudById) }) {
                    repository.drop(game.id)
                }
                pushAndPull(repository.gamesForSync(), cloudById, preferLocal = false)
            }
            SyncChoice.MERGE -> pushAndPull(current, cloudById, preferLocal = true)
        }
    }

    private suspend fun pushAndPull(local: List<Game>, cloudById: Map<String, JSONObject>, preferLocal: Boolean) {
        val dirty = JSONArray()
        for (game in local.filter { it.dirty || cloudById[it.cloudId] == null }) {
            dirty.put(game.toJson())
        }
        val pushed = if (dirty.length() == 0) api.pullLibrary() else api.pushLibrary(dirty)
        val games = pushed.getJSONArray("games")
        for (index in 0 until games.length()) {
            val remote = games.getJSONObject(index)
            val id = remote.getString("id")
            val existing = local.firstOrNull { it.cloudId == id }
                ?: local.firstOrNull {
                    it.deletedAt == null &&
                        it.title.equals(remote.getString("title"), ignoreCase = true) &&
                        it.platform.equals(remote.getString("platform"), ignoreCase = true)
                }
            val remoteUpdated = remote.getLong("updatedAt")
            val remoteDeleted = !remote.isNull("deletedAt")
            val keepLocal = existing != null && (
                (preferLocal && existing.dirty && existing.updatedAt >= remoteUpdated) ||
                    (remoteDeleted && existing.deletedAt == null)
                )
            if (keepLocal) continue
            val coverFile = existing?.coverFileName ?: downloadCover(remote)
            repository.upsertFromCloud(
                Game(
                    id = existing?.id ?: 0,
                    title = remote.getString("title"),
                    platform = remote.getString("platform"),
                    status = GameStatus.valueOf(remote.getString("status")),
                    notes = remote.optString("notes"),
                    coverFileName = coverFile,
                    createdAt = remote.getLong("createdAt"),
                    updatedAt = remoteUpdated,
                    rating = remote.optInt("rating"),
                    downloadUrl = remote.optString("downloadUrl"),
                    backupLinks = remote.optString("backupLinks"),
                    cloudId = id,
                    deletedAt = if (remote.isNull("deletedAt")) null else remote.getLong("deletedAt"),
                    startedAt = if (remote.isNull("startedAt")) null else remote.getLong("startedAt"),
                    finishedAt = if (remote.isNull("finishedAt")) null else remote.getLong("finishedAt"),
                    dirty = false,
                    coverRemoteUrl = remote.optString("coverUrl").ifBlank { null }
                )
            )
        }
        for (game in repository.gamesForSync().filter { it.deletedAt == null && it.coverFileName != null && it.coverRemoteUrl.isNullOrBlank() && it.cloudId != null }) {
            val file = covers.permanentFile(game.coverFileName) ?: continue
            val coverUrl = api.uploadCover(game.cloudId!!, file)
            repository.upsertFromCloud(game.copy(dirty = false, coverRemoteUrl = coverUrl))
        }
        session.lastSyncAt = System.currentTimeMillis()
    }

    private fun gameIsLocalOnly(game: Game, cloudById: Map<String, JSONObject>): Boolean {
        val remote = game.cloudId?.let { cloudById[it] }
        return remote == null || !remote.isNull("deletedAt")
    }

    private fun downloadCover(remote: JSONObject): String? {
        val url = api.absolute(remote.optString("coverUrl").ifBlank { null }) ?: return null
        return runCatching {
            val staged = covers.importFromUrl(url)
            covers.promote(staged)
        }.getOrNull()
    }

    private fun Game.toJson(): JSONObject = JSONObject()
        .put("id", cloudId)
        .put("title", title)
        .put("platform", platform)
        .put("status", status.name)
        .put("notes", notes)
        .put("rating", rating)
        .put("downloadUrl", downloadUrl)
        .put("backupLinks", backupLinks)
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)
        .put("startedAt", startedAt ?: JSONObject.NULL)
        .put("finishedAt", finishedAt ?: JSONObject.NULL)
        .put("deletedAt", deletedAt ?: JSONObject.NULL)

    private fun JSONObject.toLocalPayload(deletedAt: Long): JSONObject =
        JSONObject(toString()).put("deletedAt", deletedAt).put("updatedAt", deletedAt)
}

sealed class SyncOutcome {
    data object Skipped : SyncOutcome()
    data object Done : SyncOutcome()
    data object NeedsChoice : SyncOutcome()
}

enum class SyncChoice { KEEP_LOCAL, KEEP_CLOUD, MERGE }
