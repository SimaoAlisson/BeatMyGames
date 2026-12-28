package com.beatmygames.ui.editor

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.beatmygames.DashboardSnackbarHost
import com.beatmygames.R
import com.beatmygames.data.CoverCandidate
import com.beatmygames.data.GameStatus
import com.beatmygames.ui.EditorState
import com.beatmygames.ui.Platforms
import com.beatmygames.ui.localizedLabel
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.BladeLabel
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.DashboardBackground
import com.beatmygames.ui.components.DashboardLoader
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.theme.ShelfColors
import java.io.File

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorState,
    preview: File?,
    snackbarHostState: SnackbarHostState,
    onChange: (EditorState) -> Unit,
    onImagePicked: (Uri) -> Unit,
    onRemoveCover: () -> Unit,
    onCameraUri: () -> Uri,
    onOpenCoverSearch: () -> Unit,
    onCoverSearchQuery: (String) -> Unit,
    onSearchCovers: () -> Unit,
    onPickRemoteCover: (CoverCandidate) -> Unit,
    onCloseCoverSearch: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = {
        if (state.coverSearch != null) onCloseCoverSearch() else onClose()
    })

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImagePicked(uri)
    }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val raw = cameraUri
        if (saved && raw != null) onImagePicked(Uri.parse(raw))
    }

    val titleError = state.showErrors && state.title.isBlank()
    val platformError = state.showErrors && state.resolvedPlatform().isEmpty()
    val shelves = listOf(GameStatus.BACKLOG, GameStatus.PLAYING, GameStatus.BEATEN)
    val selectedShelf = when (state.status) {
        GameStatus.BACKLOG -> 0
        GameStatus.PLAYING, GameStatus.PAUSED -> 1
        GameStatus.BEATEN -> 2
    }

    DashboardBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = ShelfColors.parchment,
            snackbarHost = { DashboardSnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, enabled = !state.saving) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = ShelfColors.parchment
                        )
                    }
                    Text(
                        text = stringResource(if (state.editing) R.string.edit_game else R.string.new_game),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onSave, enabled = !state.saving) {
                        if (state.saving) {
                            DashboardLoader(modifier = Modifier.size(18.dp))
                        } else {
                            Text(stringResource(R.string.save), color = ShelfColors.xbox)
                        }
                    }
                }

                CoverImage(
                    file = preview,
                    title = state.title.ifBlank { "?" },
                    modifier = Modifier
                        .size(width = 156.dp, height = 208.dp)
                        .align(Alignment.CenterHorizontally),
                    corner = 10.dp
                )
                AccentButton(
                    text = stringResource(if (preview == null) R.string.search_cover else R.string.search_another_cover),
                    onClick = onOpenCoverSearch,
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = !state.saving,
                        onClick = {
                            gallery.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        }
                    ) {
                        Text(stringResource(R.string.gallery), color = ShelfColors.aero)
                    }
                    TextButton(
                        enabled = !state.saving,
                        onClick = {
                            val uri = onCameraUri()
                            cameraUri = uri.toString()
                            camera.launch(uri)
                        }
                    ) {
                        Icon(
                            Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            tint = ShelfColors.aero,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp)
                        )
                        Text(stringResource(R.string.take_photo), color = ShelfColors.aero)
                    }
                }
                if (preview != null) {
                    TextButton(
                        onClick = onRemoveCover,
                        enabled = !state.saving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.remove_cover), color = ShelfColors.danger)
                    }
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = { onChange(state.copy(title = it.take(120), showErrors = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.field_title)) },
                    placeholder = { Text(stringResource(R.string.hint_game_name)) },
                    singleLine = true,
                    enabled = !state.saving,
                    isError = titleError,
                    supportingText = if (titleError) {
                        { Text(stringResource(R.string.error_title)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(8.dp),
                    colors = dashboardFieldColors()
                )

                BladeLabel(stringResource(R.string.field_platform))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Platforms.presets.forEach { preset ->
                        FilterChip(
                            selected = !state.customPlatform && state.platform == preset,
                            onClick = {
                                onChange(
                                    state.copy(
                                        customPlatform = false,
                                        platform = preset,
                                        showErrors = false
                                    )
                                )
                            },
                            enabled = !state.saving,
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ShelfColors.blade.copy(alpha = 0.35f),
                                labelColor = ShelfColors.mist,
                                selectedContainerColor = ShelfColors.xbox.copy(alpha = 0.22f),
                                selectedLabelColor = ShelfColors.parchment
                            )
                        )
                    }
                    FilterChip(
                        selected = state.customPlatform,
                        onClick = { onChange(state.copy(customPlatform = true, showErrors = false)) },
                        enabled = !state.saving,
                        label = { Text(stringResource(R.string.platform_other)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ShelfColors.blade.copy(alpha = 0.35f),
                            labelColor = ShelfColors.mist,
                            selectedContainerColor = ShelfColors.xbox.copy(alpha = 0.22f),
                            selectedLabelColor = ShelfColors.parchment
                        )
                    )
                }
                if (state.customPlatform) {
                    OutlinedTextField(
                        value = state.customPlatformText,
                        onValueChange = {
                            onChange(state.copy(customPlatformText = it.take(40), showErrors = false))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.hint_which_platform)) },
                        singleLine = true,
                        enabled = !state.saving,
                        isError = platformError,
                        supportingText = if (platformError) {
                            { Text(stringResource(R.string.error_platform)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(8.dp),
                        colors = dashboardFieldColors()
                    )
                }

                BladeLabel(stringResource(R.string.field_shelf))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    shelves.forEachIndexed { index, status ->
                        SegmentedButton(
                            selected = selectedShelf == index,
                            onClick = {
                                val next = when (status) {
                                    GameStatus.PLAYING ->
                                        if (state.status == GameStatus.PAUSED) GameStatus.PAUSED else GameStatus.PLAYING
                                    else -> status
                                }
                                onChange(state.copy(status = next))
                            },
                            enabled = !state.saving,
                            shape = SegmentedButtonDefaults.itemShape(index, shelves.size),
                            icon = {},
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = ShelfColors.xbox,
                                activeContentColor = ShelfColors.onAccent,
                                inactiveContainerColor = ShelfColors.blade.copy(alpha = 0.35f),
                                inactiveContentColor = ShelfColors.mist
                            ),
                            label = { Text(status.localizedLabel()) }
                        )
                    }
                }
                if (state.editing && (state.status == GameStatus.PLAYING || state.status == GameStatus.PAUSED)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShelfColors.blade.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.status_paused), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(R.string.paused_stays_playing),
                                style = MaterialTheme.typography.bodySmall,
                                color = ShelfColors.mist
                            )
                        }
                        Switch(
                            checked = state.status == GameStatus.PAUSED,
                            enabled = !state.saving,
                            onCheckedChange = { checked ->
                                onChange(
                                    state.copy(
                                        status = if (checked) GameStatus.PAUSED else GameStatus.PLAYING
                                    )
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ShelfColors.parchment,
                                checkedTrackColor = ShelfColors.paused,
                                uncheckedThumbColor = ShelfColors.mist,
                                uncheckedTrackColor = ShelfColors.blade
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { onChange(state.copy(notes = it.take(2000))) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.field_notes)) },
                    placeholder = { Text(stringResource(R.string.hint_notes)) },
                    minLines = 4,
                    enabled = !state.saving,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(8.dp),
                    colors = dashboardFieldColors()
                )
            }
        }
    }

    state.coverSearch?.let { search ->
        CoverSearchSheet(
            state = search,
            onQueryChange = onCoverSearchQuery,
            onSearch = onSearchCovers,
            onPick = onPickRemoteCover,
            onDismiss = onCloseCoverSearch
        )
    }
}
