package com.beatmygames.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatmygames.DashboardSnackbarHost
import com.beatmygames.R
import com.beatmygames.data.Game
import com.beatmygames.data.GameStatus
import com.beatmygames.ui.LibraryView
import com.beatmygames.ui.ShelfTab
import com.beatmygames.ui.ShelfUiState
import com.beatmygames.ui.localizedLabel
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.DashboardBackground
import com.beatmygames.ui.components.GlossAddButton
import com.beatmygames.ui.components.IconTile
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.components.tileBorder
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.rememberReduceMotion
import com.beatmygames.ui.theme.statusColor
import java.io.File

@Composable
fun ShelfScreen(
    state: ShelfUiState,
    snackbarHostState: SnackbarHostState,
    coverOf: (Game) -> File?,
    onTab: (ShelfTab) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Game) -> Unit,
    onOpenPage: (Game) -> Unit,
    onQuery: (String) -> Unit,
    onView: (LibraryView) -> Unit,
    onPlatform: (String?) -> Unit,
    onSocial: () -> Unit = {},
    onAccount: () -> Unit = {},
    socialSelected: Boolean = false
) {
    val games = state.visibleGames()
    val tabGames = state.tabGames()
    val platforms = state.platformsInTab()

    DashboardBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = ShelfColors.parchment,
                snackbarHost = { DashboardSnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!wide) {
                        ShelfNavBar(
                            tab = state.tab,
                            socialSelected = socialSelected,
                            onTab = onTab,
                            onSocial = onSocial
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (wide) {
                        ShelfNavRail(
                            tab = state.tab,
                            socialSelected = socialSelected,
                            onTab = onTab,
                            onSocial = onSocial,
                            onAdd = onAdd
                        )
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        ShelfHeader(
                            tab = state.tab,
                            count = tabGames.size,
                            query = state.query,
                            view = state.view,
                            showAdd = !wide,
                            onAdd = onAdd,
                            onQuery = onQuery,
                            onView = onView,
                            onAccount = onAccount
                        )
                        if (platforms.size > 1) {
                            PlatformFilters(
                                platforms = platforms,
                                selected = state.platformFilter,
                                onPlatform = onPlatform
                            )
                        }
                        when {
                            tabGames.isEmpty() -> EmptyShelf(
                                tab = state.tab,
                                onAdd = onAdd,
                                modifier = Modifier.weight(1f)
                            )
                            games.isEmpty() -> EmptySearch(
                                query = state.query,
                                platform = state.platformFilter,
                                modifier = Modifier.weight(1f)
                            )
                            state.view == LibraryView.GRID -> GameGrid(
                                games = games,
                                selectedId = state.selectedGameId,
                                coverOf = coverOf,
                                onOpen = onOpen,
                                onOpenPage = onOpenPage,
                                modifier = Modifier.weight(1f)
                            )
                            else -> GameList(
                                games = games,
                                selectedId = state.selectedGameId,
                                coverOf = coverOf,
                                onOpen = onOpen,
                                onOpenPage = onOpenPage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfHeader(
    tab: ShelfTab,
    count: Int,
    query: String,
    view: LibraryView,
    showAdd: Boolean,
    onAdd: () -> Unit,
    onQuery: (String) -> Unit,
    onView: (LibraryView) -> Unit,
    onAccount: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ShelfColors.panel)
            .border(1.dp, ShelfColors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = ShelfColors.parchment
                )
                Text(
                    text = stringResource(R.string.tab_count, tab.localizedLabel(), count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShelfColors.aero
                )
            }
            IconTile(
                selected = view == LibraryView.GRID,
                onClick = { onView(LibraryView.GRID) },
                contentDescription = stringResource(R.string.view_grid)
            ) {
                Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = stringResource(R.string.view_grid),
                    tint = if (view == LibraryView.GRID) ShelfColors.onAccent else ShelfColors.parchment,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            IconTile(
                selected = view == LibraryView.LIST,
                onClick = { onView(LibraryView.LIST) },
                contentDescription = stringResource(R.string.view_list)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ViewList,
                    contentDescription = stringResource(R.string.view_list),
                    tint = if (view == LibraryView.LIST) ShelfColors.onAccent else ShelfColors.parchment,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconTile(
                selected = false,
                onClick = onAccount,
                contentDescription = stringResource(R.string.settings_title)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = ShelfColors.parchment,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (showAdd) {
                Spacer(Modifier.width(8.dp))
                GlossAddButton(onClick = onAdd)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_library)) },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = ShelfColors.aero)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search), tint = ShelfColors.mist)
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(8.dp),
            colors = dashboardFieldColors()
        )
    }
}

@Composable
private fun PlatformFilters(
    platforms: List<String>,
    selected: String?,
    onPlatform: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PlatformChip(label = stringResource(R.string.filter_all), selected = selected == null, onClick = { onPlatform(null) })
        platforms.forEach { platform ->
            PlatformChip(
                label = platform,
                selected = selected == platform,
                onClick = { onPlatform(if (selected == platform) null else platform) }
            )
        }
    }
}

