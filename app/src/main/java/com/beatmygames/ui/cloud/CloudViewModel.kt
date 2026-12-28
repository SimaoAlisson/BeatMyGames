package com.beatmygames.ui.cloud

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beatmygames.data.CoverStorage
import com.beatmygames.data.cloud.ApiException
import com.beatmygames.data.cloud.CloudApi
import com.beatmygames.data.cloud.LibrarySync
import com.beatmygames.data.cloud.SessionStore
import com.beatmygames.data.cloud.SyncChoice
import com.beatmygames.data.cloud.SyncOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CloudUser(
    val id: String,
    val username: String,
    val email: String = "",
    val friendCode: String,
    val bio: String,
    val avatarUrl: String?,
    val coverUrl: String?,
    val createdAt: Long
)

data class LibraryStats(
    val total: Int = 0,
    val playing: Int = 0,
    val backlog: Int = 0,
    val beaten: Int = 0
)

data class FriendRequestItem(val requestId: String, val user: CloudUser)

data class RemoteGame(
    val id: String,
    val title: String,
    val platform: String,
    val status: String,
    val notes: String,
    val rating: Int,
    val coverUrl: String?,
    val startedAt: Long?,
    val finishedAt: Long?,
    val createdAt: Long
)

data class RemoteComment(
    val id: String,
    val parentId: String?,
    val body: String,
    val createdAt: Long,
    val mine: Boolean,
    val authorName: String
)

data class SharedLibraryItem(
    val id: String,
    val name: String,
    val iconUrl: String?,
    val createdAt: Long,
    val members: List<CloudUser>,
    val games: List<SharedGameItem>
)

data class SharedGameItem(
    val id: String,
    val title: String,
    val platform: String,
    val status: String,
    val coverUrl: String?,
    val startedAt: Long?,
    val finishedAt: Long?,
    val playtimeMinutes: Int?
)

data class CloudUiState(
    val loggedIn: Boolean = false,
    val user: CloudUser? = null,
    val stats: LibraryStats = LibraryStats(),
    val baseUrl: String = SessionStore.DEFAULT_BASE,
    val busy: Boolean = false,
    val refreshing: Boolean = false,
    val message: String? = null,
    val needsSyncChoice: Boolean = false,
    val friends: List<CloudUser> = emptyList(),
    val incoming: List<FriendRequestItem> = emptyList(),
    val outgoing: List<FriendRequestItem> = emptyList(),
    val searchResult: CloudUser? = null,
    val searchStats: LibraryStats = LibraryStats(),
    val searchIsFriend: Boolean = false,
    val friendGames: List<RemoteGame> = emptyList(),
    val friendGame: RemoteGame? = null,
    val comments: List<RemoteComment> = emptyList(),
    val sharedLibraries: List<SharedLibraryItem> = emptyList(),
    val sharedLibrary: SharedLibraryItem? = null,
    val sharedGame: SharedGameItem? = null,
    val sharedRatings: List<JSONObject> = emptyList(),
    val sharedComments: List<RemoteComment> = emptyList(),
    val history: List<SharedGameItem> = emptyList(),
    val screen: CloudScreen = CloudScreen.NONE
)

enum class CloudScreen {
    NONE, AUTH, PROFILE, FRIEND_PROFILE, FRIEND_LIBRARY, FRIEND_GAME, SHARED_LIST, SHARED_DETAIL, SHARED_GAME, HISTORY
}

