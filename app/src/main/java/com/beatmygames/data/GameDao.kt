package com.beatmygames.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE deletedAt IS NULL")
    fun observeAll(): Flow<List<Game>>

    @Query("SELECT * FROM games")
    suspend fun allIncludingDeleted(): List<Game>

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun getById(id: Long): Game?

    @Query("SELECT * FROM games WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getByCloudId(cloudId: String): Game?

    @Insert
    suspend fun insert(game: Game): Long

    @Update
    suspend fun update(game: Game)

    @Delete
    suspend fun delete(game: Game)
}
