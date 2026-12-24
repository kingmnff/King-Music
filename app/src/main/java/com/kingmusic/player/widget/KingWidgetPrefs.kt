package com.kingmusic.player.widget

import android.content.Context

/**
 * Small synchronous store shared by the app process and the home-screen widget.
 * DataStore is asynchronous and not reliable inside a BroadcastReceiver, so the
 * handful of values the widget needs are mirrored here whenever they change.
 */
object KingWidgetPrefs {

    private const val PREFS = "king_widget"
    private const val KEY_THEME = "theme"
    private const val KEY_ACCENT = "accent"
    private const val KEY_HAS_TRACK = "has_track"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK = "artwork"
    private const val KEY_PLAYING = "playing"

    data class PlaybackSnapshot(
        val hasTrack: Boolean,
        val title: String,
        val artist: String,
        val artwork: String?,
        val isPlaying: Boolean
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun updateTheme(context: Context, theme: com.kingmusic.player.data.KingTheme) {
        prefs(context).edit().putString(KEY_THEME, theme.key).apply()
        KingWidgetProvider.updateAll(context)
    }

    fun updateAccent(context: Context, accent: Int) {
        prefs(context).edit().putInt(KEY_ACCENT, accent.coerceIn(0, 2)).apply()
        KingWidgetProvider.updateAll(context)
    }

    fun themeKey(context: Context): String =
        prefs(context).getString(KEY_THEME, null) ?: "obsidian"

    fun accent(context: Context): Int = prefs(context).getInt(KEY_ACCENT, 0).coerceIn(0, 2)

    fun savePlayback(
        context: Context,
        hasTrack: Boolean,
        title: String,
        artist: String,
        artwork: String?,
        isPlaying: Boolean
    ) {
        prefs(context).edit()
            .putBoolean(KEY_HAS_TRACK, hasTrack)
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putString(KEY_ARTWORK, artwork)
            .putBoolean(KEY_PLAYING, isPlaying)
            .apply()
        KingWidgetProvider.updateAll(context)
    }

    fun playback(context: Context): PlaybackSnapshot {
        val p = prefs(context)
        return PlaybackSnapshot(
            hasTrack = p.getBoolean(KEY_HAS_TRACK, false),
            title = p.getString(KEY_TITLE, null) ?: "KING MUSIC",
            artist = p.getString(KEY_ARTIST, null) ?: "Nothing playing",
            artwork = p.getString(KEY_ARTWORK, null),
            isPlaying = p.getBoolean(KEY_PLAYING, false)
        )
    }
}
