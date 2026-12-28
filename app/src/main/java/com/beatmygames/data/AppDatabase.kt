package com.beatmygames.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class GameStatusConverter {
    @TypeConverter
    fun toName(status: GameStatus): String = status.name

    @TypeConverter
    fun fromName(value: String): GameStatus = GameStatus.valueOf(value)
}

@Database(entities = [Game::class], version = 3, exportSchema = false)
@TypeConverters(GameStatusConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN cloudId TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN deletedAt INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN startedAt INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN finishedAt INTEGER")
                db.execSQL("ALTER TABLE games ADD COLUMN dirty INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE games ADD COLUMN coverRemoteUrl TEXT")
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN rating INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE games ADD COLUMN downloadUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE games ADD COLUMN backupLinks TEXT NOT NULL DEFAULT ''")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "beat_my_games.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
