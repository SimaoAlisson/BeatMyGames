package com.beatmygames

import android.app.Application
import com.beatmygames.data.AppDatabase
import com.beatmygames.data.CoverSearch
import com.beatmygames.data.CoverStorage
import com.beatmygames.data.GameRepository
import com.beatmygames.data.ThemeStore
import com.beatmygames.data.ra.RaRepository
import com.beatmygames.data.ra.RaStore
import com.beatmygames.data.cloud.AppUpdater
import com.beatmygames.data.cloud.CloudApi
import com.beatmygames.data.cloud.LibrarySync
import com.beatmygames.data.cloud.SessionStore

class BeatMyGamesApplication : Application() {
    val session: SessionStore by lazy { SessionStore(this) }
    val covers: CoverStorage by lazy { CoverStorage(this) }
    val theme: ThemeStore by lazy { ThemeStore(this) }
    val raStore: RaStore by lazy { RaStore(this) }
    val ra: RaRepository by lazy { RaRepository(this, raStore) }
    val api: CloudApi by lazy { CloudApi(session) }
    val updater: AppUpdater by lazy { AppUpdater(session) }
    val repository: GameRepository by lazy {
        GameRepository(
            dao = AppDatabase.create(this).gameDao(),
            covers = covers,
            coverSearch = CoverSearch(),
            onChanged = { /* sync is triggered from the UI after local writes */ },
            keepDeletedForSync = { session.loggedIn }
        )
    }
    val sync: LibrarySync by lazy { LibrarySync(repository, covers, api, session) }

}
