package com.kingmusic.player.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.PlaylistEntity
import com.kingmusic.player.data.Song
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.theme.LocalKingPalette

@Composable
private fun FieldBox(
    value: String,
    onChange: (String) -> Unit,
    label: String
) {
    val p = LocalKingPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = TextStyle(fontSize = 10.sp, letterSpacing = 1.5.sp),
            color = p.muted
        )
        Spacer(Modifier.height(5.dp))
        val shape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(p.card)
                .border(1.dp, p.border, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                cursorBrush = SolidColor(p.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun EditSongDialog(
    song: Song,
    tagBusy: Boolean = false,
    onSave: (title: String, artist: String, album: String) -> Unit,
    onTagWrite: ((title: String, artist: String, album: String) -> Unit)? = null,
    onPickArtwork: (Uri) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    var album by remember { mutableStateOf(song.album) }
    var writeTags by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onPickArtwork(uri)
    }

    SheetScaffold(title = "Edit track", onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(
                song = song,
                modifier = Modifier.size(72.dp),
                corner = 16.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cover art",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KingChip(
                        text = "Change",
                        selected = true,
                        icon = Icons.Rounded.Image,
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        FieldBox(value = title, onChange = { title = it }, label = "Title")
        Spacer(Modifier.height(10.dp))
        FieldBox(value = artist, onChange = { artist = it }, label = "Artist")
        Spacer(Modifier.height(10.dp))
        FieldBox(value = album, onChange = { album = it }, label = "Album")

        if (onTagWrite != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Also write into the file's tags",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        color = p.text
                    )
                    Text(
                        text = "Updates the title, artist, album and (if changed) the cover inside the original MP3, FLAC or M4A file. Android may ask you to allow editing this file.",
                        style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                        color = p.muted
                    )
                }
                Spacer(Modifier.width(10.dp))
                com.kingmusic.player.ui.components.KingToggle(
                    checked = writeTags,
                    onCheckedChange = { writeTags = it },
                    enabled = !tagBusy
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (song.edited) {
                KingChip(
                    text = "Reset",
                    selected = false,
                    icon = Icons.Rounded.Restore,
                    onClick = {
                        onReset()
                        onDismiss()
                    }
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                    .clickable(enabled = !tagBusy) {
                        onSave(title, artist, album)
                        if (writeTags && onTagWrite != null) {
                            onTagWrite(title, artist, album)
                        }
                        onDismiss()
                    }
                    .padding(horizontal = 20.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = p.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (tagBusy) "Saving…" else "Save",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = p.onAccent
                    )
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<PlaylistEntity>,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    var newName by remember { mutableStateOf("") }

    SheetScaffold(title = "Add to playlist", onDismiss = onDismiss) {
        Text(
            text = song.title,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))

        if (playlists.isEmpty()) {
            Text(
                text = "No playlists yet — make one below.",
                style = TextStyle(fontSize = 12.5.sp),
                color = p.muted
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                playlists.forEach { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.card)
                            .clickable {
                                onPick(playlist.id)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playlist.name,
                            style = TextStyle(fontSize = 14.sp),
                            color = p.text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(p.card)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    textStyle = TextStyle(color = p.text, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (newName.isEmpty()) {
                                Text(
                                    text = "New playlist name",
                                    style = TextStyle(fontSize = 13.sp),
                                    color = p.muted
                                )
                            }
                            inner()
                        }
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                    .clickable {
                        if (newName.isNotBlank()) {
                            onCreate(newName)
                            onDismiss()
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Create",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = p.onAccent
                )
            }
        }
    }
}

@Composable
fun PlaylistNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    var name by remember { mutableStateOf(initial) }

    SheetScaffold(title = title, onDismiss = onDismiss) {
        FieldBox(value = name, onChange = { name = it }, label = "Name")
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                .clickable {
                    if (name.isNotBlank()) {
                        onConfirm(name)
                        onDismiss()
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = confirmLabel,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = p.onAccent
            )
        }
    }
}

@Composable
fun PlaylistListPanel(
    name: String,
    count: Int,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    val p = LocalKingPalette.current
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        corner = 20.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (count == 1) "1 track" else "$count tracks",
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
            trailing()
        }
    }
}



@Composable
fun TagReportDialog(
    message: String,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    SheetScaffold(title = "File tags", onDismiss = onDismiss) {
        Text(
            text = message,
            style = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp),
            color = p.text
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                .clickable(onClick = onDismiss)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "OK",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = p.onAccent
            )
        }
    }
}
