package com.kingmusic.player.ui

import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kingmusic.player.KingApp
import com.kingmusic.player.data.AppLanguage
import com.kingmusic.player.data.AudioEnvelope
import com.kingmusic.player.data.BackdropStyle
import com.kingmusic.player.data.EqualizerSettings
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.data.PlaylistEntity
import com.kingmusic.player.data.PlaylistTrackEntity
import com.kingmusic.player.data.Song
import com.kingmusic.player.data.TagWriter
import com.kingmusic.player.data.VisualizerStyle
import com.kingmusic.player.playback.MixState
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.playback.toMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class MusicViewModel(private val app: KingApp) : AndroidViewModel(app) {

    private val repo = app.repository
    private val settingsRepo = app.settings
    val player = app.player
    private val mixer = app.mixer

    val songs: StateFlow<List<Song>> = repo.observeSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scanning: StateFlow<Boolean> = repo.scanning
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val playlists: StateFlow<List<PlaylistEntity>> = repo.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlistTracks: StateFlow<List<PlaylistTrackEntity>> = repo.observeAllPlaylistTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val theme: StateFlow<KingTheme> = settingsRepo.theme
        .stateIn(viewModelScope, SharingStarted.Eagerly, KingTheme.OBSIDIAN)

    val accent: StateFlow<Int> = settingsRepo.accent
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val language: StateFlow<AppLanguage> = settingsRepo.language
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.EN)

    val backdrop: StateFlow<BackdropStyle> = settingsRepo.backdrop
        .stateIn(viewModelScope, SharingStarted.Eagerly, BackdropStyle.AUTO)

    val backgroundPath: StateFlow<String?> = settingsRepo.backgroundPath
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val visualizer: StateFlow<VisualizerStyle> = settingsRepo.visualizer
        .stateIn(viewModelScope, SharingStarted.Eagerly, VisualizerStyle.BARS)

    val adaptiveFocus: StateFlow<Boolean> = settingsRepo.adaptiveFocus
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val playerState: StateFlow<PlayerUiState> = app.player.state
    val mixState: StateFlow<MixState> = app.mixer.state

    private val _equalizer = MutableStateFlow(EqualizerSettings())
    val equalizer: StateFlow<EqualizerSettings> = _equalizer.asStateFlow()

    private val _envelopes = MutableStateFlow<Map<Long, AudioEnvelope>>(emptyMap())
    val envelopes: StateFlow<Map<Long, AudioEnvelope>> = _envelopes.asStateFlow()

    private val _mixBalance = MutableStateFlow(0.5f)
    val mixBalance: StateFlow<Float> = _mixBalance.asStateFlow()

    private val _tagBusy = MutableStateFlow(false)
    val tagBusy: StateFlow<Boolean> = _tagBusy.asStateFlow()

    private val _tagReport = MutableStateFlow<String?>(null)
    val tagReport: StateFlow<String?> = _tagReport.asStateFlow()

    private val envelopeAttempted = mutableSetOf<Long>()
    private var eqSendJob: Job? = null
    private var eqPersistJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { settingsRepo.applyDefaultsIfNeeded() }
            val initialEq = runCatching { settingsRepo.equalizer.first() }.getOrNull() ?: EqualizerSettings()
            _equalizer.value = initialEq
            sendEq(initialEq)
        }
        viewModelScope.launch {
            player.state.map { it.connected }.distinctUntilChanged().collect { connected ->
                if (connected) sendEq(_equalizer.value)
            }
        }
        viewModelScope.launch {
            player.state.collect { st ->
                val mix = mixer.state.value
                if (mix.active && mix.isPlaying != st.isPlaying) {
                    mixer.setPlaying(st.isPlaying)
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { repo.refresh() }
    }

    // ---- appearance ----

    fun setTheme(theme: KingTheme) {
        viewModelScope.launch { settingsRepo.setTheme(theme) }
    }

    fun setAccent(index: Int) {
        viewModelScope.launch { settingsRepo.setAccent(index) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun setBackdrop(style: BackdropStyle) {
        viewModelScope.launch { settingsRepo.setBackdrop(style) }
    }

    fun setCustomBackground(uri: Uri) {
        viewModelScope.launch { settingsRepo.saveBackgroundImage(uri) }
    }

    fun clearCustomBackground() {
        viewModelScope.launch { settingsRepo.clearBackgroundImage() }
    }

    fun setVisualizer(style: VisualizerStyle) {
        viewModelScope.launch { settingsRepo.setVisualizer(style) }
    }

    fun cycleVisualizer() {
        val next = VisualizerStyle.entries[(visualizer.value.ordinal + 1) % VisualizerStyle.entries.size]
        setVisualizer(next)
    }

    fun setAdaptiveFocus(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAdaptiveFocus(enabled) }
    }

    suspend fun consumeGestureHint(): Boolean = settingsRepo.consumeGestureHint()

    // ---- equalizer ----

    fun setEqualizer(value: EqualizerSettings) {
        val clean = value.normalized()
        _equalizer.value = clean
        if (eqSendJob?.isActive != true) {
            eqSendJob = viewModelScope.launch {
                var lastSent: EqualizerSettings? = null
                var idleTicks = 0
                while (isActive && idleTicks < 6) {
                    val current = _equalizer.value
                    if (current != lastSent) {
                        sendEq(current)
                        lastSent = current
                        idleTicks = 0
                    } else {
                        idleTicks++
                    }
                    delay(24)
                }
            }
        }
        eqPersistJob?.cancel()
        eqPersistJob = viewModelScope.launch {
            delay(220)
            settingsRepo.setEqualizer(clean)
        }
    }

    private fun sendEq(eq: EqualizerSettings) {
        player.sendEqualizer(
            enabled = eq.enabled,
            bands = eq.bands.toFloatArray(),
            preamp = eq.preamp,
            bass = eq.bass,
            treble = eq.treble,
            space = eq.space.roundToInt()
        )
    }

    // ---- envelopes ----

    fun ensureEnvelope(song: Song?) {
        if (song == null) return
        if (_envelopes.value.containsKey(song.id)) return
        if (!envelopeAttempted.add(song.id)) return
        viewModelScope.launch {
            val env = runCatching { app.envelopes.load(song) }.getOrNull()
            if (env != null) {
                _envelopes.value = _envelopes.value + (song.id to env)
            }
        }
    }

    // ---- mix ----

    fun startMix(first: Song, second: Song, library: List<Song>) {
        val st = player.state.value
        if (st.mediaId == first.id.toString()) {
            player.play()
        } else {
            val list = if (library.any { it.id == first.id }) library else listOf(first)
            val index = list.indexOfFirst { it.id == first.id }.coerceAtLeast(0)
            player.playQueue(
                list.map { it.toMediaItem() },
                index,
                list.map { it.id.toString() }
            )
        }
        player.holdForMix(true)
        applyMixBalance(0.5f)
        mixer.start(second)
    }

    fun setMixBalance(balance: Float) {
        val b = balance.coerceIn(0f, 1f)
        _mixBalance.value = b
        applyMixBalance(b)
    }

    private fun applyMixBalance(balance: Float) {
        val angle = (balance * (PI / 2.0)).toFloat()
        val mainVolume = (cos(angle) * 0.85f).coerceIn(0f, 0.95f)
        val mixVolume = (sin(angle) * 0.85f).coerceIn(0f, 0.95f)
        player.setVolume(mainVolume)
        mixer.setVolume(mixVolume)
    }

    fun endMix() {
        mixer.stop()
        player.holdForMix(false)
        player.setVolume(1f)
        _mixBalance.value = 0.5f
    }

    fun seekMixTo(positionMs: Long) {
        mixer.seekTo(positionMs)
    }

    // ---- playback ----

    fun playFrom(list: List<Song>, startIndex: Int) {
        if (list.isEmpty()) return
        val items = list.map { it.toMediaItem() }
        player.playQueue(items, startIndex.coerceIn(0, list.lastIndex), list.map { it.id.toString() })
    }

    fun playNextSongs(list: List<Song>) {
        if (list.isEmpty()) return
        player.playNext(list.map { it.toMediaItem() })
    }

    fun addToQueueSongs(list: List<Song>) {
        if (list.isEmpty()) return
        player.addToQueue(list.map { it.toMediaItem() })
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

    fun writeTags(song: Song, title: String, artist: String, album: String) {
        if (_tagBusy.value) return
        _tagBusy.value = true
        viewModelScope.launch {
            val result = runCatching {
                TagWriter.write(app, song, title.trim(), artist.trim(), album.trim(), song.customArtwork)
            }.getOrElse { TagWriter.Result(false, it.message ?: "Tag write failed.") }
            _tagBusy.value = false
            val fa = language.value == AppLanguage.FA
            _tagReport.value = when {
                result.ok && fa -> "در فایل ذخیره شد: ${result.message}"
                result.ok -> "Saved to the file: ${result.message}"
                fa -> "امکان به‌روزرسانی فایل نبود: ${result.message}"
                else -> "Could not update the file: ${result.message}"
            }
            if (result.ok) {
                runCatching { repo.refresh() }
            }
        }
    }

    fun deleteSongs(list: List<Song>) {
        if (list.isEmpty()) return
        viewModelScope.launch {
            val failed = mutableListOf<String>()
            var deleted = 0
            withContext(Dispatchers.IO) {
                list.forEach { song ->
                    val ok = runCatching {
                        app.contentResolver.delete(song.uri, null, null) > 0
                    }.getOrElse { false }
                    if (ok) {
                        deleted++
                        runCatching { repo.clearOverride(song.id) }
                    } else {
                        failed += song.title
                    }
                }
            }
            if (deleted > 0) runCatching { repo.refresh() }
            val fa = language.value == AppLanguage.FA
            _tagReport.value = when {
                failed.isEmpty() -> if (fa) "$deleted فایل حذف شد" else "$deleted deleted"
                else -> if (fa) {
                    "امکان حذف نبود: ${failed.joinToString("، ")}"
                } else {
                    "Could not delete: ${failed.joinToString(", ")}"
                }
            }
        }
    }

    fun clearTagReport() {
        _tagReport.value = null
    }

    fun noteTagMessage(message: String) {
        _tagReport.value = message
    }

    // ---- playlists ----

    fun createPlaylist(name: String) {
        viewModelScope.launch { repo.createPlaylist(name) }
    }

    fun createPlaylistWithSong(name: String, songId: Long) {
        createPlaylistWithSongs(name, listOf(songId))
    }

    fun createPlaylistWithSongs(name: String, songIds: List<Long>) {
        viewModelScope.launch {
            val id = repo.createPlaylist(name)
            songIds.forEach { repo.addToPlaylist(id, it) }
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch {
            songIds.forEach { repo.addToPlaylist(playlistId, it) }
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
