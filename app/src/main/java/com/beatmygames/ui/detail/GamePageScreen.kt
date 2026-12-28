package com.beatmygames.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beatmygames.DashboardSnackbarHost
import com.beatmygames.R
import com.beatmygames.data.Game
import com.beatmygames.data.ra.RaLoadState
import com.beatmygames.ui.GamePageState
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.BladeLabel
import com.beatmygames.ui.components.CoverImage
import com.beatmygames.ui.components.DashboardBackground
import com.beatmygames.ui.components.GhostButton
import com.beatmygames.ui.components.StatusPill
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.localizedLabel
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.statusColor
import java.io.File

@Composable
fun GamePageScreen(
    game: Game,
    page: GamePageState,
    cover: File?,
    ra: RaLoadState,
    snackbarHostState: SnackbarHostState,
    onChange: (GamePageState) -> Unit,
    onSave: () -> Unit,
    onCopied: () -> Unit,
    onInvalidLink: () -> Unit,
    onEdit: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val links = page.savedLinks()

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
                    IconButton(onClick = onClose, enabled = !page.saving) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = ShelfColors.parchment
                        )
                    }
                    Text(
                        text = stringResource(R.string.game_page),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onSave, enabled = !page.saving) {
                        Text(stringResource(R.string.save), color = ShelfColors.xbox)
                    }
                }

                CoverImage(
                    file = cover,
                    title = game.title,
                    modifier = Modifier
                        .size(width = 156.dp, height = 208.dp)
                        .align(Alignment.CenterHorizontally)
                        .border(2.dp, ShelfColors.xbox.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                    corner = 10.dp
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = game.platform,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShelfColors.mist,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                StatusPill(
                    text = game.status.localizedLabel(),
                    color = statusColor(game.status),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                RetroAchievementsSection(state = ra)

                BladeLabel(stringResource(R.string.rating))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        Icon(
                            imageVector = if (star <= page.rating) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = stringResource(R.string.rate_stars, star),
                            tint = if (star <= page.rating) ShelfColors.xbox else ShelfColors.mist,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable(enabled = !page.saving) {
                                    onChange(page.copy(rating = if (page.rating == star) 0 else star))
                                }
                                .padding(4.dp)
                        )
                    }
                    Text(
                        text = if (page.rating == 0) {
                            stringResource(R.string.rating_none)
                        } else {
                            stringResource(R.string.rating_value, page.rating)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShelfColors.mist,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                OutlinedTextField(
                    value = page.notes,
                    onValueChange = { onChange(page.copy(notes = it.take(2000))) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.field_notes)) },
                    placeholder = { Text(stringResource(R.string.hint_notes)) },
                    minLines = 4,
                    enabled = !page.saving,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(8.dp),
                    colors = dashboardFieldColors()
                )

                BladeLabel(stringResource(R.string.host_links))
                Text(
                    text = stringResource(R.string.host_links_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = ShelfColors.mist
                )
                OutlinedTextField(
                    value = page.downloadUrl,
                    onValueChange = { onChange(page.copy(downloadUrl = it.take(500), linkError = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.download_link)) },
                    placeholder = { Text(stringResource(R.string.download_link_hint)) },
                    singleLine = true,
                    enabled = !page.saving,
                    isError = page.linkError,
                    supportingText = if (page.linkError) {
                        { Text(stringResource(R.string.link_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(8.dp),
                    colors = dashboardFieldColors()
                )
                if (page.downloadUrl.isNotBlank()) {
                    LinkActions(
                        onCopy = {
                            copyLink(context, page.downloadUrl)
                            onCopied()
                        },
                        onOpen = {
                            if (!openLink(context, page.downloadUrl)) onInvalidLink()
                        }
                    )
                }

                OutlinedTextField(
                    value = page.newBackupLink,
                    onValueChange = { onChange(page.copy(newBackupLink = it.take(500), linkError = false)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.backup_link)) },
                    placeholder = { Text(stringResource(R.string.backup_link_hint)) },
                    singleLine = true,
                    enabled = !page.saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(8.dp),
                    colors = dashboardFieldColors()
                )
                GhostButton(
                    text = stringResource(R.string.add_link),
                    onClick = {
                        val normalized = normalizeUrl(page.newBackupLink)
                        if (normalized == null) {
                            onChange(page.copy(linkError = true))
                            onInvalidLink()
                        } else {
                            val next = (links + normalized).distinct()
                            onChange(
                                page.copy(
                                    backupLinks = next.joinToString("\n"),
                                    newBackupLink = "",
                                    linkError = false
                                )
                            )
                        }
                    },
                    enabled = !page.saving && page.newBackupLink.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (links.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_links),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShelfColors.mist
                    )
                } else {
                    links.forEach { url ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ShelfColors.blade.copy(alpha = 0.45f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = url,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinkActions(
                                onCopy = {
                                    copyLink(context, url)
                                    onCopied()
                                },
                                onOpen = {
                                    if (!openLink(context, url)) onInvalidLink()
                                }
                            )
                            TextButton(
                                onClick = {
                                    onChange(
                                        page.copy(
                                            backupLinks = links.filterNot { it == url }.joinToString("\n")
                                        )
                                    )
                                },
                                enabled = !page.saving
                            ) {
                                Text(stringResource(R.string.remove_link), color = ShelfColors.danger)
                            }
                        }
                    }
                }

                AccentButton(
                    text = stringResource(R.string.save_game_page),
                    onClick = onSave,
                    enabled = !page.saving,
                    modifier = Modifier.fillMaxWidth()
                )
                GhostButton(
                    text = stringResource(R.string.action_edit),
                    onClick = onEdit,
                    enabled = !page.saving,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LinkActions(
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GhostButton(
            text = stringResource(R.string.copy_link),
            onClick = onCopy,
            modifier = Modifier.weight(1f)
        )
        AccentButton(
            text = stringResource(R.string.open_link),
            onClick = onOpen,
            modifier = Modifier.weight(1f)
        )
    }
}

internal fun GamePageState.savedLinks(): List<String> =
    backupLinks.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

internal fun normalizeUrl(raw: String): String? {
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

private fun copyLink(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("link", url))
}

private fun openLink(context: Context, raw: String): Boolean {
    val url = normalizeUrl(raw) ?: return false
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess
}
