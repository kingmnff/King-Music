package com.kingmusic.player.playback

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.kingmusic.player.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MixState(
    val active: Boolean = false,
    val songId: Long? = null,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val volume: Float = 0.6f
)

/**
 * A second independent player used by Mix Studio. It deliberately does not
 * request audio focus: the main session stays in charge of focus and of the
 * notification, and the view model pauses both together.
 */
class MixController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var ticker: Job? = null

    private val _state = MutableStateFlow(MixState())
    val state: StateFlow<MixState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            player?.let { publish(it) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            player?.let { publish(it) }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            player?.let { publish(it) }
        }
    }

    init {
        ticker = scope.launch {
            while (isActive) {
                delay(120)
                val p = player ?: continue
                if (!_state.value.active) continue
                val duration = if (p.duration == C.TIME_UNSET) 0L else p.duration
                _state.value = _state.value.copy(
                    positionMs = p.currentPosition.coerceAtLeast(0L),
                    positionUpdatedAtMs = SystemClock.elapsedRealtime(),
                    durationMs = duration,
                    isPlaying = p.isPlaying
                )
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val p = ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                false
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        p.repeatMode = Player.REPEAT_MODE_ALL
        p.volume = _state.value.volume.coerceIn(0f, 1f)
        p.addListener(listener)
        player = p
        return p
    }

    private fun publish(p: Player) {
        if (!_state.value.active) return
        val duration = if (p.duration == C.TIME_UNSET) 0L else p.duration
        _state.value = _state.value.copy(
            positionMs = p.currentPosition.coerceAtLeast(0L),
            positionUpdatedAtMs = SystemClock.elapsedRealtime(),
            durationMs = duration,
            isPlaying = p.isPlaying
        )
    }

    fun start(song: Song) {
        releasePlayer()
        val p = ensurePlayer()
        val item = MediaItem.Builder()
            .setUri(song.uri)
            .setMediaId(song.id.toString())
            .build()
        p.setMediaItem(item)
        p.prepare()
        p.play()
        _state.value = _state.value.copy(
            active = true,
            songId = song.id,
            positionMs = 0L,
            positionUpdatedAtMs = SystemClock.elapsedRealtime(),
            durationMs = song.durationMs,
            isPlaying = true
        )
    }

    fun seekTo(positionMs: Long) {
        val p = player ?: return
        val target = positionMs.coerceAtLeast(0L)
        p.seekTo(target)
        _state.value = _state.value.copy(
            positionMs = target,
            positionUpdatedAtMs = SystemClock.elapsedRealtime()
        )
    }

    fun setPlaying(playing: Boolean) {
        val p = player ?: return
        if (playing) p.play() else p.pause()
        _state.value = _state.value.copy(isPlaying = playing)
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        player?.volume = v
        _state.value = _state.value.copy(volume = v)
    }

    fun stop() {
        releasePlayer()
        _state.value = MixState(volume = _state.value.volume)
    }

    private fun releasePlayer() {
        player?.let { p ->
            p.removeListener(listener)
            runCatching { p.stop() }
            runCatching { p.clearMediaItems() }
            runCatching { p.release() }
        }
        player = null
    }

    fun release() {
        ticker?.cancel()
        releasePlayer()
    }
}
