package com.kingmusic.player.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingmusic.player.data.PlaylistEntity
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongRow
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.i18n.tf
import com.kingmusic.player.ui.theme.LocalKingPalette
import kotlinx.coroutines.flow.Flow

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    trackCounts: Map<Long, Int>,
    playerState: PlayerUiState,
    songsFlow: (Long) -> Flow<List<Song>>,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (PlaylistEntity, String) -> Unit,
    onDelete: (PlaylistEntity) -> Unit,
    onRemoveTrack: (Long, Long) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current

    var openId by remember { mutableStateOf<Long?>(null) }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PlaylistEntity?>(null) }
    var deleting by remember { mutableStateOf<PlaylistEntity?>(null) }

    val open = playlists.firstOrNull { it.id == openId }

    androidx.activity.compose.BackHandler(enabled = open != null) { openId = null }

    if (open == null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("PLAYLISTS"),
                        style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                        color = p.text
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t("Your own collections"),
                        style = TextStyle(fontSize = 12.sp),
                        color = p.muted
                    )
                }
                GlowIcon(
                    icon = Icons.Rounded.Add,
                    contentDescription = t("New playlist"),
                    onClick = { creating = true },
                    tint = p.primary
                )
            }

            Spacer(Modifier.height(14.dp))

            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t("No playlists yet.\nTap + to create one, then add songs from their menu."),
                        style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                        color = p.muted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        var menuOpen by remember { mutableStateOf(false) }
                        PlaylistListPanel(
                            name = playlist.name,
                            count = trackCounts[playlist.id] ?: 0,
                            onClick = { openId = playlist.id }
                        ) {
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = t("Playlist menu"),
                                        tint = p.muted
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(t("Rename")) },
                                        onClick = {
                                            menuOpen = false
                                            renaming = playlist
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Delete")) },
                                        onClick = {
                                            menuOpen = false
                                            deleting = playlist
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val songs by remember(open.id) { songsFlow(open.id) }
            .collectAsStateWithLifecycle(initialValue = emptyList())

        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = t("Back"),
                    onClick = { openId = null }
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = open.name,
                        style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (songs.size == 1) t("1 track") else tf("%d tracks", songs.size),
                        style = TextStyle(fontSize = 12.sp),
                        color = p.muted
                    )
                }
                GlowIcon(
                    icon = Icons.Rounded.Delete,
                    contentDescription = t("Delete playlist"),
                    onClick = { deleting = open }
                )
            }

            Spacer(Modifier.height(12.dp))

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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t("This playlist is empty.\nAdd songs from the library menu."),
                        style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                        color = p.muted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)
                ) {
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        val current = playerState.mediaId == song.id.toString()
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = playerState.isPlaying,
                            onClick = { onPlay(songs, index) },
                            onEdit = { onEditSong(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onRemoveFromPlaylist = { onRemoveTrack(open.id, song.id) }
                        )
                    }
                }
            }
        }
    }

    if (creating) {
        PlaylistNameDialog(
            title = t("New playlist"),
            initial = "",
            confirmLabel = t("Create"),
            onConfirm = onCreate,
            onDismiss = { creating = false }
        )
    }

    renaming?.let { playlist ->
        PlaylistNameDialog(
            title = t("Rename playlist"),
            initial = playlist.name,
            confirmLabel = t("Save"),
            onConfirm = { onRename(playlist, it) },
            onDismiss = { renaming = null }
        )
    }

    deleting?.let { playlist ->
        SheetScaffold(title = t("Delete playlist"), onDismiss = { deleting = null }) {
            Text(
                text = tf("Remove \"%s\"? The music files on your device stay untouched.", playlist.name),
                style = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp),
                color = p.text
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KingChip(
                    text = t("Cancel"),
                    selected = false,
                    onClick = { deleting = null }
                )
                KingChip(
                    text = t("Delete"),
                    selected = true,
                    onClick = {
                        onDelete(playlist)
                        if (openId == playlist.id) openId = null
                        deleting = null
                    }
                )
            }
        }
    }
}
