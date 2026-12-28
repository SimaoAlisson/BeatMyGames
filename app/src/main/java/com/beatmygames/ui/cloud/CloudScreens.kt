package com.beatmygames.ui.cloud

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.beatmygames.DashboardSnackbarHost
import com.beatmygames.R
import com.beatmygames.data.cloud.SyncChoice
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.DashboardBackground
import com.beatmygames.ui.components.GhostButton
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.theme.ShelfColors
import java.text.DateFormat
import java.util.Date

@Composable
fun CloudHost(
    state: CloudUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: CloudViewModel
) {
    when (state.screen) {
        CloudScreen.AUTH -> AuthScreen(state, snackbarHostState, viewModel)
        CloudScreen.PROFILE -> ProfileScreen(state, snackbarHostState, viewModel, self = true)
        CloudScreen.FRIEND_PROFILE -> ProfileScreen(state, snackbarHostState, viewModel, self = false)
        CloudScreen.FRIEND_LIBRARY -> FriendLibraryScreen(state, snackbarHostState, viewModel)
        CloudScreen.FRIEND_GAME -> FriendGameScreen(state, snackbarHostState, viewModel)
        CloudScreen.SHARED_LIST -> SharedListScreen(state, snackbarHostState, viewModel)
        CloudScreen.SHARED_DETAIL -> SharedDetailScreen(state, snackbarHostState, viewModel)
        CloudScreen.SHARED_GAME -> SharedGameScreen(state, snackbarHostState, viewModel)
        CloudScreen.HISTORY -> HistoryScreen(state, snackbarHostState, viewModel)
        CloudScreen.NONE -> Unit
    }
    if (state.needsSyncChoice) {
        SyncChoiceDialog(viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialScreen(
    state: CloudUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: CloudViewModel,
    libraryTab: com.beatmygames.ui.ShelfTab,
    onTab: (com.beatmygames.ui.ShelfTab) -> Unit,
    onSocial: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var sharedName by remember { mutableStateOf("") }
    var selectedFriend by remember { mutableStateOf<CloudUser?>(null) }
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSocial()
    }
    LaunchedEffect(state.loggedIn) {
        if (!state.loggedIn) return@LaunchedEffect
        viewModel.refreshSocial()
        while (true) {
            delay(4000)
            viewModel.refreshSocial()
        }
    }
    DashboardBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = ShelfColors.parchment,
            snackbarHost = { DashboardSnackbarHost(snackbarHostState) },
            bottomBar = {
                com.beatmygames.ui.home.ShelfNavBar(
                    tab = libraryTab,
                    socialSelected = true,
                    onTab = onTab,
                    onSocial = onSocial
                )
            }
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = { viewModel.refreshSocial(manual = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {
                    Text(stringResource(R.string.tab_social), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.social_help),
                        color = ShelfColors.mist,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!state.loggedIn) {
                    item {
                        AccentButton(
                            text = stringResource(R.string.account_login),
                            onClick = { viewModel.open(CloudScreen.AUTH) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    item {
                        ProfileHeader(state.user, onClick = { viewModel.open(CloudScreen.PROFILE) })
                    }
                    item {
                        BladeCard {
                            Text(stringResource(R.string.my_friend_code), color = ShelfColors.aero)
                            Text(state.user?.friendCode.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                            GhostButton(
                                text = stringResource(R.string.copy_code),
                                onClick = { copyText(context, state.user?.friendCode.orEmpty()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().take(8) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.search_friend_code)) },
                            singleLine = true,
                            colors = dashboardFieldColors()
                        )
                        Spacer(Modifier.height(8.dp))
                        AccentButton(
                            text = stringResource(R.string.search),
                            onClick = { viewModel.searchCode(code) },
                            enabled = code.length == 8 && !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item { SectionTitle(stringResource(R.string.friend_requests)) }
                    items(state.incoming) { request ->
                        BladeCard {
                            Text(request.user.username)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AccentButton(stringResource(R.string.accept), { viewModel.accept(request.requestId) }, Modifier.weight(1f))
                                GhostButton(stringResource(R.string.decline), { viewModel.decline(request.requestId) }, Modifier.weight(1f))
                            }
                        }
                    }
                    items(state.outgoing) { request ->
                        BladeCard {
                            Text("${request.user.username} · ${stringResource(R.string.request_sent)}")
                            GhostButton(stringResource(R.string.cancel), { viewModel.decline(request.requestId) }, Modifier.fillMaxWidth())
                        }
                    }
                    item { SectionTitle(stringResource(R.string.friends)) }
                    items(state.friends) { friend ->
                        BladeCard(onClick = { viewModel.searchCode(friend.friendCode) }) {
                            Text(friend.username, style = MaterialTheme.typography.titleMedium)
                            Text(friend.friendCode, color = ShelfColors.mist)
                        }
                    }
                    item { SectionTitle(stringResource(R.string.play_together)) }
                    items(state.sharedLibraries) { library ->
                        BladeCard(onClick = { viewModel.openShared(library.id) }) {
                            Text(library.name, style = MaterialTheme.typography.titleMedium)
                            Text(library.members.joinToString { it.username }, color = ShelfColors.mist)
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = sharedName,
                            onValueChange = { sharedName = it.take(60) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.shared_library_name)) },
                            colors = dashboardFieldColors()
                        )
                        state.friends.forEach { friend ->
                            TextButton(onClick = { selectedFriend = friend }) {
                                Text(
                                    friend.username,
                                    color = if (selectedFriend?.id == friend.id) ShelfColors.xbox else ShelfColors.parchment
                                )
                            }
                        }
                        AccentButton(
                            text = stringResource(R.string.create_shared_library),
                            onClick = { selectedFriend?.let { viewModel.createShared(sharedName, it.id) } },
                            enabled = sharedName.length >= 2 && selectedFriend != null && !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    var mode by remember { mutableStateOf("login") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(state.baseUrl) }
    BackHandler { viewModel.closeScreen() }
    ScreenScaffold(stringResource(R.string.account_title), snackbar, viewModel) {
        OutlinedTextField(server, { server = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.server_url)) }, colors = dashboardFieldColors())
        GhostButton(stringResource(R.string.save_server), { viewModel.setBaseUrl(server) }, Modifier.fillMaxWidth())
        if (mode == "register") {
            OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.username)) }, colors = dashboardFieldColors())
            OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.email)) }, colors = dashboardFieldColors())
        } else if (mode == "reset") {
            OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.email)) }, colors = dashboardFieldColors())
            OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.reset_token)) }, colors = dashboardFieldColors())
        } else {
            OutlinedTextField(login, { login = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.login_id)) }, colors = dashboardFieldColors())
        }
        OutlinedTextField(
            password,
            { password = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.password)) },
            visualTransformation = PasswordVisualTransformation(),
            colors = dashboardFieldColors()
        )
        when (mode) {
            "register" -> AccentButton(stringResource(R.string.create_account), { viewModel.register(username, email, password) }, Modifier.fillMaxWidth(), !state.busy)
            "reset" -> {
                GhostButton(stringResource(R.string.send_reset), { viewModel.forgotPassword(email) }, Modifier.fillMaxWidth(), !state.busy)
                AccentButton(stringResource(R.string.reset_password), { viewModel.resetPassword(token, password) }, Modifier.fillMaxWidth(), !state.busy)
            }
            else -> AccentButton(stringResource(R.string.account_login), { viewModel.login(login, password) }, Modifier.fillMaxWidth(), !state.busy)
        }
        TextButton(onClick = { mode = if (mode == "login") "register" else "login" }) {
            Text(if (mode == "login") stringResource(R.string.create_account) else stringResource(R.string.account_login), color = ShelfColors.aero)
        }
        TextButton(onClick = { mode = "reset" }) {
            Text(stringResource(R.string.forgot_password), color = ShelfColors.mist)
        }
    }
}

