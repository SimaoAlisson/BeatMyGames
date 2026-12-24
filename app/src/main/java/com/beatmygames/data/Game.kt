package com.beatmygames.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class Game(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val platform: String,
    val status: GameStatus,
    val notes: String,
    val coverFileName: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val rating: Int = 0,
    val downloadUrl: String = "",
    val backupLinks: String = ""
)
