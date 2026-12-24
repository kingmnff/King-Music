package com.kingmusic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.SongRow
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.cornerFor
import kotlinx.coroutines.launch
import java.util.Calendar

private enum class SortMode(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    LONGEST("Longest")
}

private enum class LibraryCategory(val label: String, val icon: ImageVector, val subtitle: String) {
    ALL_SONGS("All songs", Icons.Rounded.MusicNote, "Every track on this device"),
    ALBUMS("Albums", Icons.Rounded.Album, "Browse cover by cover"),
    ARTISTS("Artists", Icons.Rounded.Mic, "Voices and bands"),
    FOLDERS("Folders", Icons.Rounded.Folder, "Follow your own file tree"),
    PLAYLISTS("Playlists", Icons.Rounded.PlaylistPlay, "Collections you made"),
    QUEUE("Play queue", Icons.Rounded.QueueMusic, "What is playing now")
}

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders")
}

private data class AlbumGroup(
    val key: String,
    val name: String,
    val artist: String,
    val songs: List<Song>
)

private data class ArtistGroup(
    val key: String,
    val name: String,
    val songs: List<Song>
)

private data class FolderGroup(
    val path: String,
    val name: String,
    val songs: List<Song>
)

@Composable
fun LibraryScreen(
    songs: List<Song>,
    playerState: PlayerUiState,
    queue: List<Song>,
    scanning: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    onQueueIndex: (Int) -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current

    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var browserTabKey by rememberSaveable { mutableStateOf(LibraryTab.SONGS.name) }
    val category = categoryKey?.let { key -> LibraryCategory.entries.firstOrNull { it.name == key } }
    val browserTab = LibraryTab.entries.firstOrNull { it.name == browserTabKey } ?: LibraryTab.SONGS

    val albums = remember(songs) {
        songs.groupBy { s -> if (s.albumId > 0L) "id:${s.albumId}" else "name:${s.album.lowercase()}" }
            .map { (key, list) ->
                val first = list.first()
                AlbumGroup(
                    key = key,
                    name = first.album,
                    artist = first.artist,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }
    val artists = remember(songs) {
        songs.groupBy { it.artist.lowercase() }
            .map { (key, list) ->
                ArtistGroup(
                    key = key,
                    name = list.first().artist,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }
    val folders = remember(songs) {
        songs.groupBy { it.folderPath }
            .map { (path, list) ->
                FolderGroup(
                    path = path,
                    name = list.first().folderName,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    BackHandler(enabled = category != null) { categoryKey = null }

    if (category == null) {
        CategoryMenu(
            songs = songs,
            scanning = scanning,
            hasPermission = hasPermission,
            albumCount = albums.size,
            artistCount = artists.size,
            folderCount = folders.size,
            queueCount = queue.size,
            onRequestPermission = onRequestPermission,
            onRescan = onRescan,
            onOpenCategory = { picked ->
                when (picked) {
                    LibraryCategory.PLAYLISTS -> onOpenPlaylists()
                    else -> {
                        categoryKey = picked.name
                        browserTabKey = when (picked) {
                            LibraryCategory.ALBUMS -> LibraryTab.ALBUMS.name
                            LibraryCategory.ARTISTS -> LibraryTab.ARTISTS.name
                            LibraryCategory.FOLDERS -> LibraryTab.FOLDERS.name
                            else -> LibraryTab.SONGS.name
                        }
                    }
                }
            },
            onShuffleAll = { if (songs.isNotEmpty()) onShuffleAll(songs) },
            modifier = modifier
        )
        return
    }

    if (category == LibraryCategory.QUEUE) {
        QueueCategory(
            queue = queue,
            playerState = playerState,
            onQueueIndex = onQueueIndex,
            onPlay = onPlay,
            onEditSong = onEditSong,
            onAddToPlaylist = onAddToPlaylist,
            onMixSong = onMixSong,
            onBack = { categoryKey = null },
            modifier = modifier
        )
        return
    }

    CategoryBrowser(
        title = category.label,
        tab = browserTab,
        onSelectTab = { browserTabKey = it.name },
        onBack = { categoryKey = null },
        songs = songs,
        albums = albums,
        artists = artists,
        folders = folders,
        playerState = playerState,
        onPlay = onPlay,
        onShuffleAll = onShuffleAll,
        onEditSong = onEditSong,
        onAddToPlaylist = onAddToPlaylist,
        onMixSong = onMixSong,
        modifier = modifier
    )
}

@Composable
private fun CategoryMenu(
    songs: List<Song>,
    scanning: Boolean,
    hasPermission: Boolean,
    albumCount: Int,
    artistCount: Int,
    folderCount: Int,
    queueCount: Int,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenCategory: (LibraryCategory) -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "KING MUSIC",
                        style = TextStyle(
                            brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$greeting — pick a shelf to open",
                        style = TextStyle(fontSize = 12.sp),
                        color = p.muted
                    )
                }
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = p.primary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                }
                if (hasPermission) {
                    GlowIcon(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Rescan",
                        onClick = onRescan,
                        enabled = !scanning
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!hasPermission) {
            item {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    corner = cornerFor(theme, 22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Your music, your rules",
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = p.text
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "KING MUSIC only needs permission to read the audio files already on this phone. Nothing is uploaded anywhere and the app has no internet permission. You can browse this screen and the settings first, then allow access when you are ready.",
                        style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
                        color = p.muted
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                            .clickable(onClick = onRequestPermission)
                            .padding(horizontal = 20.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "Allow music access",
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = p.onAccent
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        } else if (songs.isNotEmpty()) {
            item {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    corner = cornerFor(theme, 22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Your library",
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = p.text
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${songs.size} tracks · $albumCount albums · $artistCount artists",
                                style = TextStyle(fontSize = 12.sp),
                                color = p.muted
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KingChip(
                            text = "Shuffle everything",
                            selected = true,
                            icon = Icons.Rounded.Shuffle,
                            onClick = onShuffleAll
                        )
                        KingChip(
                            text = "All songs",
                            selected = false,
                            icon = Icons.Rounded.MusicNote,
                            onClick = { onOpenCategory(LibraryCategory.ALL_SONGS) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        } else if (hasPermission && !scanning) {
            item {
                Text(
                    text = "No music found yet. Add songs to this phone, then tap the refresh button.",
                    style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
                    color = p.muted,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                Spacer(Modifier.height(6.dp))
            }
        }

        val entries = listOf(
            Triple(LibraryCategory.ALL_SONGS, songs.size.toString(), p.primary),
            Triple(LibraryCategory.ALBUMS, albumCount.toString(), p.secondary),
            Triple(LibraryCategory.ARTISTS, artistCount.toString(), p.tertiary),
            Triple(LibraryCategory.FOLDERS, folderCount.toString(), p.primary),
            Triple(LibraryCategory.PLAYLISTS, "", p.secondary),
            Triple(LibraryCategory.QUEUE, if (queueCount > 0) queueCount.toString() else "", p.tertiary)
        )
        items(entries, key = { it.first.name }) { (cat, count, color) ->
            CategoryRow(
                category = cat,
                count = count,
                color = color,
                enabled = hasPermission,
                onClick = {
                    if (!hasPermission) onRequestPermission() else onOpenCategory(cat)
                }
            )
        }
    }
}

@Composable
private fun CategoryRow(
    category: LibraryCategory,
    count: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val p = LocalKingPalette.current
    val iconTint = if (color.luminance() > 0.55f) Color(0xFF15130E) else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = if (enabled) 0.92f else 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = iconTint.copy(alpha = if (enabled) 1f else 0.6f),
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = category.label,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = if (enabled) p.text else p.muted.copy(alpha = 0.65f)
            )
            Text(
                text = category.subtitle,
                style = TextStyle(fontSize = 11.5.sp),
                color = p.muted.copy(alpha = if (enabled) 1f else 0.55f)
            )
        }
        if (count.isNotEmpty()) {
            Text(
                text = count,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = p.muted
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = p.muted.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun QueueCategory(
    queue: List<Song>,
    playerState: PlayerUiState,
    onQueueIndex: (Int) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "PLAY QUEUE",
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
                    color = p.text
                )
                Text(
                    text = if (queue.size == 1) "1 track" else "${queue.size} tracks",
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
            if (queue.isNotEmpty()) {
                KingChip(
                    text = "Shuffle",
                    selected = false,
                    icon = Icons.Rounded.Shuffle,
                    onClick = {
                        if (queue.isNotEmpty()) onPlay(queue.shuffled(), 0)
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (queue.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nothing queued yet. Pick a song from the library.",
                    style = TextStyle(fontSize = 14.sp),
                    color = p.muted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)
            ) {
                itemsIndexed(queue, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    val current = playerState.currentIndex == index &&
                        playerState.mediaId == song.id.toString()
                    SongRow(
                        song = song,
                        isCurrent = current,
                        isPlaying = playerState.isPlaying,
                        onClick = { onQueueIndex(index) },
                        onEdit = { onEditSong(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                        onMix = { onMixSong(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBrowser(
    title: String,
    tab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    onBack: () -> Unit,
    songs: List<Song>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    folders: List<FolderGroup>,
    playerState: PlayerUiState,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    var selectedAlbumKey by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedArtistKey by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFolderPath by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortKey by rememberSaveable { mutableStateOf(SortMode.TITLE.name) }
    val sort = SortMode.entries.firstOrNull { it.name == sortKey } ?: SortMode.TITLE
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Leaving a tab resets its nested collection.
    androidx.compose.runtime.LaunchedEffect(tab) {
        selectedAlbumKey = null
        selectedArtistKey = null
        selectedFolderPath = null
    }

    val visibleSongs = remember(songs, query, sort) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) songs else songs.filter { s ->
            s.title.lowercase().contains(q) ||
                s.artist.lowercase().contains(q) ||
                s.album.lowercase().contains(q)
        }
        when (sort) {
            SortMode.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortMode.ARTIST -> filtered.sortedWith(
                compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.title.lowercase() })
            )
            SortMode.ALBUM -> filtered.sortedWith(
                compareBy({ it.album.lowercase() }, { it.title.lowercase() })
            )
            SortMode.LONGEST -> filtered.sortedByDescending { it.durationMs }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to categories",
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                    color = p.text
                )
                Text(
                    text = "${songs.size} tracks in your library",
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTab.entries.forEach { entry ->
                KingChip(
                    text = entry.label,
                    selected = entry == tab,
                    onClick = { onSelectTab(entry) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (tab) {
            LibraryTab.SONGS -> SongsTab(
                visible = visibleSongs,
                query = query,
                onQueryChange = { query = it },
                sort = sort,
                onSelectSort = { sortKey = it.name },
                playerState = playerState,
                listState = listState,
                onPlay = onPlay,
                onShuffleAll = onShuffleAll,
                onEditSong = onEditSong,
                onAddToPlaylist = onAddToPlaylist,
                onMixSong = onMixSong,
                onAlphabet = { letter ->
                    sortKey = SortMode.TITLE.name
                    val sorted = songs.filter { s ->
                        val q = query.trim().lowercase()
                        q.isEmpty() || s.title.lowercase().contains(q) ||
                            s.artist.lowercase().contains(q) || s.album.lowercase().contains(q)
                    }.sortedBy { it.title.lowercase() }
                    val index = sorted.indexOfFirst { s ->
                        val c = s.title.trimStart().firstOrNull()?.uppercaseChar() ?: '#'
                        if (letter == '#') !c.isLetter() else c == letter
                    }
                    if (index >= 0) scope.launch { listState.scrollToItem(index) }
                }
            )

            LibraryTab.ALBUMS -> {
                val album = albums.firstOrNull { it.key == selectedAlbumKey }
                if (album == null) {
                    AlbumsGrid(
                        albums = albums,
                        onOpen = { selectedAlbumKey = it.key }
                    )
                } else {
                    CollectionDetail(
                        title = album.name,
                        subtitle = "${album.artist} · ${album.songs.size} tracks",
                        songs = album.songs,
                        playerState = playerState,
                        header = {
                            SongArtwork(
                                song = album.songs.firstOrNull(),
                                modifier = Modifier.size(64.dp),
                                corner = 16.dp
                            )
                        },
                        onBack = { selectedAlbumKey = null },
                        onPlay = onPlay,
                        onShuffleAll = onShuffleAll,
                        onEditSong = onEditSong,
                        onAddToPlaylist = onAddToPlaylist,
                        onMixSong = onMixSong
                    )
                }
            }

            LibraryTab.ARTISTS -> {
                val artist = artists.firstOrNull { it.key == selectedArtistKey }
                if (artist == null) {
                    ArtistsGrid(
                        artists = artists,
                        onOpen = { selectedArtistKey = it.key }
                    )
                } else {
                    CollectionDetail(
                        title = artist.name,
                        subtitle = buildString {
                            append(if (artist.songs.size == 1) "1 track" else "${artist.songs.size} tracks")
                            val albumTitles = artist.songs.map { it.album }.distinct()
                            if (albumTitles.isNotEmpty()) append(" · ${albumTitles.size} albums")
                        },
                        songs = artist.songs,
                        playerState = playerState,
                        onBack = { selectedArtistKey = null },
                        onPlay = onPlay,
                        onShuffleAll = onShuffleAll,
                        onEditSong = onEditSong,
                        onAddToPlaylist = onAddToPlaylist,
                        onMixSong = onMixSong
                    )
                }
            }

            LibraryTab.FOLDERS -> {
                val folder = folders.firstOrNull { it.path == selectedFolderPath }
                if (folder == null) {
                    FoldersList(
                        folders = folders,
                        onOpen = { selectedFolderPath = it.path }
                    )
                } else {
                    CollectionDetail(
                        title = folder.name,
                        subtitle = buildString {
                            append(if (folder.songs.size == 1) "1 track" else "${folder.songs.size} tracks")
                            if (folder.path.isNotBlank()) append(" · ${folder.path}")
                        },
                        songs = folder.songs,
                        playerState = playerState,
                        onBack = { selectedFolderPath = null },
                        onPlay = onPlay,
                        onShuffleAll = onShuffleAll,
                        onEditSong = onEditSong,
                        onAddToPlaylist = onAddToPlaylist,
                        onMixSong = onMixSong,
                        showPathInRows = true
                    )
                }
            }
        }
    }
}

@Composable
private fun SongsTab(
    visible: List<Song>,
    query: String,
    onQueryChange: (String) -> Unit,
    sort: SortMode,
    onSelectSort: (SortMode) -> Unit,
    playerState: PlayerUiState,
    listState: LazyListState,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    onAlphabet: (Char) -> Unit
) {
    val p = LocalKingPalette.current
    Column(Modifier.fillMaxSize()) {
        val searchShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(searchShape)
                .background(p.card)
                .border(1.dp, p.border, searchShape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = p.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                cursorBrush = SolidColor(p.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search songs, artists, albums",
                                style = TextStyle(fontSize = 14.sp),
                                color = p.muted
                            )
                        }
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = p.muted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KingChip(
                text = "Play all",
                selected = true,
                icon = Icons.Rounded.PlayArrow,
                onClick = { if (visible.isNotEmpty()) onPlay(visible, 0) }
            )
            KingChip(
                text = "Shuffle",
                selected = false,
                icon = Icons.Rounded.Shuffle,
                onClick = { if (visible.isNotEmpty()) onShuffleAll(visible) }
            )
            SortMode.entries.forEach { mode ->
                KingChip(
                    text = mode.label,
                    selected = sort == mode,
                    onClick = { onSelectSort(mode) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isBlank()) "Nothing here yet.\nAdd some music to your device, then rescan."
                    else "No track matches \"$query\".",
                    style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                    color = p.muted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp, end = if (visible.size > 14) 22.dp else 0.dp)
                ) {
                    itemsIndexed(visible, key = { _, song -> song.id }) { index, song ->
                        val current = playerState.mediaId == song.id.toString()
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = playerState.isPlaying,
                            onClick = { onPlay(visible, index) },
                            onEdit = { onEditSong(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onMix = { onMixSong(song) }
                        )
                    }
                }
                if (visible.size > 14) {
                    AlphabetIndex(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 2.dp),
                        onLetter = onAlphabet
                    )
                }
            }
        }
    }
}

@Composable
private fun AlphabetIndex(
    onLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val letters = remember { ('A'..'Z').toList() + '#' }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        letters.forEach { letter ->
            Text(
                text = letter.toString(),
                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                color = p.muted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(20.dp)
                    .clickable { onLetter(letter) }
                    .padding(vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun AlbumsGrid(
    albums: List<AlbumGroup>,
    onOpen: (AlbumGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (albums.isEmpty()) {
        EmptyCollection("No albums found.")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(albums, key = { it.key }) { album ->
            val shape = RoundedCornerShape(cornerFor(theme, 20.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(p.card)
                    .border(1.dp, p.border, shape)
                    .clickable { onOpen(album) }
                    .padding(10.dp)
            ) {
                SongArtwork(
                    song = album.songs.firstOrNull(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    corner = cornerFor(theme, 14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = album.name,
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.artist,
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (album.songs.size == 1) "1 track" else "${album.songs.size} tracks",
                    style = TextStyle(fontSize = 10.5.sp),
                    color = p.muted.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun ArtistsGrid(
    artists: List<ArtistGroup>,
    onOpen: (ArtistGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (artists.isEmpty()) {
        EmptyCollection("No artists found.")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(artists, key = { it.key }) { artist ->
            val shape = RoundedCornerShape(cornerFor(theme, 20.dp))
            val avatarShape = if (theme == com.kingmusic.player.data.KingTheme.WOOD ||
                theme == com.kingmusic.player.data.KingTheme.CYBER
            ) RoundedCornerShape(cornerFor(theme, 26.dp)) else CircleShape
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(p.card)
                    .border(1.dp, p.border, shape)
                    .clickable { onOpen(artist) }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(avatarShape)
                        .background(
                            Brush.linearGradient(
                                listOf(p.primary.copy(alpha = 0.75f), p.secondary.copy(alpha = 0.55f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = artist.name.trim().firstOrNull()?.uppercase() ?: "?",
                        style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                        color = p.onAccent
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = artist.name,
                    style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (artist.songs.size == 1) "1 track" else "${artist.songs.size} tracks",
                    style = TextStyle(fontSize = 11.sp),
                    color = p.muted
                )
            }
        }
    }
}

@Composable
private fun FoldersList(
    folders: List<FolderGroup>,
    onOpen: (FolderGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (folders.isEmpty()) {
        EmptyCollection("No folders found.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(folders, key = { it.path }) { folder ->
            val shape = RoundedCornerShape(cornerFor(theme, 18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(p.card)
                    .border(1.dp, p.border, shape)
                    .clickable { onOpen(folder) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = p.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (folder.path.isBlank()) "Unknown location" else folder.path,
                        style = TextStyle(fontSize = 11.sp),
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = folder.songs.size.toString(),
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = p.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyCollection(message: String) {
    val p = LocalKingPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = TextStyle(fontSize = 14.sp),
            color = p.muted
        )
    }
}

@Composable
private fun CollectionDetail(
    title: String,
    subtitle: String,
    songs: List<Song>,
    playerState: PlayerUiState,
    header: (@Composable () -> Unit)? = null,
    onBack: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    showPathInRows: Boolean = false
) {
    val p = LocalKingPalette.current
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            if (header != null) {
                header()
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KingChip(
                text = "Play all",
                selected = true,
                icon = Icons.Rounded.PlayArrow,
                onClick = { if (songs.isNotEmpty()) onPlay(songs, 0) }
            )
            KingChip(
                text = "Shuffle",
                selected = false,
                icon = Icons.Rounded.Shuffle,
                onClick = { if (songs.isNotEmpty()) onShuffleAll(songs) }
            )
        }
        Spacer(Modifier.height(8.dp))
        if (songs.isEmpty()) {
            EmptyCollection("No tracks here.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    val current = playerState.mediaId == song.id.toString()
                    Column {
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = playerState.isPlaying,
                            onClick = { onPlay(songs, index) },
                            onEdit = { onEditSong(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onMix = { onMixSong(song) }
                        )
                        if (showPathInRows && song.folderPath.isNotBlank()) {
                            Text(
                                text = song.folderPath,
                                style = TextStyle(fontSize = 10.sp),
                                color = p.muted.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 74.dp, end = 16.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