@Composable
private fun ProfileScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel, self: Boolean) {
    val user = if (self) state.user else state.searchResult
    val stats = if (self) state.stats else state.searchStats
    var username by remember(user?.username) { mutableStateOf(user?.username.orEmpty()) }
    var bio by remember(user?.bio) { mutableStateOf(user?.bio.orEmpty()) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.uploadProfile("avatar", uri)
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.uploadProfile("cover", uri)
    }
    BackHandler { viewModel.closeScreen() }
    ScreenScaffold(stringResource(R.string.profile_title), snackbar, viewModel) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ShelfColors.blade)
                .clickable(enabled = self) { coverPicker.launch("image/*") }
        ) {
            CoverImage(file = null, title = user?.username.orEmpty(), modifier = Modifier.fillMaxSize(), remoteUrl = user?.coverUrl)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, ShelfColors.xbox, CircleShape)
                    .clickable(enabled = self) { avatarPicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (user?.avatarUrl != null) {
                    CoverImage(null, user.username, Modifier.fillMaxSize(), corner = 36.dp, remoteUrl = user.avatarUrl)
                } else {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = ShelfColors.xbox)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(user?.username.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                Text(user?.friendCode.orEmpty(), color = ShelfColors.aero)
                Text(formatDate(user?.createdAt ?: 0), color = ShelfColors.mist)
            }
        }
        if (!user?.bio.isNullOrBlank()) Text(user?.bio.orEmpty(), color = ShelfColors.mist)
        StatsRow(stats)
        if (self) {
            OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.username)) }, colors = dashboardFieldColors())
            OutlinedTextField(bio, { bio = it.take(180) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.bio)) }, colors = dashboardFieldColors())
            AccentButton(stringResource(R.string.save), { viewModel.saveProfile(username, bio) }, Modifier.fillMaxWidth(), !state.busy)
            GhostButton(stringResource(R.string.sync_now), { viewModel.syncNow() }, Modifier.fillMaxWidth(), !state.busy)
            GhostButton(stringResource(R.string.logout), { viewModel.logout() }, Modifier.fillMaxWidth(), !state.busy)
            TextButton(onClick = { viewModel.deleteAccount() }) {
                Text(stringResource(R.string.delete_account), color = ShelfColors.danger)
            }
        } else if (user != null) {
            if (state.searchIsFriend) {
                AccentButton(stringResource(R.string.view_library), { viewModel.openFriendLibrary(user.friendCode) }, Modifier.fillMaxWidth())
                GhostButton(stringResource(R.string.remove_friend), { viewModel.removeFriend(user.id) }, Modifier.fillMaxWidth())
            } else {
                AccentButton(stringResource(R.string.add_friend), { viewModel.requestFriend(user.friendCode) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FriendLibraryScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    BackHandler { viewModel.closeScreen() }
    val groups = listOf("PLAYING" to R.string.tab_playing, "PAUSED" to R.string.status_paused, "BACKLOG" to R.string.tab_backlog, "BEATEN" to R.string.tab_beat)
    DashboardBackground {
        Scaffold(containerColor = Color.Transparent, snackbarHost = { DashboardSnackbarHost(snackbar) }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Header(stringResource(R.string.friend_library), viewModel) }
                groups.forEach { (status, label) ->
                    val games = state.friendGames.filter { it.status == status }
                    if (games.isNotEmpty()) {
                        item { SectionTitle(stringResource(label)) }
                        items(games) { game ->
                            BladeCard(onClick = { viewModel.openFriendGame(game) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CoverImage(null, game.title, Modifier.size(48.dp, 64.dp), remoteUrl = game.coverUrl)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(game.title)
                                        Text(game.platform, color = ShelfColors.mist)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendGameScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    val game = state.friendGame ?: return
    var comment by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<String?>(null) }
    BackHandler { viewModel.closeScreen() }
    ScreenScaffold(game.title, snackbar, viewModel) {
        CoverImage(null, game.title, Modifier.size(140.dp, 186.dp).align(Alignment.CenterHorizontally), remoteUrl = game.coverUrl)
        Text(game.platform, color = ShelfColors.mist, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("${stringResource(R.string.rating)}: ${if (game.rating == 0) stringResource(R.string.rating_none) else stringResource(R.string.rating_value, game.rating)}")
        Text("${stringResource(R.string.field_shelf)}: ${game.status}")
        game.startedAt?.let { Text("${stringResource(R.string.started_at)}: ${formatDate(it)}", color = ShelfColors.mist) }
        game.finishedAt?.let { Text("${stringResource(R.string.finished_at)}: ${formatDate(it)}", color = ShelfColors.mist) }
        if (game.notes.isNotBlank()) Text(game.notes)
        SectionTitle(stringResource(R.string.comments))
        state.comments.forEach { item ->
            BladeCard {
                Text("${item.authorName} · ${formatDate(item.createdAt)}", color = ShelfColors.aero)
                Text(item.body)
                Row {
                    TextButton(onClick = { replyTo = item.id }) { Text(stringResource(R.string.reply), color = ShelfColors.xbox) }
                    if (item.mine) TextButton(onClick = { viewModel.deleteComment(item.id) }) { Text(stringResource(R.string.delete), color = ShelfColors.danger) }
                }
            }
        }
        OutlinedTextField(comment, { comment = it.take(500) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.write_comment)) }, colors = dashboardFieldColors())
        AccentButton(stringResource(R.string.send), {
            viewModel.addComment(comment, replyTo)
            comment = ""
            replyTo = null
        }, Modifier.fillMaxWidth(), comment.isNotBlank() && !state.busy)
    }
}

@Composable
private fun SharedListScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    BackHandler { viewModel.closeScreen() }
    ScreenScaffold(stringResource(R.string.play_together), snackbar, viewModel) {
        state.sharedLibraries.forEach { library ->
            BladeCard(onClick = { viewModel.openShared(library.id) }) { Text(library.name) }
        }
    }
}

@Composable
private fun SharedDetailScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    val library = state.sharedLibrary ?: return
    var title by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("PC") }
    var name by remember(library.name) { mutableStateOf(library.name) }
    BackHandler { viewModel.closeScreen() }
    ScreenScaffold(library.name, snackbar, viewModel) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.shared_library_name)) }, colors = dashboardFieldColors())
        GhostButton(stringResource(R.string.save), { viewModel.renameShared(name) }, Modifier.fillMaxWidth())
        Text(library.members.joinToString { it.username }, color = ShelfColors.mist)
        GhostButton(stringResource(R.string.shared_history), { viewModel.openHistory() }, Modifier.fillMaxWidth())
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_title)) }, colors = dashboardFieldColors())
        OutlinedTextField(platform, { platform = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_platform)) }, colors = dashboardFieldColors())
        AccentButton(stringResource(R.string.add_game), { viewModel.addSharedGame(title, platform); title = "" }, Modifier.fillMaxWidth(), title.isNotBlank())
        library.games.forEach { game ->
            BladeCard(onClick = { viewModel.openSharedGame(game) }) {
                Text(game.title)
                Text("${game.platform} · ${game.status}", color = ShelfColors.mist)
            }
        }
    }
}

