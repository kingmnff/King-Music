package com.kingmusic.player.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.kingmusic.player.data.Song
import java.io.File

fun Song.toMediaItem(): MediaItem {
    val artUri: Uri? = customArtwork?.let { Uri.fromFile(File(it)) } ?: artworkUri
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artUri)
                .build()
        )
        .build()
}
