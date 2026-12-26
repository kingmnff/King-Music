package com.kingmusic.player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.kingmusic.player.MainActivity
import com.kingmusic.player.R
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.ui.theme.paletteFor
import java.io.ByteArrayOutputStream
import java.io.File

class KingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        updateAll(context)
    }

    companion object {
        private const val MAX_ART_BYTES = 4 * 1024 * 1024

        fun updateAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context.applicationContext)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context.applicationContext, KingWidgetProvider::class.java)
                )
                ids.forEach { id -> updateWidget(context.applicationContext, manager, id) }
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val theme = KingTheme.fromKey(KingWidgetPrefs.themeKey(context))
            val accent = KingWidgetPrefs.accent(context)
            val palette = paletteFor(theme, accent)
            val snapshot = KingWidgetPrefs.playback(context)
            val views = RemoteViews(context.packageName, R.layout.king_widget)

            views.setInt(R.id.widget_root, "setBackgroundResource", backgroundFor(theme))
            views.setTextViewText(
                R.id.widget_title,
                if (snapshot.hasTrack) snapshot.title else "KING MUSIC"
            )
            views.setTextViewText(
                R.id.widget_artist,
                if (snapshot.hasTrack) snapshot.artist else "Tap to open your music"
            )
            views.setTextColor(R.id.widget_title, palette.text.toArgb())
            views.setTextColor(R.id.widget_artist, palette.muted.toArgb())
            views.setInt(R.id.widget_prev, "setColorFilter", palette.text.toArgb())
            views.setInt(R.id.widget_next, "setColorFilter", palette.text.toArgb())
            views.setInt(R.id.widget_play, "setColorFilter", palette.primary.toArgb())
            views.setInt(R.id.widget_art_icon, "setColorFilter", palette.primary.toArgb())
            views.setImageViewResource(
                R.id.widget_play,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val artwork = loadArtwork(context, snapshot.artwork)
            if (artwork != null) {
                views.setViewVisibility(R.id.widget_art_image, View.VISIBLE)
                views.setViewVisibility(R.id.widget_art_icon, View.GONE)
                views.setImageViewBitmap(R.id.widget_art_image, artwork)
            } else {
                views.setViewVisibility(R.id.widget_art_image, View.GONE)
                views.setViewVisibility(R.id.widget_art_icon, View.VISIBLE)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context,
                    10,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_play,
                actionIntent(context, WidgetActionReceiver.ACTION_TOGGLE, 11)
            )
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                actionIntent(context, WidgetActionReceiver.ACTION_PREVIOUS, 12)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                actionIntent(context, WidgetActionReceiver.ACTION_NEXT, 13)
            )

            runCatching { manager.updateAppWidget(appWidgetId, views) }
        }

        private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, WidgetActionReceiver::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun backgroundFor(theme: KingTheme): Int = when (theme) {
            KingTheme.OBSIDIAN -> R.drawable.widget_bg_obsidian
            KingTheme.GLASS -> R.drawable.widget_bg_glass
            KingTheme.NEON -> R.drawable.widget_bg_neon
            KingTheme.CYBER -> R.drawable.widget_bg_cyber
            KingTheme.IVORY -> R.drawable.widget_bg_ivory
            KingTheme.WOOD -> R.drawable.widget_bg_wood
            KingTheme.MINECRAFT -> R.drawable.widget_bg_obsidian
            KingTheme.HACKER -> R.drawable.widget_bg_neon
            KingTheme.ANIME -> R.drawable.widget_bg_glass
        }

        private fun loadArtwork(context: Context, artwork: String?): Bitmap? {
            if (artwork.isNullOrBlank()) return null
            return runCatching {
                val bytes = readArtworkBytes(context, artwork) ?: return@runCatching null
                if (bytes.isEmpty()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > 320 || bounds.outHeight / sample > 320) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }.getOrNull()
        }

        private fun readArtworkBytes(context: Context, artwork: String): ByteArray? {
            if (artwork.startsWith("content://")) {
                return context.contentResolver.openInputStream(Uri.parse(artwork))?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(32 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_ART_BYTES) return null
                        out.write(buffer, 0, n)
                    }
                    out.toByteArray()
                }
            }
            val path = when {
                artwork.startsWith("file://") -> Uri.parse(artwork).path
                artwork.startsWith("/") -> artwork
                else -> null
            } ?: return null
            val file = File(path)
            if (!file.exists() || file.length() !in 1..MAX_ART_BYTES.toLong()) return null
            return file.readBytes()
        }
    }
}