@Composable
private fun SharedGameScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    val game = state.sharedGame ?: return
    var rating by remember { mutableIntStateOf(0) }
    var comment by remember { mutableStateOf("") }
    var memory by remember { mutableStateOf("") }
    BackHandler { viewModel.open(CloudScreen.SHARED_DETAIL) }
    ScreenScaffold(game.title, snackbar, viewModel) {
        Text("${game.platform} · ${game.status}", color = ShelfColors.mist)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("PLANNED", "PLAYING", "FINISHED", "ABANDONED").forEach { status ->
                TextButton(onClick = { viewModel.setSharedStatus(game.id, status) }) {
                    Text(status, color = if (game.status == status) ShelfColors.xbox else ShelfColors.mist)
                }
            }
        }
        OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_notes)) }, colors = dashboardFieldColors())
        Row {
            (1..5).forEach { star ->
                TextButton(onClick = { rating = star }) { Text("$star", color = if (star <= rating) ShelfColors.xbox else ShelfColors.mist) }
            }
        }
        AccentButton(stringResource(R.string.save), { viewModel.rateShared(rating, comment) }, Modifier.fillMaxWidth())
        state.sharedRatings.forEach { item ->
            Text("${item.optString("username")}: ${item.optInt("rating")}/5 ${item.optString("comment")}")
        }
        state.sharedComments.forEach { item ->
            BladeCard {
                Text("${item.authorName} · ${formatDate(item.createdAt)}", color = ShelfColors.aero)
                Text(item.body)
            }
        }
        OutlinedTextField(memory, { memory = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.write_comment)) }, colors = dashboardFieldColors())
        GhostButton(stringResource(R.string.send), { viewModel.commentShared(memory); memory = "" }, Modifier.fillMaxWidth(), memory.isNotBlank())
        TextButton(onClick = { viewModel.removeSharedGame(game.id) }) { Text(stringResource(R.string.action_drop), color = ShelfColors.danger) }
    }
}