class CloudViewModel(
    application: Application,
    private val session: SessionStore,
    private val api: CloudApi,
    private val sync: LibrarySync,
    private val covers: CoverStorage
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(
        CloudUiState(
            loggedIn = session.loggedIn,
            user = session.user()?.toUser(api),
            baseUrl = session.baseUrl
        )
    )
    val state: StateFlow<CloudUiState> = _state

    init {
        if (session.loggedIn) refreshAll()
    }

    fun open(screen: CloudScreen) = _state.update { it.copy(screen = screen, message = null) }
    fun closeScreen() = _state.update { it.copy(screen = CloudScreen.NONE, friendGame = null, sharedGame = null) }
    fun consumeMessage() = _state.update { it.copy(message = null) }
    fun setBaseUrl(url: String) {
        session.baseUrl = url
        _state.update { it.copy(baseUrl = session.baseUrl) }
    }

    fun register(username: String, email: String, password: String) = runCloud {
        api.register(username, email, password)
        afterLogin()
    }

    fun login(login: String, password: String) = runCloud {
        api.login(login, password)
        afterLogin()
    }

    fun logout() = runCloud {
        api.logout()
        session.clear()
        _state.update { CloudUiState(baseUrl = session.baseUrl) }
    }

    fun forgotPassword(email: String) = runCloud {
        api.forgotPassword(email)
        _state.update { it.copy(message = "Se o e-mail existir, o código de recuperação foi gerado.") }
    }

    fun resetPassword(token: String, password: String) = runCloud {
        api.resetPassword(token, password)
        _state.update { it.copy(message = "Senha atualizada. Entre de novo.") }
    }

    fun saveProfile(username: String, bio: String) = runCloud {
        val user = api.updateProfile(username, bio).getJSONObject("user")
        session.userJson = user.toString()
        _state.update { it.copy(user = user.toUser(api), message = "Perfil salvo.") }
    }

    fun deleteAccount() = runCloud {
        api.deleteAccount()
        session.clear()
        _state.update { CloudUiState(baseUrl = session.baseUrl, message = "Conta excluída.") }
    }

    fun uploadProfile(kind: String, uri: Uri) = runCloud {
        val staged = covers.import(uri)
        val file = covers.stagedFile(staged) ?: error("imagem")
        api.uploadProfileImage(kind, file)
        covers.discardStaged(staged)
        refreshProfile()
    }

    fun syncNow() = syncInternal(showMessage = true)

    fun syncQuiet() = syncInternal(showMessage = false)

    private val syncMutex = Mutex()
    private val socialRefreshMutex = Mutex()

    private fun syncInternal(showMessage: Boolean) {
        runCloud {
            when (runSync()) {
                SyncOutcome.NeedsChoice -> _state.update { it.copy(needsSyncChoice = true) }
                SyncOutcome.Skipped -> Unit
                else -> {
                    refreshProfile()
                    if (showMessage) _state.update { it.copy(message = "Biblioteca sincronizada.") }
                }
            }
        }
    }

    fun resolveSync(choice: SyncChoice) = runCloud {
        syncMutex.withLock { sync.resolve(choice) }
        _state.update { it.copy(needsSyncChoice = false, message = "Biblioteca sincronizada.") }
        refreshProfile()
    }

    private suspend fun runSync(): SyncOutcome = syncMutex.withLock { sync.sync() }

    fun refreshAll() = runCloud {
        refreshProfile()
        loadFriends()
        loadShared()
    }

    fun refreshSocial(manual: Boolean = false) {
        if (!session.loggedIn) return
        viewModelScope.launch {
            if (manual) _state.update { it.copy(refreshing = true) }
            socialRefreshMutex.withLock {
                try {
                    withContext(Dispatchers.IO) {
                        loadFriends()
                        loadShared()
                    }
                } catch (error: ApiException) {
                    if (manual || error.status == 401) {
                        _state.update {
                            it.copy(
                                loggedIn = session.loggedIn,
                                user = if (session.loggedIn) it.user else null,
                                message = error.message
                            )
                        }
                    }
                } catch (error: Throwable) {
                    if (manual) {
                        _state.update {
                            it.copy(message = error.message ?: "Não foi possível conectar ao servidor.")
                        }
                    }
                } finally {
                    if (manual) _state.update { it.copy(refreshing = false) }
                }
            }
        }
    }

    fun searchCode(code: String) = runCloud {
        val body = api.userByCode(code)
        _state.update {
            it.copy(
                searchResult = body.getJSONObject("user").toUser(api),
                searchStats = body.getJSONObject("stats").toStats(),
                searchIsFriend = body.optBoolean("isFriend") || body.optBoolean("isSelf"),
                screen = CloudScreen.FRIEND_PROFILE
            )
        }
    }

    fun requestFriend(code: String) = runCloud {
        api.requestFriend(code)
        loadFriends()
        _state.update { it.copy(message = "Pedido enviado.") }
    }

    fun accept(requestId: String) = runCloud {
        api.acceptFriend(requestId)
        loadFriends()
    }

    fun decline(requestId: String) = runCloud {
        api.declineFriend(requestId)
        loadFriends()
    }

    fun removeFriend(userId: String) = runCloud {
        api.removeFriend(userId)
        loadFriends()
        closeScreen()
    }

    fun openFriendLibrary(code: String) = runCloud {
        val games = api.friendLibrary(code).getJSONArray("games").toRemoteGames(api)
        _state.update { it.copy(friendGames = games, screen = CloudScreen.FRIEND_LIBRARY) }
    }

    fun openFriendGame(game: RemoteGame) = runCloud {
        val comments = api.comments(game.id).getJSONArray("comments").toComments()
        _state.update { it.copy(friendGame = game, comments = comments, screen = CloudScreen.FRIEND_GAME) }
    }

    fun addComment(body: String, parentId: String?) = runCloud {
        val game = _state.value.friendGame ?: return@runCloud
        api.addComment(game.id, body, parentId)
        openFriendGame(game)
    }

    fun deleteComment(id: String) = runCloud {
        api.deleteComment(id)
        _state.value.friendGame?.let { openFriendGame(it) }
    }

    fun createShared(name: String, friendId: String) = runCloud {
        val library = api.createSharedLibrary(name, friendId).getJSONObject("library").toShared(api)
        loadShared()
        _state.update { it.copy(sharedLibrary = library, screen = CloudScreen.SHARED_DETAIL) }
    }

    fun openShared(id: String) = runCloud {
        val library = _state.value.sharedLibraries.firstOrNull { it.id == id }
            ?: api.sharedLibraries().getJSONArray("libraries").toSharedList(api).first { it.id == id }
        _state.update { it.copy(sharedLibrary = library, screen = CloudScreen.SHARED_DETAIL) }
    }

    fun renameShared(name: String) = runCloud {
        val id = _state.value.sharedLibrary?.id ?: return@runCloud
        val library = api.renameSharedLibrary(id, name).getJSONObject("library").toShared(api)
        _state.update { it.copy(sharedLibrary = library) }
        loadShared()
    }

    fun addSharedGame(title: String, platform: String) = runCloud {
        val id = _state.value.sharedLibrary?.id ?: return@runCloud
        val library = api.addSharedGame(id, title, platform, "PLANNED").getJSONObject("library").toShared(api)
        _state.update { it.copy(sharedLibrary = library) }
    }

    fun setSharedStatus(gameId: String, status: String) = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val payload = JSONObject().put("status", status)
        if (status == "PLAYING") payload.put("startedAt", System.currentTimeMillis())
        if (status == "FINISHED") payload.put("finishedAt", System.currentTimeMillis())
        val library = api.updateSharedGame(libraryId, gameId, payload).getJSONObject("library").toShared(api)
        _state.update { it.copy(sharedLibrary = library) }
    }

    fun removeSharedGame(gameId: String) = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val library = api.deleteSharedGame(libraryId, gameId).getJSONObject("library").toShared(api)
        _state.update { it.copy(sharedLibrary = library, screen = CloudScreen.SHARED_DETAIL, sharedGame = null) }
    }

    fun openSharedGame(game: SharedGameItem) = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val body = api.sharedGame(libraryId, game.id)
        _state.update {
            it.copy(
                sharedGame = game,
                sharedRatings = body.getJSONArray("ratings").toObjectList(),
                sharedComments = body.getJSONArray("comments").toSharedComments(),
                screen = CloudScreen.SHARED_GAME
            )
        }
    }

    fun rateShared(rating: Int, comment: String) = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val game = _state.value.sharedGame ?: return@runCloud
        api.rateSharedGame(libraryId, game.id, rating, comment)
        openSharedGame(game)
    }

    fun commentShared(body: String) = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val game = _state.value.sharedGame ?: return@runCloud
        api.commentSharedGame(libraryId, game.id, body)
        openSharedGame(game)
    }

    fun openHistory() = runCloud {
        val libraryId = _state.value.sharedLibrary?.id ?: return@runCloud
        val history = api.sharedHistory(libraryId).getJSONArray("history")
        val games = mutableListOf<SharedGameItem>()
        for (index in 0 until history.length()) {
            games += history.getJSONObject(index).getJSONObject("game").toSharedGame()
        }
        _state.update { it.copy(history = games, screen = CloudScreen.HISTORY) }
    }

    private suspend fun afterLogin() {
        _state.update { it.copy(loggedIn = true, user = session.user()?.toUser(api), screen = CloudScreen.NONE) }
        when (runSync()) {
            SyncOutcome.NeedsChoice -> _state.update { it.copy(needsSyncChoice = true) }
            else -> Unit
        }
        refreshProfile()
        loadFriends()
        loadShared()
    }

    private suspend fun refreshProfile() {
        if (!session.loggedIn) return
        val body = api.profile()
        val user = body.getJSONObject("user")
        session.userJson = user.toString()
        _state.update { it.copy(loggedIn = true, user = user.toUser(api), stats = body.getJSONObject("stats").toStats()) }
    }

    private suspend fun loadFriends() {
        if (!session.loggedIn) return
        val body = api.friends()
        _state.update {
            it.copy(
                friends = body.getJSONArray("friends").toUsers(api),
                incoming = body.getJSONArray("incoming").toRequests(api),
                outgoing = body.getJSONArray("outgoing").toRequests(api)
            )
        }
    }

    private suspend fun loadShared() {
        if (!session.loggedIn) return
        val libraries = api.sharedLibraries().getJSONArray("libraries").toSharedList(api)
        _state.update { it.copy(sharedLibraries = libraries) }
    }

    private fun runCloud(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (error: ApiException) {
                _state.update {
                    it.copy(
                        loggedIn = session.loggedIn,
                        user = if (session.loggedIn) it.user else null,
                        message = error.message
                    )
                }
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        loggedIn = session.loggedIn,
                        user = if (session.loggedIn) it.user else null,
                        message = error.message ?: "Não foi possível conectar ao servidor."
                    )
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    companion object {
        fun factory(
            application: Application,
            session: SessionStore,
            api: CloudApi,
            sync: LibrarySync,
            covers: CoverStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CloudViewModel(application, session, api, sync, covers) as T
            }
        }
    }
}

