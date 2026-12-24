package com.beatmygames

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beatmygames.ui.ShelfViewModel
import com.beatmygames.ui.theme.BeatMyGamesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val repository = (application as BeatMyGamesApplication).repository
        setContent {
            BeatMyGamesTheme {
                val viewModel: ShelfViewModel = viewModel(
                    factory = ShelfViewModel.factory(application, repository)
                )
                BeatMyGamesApp(viewModel)
            }
        }
    }
}