@Composable
private fun HistoryScreen(state: CloudUiState, snackbar: SnackbarHostState, viewModel: CloudViewModel) {
    BackHandler { viewModel.open(CloudScreen.SHARED_DETAIL) }
    ScreenScaffold(stringResource(R.string.shared_history), snackbar, viewModel) {
        state.history.forEach { game ->
            BladeCard {
                Text(game.title, style = MaterialTheme.typography.titleMedium)
                game.finishedAt?.let { Text(formatDate(it), color = ShelfColors.mist) }
                game.playtimeMinutes?.let { Text("$it min", color = ShelfColors.aero) }
            }
        }
    }
}

@Composable
private fun SyncChoiceDialog(viewModel: CloudViewModel) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        containerColor = ShelfColors.inkRaised,
        title = { Text(stringResource(R.string.sync_conflict_title), color = ShelfColors.parchment) },
        text = { Text(stringResource(R.string.sync_conflict_body), color = ShelfColors.mist) },
        confirmButton = {
            TextButton(onClick = { viewModel.resolveSync(SyncChoice.MERGE) }) {
                Text(stringResource(R.string.sync_merge), color = ShelfColors.xbox)
            }
        },
        dismissButton = {
            Column {
                TextButton(onClick = { viewModel.resolveSync(SyncChoice.KEEP_LOCAL) }) {
                    Text(stringResource(R.string.sync_keep_local), color = ShelfColors.parchment)
                }
                TextButton(onClick = { viewModel.resolveSync(SyncChoice.KEEP_CLOUD) }) {
                    Text(stringResource(R.string.sync_keep_cloud), color = ShelfColors.parchment)
                }
            }
        }
    )
}

