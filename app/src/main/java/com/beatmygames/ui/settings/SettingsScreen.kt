package com.beatmygames.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.beatmygames.R
import com.beatmygames.data.ThemeSettings
import com.beatmygames.data.ra.RaSettings
import com.beatmygames.ui.components.AccentButton
import com.beatmygames.ui.components.DashboardBackground
import com.beatmygames.ui.components.GhostButton
import com.beatmygames.ui.components.dashboardFieldColors
import com.beatmygames.ui.theme.ShelfColors
import com.beatmygames.ui.theme.ThemeCatalog
import java.io.File

@Composable
fun SettingsScreen(
    settings: ThemeSettings,
    background: File?,
    raSettings: RaSettings,
    raBusy: Boolean,
    raMessage: String?,
    onBack: () -> Unit,
    onAccount: () -> Unit,
    onDark: (Boolean) -> Unit,
    onPalette: (String) -> Unit,
    onPickBackground: (android.net.Uri) -> Unit,
    onClearBackground: () -> Unit,
    onSaveRa: (Boolean, String, String) -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickBackground(uri)
    }
    var raEnabled by remember(raSettings.enabled) { mutableStateOf(raSettings.enabled) }
    var raUsername by remember(raSettings.username) { mutableStateOf(raSettings.username) }
    var raApiKey by remember(raSettings.apiKey) { mutableStateOf(raSettings.apiKey) }
    val uriHandler = LocalUriHandler.current
    BackHandler(onBack = onBack)
    DashboardBackground {
        Scaffold(containerColor = Color.Transparent, contentColor = ShelfColors.parchment) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = ShelfColors.parchment
                        )
                    }
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
                }

                SettingsCard {
                    Text(stringResource(R.string.account_title), color = ShelfColors.aero)
                    Text(stringResource(R.string.settings_account_help), color = ShelfColors.mist)
                    AccentButton(
                        text = stringResource(R.string.settings_open_account),
                        onClick = onAccount,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SettingsCard {
                    Text(stringResource(R.string.ra_title), color = ShelfColors.aero)
                    Text(stringResource(R.string.ra_settings_help), color = ShelfColors.mist)
                    Text(stringResource(R.string.ra_step_1), color = ShelfColors.mist)
                    Text(stringResource(R.string.ra_step_2), color = ShelfColors.mist)
                    Text(stringResource(R.string.ra_step_3), color = ShelfColors.mist)
                    Text(stringResource(R.string.ra_step_4), color = ShelfColors.mist)
                    GhostButton(
                        text = stringResource(R.string.ra_open_panel),
                        onClick = { uriHandler.openUri("https://retroachievements.org/controlpanel.php") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ra_enable), color = ShelfColors.parchment)
                        Switch(
                            checked = raEnabled,
                            onCheckedChange = { raEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ShelfColors.parchment,
                                checkedTrackColor = ShelfColors.xbox,
                                uncheckedThumbColor = ShelfColors.mist,
                                uncheckedTrackColor = ShelfColors.blade
                            )
                        )
                    }
                    OutlinedTextField(
                        value = raUsername,
                        onValueChange = { raUsername = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.ra_username)) },
                        singleLine = true,
                        enabled = raEnabled && !raBusy,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        shape = RoundedCornerShape(8.dp),
                        colors = dashboardFieldColors()
                    )
                    OutlinedTextField(
                        value = raApiKey,
                        onValueChange = { raApiKey = it.take(64) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.ra_api_key)) },
                        singleLine = true,
                        enabled = raEnabled && !raBusy,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(8.dp),
                        colors = dashboardFieldColors()
                    )
                    if (!raMessage.isNullOrBlank()) {
                        Text(raMessage, color = ShelfColors.aero)
                    }
                    AccentButton(
                        text = stringResource(R.string.ra_save),
                        onClick = { onSaveRa(raEnabled, raUsername, raApiKey) },
                        enabled = !raBusy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SettingsCard {
                    Text(stringResource(R.string.settings_appearance), color = ShelfColors.aero)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeChip(
                            text = stringResource(R.string.settings_dark),
                            selected = settings.dark,
                            onClick = { onDark(true) },
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            text = stringResource(R.string.settings_light),
                            selected = !settings.dark,
                            onClick = { onDark(false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsCard {
                    Text(stringResource(R.string.settings_palette), color = ShelfColors.aero)
                    ThemeCatalog.families.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { family ->
                                val palette = if (settings.dark) family.dark else family.light
                                val selected = settings.paletteId == family.id
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.blade)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) palette.xbox else palette.line,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onPalette(family.id) }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Swatch(palette.ink)
                                        Swatch(palette.xbox)
                                        Swatch(palette.aero)
                                    }
                                    Text(
                                        text = paletteName(family.id),
                                        color = palette.parchment,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                SettingsCard {
                    Text(stringResource(R.string.settings_background), color = ShelfColors.aero)
                    Text(stringResource(R.string.settings_background_help), color = ShelfColors.mist)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShelfColors.blade)
                            .border(1.dp, ShelfColors.line, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (background != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(background)
                                    .memoryCacheKey("${background.absolutePath}:${background.lastModified()}")
                                    .diskCacheKey("${background.absolutePath}:${background.lastModified()}")
                                    .build(),
                                contentDescription = stringResource(R.string.settings_background),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(stringResource(R.string.settings_background_empty), color = ShelfColors.mist)
                        }
                    }
                    AccentButton(
                        text = stringResource(R.string.settings_pick_background),
                        onClick = { picker.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (background != null) {
                        GhostButton(
                            text = stringResource(R.string.settings_clear_background),
                            onClick = onClearBackground,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ShelfColors.panel)
            .border(1.dp, ShelfColors.line, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
private fun ModeChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) ShelfColors.xbox else ShelfColors.blade)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) ShelfColors.onAccent else ShelfColors.parchment)
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
    )
}

@Composable
private fun paletteName(id: String): String = stringResource(
    when (id) {
        "aero" -> R.string.theme_aero
        "threeds" -> R.string.theme_threeds
        "oled" -> R.string.theme_oled
        "gameboy" -> R.string.theme_gameboy
        "playstation" -> R.string.theme_playstation
        "crimson" -> R.string.theme_crimson
        "gold" -> R.string.theme_gold
        else -> R.string.theme_xbox
    }
)
