package com.kingmusic.player.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongRow
import com.kingmusic.player.ui.theme.LocalKingPalette

private enum class SortMode(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    LONGEST("Longest")
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    playerState: PlayerUiState,
    scanning: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onEditSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SortMode.TITLE) }

    val visible = remember(songs, query, sort) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            songs
        } else {
            songs.filter { s ->
                s.title.lowercase().contains(q) ||
                    s.artist.lowercase().contains(q) ||
                    s.album.lowercase().contains(q)
            }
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
                    text = if (songs.isEmpty()) "No tracks yet" else "${songs.size} tracks in your library",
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
                Spacer(Modifier.width(12.dp))
            }
            GlowIcon(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Rescan",
                onClick = onRescan,
                enabled = !scanning
            )
        }

        Spacer(Modifier.height(14.dp))

        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Let KING MUSIC read your music",
                            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = p.text
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Only the audio permission is requested. Nothing else is touched, and the app never connects to the internet.",
                        style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
                        color = p.muted
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                            .clickable(onClick = onRequestPermission)
                            .padding(horizontal = 22.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Grant music access",
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = androidx.compose.ui.graphics.Color(0xFF07070C)
                        )
                    }
                }
            }
            return@Column
        }

        // Search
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
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                cursorBrush = SolidColor(p.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search songs, artists, albums",
                                style = TextStyle(fontSize = 14.sp),
                                color = p.muted
                            )
                        }
                        innerTextField()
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
                        .clickable { query = "" }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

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
            Spacer(Modifier.width(4.dp))
            SortMode.entries.forEach { mode ->
                KingChip(
                    text = mode.label,
                    selected = sort == mode,
                    onClick = { sort = mode }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (query.isBlank()) "Nothing here yet.\nAdd some music to your device, then tap rescan."
                        else "No track matches \"$query\".",
                        style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
                        color = p.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)
            ) {
                itemsIndexed(visible, key = { _, song -> song.id }) { index, song ->
                    val current = playerState.mediaId == song.id.toString()
                    SongRow(
                        song = song,
                        isCurrent = current,
                        isPlaying = playerState.isPlaying,
                        onClick = { onPlay(visible, index) },
                        onEdit = { onEditSong(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) }
                    )
                }
            }
        }
    }
}