@Composable
private fun PlatformChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ShelfColors.blade.copy(alpha = 0.35f),
            labelColor = ShelfColors.mist,
            selectedContainerColor = ShelfColors.xbox.copy(alpha = 0.22f),
            selectedLabelColor = ShelfColors.parchment
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ShelfColors.line,
            selectedBorderColor = ShelfColors.xbox
        )
    )
}

@Composable
private fun GameGrid(
    games: List<Game>,
    selectedId: Long?,
    coverOf: (Game) -> File?,
    onOpen: (Game) -> Unit,
    onOpenPage: (Game) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val minTile = when {
            maxWidth < 360.dp -> 104.dp
            maxWidth < 600.dp -> 108.dp
            else -> 120.dp
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minTile),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(games, key = { it.id }) { game ->
                GameTile(
                    game = game,
                    cover = coverOf(game),
                    selected = game.id == selectedId,
                    onClick = { onOpen(game) },
                    onLongClick = { onOpenPage(game) }
                )
            }
        }
    }
}

@Composable
private fun GameList(
    games: List<Game>,
    selectedId: Long?,
    coverOf: (Game) -> File?,
    onOpen: (Game) -> Unit,
    onOpenPage: (Game) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(games, key = { it.id }) { game ->
            GameRow(
                game = game,
                cover = coverOf(game),
                selected = game.id == selectedId,
                onClick = { onOpen(game) },
                onLongClick = { onOpenPage(game) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameTile(
    game: Game,
    cover: File?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val scale = if (!reduceMotion && (pressed || hovered)) 0.98f else 1f
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> ShelfColors.xbox
            hovered || pressed -> ShelfColors.aero
            else -> ShelfColors.line
        },
        animationSpec = tween(if (reduceMotion) 0 else 140),
        label = "tileBorder"
    )
    Column(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = if (selected || hovered || pressed) 2.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            CoverImage(
                file = cover,
                title = game.title,
                modifier = Modifier.fillMaxSize(),
                corner = 10.dp
            )
            if (game.status == GameStatus.PAUSED) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ShelfColors.ink.copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = null,
                        tint = ShelfColors.paused,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(stringResource(R.string.paused_badge), color = ShelfColors.paused, fontSize = 10.sp)
                }
            }
        }
        Text(
            text = game.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) ShelfColors.xbox else ShelfColors.parchment
        )
        Text(
            text = game.platform,
            style = MaterialTheme.typography.bodySmall,
            color = ShelfColors.mist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameRow(
    game: Game,
    cover: File?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ShelfColors.blade.copy(alpha = 0.45f))
            .tileBorder(selected = selected, hovered = hovered || pressed)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(
            file = cover,
            title = game.title,
            modifier = Modifier.size(width = 56.dp, height = 74.dp),
            corner = 6.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) ShelfColors.xbox else ShelfColors.parchment
            )
            Text(
                text = game.platform,
                style = MaterialTheme.typography.bodySmall,
                color = ShelfColors.mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (game.rating > 0) {
                Text(
                    text = stringResource(R.string.rating_value, game.rating),
                    color = ShelfColors.xbox,
                    fontSize = 12.sp
                )
            }
            if (game.status == GameStatus.PAUSED) {
                Text(stringResource(R.string.paused_badge), color = ShelfColors.paused, fontSize = 12.sp)
            } else if (game.notes.isNotBlank()) {
                Text(
                    text = game.notes.replace('\n', ' '),
                    style = MaterialTheme.typography.bodySmall,
                    color = ShelfColors.mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = game.status.localizedLabel(),
            style = MaterialTheme.typography.labelLarge,
            color = statusColor(game.status)
        )
    }
}

