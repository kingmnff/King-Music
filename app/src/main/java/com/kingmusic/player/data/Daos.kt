package com.kingmusic.player.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {

    // ---- song overrides ----

    @Query("SELECT * FROM song_overrides")
    fun observeOverrides(): Flow<List<SongOverride>>

    @Query("SELECT * FROM song_overrides WHERE songId = :songId LIMIT 1")
    suspend fun getOverride(songId: Long): SongOverride?

    @Upsert
    suspend fun upsertOverride(override: SongOverride)

    @Query("DELETE FROM song_overrides WHERE songId = :songId")
    suspend fun deleteOverride(songId: Long)

    // ---- playlists ----

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Delete
    suspend fun deletePlaylist(playlist: PlaylistEntity)

    // ---- playlist tracks ----

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC")
    fun observeAllTracks(): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(track: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeTrack(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    // ---- cached waveforms ----

    @Query("SELECT * FROM waveforms WHERE songId = :songId LIMIT 1")
    suspend fun getWaveform(songId: Long): WaveformEntity?

    @Upsert
    suspend fun upsertWaveform(waveform: WaveformEntity)
}
