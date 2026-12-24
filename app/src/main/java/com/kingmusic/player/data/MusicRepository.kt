package com.kingmusic.player.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    private val raw = MutableStateFlow<List<RawSong>>(emptyList())

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    private val _lastScanCount = MutableStateFlow(0)
    val lastScanCount: StateFlow<Int> = _lastScanCount

    fun observeSongs(): Flow<List<Song>> =
        combine(raw, dao.observeOverrides()) { rawSongs, overrides -> merge(rawSongs, overrides) }

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>> = dao.observeAllTracks()

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> =
        combine(raw, dao.observeOverrides(), dao.observePlaylistTracks(playlistId)) { r, o, tracks ->
            val byId = merge(r, o).associateBy { it.id }
            tracks.mapNotNull { byId[it.songId] }
        }

    // ---- library ----

    suspend fun refresh() {
        _scanning.value = true
        val list = withContext(Dispatchers.IO) {
            runCatching { querySongs() }.getOrDefault(emptyList())
        }
        raw.value = list
        _lastScanCount.value = list.size
        _scanning.value = false
    }

    private fun querySongs(): List<RawSong> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val result = mutableListOf<RawSong>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

            while (cursor.moveToNext()) {
                val duration = cursor.getLong(durationCol)
                if (duration <= 0L) continue
                val filePath = if (dataCol >= 0 && !cursor.isNull(dataCol)) cursor.getString(dataCol) else null
                val folder = filePath?.let { File(it).parent }.orEmpty()
                result += RawSong(
                    id = cursor.getLong(idCol),
                    title = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled" },
                    artist = cursor.getString(artistCol).orEmpty().cleanArtist(),
                    album = cursor.getString(albumCol).orEmpty().ifBlank { "Unknown Album" },
                    durationMs = duration,
                    albumId = cursor.getLong(albumIdCol),
                    folderPath = folder
                )
            }
        }
        return result
    }

    // ---- edits ----

    suspend fun saveOverride(songId: Long, title: String?, artist: String?, album: String?) {
        val current = dao.getOverride(songId) ?: SongOverride(songId = songId)
        dao.upsertOverride(
            current.copy(
                title = title?.trim()?.ifBlank { null },
                artist = artist?.trim()?.ifBlank { null },
                album = album?.trim()?.ifBlank { null }
            )
        )
    }

    suspend fun saveCustomArtwork(songId: Long, source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "artwork").also { it.mkdirs() }
            val target = File(dir, "song_$songId.jpg")
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            val current = dao.getOverride(songId) ?: SongOverride(songId = songId)
            dao.upsertOverride(current.copy(artworkPath = target.absolutePath))
            target.absolutePath
        }.getOrNull()
    }

    suspend fun clearOverride(songId: Long) {
        withContext(Dispatchers.IO) {
            dao.getOverride(songId)?.artworkPath?.let { path ->
                runCatching { File(path).delete() }
            }
            dao.deleteOverride(songId)
        }
    }

    // ---- playlists ----

    suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim().ifBlank { "New Playlist" }))

    suspend fun renamePlaylist(playlist: PlaylistEntity, name: String) =
        dao.updatePlaylist(playlist.copy(name = name.trim().ifBlank { playlist.name }))

    suspend fun deletePlaylist(playlist: PlaylistEntity) {
        dao.clearPlaylistTracks(playlist.id)
        dao.deletePlaylist(playlist)
    }

    suspend fun addToPlaylist(playlistId: Long, songId: Long) {
        val next = dao.maxPosition(playlistId) + 1
        dao.insertTrack(PlaylistTrackEntity(playlistId, songId, next))
    }

    suspend fun removeFromPlaylist(playlistId: Long, songId: Long) =
        dao.removeTrack(playlistId, songId)

    // ---- helpers ----

    private fun merge(rawSongs: List<RawSong>, overrides: List<SongOverride>): List<Song> {
        if (overrides.isEmpty()) {
            return rawSongs.map { it.toSong(override = null) }
        }
        val byId = overrides.associateBy { it.songId }
        return rawSongs.map { it.toSong(byId[it.id]) }
    }

    private fun RawSong.toSong(override: SongOverride?) = Song(
        id = id,
        title = override?.title ?: title,
        artist = override?.artist ?: artist,
        album = override?.album ?: album,
        durationMs = durationMs,
        albumId = albumId,
        edited = override != null,
        customArtwork = override?.artworkPath,
        folderPath = folderPath
    )

    private fun String.cleanArtist(): String {
        val trimmed = trim()
        return if (trimmed.isEmpty() || trimmed == "<unknown>") "Unknown Artist" else trimmed
    }

    private data class RawSong(
        val id: Long,
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val albumId: Long,
        val folderPath: String = ""
    )

    companion object {
        fun requiredAudioPermission(): String =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

        fun hasAudioPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, requiredAudioPermission()) ==
                PackageManager.PERMISSION_GRANTED
    }
}
