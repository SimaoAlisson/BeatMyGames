package com.beatmygames.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class GameStatusConverter {
    @TypeConverter
    fun toName(status: GameStatus): String = status.name

    @TypeConverter
    fun fromName(value: String): GameStatus = GameStatus.valueOf(value)
}

@Database(entities = [Game::class], version = 1, exportSchema = false)
@TypeConverters(GameStatusConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "beat_my_games.db")
                .build()
    }
}