@Composable
private fun ScreenScaffold(title: String, snackbar: SnackbarHostState, viewModel: CloudViewModel, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    DashboardBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = ShelfColors.parchment,
            snackbarHost = { DashboardSnackbarHost(snackbar) }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Header(title, viewModel)
                content()
            }
        }
    }
}

@Composable
private fun Header(title: String, viewModel: CloudViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { viewModel.closeScreen() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = ShelfColors.parchment)
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ProfileHeader(user: CloudUser?, onClick: () -> Unit) {
    BladeCard(onClick = onClick) {
        Text(user?.username.orEmpty(), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.open_profile), color = ShelfColors.aero)
    }
}

@Composable
private fun StatsRow(stats: LibraryStats) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Stat(stringResource(R.string.stat_total), stats.total)
        Stat(stringResource(R.string.tab_playing), stats.playing)
        Stat(stringResource(R.string.tab_backlog), stats.backlog)
        Stat(stringResource(R.string.tab_beat), stats.beaten)
    }
}

@Composable
private fun Stat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.titleLarge, color = ShelfColors.xbox)
        Text(label, color = ShelfColors.mist, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BladeCard(onClick: (() -> Unit)? = null, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ShelfColors.panel)
            .border(1.dp, ShelfColors.line, RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = ShelfColors.aero, style = MaterialTheme.typography.titleMedium)
}

private fun copyText(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("code", value))
}

private fun formatDate(value: Long): String =
    if (value <= 0L) "" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(value))
