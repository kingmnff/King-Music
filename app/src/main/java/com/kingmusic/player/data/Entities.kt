package com.kingmusic.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Per-song edits the user made on top of what MediaStore reports.
 * A null field means "use the value from the file".
 */
@Entity(tableName = "song_overrides")
data class SongOverride(
    @PrimaryKey val songId: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artworkPath: String? = null
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "songId"])
data class PlaylistTrackEntity(
    val playlistId: Long,
    val songId: Long,
    val position: Int
)

/**
 * Downsampled amplitude curve of a track, used by the waveform seek bar and
 * the music-reactive visualizers. Stored as little-endian float arrays.
 */
@Entity(tableName = "waveforms")
data class WaveformEntity(
    @PrimaryKey val songId: Long,
    val frameMs: Int,
    val rms: ByteArray,
    val bass: ByteArray
)