private fun JSONObject.toUser(api: CloudApi) = CloudUser(
    id = getString("id"),
    username = getString("username"),
    email = optString("email"),
    friendCode = getString("friendCode"),
    bio = optString("bio"),
    avatarUrl = api.absolute(optString("avatarUrl").ifBlank { null }),
    coverUrl = api.absolute(optString("coverUrl").ifBlank { null }),
    createdAt = optLong("createdAt")
)

private fun JSONObject.toStats() = LibraryStats(
    total = optInt("total"),
    playing = optInt("playing"),
    backlog = optInt("backlog"),
    beaten = optInt("beaten")
)

private fun JSONArray.toUsers(api: CloudApi): List<CloudUser> = buildList {
    for (index in 0 until length()) add(getJSONObject(index).toUser(api))
}

private fun JSONArray.toRequests(api: CloudApi): List<FriendRequestItem> = buildList {
    for (index in 0 until length()) {
        val item = getJSONObject(index)
        add(FriendRequestItem(item.getString("requestId"), item.getJSONObject("user").toUser(api)))
    }
}

private fun JSONArray.toRemoteGames(api: CloudApi): List<RemoteGame> = buildList {
    for (index in 0 until length()) {
        val item = getJSONObject(index)
        add(
            RemoteGame(
                id = item.getString("id"),
                title = item.getString("title"),
                platform = item.getString("platform"),
                status = item.getString("status"),
                notes = item.optString("notes"),
                rating = item.optInt("rating"),
                coverUrl = api.absolute(item.optString("coverUrl").ifBlank { null }),
                startedAt = if (item.isNull("startedAt")) null else item.optLong("startedAt"),
                finishedAt = if (item.isNull("finishedAt")) null else item.optLong("finishedAt"),
                createdAt = item.optLong("createdAt")
            )
        )
    }
}

