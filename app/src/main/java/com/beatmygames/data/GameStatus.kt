package com.beatmygames.data

enum class GameStatus {
    BACKLOG,
    PLAYING,
    PAUSED,
    BEATEN;

    val label: String
        get() = when (this) {
            BACKLOG -> "Backlog"
            PLAYING -> "Jogando"
            PAUSED -> "Pausado"
            BEATEN -> "Beat"
        }
}
