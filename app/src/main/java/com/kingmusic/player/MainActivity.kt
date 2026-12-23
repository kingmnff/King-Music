package com.kingmusic.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kingmusic.player.ui.KingMusicApp
import com.kingmusic.player.ui.MusicViewModel
import com.kingmusic.player.ui.MusicViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as KingApp
        app.player.connect()

        setContent {
            val vm: MusicViewModel = viewModel(factory = MusicViewModelFactory(app))
            KingMusicApp(vm)
        }
    }
}
