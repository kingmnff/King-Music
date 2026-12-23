package com.kingmusic.player.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingmusic.player.data.MusicRepository
import com.kingmusic.player.data.Song
import com.kingmusic.player.ui.components.KingBottomBar
import com.kingmusic.player.ui.components.KingTab
import com.kingmusic.player.ui.components.MiniPlayer
import com.kingmusic.player.ui.screens.AddToPlaylistDialog
import com.kingmusic.player.ui.screens.EditSongDialog
import com.kingmusic.player.ui.screens.LibraryScreen
import com.kingmusic.player.ui.screens.NowPlayingScreen
import com.kingmusic.player.ui.screens.PlaylistsScreen
import com.kingmusic.player.ui.screens.SettingsScreen
import com.kingmusic.player.ui.theme.KingBackground
import com.kingmusic.player.ui.theme.KingThemeHost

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
    val songs by vm.songs.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val playlistTracks by vm.playlistTracks.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(KingTab.LIBRARY) }
    var nowPlayingOpen by remember { mutableStateOf(false) }
    var editingSongId by remember { mutableStateOf<Long?>(null) }
    var addingSongId by remember { mutableStateOf<Long?>(null) }
    var hasPermission by remember { mutableStateOf(MusicRepository.hasAudioPermission(context)) }
    var askedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = MusicRepository.hasAudioPermission(context)
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !askedOnce) {
            askedOnce = true
            permissionLauncher.launch(requiredPermissions())
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) vm.refresh()
    }

    DisposableEffect(Unit) {
        vm.player.connect()
        onDispose { }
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

    val trackCounts = remember(playlistTracks) {
        playlistTracks.groupingBy { it.playlistId }.eachCount()
    }

    BackHandler(enabled = nowPlayingOpen) { nowPlayingOpen = false }

    KingThemeHost(theme = theme, accent = accent) {
        Box(modifier = Modifier.fillMaxSize()) {
            KingBackground(
                theme = theme,
                accent = accent,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        KingTab.LIBRARY -> LibraryScreen(
                            songs = songs,
                            playerState = playerState,
                            scanning = scanning,
                            hasPermission = hasPermission,
                            onRequestPermission = {
                                permissionLauncher.launch(requiredPermissions())
                            },
                            onRescan = { vm.refresh() },
                            onPlay = { list, index -> vm.playFrom(list, index) },
                            onShuffleAll = { list -> vm.shuffleAll(list) },
                            onEditSong = { song -> editingSongId = song.id },
                            onAddToPlaylist = { song -> addingSongId = song.id }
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
                            songCount = songs.size,
                            scanning = scanning,
                            onSelectTheme = { vm.setTheme(it) },
                            onSelectAccent = { vm.setAccent(it) },
                            onRescan = { vm.refresh() }
                        )
                    }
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
                    onSelect = { tab = it },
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
                    onClose = { nowPlayingOpen = false },
                    onToggle = { vm.player.toggle() },
                    onNext = { vm.player.next() },
                    onPrevious = { vm.player.previous() },
                    onSeek = { vm.player.seekTo(it) },
                    onShuffle = { vm.player.toggleShuffle() },
                    onCycleRepeat = { vm.player.cycleRepeat() },
                    onSpeed = { vm.player.setSpeed(it) },
                    onEqualizer = { enabled, bands, bass, virtual ->
                        vm.player.sendEqualizer(enabled, bands, bass, virtual)
                    },
                    onSleepTimer = { minutes -> vm.player.startSleepTimer(minutes) },
                    onCancelSleepTimer = { vm.player.cancelSleepTimer() },
                    onQueueIndex = { index -> vm.player.seekToQueueIndex(index) }
                )
            }
        }

        editingSong?.let { song ->
            EditSongDialog(
                song = song,
                onSave = { title, artist, album ->
                    vm.saveEdit(song.id, title, artist, album)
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
    }
}
