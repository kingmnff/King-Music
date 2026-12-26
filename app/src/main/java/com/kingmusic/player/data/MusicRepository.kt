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
            val mediaStore = runCatching { querySongs() }.getOrDefault(emptyList())
            val imported = runCatching { queryImportedSongs() }.getOrDefault(emptyList())
            mediaStore + imported
        }
        raw.value = list
        _lastScanCount.value = list.size
        _scanning.value = false
    }

    private fun queryImportedSongs(): List<RawSong> {
        val dir = java.io.File(context.filesDir, "Imported")
        if (!dir.exists()) return emptyList()
        val files = dir.listFiles()?.filter {
            it.isFile && it.extension.lowercase() in IMPORT_EXTENSIONS && it.length() > 0
        }?.sortedBy { it.name.lowercase() } ?: return emptyList()
        val result = mutableListOf<RawSong>()
        for (file in files) {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                val duration = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                if (duration <= 0L) continue
                val title = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_TITLE
                )?.trim().orEmpty().ifBlank { file.nameWithoutExtension }
                val artist = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST
                )?.trim().orEmpty().cleanArtist()
                val album = retriever.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM
                )?.trim().orEmpty().ifBlank { "Imported" }
                val id = -(kotlin.math.abs(file.name.hashCode().toLong()) + 10_000L)
                result += RawSong(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = duration,
                    albumId = 0L,
                    folderPath = dir.absolutePath,
                    filePath = file.absolutePath
                )
            } catch (_: Throwable) {
                // Skip unreadable files silently.
            } finally {
                runCatching { retriever.release() }
            }
        }
        return result
    }

    suspend fun importAudioFiles(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        val dir = java.io.File(context.filesDir, "Imported").also { it.mkdirs() }
        var copied = 0
        for (uri in uris) {
            val ok = runCatching {
                val displayName = queryDisplayName(uri)
                    ?: "track_${System.currentTimeMillis()}.${extensionForMime(context.contentResolver.getType(uri))}"
                val safeName = displayName
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .ifBlank { "track_${System.currentTimeMillis()}.mp3" }
                var target = java.io.File(dir, safeName)
                var counter = 1
                while (target.exists()) {
                    val base = safeName.substringBeforeLast('.')
                    val ext = safeName.substringAfterLast('.', "")
                    target = java.io.File(dir, if (ext.isEmpty()) "${base}_$counter" else "${base}_$counter.$ext")
                    counter++
                }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output ->
                        var total = 0L
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_IMPORT_BYTES) error("file too large")
                            output.write(buffer, 0, read)
                        }
                    }
                    true
                } ?: false
            }.getOrElse { false }
            if (ok) copied++
        }
        copied
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun extensionForMime(mime: String?): String = when {
        mime == null -> "mp3"
        mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
        mime.contains("mp4") || mime.contains("m4a") -> "m4a"
        mime.contains("flac") -> "flac"
        mime.contains("ogg") || mime.contains("opus") -> "ogg"
        mime.contains("wav") -> "wav"
        mime.contains("aac") -> "aac"
        else -> "mp3"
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

    suspend fun saveCustomArtworkBytes(songId: Long, bytes: ByteArray): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "artwork").also { it.mkdirs() }
            val target = File(dir, "song_$songId.jpg")
            target.writeBytes(bytes)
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
        folderPath = folderPath,
        filePath = filePath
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
        val folderPath: String = "",
        val filePath: String? = null
    )

    companion object {
        private val IMPORT_EXTENSIONS = setOf("mp3", "m4a", "flac", "ogg", "opus", "wav", "aac")
        private const val MAX_IMPORT_BYTES = 256L * 1024L * 1024L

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
