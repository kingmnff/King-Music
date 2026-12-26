package com.kingmusic.player.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore

/**
 * A track as the app shows it: MediaStore values with the user's overrides applied.
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumId: Long,
    val edited: Boolean,
    val customArtwork: String?,
    val folderPath: String = "",
    val filePath: String? = null
) {
    val folderName: String
        get() = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Music" }

    val uri: Uri
        get() = filePath?.let { Uri.fromFile(java.io.File(it)) }
            ?: ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

    val artworkUri: Uri?
        get() = if (albumId > 0L) ContentUris.withAppendedId(ALBUM_ART_URI, albumId) else null

    val isImported: Boolean get() = filePath != null

    companion object {
        private val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
