package com.kingmusic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.SongRow
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.i18n.tf
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.cornerFor
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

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

private fun pressEnterTransform(): ContentTransform {
    val enter = fadeIn(tween(260)) +
        scaleIn(initialScale = 0.93f, animationSpec = tween(330, easing = FastOutSlowInEasing)) +
        slideInHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it / 10 }
    val exit = fadeOut(tween(190)) +
        scaleOut(targetScale = 1.02f, animationSpec = tween(190))
    return enter togetherWith exit
}

@OptIn(ExperimentalAnimationApi::class)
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
    onPlayNextSongs: (List<Song>) -> Unit,
    onAddToQueueSongs: (List<Song>) -> Unit,
    onAddSongsToPlaylist: (List<Song>) -> Unit,
    onRequestDeleteSongs: (List<Song>) -> Unit,
    onShareSongs: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    onQueueIndex: (Int) -> Unit,
    onOpenPlaylists: () -> Unit,
    onSelectionModeChange: (Boolean) -> Unit,
    importing: Boolean = false,
    onImportMusic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current

    var categoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var browserTabKey by rememberSaveable { mutableStateOf(LibraryTab.SONGS.name) }
    val category = categoryKey?.let { key -> LibraryCategory.entries.firstOrNull { it.name == key } }
    val browserTab = LibraryTab.entries.firstOrNull { it.name == browserTabKey } ?: LibraryTab.SONGS
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var artSong by remember { mutableStateOf<Song?>(null) }
    val selectionMode = selectedIds.isNotEmpty()
    val selectedSongs = remember(selectedIds, songs) { songs.filter { it.id in selectedIds } }

    LaunchedEffect(selectionMode) { onSelectionModeChange(selectionMode) }
    DisposableEffect(Unit) {
        onDispose { onSelectionModeChange(false) }
    }
    LaunchedEffect(categoryKey) { selectedIds = emptySet() }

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

    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }
    BackHandler(enabled = !selectionMode && category != null) { categoryKey = null }

    val toggleSelect: (Song) -> Unit = { song ->
        selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
    }
    val startSelect: (Song) -> Unit = { song ->
        selectedIds = selectedIds + song.id
    }
    val clearSelection: () -> Unit = { selectedIds = emptySet() }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = category,
            transitionSpec = { pressEnterTransform() },
            label = "library-root",
            modifier = Modifier.fillMaxSize()
        ) { cat ->
            when (cat) {
                null -> CategoryMenu(
                    songs = songs,
                    scanning = scanning,
                    hasPermission = hasPermission,
                    albumCount = albums.size,
                    artistCount = artists.size,
                    folderCount = folders.size,
                    queueCount = queue.size,
                    importing = importing,
                    onRequestPermission = onRequestPermission,
                    onRescan = onRescan,
                    onImportMusic = onImportMusic,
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
                    onShuffleAll = { if (songs.isNotEmpty()) onShuffleAll(songs) }
                )

                LibraryCategory.QUEUE -> QueueCategory(
                    queue = queue,
                    playerState = playerState,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    extraBottomPadding = if (selectionMode) 190.dp else 0.dp,
                    onToggleSelect = toggleSelect,
                    onStartSelection = startSelect,
                    onQueueIndex = onQueueIndex,
                    onPlay = onPlay,
                    onEditSong = onEditSong,
                    onAddToPlaylist = onAddToPlaylist,
                    onMixSong = onMixSong,
                    onBack = { categoryKey = null }
                )

                else -> CategoryBrowser(
                    title = t(cat.label),
                    tab = browserTab,
                    onSelectTab = {
                        browserTabKey = it.name
                        clearSelection()
                    },
                    onBack = { categoryKey = null },
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    folders = folders,
                    playerState = playerState,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    extraBottomPadding = if (selectionMode) 190.dp else 0.dp,
                    onToggleSelect = toggleSelect,
                    onStartSelection = startSelect,
                    onPlay = onPlay,
                    onShuffleAll = onShuffleAll,
                    onEditSong = onEditSong,
                    onAddToPlaylist = onAddToPlaylist,
                    onMixSong = onMixSong
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = selectionMode,
            enter = slideInVertically(
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(240, easing = FastOutSlowInEasing)
            ) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            SelectionActionBar(
                selectedCount = selectedIds.size,
                totalCount = songs.size,
                allSelected = songs.isNotEmpty() && selectedIds.size >= songs.size,
                onToggleAll = {
                    selectedIds = if (songs.isNotEmpty() && selectedIds.size >= songs.size) {
                        emptySet()
                    } else {
                        songs.map { it.id }.toSet()
                    }
                },
                onClose = clearSelection,
                onDelete = {
                    onRequestDeleteSongs(selectedSongs)
                    clearSelection()
                },
                onPlayNext = {
                    onPlayNextSongs(selectedSongs)
                    clearSelection()
                },
                onAddToQueue = {
                    onAddToQueueSongs(selectedSongs)
                    clearSelection()
                },
                onAddToPlaylist = {
                    onAddSongsToPlaylist(selectedSongs)
                    clearSelection()
                },
                onShare = {
                    onShareSongs(selectedSongs)
                    clearSelection()
                },
                onInfo = { selectedSongs.firstOrNull()?.let { infoSong = it } },
                onAlbumArt = { selectedSongs.firstOrNull()?.let { artSong = it } }
            )
        }
    }

    infoSong?.let { song ->
        SongInfoDialog(song = song, onDismiss = { infoSong = null })
    }
    artSong?.let { song ->
        AlbumArtDialog(song = song, onDismiss = { artSong = null })
    }
}

