package com.beatmygames

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beatmygames.ui.ShelfViewModel
import com.beatmygames.ui.cloud.CloudViewModel
import com.beatmygames.ui.theme.BeatMyGamesTheme
import com.beatmygames.ui.theme.ThemeCatalog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as BeatMyGamesApplication
        setContent {
            val settings by app.theme.settings.collectAsStateWithLifecycle()
            val palette = ThemeCatalog.palette(settings.paletteId, settings.dark)
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (palette.dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (palette.dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }
            BeatMyGamesTheme(palette = palette, background = app.theme.backgroundFile()) {
                val viewModel: ShelfViewModel = viewModel(
                    factory = ShelfViewModel.factory(application, app.repository, app.ra)
                )
                val cloudViewModel: CloudViewModel = viewModel(
                    factory = CloudViewModel.factory(application, app.session, app.api, app.sync, app.covers)
                )
                BeatMyGamesApp(viewModel, cloudViewModel)
            }
        }
    }
}