private fun JSONArray.toComments(): List<RemoteComment> = buildList {
    for (index in 0 until length()) {
        val item = getJSONObject(index)
        add(
            RemoteComment(
                id = item.getString("id"),
                parentId = item.optString("parentId").ifBlank { null },
                body = item.getString("body"),
                createdAt = item.optLong("createdAt"),
                mine = item.optBoolean("mine"),
                authorName = item.getJSONObject("author").optString("username")
            )
        )
    }
}

private fun JSONArray.toSharedComments(): List<RemoteComment> = buildList {
    for (index in 0 until length()) {
        val item = getJSONObject(index)
        add(
            RemoteComment(
                id = item.getString("id"),
                parentId = null,
                body = item.getString("body"),
                createdAt = item.optLong("createdAt"),
                mine = item.optBoolean("mine"),
                authorName = item.getJSONObject("author").optString("username")
            )
        )
    }
}

private fun JSONObject.toSharedGame() = SharedGameItem(
    id = getString("id"),
    title = getString("title"),
    platform = getString("platform"),
    status = getString("status"),
    coverUrl = optString("coverUrl").ifBlank { null },
    startedAt = if (isNull("startedAt")) null else optLong("startedAt"),
    finishedAt = if (isNull("finishedAt")) null else optLong("finishedAt"),
    playtimeMinutes = if (isNull("playtimeMinutes")) null else optInt("playtimeMinutes")
)

private fun JSONObject.toShared(api: CloudApi): SharedLibraryItem {
    val members = getJSONArray("members")
    val games = getJSONArray("games")
    return SharedLibraryItem(
        id = getString("id"),
        name = getString("name"),
        iconUrl = api.absolute(optString("iconUrl").ifBlank { null }),
        createdAt = optLong("createdAt"),
        members = buildList {
            for (index in 0 until members.length()) {
                val item = members.getJSONObject(index)
                add(
                    CloudUser(
                        id = item.getString("id"),
                        username = item.getString("username"),
                        friendCode = item.optString("friendCode"),
                        bio = "",
                        avatarUrl = api.absolute(item.optString("avatarUrl").ifBlank { null }),
                        coverUrl = null,
                        createdAt = 0
                    )
                )
            }
        },
        games = buildList {
            for (index in 0 until games.length()) add(games.getJSONObject(index).toSharedGame().copy(
                coverUrl = api.absolute(games.getJSONObject(index).optString("coverUrl").ifBlank { null })
            ))
        }
    )
}

private fun JSONArray.toSharedList(api: CloudApi): List<SharedLibraryItem> = buildList {
    for (index in 0 until length()) add(getJSONObject(index).toShared(api))
}

private fun JSONArray.toObjectList(): List<JSONObject> = buildList {
    for (index in 0 until length()) add(getJSONObject(index))
}