@Composable
private fun EmptyShelf(tab: ShelfTab, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val title = stringResource(
        when (tab) {
            ShelfTab.PLAYING -> R.string.empty_playing_title
            ShelfTab.BACKLOG -> R.string.empty_backlog_title
            ShelfTab.BEAT -> R.string.empty_beat_title
        }
    )
    val body = stringResource(
        when (tab) {
            ShelfTab.PLAYING -> R.string.empty_playing_body
            ShelfTab.BACKLOG -> R.string.empty_backlog_body
            ShelfTab.BEAT -> R.string.empty_beat_body
        }
    )
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ShelfColors.blade.copy(alpha = 0.45f))
                .border(1.dp, ShelfColors.line, RoundedCornerShape(12.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ShelfColors.parchment,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = ShelfColors.mist,
                textAlign = TextAlign.Center
            )
            AccentButton(
                text = stringResource(R.string.add_game),
                onClick = onAdd,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun EmptySearch(query: String, platform: String?, modifier: Modifier = Modifier) {
    val detail = when {
        query.isNotBlank() && platform != null ->
            stringResource(R.string.empty_search_query_platform, query, platform)
        query.isNotBlank() -> stringResource(R.string.empty_search_query, query)
        platform != null -> stringResource(R.string.empty_search_platform)
        else -> stringResource(R.string.empty_search_filters)
    }
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ShelfColors.blade.copy(alpha = 0.45f))
                .border(1.dp, ShelfColors.line, RoundedCornerShape(12.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.empty_filter_title),
                style = MaterialTheme.typography.titleLarge,
                color = ShelfColors.parchment,
                textAlign = TextAlign.Center
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = ShelfColors.mist,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ShelfNavBar(
    tab: ShelfTab,
    socialSelected: Boolean = false,
    onTab: (ShelfTab) -> Unit,
    onSocial: () -> Unit = {}
) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ShelfColors.line)
        )
        NavigationBar(
            containerColor = ShelfColors.inkRaised.copy(alpha = 0.94f),
            tonalElevation = 0.dp
        ) {
            ShelfNavItem(
                selected = !socialSelected && tab == ShelfTab.PLAYING,
                label = ShelfTab.PLAYING.localizedLabel(),
                icon = Icons.Filled.PlayArrow,
                onClick = { onTab(ShelfTab.PLAYING) }
            )
            ShelfNavItem(
                selected = !socialSelected && tab == ShelfTab.BACKLOG,
                label = ShelfTab.BACKLOG.localizedLabel(),
                icon = Icons.Filled.Bookmark,
                onClick = { onTab(ShelfTab.BACKLOG) }
            )
            ShelfNavItem(
                selected = !socialSelected && tab == ShelfTab.BEAT,
                label = ShelfTab.BEAT.localizedLabel(),
                icon = Icons.Filled.CheckCircle,
                onClick = { onTab(ShelfTab.BEAT) }
            )
            ShelfNavItem(
                selected = socialSelected,
                label = stringResource(R.string.tab_social),
                icon = Icons.Filled.People,
                onClick = onSocial
            )
        }
    }
}

@Composable
private fun ShelfNavRail(
    tab: ShelfTab,
    socialSelected: Boolean,
    onTab: (ShelfTab) -> Unit,
    onSocial: () -> Unit,
    onAdd: () -> Unit
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = ShelfColors.inkRaised.copy(alpha = 0.88f),
        header = {
            GlossAddButton(onClick = onAdd, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
        }
    ) {
        ShelfRailItem(
            selected = !socialSelected && tab == ShelfTab.PLAYING,
            label = ShelfTab.PLAYING.localizedLabel(),
            icon = Icons.Filled.PlayArrow,
            onClick = { onTab(ShelfTab.PLAYING) }
        )
        ShelfRailItem(
            selected = !socialSelected && tab == ShelfTab.BACKLOG,
            label = ShelfTab.BACKLOG.localizedLabel(),
            icon = Icons.Filled.Bookmark,
            onClick = { onTab(ShelfTab.BACKLOG) }
        )
        ShelfRailItem(
            selected = !socialSelected && tab == ShelfTab.BEAT,
            label = ShelfTab.BEAT.localizedLabel(),
            icon = Icons.Filled.CheckCircle,
            onClick = { onTab(ShelfTab.BEAT) }
        )
        ShelfRailItem(
            selected = socialSelected,
            label = stringResource(R.string.tab_social),
            icon = Icons.Filled.People,
            onClick = onSocial
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ShelfNavItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(imageVector = icon, contentDescription = null)
        },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = ShelfColors.onAccent,
            selectedTextColor = ShelfColors.xbox,
            indicatorColor = ShelfColors.xbox,
            unselectedIconColor = ShelfColors.mist,
            unselectedTextColor = ShelfColors.mist
        )
    )
}

@Composable
private fun ShelfRailItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(imageVector = icon, contentDescription = null)
        },
        label = { Text(label) },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = ShelfColors.onAccent,
            selectedTextColor = ShelfColors.xbox,
            indicatorColor = ShelfColors.xbox,
            unselectedIconColor = ShelfColors.mist,
            unselectedTextColor = ShelfColors.mist
        )
    )
}
