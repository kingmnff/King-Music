package com.kingmusic.player

import android.app.Application
import com.kingmusic.player.data.EnvelopeRepository
import com.kingmusic.player.data.MusicDatabase
import com.kingmusic.player.data.MusicRepository
import com.kingmusic.player.data.SettingsRepository
import com.kingmusic.player.playback.MixController
import com.kingmusic.player.playback.PlayerConnection

class KingApp : Application() {
    val database: MusicDatabase by lazy { MusicDatabase.build(this) }
    val repository: MusicRepository by lazy { MusicRepository(this, database.musicDao()) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val player: PlayerConnection by lazy { PlayerConnection(this) }
    val envelopes: EnvelopeRepository by lazy { EnvelopeRepository(this, database.musicDao()) }
    val mixer: MixController by lazy { MixController(this) }
}
