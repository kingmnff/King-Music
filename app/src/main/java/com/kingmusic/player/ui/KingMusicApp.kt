package com.kingmusic.player.ui

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingmusic.player.data.MusicRepository
import com.kingmusic.player.data.Song
import com.kingmusic.player.data.TagWriter
import com.kingmusic.player.playback.toMediaItem
import com.kingmusic.player.ui.components.KingBottomBar
import com.kingmusic.player.ui.components.KingTab
import com.kingmusic.player.ui.components.MiniPlayer
import com.kingmusic.player.ui.screens.AddToPlaylistDialog
import com.kingmusic.player.ui.screens.EditSongDialog
import com.kingmusic.player.ui.screens.EqualizerScreen
import com.kingmusic.player.ui.screens.LibraryScreen
import com.kingmusic.player.ui.screens.MixActiveBar
import com.kingmusic.player.ui.screens.MixPickerSheet
import com.kingmusic.player.ui.screens.MixScreen
import com.kingmusic.player.ui.screens.NowPlayingScreen
import com.kingmusic.player.ui.screens.PlaylistsScreen
import com.kingmusic.player.ui.screens.SettingsScreen
import com.kingmusic.player.ui.screens.TagReportDialog
import com.kingmusic.player.ui.theme.KingBackground
import com.kingmusic.player.ui.theme.KingThemeHost

private data class PendingTagWrite(
    val song: Song,
    val title: String,
    val artist: String,
    val album: String
)

private fun requiredPermissions(): Array<String> {
    val list = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list += Manifest.permission.READ_MEDIA_AUDIO
        list += Manifest.permission.POST_NOTIFICATIONS
    } else {
        list += Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return list.toTypedArray()
}

