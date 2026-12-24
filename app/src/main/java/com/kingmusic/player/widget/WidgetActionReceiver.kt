package com.kingmusic.player.widget

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.kingmusic.player.playback.PlaybackService

/**
 * Receives the widget's transport taps, connects a short-lived
 * [MediaController] to the existing session and forwards the command.
 */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val finish: () -> Unit = { runCatching { pending.finish() } }
        val action = intent.action
        if (action == null) {
            finish()
            return
        }
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val controller = runCatching { future.get() }.getOrNull()
            if (controller == null) {
                finish()
                return@addListener
            }
            runCatching {
                when (action) {
                    ACTION_TOGGLE -> {
                        if (controller.isPlaying) {
                            controller.pause()
                        } else {
                            if (controller.playbackState == Player.STATE_IDLE || controller.mediaItemCount == 0) {
                                controller.prepare()
                            }
                            controller.play()
                        }
                    }
                    ACTION_NEXT -> controller.seekToNext()
                    ACTION_PREVIOUS -> controller.seekToPrevious()
                }
            }
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { controller.release() }
                finish()
            }, 900L)
        }, ContextCompat.getMainExecutor(context))
    }

    companion object {
        const val ACTION_TOGGLE = "com.kingmusic.player.widget.TOGGLE"
        const val ACTION_NEXT = "com.kingmusic.player.widget.NEXT"
        const val ACTION_PREVIOUS = "com.kingmusic.player.widget.PREVIOUS"
    }
}
