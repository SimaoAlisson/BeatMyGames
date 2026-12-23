package com.beatmygames

import android.app.Application
import com.beatmygames.data.AppDatabase
import com.beatmygames.data.CoverSearch
import com.beatmygames.data.CoverStorage
import com.beatmygames.data.GameRepository

class BeatMyGamesApplication : Application() {
    val repository: GameRepository by lazy {
        GameRepository(
            dao = AppDatabase.create(this).gameDao(),
            covers = CoverStorage(this),
            coverSearch = CoverSearch()
        )
    }
}
