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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.AppLanguage
import com.kingmusic.player.data.CoverFinder
import com.kingmusic.player.data.PlaylistEntity
import com.kingmusic.player.data.Song
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.KingToggle
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.i18n.tf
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
private fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = LocalKingPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = p.onAccent
        )
    }
}

@Composable
fun EditSongDialog(
    song: Song,
    tagBusy: Boolean = false,
    coverCandidates: List<CoverFinder.Candidate> = emptyList(),
    coverLookupBusy: Boolean = false,
    onFindCovers: (() -> Unit)? = null,
    onPickCover: ((CoverFinder.Candidate) -> Unit)? = null,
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
    var showCovers by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onPickArtwork(uri)
    }

    SheetScaffold(title = t("Edit track"), onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(
                song = song,
                modifier = Modifier.size(72.dp),
                corner = 16.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = t("Cover art"),
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KingChip(
                        text = t("Change"),
                        selected = true,
                        icon = Icons.Rounded.Image,
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    if (onFindCovers != null) {
                        KingChip(
                            text = t("Original covers"),
                            selected = false,
                            icon = Icons.Rounded.Search,
                            onClick = {
                                onFindCovers()
                                showCovers = true
                            }
                        )
                    }
                }
            }
        }

        if (showCovers && onFindCovers != null) {
            Spacer(Modifier.height(12.dp))
            CoverFinderRow(
                busy = coverLookupBusy,
                candidates = coverCandidates,
                onPick = { candidate ->
                    onPickCover?.invoke(candidate)
                    showCovers = false
                }
            )
        }

        Spacer(Modifier.height(14.dp))

        FieldBox(value = title, onChange = { title = it }, label = t("Title"))
        Spacer(Modifier.height(10.dp))
        FieldBox(value = artist, onChange = { artist = it }, label = t("Artist"))
        Spacer(Modifier.height(10.dp))
        FieldBox(value = album, onChange = { album = it }, label = t("Album"))

        if (onTagWrite != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("Also write into the file's tags"),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        color = p.text
                    )
                    Text(
                        text = t("Updates the title, artist, album and (if changed) the cover inside the original MP3, FLAC or M4A file. Android may ask you to allow editing this file."),
                        style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                        color = p.muted
                    )
                }
                Spacer(Modifier.width(10.dp))
                KingToggle(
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
                    text = t("Reset"),
                    selected = false,
                    icon = Icons.Rounded.Restore,
                    onClick = {
                        onReset()
                        onDismiss()
                    }
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = p.onAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (tagBusy) t("Saving…") else t("Save"),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = p.onAccent
                )
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    label: String,
    playlists: List<PlaylistEntity>,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    var newName by remember { mutableStateOf("") }

    SheetScaffold(title = t("Add to playlist"), onDismiss = onDismiss) {
        Text(
            text = label,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))

        if (playlists.isEmpty()) {
            Text(
                text = t("No playlists yet — make one below."),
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
                                    text = t("New playlist name"),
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
                    text = t("Create"),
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
        FieldBox(value = name, onChange = { name = it }, label = t("Name"))
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = confirmLabel,
            onClick = {
                if (name.isNotBlank()) {
                    onConfirm(name)
                    onDismiss()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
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
                    text = if (count == 1) t("1 track") else tf("%d tracks", count),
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
    SheetScaffold(title = t("Notice"), onDismiss = onDismiss) {
        Text(
            text = message,
            style = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp),
            color = p.text
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = t("OK"),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun LanguageDialog(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    SheetScaffold(title = t("Choose language"), onDismiss = onDismiss) {
        AppLanguage.entries.forEach { language ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (language == current) p.primary.copy(alpha = 0.14f) else p.card)
                    .clickable { onSelect(language) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.nativeLabel,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = p.text,
                    modifier = Modifier.weight(1f)
                )
                if (language == current) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = t("Close"),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SongInfoDialog(
    song: Song,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    SheetScaffold(title = t("Info"), onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(
                song = song,
                modifier = Modifier.size(64.dp),
                corner = 16.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        InfoRow(t("Album"), song.album)
        InfoRow(t("Duration"), formatDuration(song.durationMs))
        InfoRow(t("Folder"), song.folderName)
        if (song.folderPath.isNotBlank()) {
            InfoRow(t("Location"), song.folderPath)
        }
        InfoRow(
            t("File tags"),
            if (song.edited) t("Edited inside KING MUSIC") else t("Original file tags")
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = t("Close"),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val p = LocalKingPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 12.sp),
            color = p.muted,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = TextStyle(fontSize = 12.5.sp),
            color = p.text,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AlbumArtDialog(
    song: Song,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            corner = 26.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            SongArtwork(
                song = song,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                corner = 20.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = song.title,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                style = TextStyle(fontSize = 12.sp),
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = t("Close preview"),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Horizontal strip of covers found for this track: embedded, folder images, album art. */
@Composable
private fun CoverFinderRow(
    busy: Boolean,
    candidates: List<CoverFinder.Candidate>,
    onPick: (CoverFinder.Candidate) -> Unit
) {
    val p = LocalKingPalette.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = t("Pictures found for this song"),
            style = TextStyle(fontSize = 11.sp, letterSpacing = 1.4.sp),
            color = p.muted
        )
        Spacer(Modifier.height(8.dp))
        if (busy && candidates.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = p.primary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = t("Looking for the original cover…"),
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
        } else if (candidates.isEmpty()) {
            Text(
                text = t("No cover was found inside the file, next to it, or in the album. You can pick any picture yourself."),
                style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
                color = p.muted
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                candidates.forEach { candidate ->
                    Column(
                        modifier = Modifier
                            .width(88.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.card)
                            .border(1.dp, p.border, RoundedCornerShape(14.dp))
                            .clickable { onPick(candidate) }
                            .padding(6.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = rememberCoverBitmap(candidate),
                            contentDescription = candidate.label,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = coverLabel(candidate),
                            style = TextStyle(fontSize = 9.5.sp),
                            color = p.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun byteToImageBitmap(bytes: ByteArray) =
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        ?.asImageBitmap()

@Composable
private fun coverLabel(candidate: CoverFinder.Candidate): String = when (candidate.source) {
    CoverFinder.Source.EMBEDDED -> t("In this file")
    CoverFinder.Source.ALBUM_ART -> t("Album art")
    CoverFinder.Source.FOLDER_IMAGE -> candidate.label
    CoverFinder.Source.ONLINE -> t("Online") + " · " + candidate.label
}

@Composable
private fun rememberCoverBitmap(candidate: CoverFinder.Candidate) =
    androidx.compose.runtime.remember(candidate) {
        byteToImageBitmap(candidate.bytes) ?: androidx.compose.ui.graphics.ImageBitmap(1, 1)
    }