@Composable
private fun SelectionActionBar(
    selectedCount: Int,
    totalCount: Int,
    allSelected: Boolean,
    onToggleAll: () -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onAlbumArt: () -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = RoundedCornerShape(topStart = cornerFor(theme, 26.dp), topEnd = cornerFor(theme, 26.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.bgMid)))
            .border(1.dp, p.border, shape)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (allSelected) p.primary else Color.Transparent)
                        .border(1.2.dp, if (allSelected) p.primary else p.text.copy(alpha = 0.7f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (allSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = p.onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (allSelected) t("Deselect all") else t("Select all"),
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = p.text
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "$selectedCount/$totalCount",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = p.muted
            )
            Spacer(Modifier.weight(1f))
            GlowIcon(
                icon = Icons.Rounded.Close,
                contentDescription = t("Close"),
                onClick = onClose,
                size = 34.dp,
                iconSize = 18.dp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SelectionAction(Icons.Rounded.Delete, t("Delete"), onDelete)
            SelectionAction(Icons.Rounded.SkipNext, t("Play next"), onPlayNext)
            SelectionAction(Icons.Rounded.QueueMusic, t("Add to queue"), onAddToQueue)
            SelectionAction(Icons.Rounded.PlaylistPlay, t("Add to playlist"), onAddToPlaylist)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SelectionAction(Icons.Rounded.Share, t("Share"), onShare)
            SelectionAction(Icons.Rounded.Info, t("Info"), onInfo)
            SelectionAction(Icons.Rounded.Image, t("Album art"), onAlbumArt)
        }
    }
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val p = LocalKingPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlowIcon(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            size = 44.dp,
            iconSize = 21.dp,
            background = p.card
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
            color = p.text.copy(alpha = 0.9f),
            maxLines = 1
        )
    }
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
    importing: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onImportMusic: () -> Unit,
    onOpenCategory: (LibraryCategory) -> Unit,
    onShuffleAll: () -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val greetingKey = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val greeting = t(greetingKey)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        text = tf("%s — pick a shelf to open", greeting),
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
                        contentDescription = t("Rescan"),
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
                            text = t("Your music, your rules"),
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = p.text
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = t("KING MUSIC only needs permission to read the audio files already on this phone. Nothing is uploaded anywhere. The app connects to the internet only over HTTPS when it looks for original cover art. You can browse this screen and the settings first, then allow access when you are ready."),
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
                            text = t("Allow music access"),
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
                                text = t("Your library"),
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = p.text
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tf("%d tracks · %d albums · %d artists", songs.size, albumCount, artistCount),
                                style = TextStyle(fontSize = 12.sp),
                                color = p.muted
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KingChip(
                            text = t("Shuffle everything"),
                            selected = true,
                            icon = Icons.Rounded.Shuffle,
                            onClick = onShuffleAll
                        )
                        KingChip(
                            text = t("All songs"),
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
                    text = t("No music found yet. Add songs to this phone, then tap the refresh button."),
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

        item(key = "import-music") {
            ImportMusicRow(
                importing = importing,
                onClick = onImportMusic
            )
        }
    }
}

