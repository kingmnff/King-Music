package com.kingmusic.player.ui

import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kingmusic.player.KingApp
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.data.PlaylistEntity
import com.kingmusic.player.data.PlaylistTrackEntity
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.playback.toMediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(private val app: KingApp) : AndroidViewModel(app) {

    private val repo = app.repository
    private val settingsRepo = app.settings
    val player = app.player

    val songs: StateFlow<List<Song>> = repo.observeSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scanning: StateFlow<Boolean> = repo.scanning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val playlists: StateFlow<List<PlaylistEntity>> = repo.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlistTracks: StateFlow<List<PlaylistTrackEntity>> = repo.observeAllPlaylistTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val theme: StateFlow<KingTheme> = settingsRepo.theme
        .stateIn(viewModelScope, SharingStarted.Eagerly, KingTheme.GLASS)

    val accent: StateFlow<Int> = settingsRepo.accent
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val playerState: StateFlow<PlayerUiState> = app.player.state

    fun refresh() {
        viewModelScope.launch { repo.refresh() }
    }

    fun setTheme(theme: KingTheme) {
        viewModelScope.launch { settingsRepo.setTheme(theme) }
    }

    fun setAccent(index: Int) {
        viewModelScope.launch { settingsRepo.setAccent(index) }
    }

    // ---- playback ----

    fun playFrom(list: List<Song>, startIndex: Int) {
        if (list.isEmpty()) return
        val items = list.map { it.toMediaItem() }
        player.playQueue(items, startIndex.coerceIn(0, list.lastIndex), list.map { it.id.toString() })
    }

    fun shuffleAll(list: List<Song>) {
        if (list.isEmpty()) return
        if (!player.state.value.shuffle) player.toggleShuffle()
        playFrom(list, list.indices.random())
    }

    // ---- edits ----

    fun saveEdit(songId: Long, title: String, artist: String, album: String) {
        viewModelScope.launch { repo.saveOverride(songId, title, artist, album) }
    }

    fun setCustomArtwork(songId: Long, uri: Uri) {
        viewModelScope.launch { repo.saveCustomArtwork(songId, uri) }
    }

    fun clearEdit(songId: Long) {
        viewModelScope.launch { repo.clearOverride(songId) }
    }

    // ---- playlists ----

    fun createPlaylist(name: String) {
        viewModelScope.launch { repo.createPlaylist(name) }
    }

    fun createPlaylistWithSong(name: String, songId: Long) {
        viewModelScope.launch {
            val id = repo.createPlaylist(name)
            repo.addToPlaylist(id, songId)
        }
    }

    fun renamePlaylist(playlist: PlaylistEntity, name: String) {
        viewModelScope.launch { repo.renamePlaylist(playlist, name) }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch { repo.deletePlaylist(playlist) }
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repo.addToPlaylist(playlistId, songId) }
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repo.removeFromPlaylist(playlistId, songId) }
    }

    fun playlistSongs(playlistId: Long): Flow<List<Song>> = repo.observePlaylistSongs(playlistId)
}

class MusicViewModelFactory(private val app: KingApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = MusicViewModel(app) as T
}
