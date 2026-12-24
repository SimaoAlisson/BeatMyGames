package com.beatmygames.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.beatmygames.R
import com.beatmygames.data.GameStatus

@StringRes
fun ShelfTab.labelRes(): Int = when (this) {
    ShelfTab.PLAYING -> R.string.tab_playing
    ShelfTab.BACKLOG -> R.string.tab_backlog
    ShelfTab.BEAT -> R.string.tab_beat
}

@Composable
fun ShelfTab.localizedLabel(): String = stringResource(labelRes())

@StringRes
fun GameStatus.labelRes(): Int = when (this) {
    GameStatus.BACKLOG -> R.string.status_backlog
    GameStatus.PLAYING -> R.string.status_playing
    GameStatus.PAUSED -> R.string.status_paused
    GameStatus.BEATEN -> R.string.status_beaten
}

@Composable
fun GameStatus.localizedLabel(): String = stringResource(labelRes())