@Composable
private fun ImportMusicRow(
    importing: Boolean,
    onClick: () -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !importing, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(chipShapeFor(theme))
                .background(p.primary.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            if (importing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = p.onAccent,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AddCircle,
                    contentDescription = null,
                    tint = p.onAccent,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = t("Import music"),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = p.text
            )
            Text(
                text = t("Add audio files from this phone to your library"),
                style = TextStyle(fontSize = 11.5.sp),
                color = p.muted
            )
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
                text = t(category.label),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = if (enabled) p.text else p.muted.copy(alpha = 0.65f)
            )
            Text(
                text = t(category.subtitle),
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
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    extraBottomPadding: Dp,
    onToggleSelect: (Song) -> Unit,
    onStartSelection: (Song) -> Unit,
    onQueueIndex: (Int) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    onBack: () -> Unit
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
                contentDescription = t("Back"),
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = t("Play queue"),
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
                    color = p.text
                )
                Text(
                    text = if (queue.size == 1) t("1 track") else tf("%d tracks", queue.size),
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
            if (queue.isNotEmpty()) {
                KingChip(
                    text = t("Shuffle"),
                    selected = false,
                    icon = Icons.Rounded.Shuffle,
                    onClick = { onPlay(queue.shuffled(), 0) }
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
                    text = t("The queue is empty."),
                    style = TextStyle(fontSize = 14.sp),
                    color = p.muted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp + extraBottomPadding)
            ) {
                itemsIndexed(queue, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    val current = playerState.currentIndex == index &&
                        playerState.mediaId == song.id.toString()
                    SongRow(
                        song = song,
                        isCurrent = current,
                        isPlaying = playerState.isPlaying,
                        selectionMode = selectionMode,
                        selected = song.id in selectedIds,
                        onClick = {
                            if (selectionMode) onToggleSelect(song) else onQueueIndex(index)
                        },
                        onLongClick = {
                            if (selectionMode) onToggleSelect(song) else onStartSelection(song)
                        },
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
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    extraBottomPadding: Dp,
    onToggleSelect: (Song) -> Unit,
    onStartSelection: (Song) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit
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
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    LaunchedEffect(tab) {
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

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = t("Back"),
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                    color = p.text
                )
                Text(
                    text = tf("%d tracks in your library", songs.size),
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
                    text = t(entry.label),
                    selected = entry == tab,
                    onClick = { onSelectTab(entry) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        AnimatedContent(
            targetState = tab,
            transitionSpec = { pressEnterTransform() },
            label = "browser-tab",
            modifier = Modifier.fillMaxSize()
        ) { currentTab ->
            when (currentTab) {
                LibraryTab.SONGS -> SongsTab(
                    visible = visibleSongs,
                    query = query,
                    onQueryChange = { query = it },
                    sort = sort,
                    onSelectSort = { sortKey = it.name },
                    playerState = playerState,
                    listState = listState,
                    selectionMode = selectionMode,
                    selectedIds = selectedIds,
                    extraBottomPadding = extraBottomPadding,
                    onToggleSelect = onToggleSelect,
                    onStartSelection = onStartSelection,
                    onPlay = onPlay,
                    onShuffleAll = onShuffleAll,
                    onEditSong = onEditSong,
                    onAddToPlaylist = onAddToPlaylist,
                    onMixSong = onMixSong,
                    activeLetter = activeLetter,
                    onActiveLetter = { activeLetter = it },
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
                    },
                    onScrub = { fraction ->
                        if (visibleSongs.isNotEmpty()) {
                            val index = (fraction * (visibleSongs.size - 1)).toInt()
                                .coerceIn(0, visibleSongs.lastIndex)
                            scope.launch { listState.scrollToItem(index) }
                        }
                    }
                )

                LibraryTab.ALBUMS -> {
                    AnimatedContent(
                        targetState = selectedAlbumKey,
                        transitionSpec = { pressEnterTransform() },
                        label = "album-detail",
                        modifier = Modifier.fillMaxSize()
                    ) { albumKey ->
                        val album = albums.firstOrNull { it.key == albumKey }
                        if (album == null) {
                            AlbumsGrid(
                                albums = albums,
                                bottomPadding = extraBottomPadding,
                                onOpen = { selectedAlbumKey = it.key }
                            )
                        } else {
                            CollectionDetail(
                                title = album.name,
                                subtitle = tf(
                                    "%s · %d tracks",
                                    album.artist,
                                    album.songs.size
                                ),
                                songs = album.songs,
                                playerState = playerState,
                                selectionMode = selectionMode,
                                selectedIds = selectedIds,
                                extraBottomPadding = extraBottomPadding,
                                header = {
                                    SongArtwork(
                                        song = album.songs.firstOrNull(),
                                        modifier = Modifier.size(64.dp),
                                        corner = 16.dp
                                    )
                                },
                                onToggleSelect = onToggleSelect,
                                onStartSelection = onStartSelection,
                                onBack = { selectedAlbumKey = null },
                                onPlay = onPlay,
                                onShuffleAll = onShuffleAll,
                                onEditSong = onEditSong,
                                onAddToPlaylist = onAddToPlaylist,
                                onMixSong = onMixSong
                            )
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    AnimatedContent(
                        targetState = selectedArtistKey,
                        transitionSpec = { pressEnterTransform() },
                        label = "artist-detail",
                        modifier = Modifier.fillMaxSize()
                    ) { artistKey ->
                        val artist = artists.firstOrNull { it.key == artistKey }
                        if (artist == null) {
                            ArtistsGrid(
                                artists = artists,
                                bottomPadding = extraBottomPadding,
                                onOpen = { selectedArtistKey = it.key }
                            )
                        } else {
                            CollectionDetail(
                                title = artist.name,
                                subtitle = if (artist.songs.size == 1) t("1 track")
                                else tf("%d tracks", artist.songs.size),
                                songs = artist.songs,
                                playerState = playerState,
                                selectionMode = selectionMode,
                                selectedIds = selectedIds,
                                extraBottomPadding = extraBottomPadding,
                                onToggleSelect = onToggleSelect,
                                onStartSelection = onStartSelection,
                                onBack = { selectedArtistKey = null },
                                onPlay = onPlay,
                                onShuffleAll = onShuffleAll,
                                onEditSong = onEditSong,
                                onAddToPlaylist = onAddToPlaylist,
                                onMixSong = onMixSong
                            )
                        }
                    }
                }

                LibraryTab.FOLDERS -> {
                    AnimatedContent(
                        targetState = selectedFolderPath,
                        transitionSpec = { pressEnterTransform() },
                        label = "folder-detail",
                        modifier = Modifier.fillMaxSize()
                    ) { path ->
                        val folder = folders.firstOrNull { it.path == path }
                        if (folder == null) {
                            FoldersList(
                                folders = folders,
                                bottomPadding = extraBottomPadding,
                                onOpen = { selectedFolderPath = it.path }
                            )
                        } else {
                            CollectionDetail(
                                title = folder.name,
                                subtitle = (if (folder.songs.size == 1) t("1 track")
                                else tf("%d tracks", folder.songs.size)) +
                                    if (folder.path.isNotBlank()) " · ${folder.path}" else "",
                                songs = folder.songs,
                                playerState = playerState,
                                selectionMode = selectionMode,
                                selectedIds = selectedIds,
                                extraBottomPadding = extraBottomPadding,
                                onToggleSelect = onToggleSelect,
                                onStartSelection = onStartSelection,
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
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    extraBottomPadding: Dp,
    onToggleSelect: (Song) -> Unit,
    onStartSelection: (Song) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMixSong: (Song) -> Unit,
    activeLetter: Char?,
    onActiveLetter: (Char?) -> Unit,
    onAlphabet: (Char) -> Unit,
    onScrub: (Float) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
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
                                text = t("Search songs, artists, albums"),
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
                    contentDescription = t("Close"),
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
                text = t("Play all"),
                selected = true,
                icon = Icons.Rounded.PlayArrow,
                onClick = { if (visible.isNotEmpty()) onPlay(visible, 0) }
            )
            KingChip(
                text = t("Shuffle"),
                selected = false,
                icon = Icons.Rounded.Shuffle,
                onClick = { if (visible.isNotEmpty()) onShuffleAll(visible) }
            )
            SortMode.entries.forEach { mode ->
                KingChip(
                    text = t(mode.label),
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
                    text = if (query.isBlank()) {
                        t("Nothing here yet.\nAdd some music to your device, then rescan.")
                    } else {
                        tf("No track matches \"%s\".", query)
                    },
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
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = 20.dp + extraBottomPadding,
                        end = if (visible.size > 14) 22.dp else 0.dp
                    )
                ) {
                    itemsIndexed(visible, key = { _, song -> song.id }) { index, song ->
                        val current = playerState.mediaId == song.id.toString()
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = playerState.isPlaying,
                            selectionMode = selectionMode,
                            selected = song.id in selectedIds,
                            onClick = {
                                if (selectionMode) onToggleSelect(song) else onPlay(visible, index)
                            },
                            onLongClick = {
                                if (selectionMode) onToggleSelect(song) else onStartSelection(song)
                            },
                            onEdit = { onEditSong(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onMix = { onMixSong(song) }
                        )
                    }
                }
                if (visible.size > 14) {
                    AlphabetIndex(
                        onLetterTap = onAlphabet,
                        onScrubFraction = onScrub,
                        onActiveLetter = onActiveLetter,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 2.dp)
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeLetter != null,
                        enter = scaleIn(initialScale = 0.6f, animationSpec = tween(160)) + fadeIn(tween(160)),
                        exit = scaleOut(targetScale = 0.6f, animationSpec = tween(160)) + fadeOut(tween(160)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 36.dp)
                    ) {
                        val bubbleShape = RoundedCornerShape(cornerFor(theme, 18.dp))
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(bubbleShape)
                                .background(p.cardStrong.copy(alpha = 0.92f))
                                .border(1.dp, p.primary.copy(alpha = 0.45f), bubbleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeLetter?.toString() ?: "",
                                style = TextStyle(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.primary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetIndex(
    onLetterTap: (Char) -> Unit,
    onScrubFraction: (Float) -> Unit,
    onActiveLetter: (Char?) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val letters = remember { ('A'..'Z').toList() + '#' }
    val currentOnTap by rememberUpdatedState(onLetterTap)
    val currentOnScrub by rememberUpdatedState(onScrubFraction)
    val currentOnActive by rememberUpdatedState(onActiveLetter)
    var trackHeight by remember { mutableStateOf(1f) }

    Column(
        modifier = modifier
            .onSizeChanged { trackHeight = it.height.coerceAtLeast(1).toFloat() }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val h = size.height.coerceAtLeast(1).toFloat()
                    fun letterAt(y: Float): Char {
                        val idx = ((y / h).coerceIn(0f, 1f) * (letters.size - 1)).toInt()
                            .coerceIn(0, letters.lastIndex)
                        return letters[idx]
                    }
                    var moved = false
                    var lastY = down.position.y
                    currentOnActive(letterAt(lastY))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dy = change.position.y - down.position.y
                        if (!moved && abs(dy) > 6.dp.toPx()) moved = true
                        lastY = change.position.y
                        if (moved) {
                            currentOnActive(letterAt(lastY))
                            currentOnScrub((lastY / h).coerceIn(0f, 1f))
                        }
                        change.consume()
                    }
                    if (!moved) {
                        currentOnTap(letterAt(lastY))
                    }
                    currentOnActive(null)
                }
            },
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
                    .padding(vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun AlbumsGrid(
    albums: List<AlbumGroup>,
    bottomPadding: Dp,
    onOpen: (AlbumGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (albums.isEmpty()) {
        EmptyCollection(t("No albums found."))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp + bottomPadding),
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
                    text = if (album.songs.size == 1) t("1 track") else tf("%d tracks", album.songs.size),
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
    bottomPadding: Dp,
    onOpen: (ArtistGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (artists.isEmpty()) {
        EmptyCollection(t("No artists found."))
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp + bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        gridItems(artists, key = { it.key }) { artist ->
            val shape = RoundedCornerShape(cornerFor(theme, 20.dp))
            val avatarShape = if (com.kingmusic.player.ui.theme.isHardTheme(theme)) {
                RoundedCornerShape(cornerFor(theme, 26.dp))
            } else {
                CircleShape
            }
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
                    text = if (artist.songs.size == 1) t("1 track") else tf("%d tracks", artist.songs.size),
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
    bottomPadding: Dp,
    onOpen: (FolderGroup) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (folders.isEmpty()) {
        EmptyCollection(t("No folders found."))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp + bottomPadding),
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
                        text = if (folder.path.isBlank()) t("Unknown location") else folder.path,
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
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    extraBottomPadding: Dp,
    onToggleSelect: (Song) -> Unit,
    onStartSelection: (Song) -> Unit,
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
                contentDescription = t("Back"),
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
                text = t("Play all"),
                selected = true,
                icon = Icons.Rounded.PlayArrow,
                onClick = { if (songs.isNotEmpty()) onPlay(songs, 0) }
            )
            KingChip(
                text = t("Shuffle"),
                selected = false,
                icon = Icons.Rounded.Shuffle,
                onClick = { if (songs.isNotEmpty()) onShuffleAll(songs) }
            )
        }
        Spacer(Modifier.height(8.dp))
        if (songs.isEmpty()) {
            EmptyCollection(t("No tracks here."))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp + extraBottomPadding)
            ) {
                itemsIndexed(songs, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    val current = playerState.mediaId == song.id.toString()
                    Column {
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = playerState.isPlaying,
                            selectionMode = selectionMode,
                            selected = song.id in selectedIds,
                            onClick = {
                                if (selectionMode) onToggleSelect(song) else onPlay(songs, index)
                            },
                            onLongClick = {
                                if (selectionMode) onToggleSelect(song) else onStartSelection(song)
                            },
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