@Composable
fun KingMusicApp(vm: MusicViewModel) {
    val context = LocalContext.current

    val theme by vm.theme.collectAsStateWithLifecycle()
    val accent by vm.accent.collectAsStateWithLifecycle()
    val backdrop by vm.backdrop.collectAsStateWithLifecycle()
    val backgroundPath by vm.backgroundPath.collectAsStateWithLifecycle()
    val visualizer by vm.visualizer.collectAsStateWithLifecycle()
    val adaptiveFocus by vm.adaptiveFocus.collectAsStateWithLifecycle()
    val eq by vm.equalizer.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val playlistTracks by vm.playlistTracks.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val mixState by vm.mixState.collectAsStateWithLifecycle()
    val mixBalance by vm.mixBalance.collectAsStateWithLifecycle()
    val envelopes by vm.envelopes.collectAsStateWithLifecycle()
    val tagBusy by vm.tagBusy.collectAsStateWithLifecycle()
    val tagReport by vm.tagReport.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()

    var tabName by rememberSaveable { mutableStateOf(KingTab.LIBRARY.name) }
    val tab = KingTab.entries.firstOrNull { it.name == tabName } ?: KingTab.LIBRARY
    var nowPlayingOpen by remember { mutableStateOf(false) }
    var eqOpen by remember { mutableStateOf(false) }
    var mixOpen by remember { mutableStateOf(false) }
    var mixFirstSong by remember { mutableStateOf<Song?>(null) }
    var mixPickerFor by remember { mutableStateOf<Song?>(null) }
    var editingSongId by remember { mutableStateOf<Long?>(null) }
    var addingSongId by remember { mutableStateOf<Long?>(null) }
    var hasPermission by remember { mutableStateOf(MusicRepository.hasAudioPermission(context)) }
    var gestureHint by remember { mutableStateOf(false) }
    var hintLoaded by remember { mutableStateOf(false) }
    var pendingTagWrite by remember { mutableStateOf<PendingTagWrite?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = MusicRepository.hasAudioPermission(context)
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingTagWrite
        pendingTagWrite = null
        if (pending != null) {
            if (granted) {
                vm.writeTags(pending.song, pending.title, pending.artist, pending.album)
            } else {
                vm.noteTagMessage(
                    "Storage permission is needed to write tags on this Android version. The edit is still saved inside KING MUSIC."
                )
            }
        }
    }

    val writeRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pending = pendingTagWrite
        pendingTagWrite = null
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                vm.writeTags(pending.song, pending.title, pending.artist, pending.album)
            } else {
                vm.noteTagMessage(
                    "Writing file tags was cancelled. The edit is still saved inside KING MUSIC."
                )
            }
        }
    }

    fun requestTagWrite(song: Song, title: String, artist: String, album: String) {
        val pending = PendingTagWrite(song, title, artist, album)
        pendingTagWrite = pending
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sender: IntentSender? = TagWriter.createWriteRequest(context, song.uri)
            if (sender == null) {
                pendingTagWrite = null
                vm.noteTagMessage("Android did not offer write access for this file. The edit is still saved inside KING MUSIC.")
            } else {
                runCatching {
                    writeRequestLauncher.launch(
                        IntentSenderRequest.Builder(sender).build()
                    )
                }.onFailure {
                    pendingTagWrite = null
                    vm.noteTagMessage(it.message ?: "Could not ask Android for write access.")
                }
            }
        } else {
            val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                pendingTagWrite = null
                vm.writeTags(song, title, artist, album)
            } else {
                writePermissionLauncher.launch(permission)
            }
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) vm.refresh()
    }

    DisposableEffect(Unit) {
        vm.player.connect()
        onDispose { }
    }

    LaunchedEffect(nowPlayingOpen) {
        if (nowPlayingOpen && !hintLoaded) {
            hintLoaded = true
            gestureHint = vm.consumeGestureHint()
        }
    }

    val currentSong = remember(playerState.mediaId, songs) {
        playerState.mediaId?.let { id -> songs.firstOrNull { it.id.toString() == id } }
    }

    val editingSong = remember(editingSongId, songs) {
        editingSongId?.let { id -> songs.firstOrNull { it.id == id } }
    }

    val addingSong = remember(addingSongId, songs) {
        addingSongId?.let { id -> songs.firstOrNull { it.id == id } }
    }

    val queueSongs = remember(playerState.queueIds, songs) {
        val byId = songs.associateBy { it.id.toString() }
        playerState.queueIds.mapNotNull { byId[it] }
    }

    val mixSecondSong = remember(mixState.songId, songs) {
        mixState.songId?.let { id -> songs.firstOrNull { it.id == id } }
    }

    val currentEnvelope = currentSong?.let { envelopes[it.id] }
    val mixEnvelope = mixSecondSong?.let { envelopes[it.id] }
    val mixMainSong = if (mixState.active) (mixFirstSong ?: currentSong) else currentSong

    LaunchedEffect(currentSong?.id) {
        vm.ensureEnvelope(currentSong)
    }
    LaunchedEffect(mixState.songId) {
        if (mixState.active) vm.ensureEnvelope(mixSecondSong)
    }
    LaunchedEffect(mixState.active) {
        if (!mixState.active) {
            mixOpen = false
            mixFirstSong = null
        }
    }

    val trackCounts = remember(playlistTracks) {
        playlistTracks.groupingBy { it.playlistId }.eachCount()
    }

    KingThemeHost(theme = theme, accent = accent) {
        Box(modifier = Modifier.fillMaxSize()) {
            KingBackground(
                theme = theme,
                accent = accent,
                modifier = Modifier.fillMaxSize(),
                backdrop = backdrop,
                customImagePath = backgroundPath
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = tab,
                        animationSpec = tween(durationMillis = 260),
                        label = "tab"
                    ) { currentTab ->
                        when (currentTab) {
                            KingTab.LIBRARY -> LibraryScreen(
                                songs = songs,
                                playerState = playerState,
                                queue = queueSongs,
                                scanning = scanning,
                                hasPermission = hasPermission,
                                onRequestPermission = {
                                    permissionLauncher.launch(requiredPermissions())
                                },
                                onRescan = { vm.refresh() },
                                onPlay = { list, index -> vm.playFrom(list, index) },
                                onShuffleAll = { list -> vm.shuffleAll(list) },
                                onEditSong = { song -> editingSongId = song.id },
                                onAddToPlaylist = { song -> addingSongId = song.id },
                                onMixSong = { song -> mixPickerFor = song },
                                onQueueIndex = { index -> vm.player.seekToQueueIndex(index) },
                                onOpenPlaylists = { tabName = KingTab.PLAYLISTS.name }
                            )

                            KingTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                trackCounts = trackCounts,
                                playerState = playerState,
                                songsFlow = { id -> vm.playlistSongs(id) },
                                onPlay = { list, index -> vm.playFrom(list, index) },
                                onShuffleAll = { list -> vm.shuffleAll(list) },
                                onCreate = { name -> vm.createPlaylist(name) },
                                onRename = { playlist, name -> vm.renamePlaylist(playlist, name) },
                                onDelete = { playlist -> vm.deletePlaylist(playlist) },
                                onRemoveTrack = { playlistId, songId ->
                                    vm.removeFromPlaylist(playlistId, songId)
                                },
                                onEditSong = { song -> editingSongId = song.id },
                                onAddToPlaylist = { song -> addingSongId = song.id }
                            )

                            KingTab.SETTINGS -> SettingsScreen(
                                theme = theme,
                                accent = accent,
                                backdrop = backdrop,
                                hasCustomBackground = backgroundPath != null,
                                visualizer = visualizer,
                                adaptiveFocus = adaptiveFocus,
                                songCount = songs.size,
                                scanning = scanning,
                                onSelectTheme = { vm.setTheme(it) },
                                onSelectAccent = { vm.setAccent(it) },
                                onSelectBackdrop = { vm.setBackdrop(it) },
                                onPickBackground = { vm.setCustomBackground(it) },
                                onClearBackground = { vm.clearCustomBackground() },
                                onSelectVisualizer = { vm.setVisualizer(it) },
                                onSetAdaptiveFocus = { vm.setAdaptiveFocus(it) },
                                onRescan = { vm.refresh() }
                            )
                        }
                    }
                }

                if (mixState.active && !mixOpen) {
                    MixActiveBar(
                        mainTitle = mixMainSong?.title ?: "Track A",
                        secondTitle = mixSecondSong?.title ?: "Track B",
                        isPlaying = playerState.isPlaying,
                        onOpen = { mixOpen = true },
                        onToggle = { vm.player.toggle() },
                        onEnd = { vm.endMix() }
                    )
                }

                if (currentSong != null) {
                    MiniPlayer(
                        song = currentSong,
                        state = playerState,
                        onOpen = { nowPlayingOpen = true },
                        onToggle = { vm.player.toggle() },
                        onNext = { vm.player.next() },
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                KingBottomBar(
                    selected = tab,
                    onSelect = { tabName = it.name },
                    modifier = Modifier.navigationBarsPadding()
                )
            }

            AnimatedVisibility(
                visible = nowPlayingOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NowPlayingScreen(
                    song = currentSong,
                    state = playerState,
                    queue = queueSongs,
                    theme = theme,
                    accent = accent,
                    backdrop = backdrop,
                    customBackgroundPath = backgroundPath,
                    visualizerStyle = visualizer,
                    adaptiveFocus = adaptiveFocus,
                    envelope = currentEnvelope,
                    showGestureHint = nowPlayingOpen && hintLoaded && gestureHint,
                    onHintShown = { gestureHint = false },
                    onClose = { nowPlayingOpen = false },
                    onToggle = { vm.player.toggle() },
                    onNext = { vm.player.next() },
                    onPrevious = { vm.player.previous() },
                    onSeek = { vm.player.seekTo(it) },
                    onShuffle = { vm.player.toggleShuffle() },
                    onCycleRepeat = { vm.player.cycleRepeat() },
                    onSpeed = { vm.player.setSpeed(it) },
                    onSleepTimer = { minutes -> vm.player.startSleepTimer(minutes) },
                    onCancelSleepTimer = { vm.player.cancelSleepTimer() },
                    onQueueIndex = { index -> vm.player.seekToQueueIndex(index) },
                    onVolumeChange = { vm.player.setVolume(it) },
                    onOpenEqualizer = { eqOpen = true },
                    onCycleVisualizer = { vm.cycleVisualizer() },
                    onRequestMix = { currentSong?.let { mixPickerFor = it } },
                    mixActive = mixState.active,
                    onOpenMix = { if (mixState.active) mixOpen = true }
                )
            }

            AnimatedVisibility(
                visible = eqOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(240)),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(200))
            ) {
                EqualizerScreen(
                    eq = eq,
                    onEqChange = { vm.setEqualizer(it) },
                    onClose = { eqOpen = false }
                )
            }

            AnimatedVisibility(
                visible = mixState.active && mixOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(240)),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(200))
            ) {
                MixScreen(
                    mainSong = mixMainSong,
                    secondSong = mixSecondSong,
                    mainState = playerState,
                    mixState = mixState,
                    mainEnvelope = mixMainSong?.let { envelopes[it.id] },
                    secondEnvelope = mixEnvelope,
                    balance = mixBalance,
                    onSeekMain = { vm.player.seekTo(it) },
                    onSeekSecond = { vm.seekMixTo(it) },
                    onToggleBoth = { vm.player.toggle() },
                    onBalanceChange = { vm.setMixBalance(it) },
                    onEndMix = { vm.endMix() },
                    onMinimize = { mixOpen = false }
                )
            }
        }

        // Registered after the screens so closing Now Playing wins over an inner
        // library or playlist back handler while the player overlay is open.
        BackHandler(
            enabled = nowPlayingOpen && !eqOpen && !(mixState.active && mixOpen)
        ) {
            nowPlayingOpen = false
        }

        mixPickerFor?.let { first ->
            MixPickerSheet(
                songs = songs,
                excludeId = first.id,
                onPick = { second ->
                    mixFirstSong = first
                    vm.startMix(first, second, songs)
                    mixPickerFor = null
                    mixOpen = true
                },
                onDismiss = { mixPickerFor = null }
            )
        }

        editingSong?.let { song ->
            EditSongDialog(
                song = song,
                tagBusy = tagBusy,
                onSave = { title, artist, album ->
                    vm.saveEdit(song.id, title, artist, album)
                },
                onTagWrite = { title, artist, album ->
                    requestTagWrite(song, title, artist, album)
                },
                onPickArtwork = { uri -> vm.setCustomArtwork(song.id, uri) },
                onReset = { vm.clearEdit(song.id) },
                onDismiss = { editingSongId = null }
            )
        }

        addingSong?.let { song ->
            AddToPlaylistDialog(
                song = song,
                playlists = playlists,
                onPick = { playlistId -> vm.addToPlaylist(playlistId, song.id) },
                onCreate = { name -> vm.createPlaylistWithSong(name, song.id) },
                onDismiss = { addingSongId = null }
            )
        }

        tagReport?.let { message ->
            TagReportDialog(
                message = message,
                onDismiss = { vm.clearTagReport() }
            )
        }
    }
}
