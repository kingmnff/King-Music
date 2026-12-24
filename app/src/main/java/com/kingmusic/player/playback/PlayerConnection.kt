package com.kingmusic.player.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val mediaId: String? = null,
    val queueIds: List<String> = emptyList(),
    val currentIndex: Int = 0,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val positionUpdatedAtMs: Long = 0L,
    val bufferedFraction: Float = 0f,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val sleepEndsAtMs: Long? = null
) {
    val hasTrack: Boolean get() = mediaId != null
}

class PlayerConnection(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controller: MediaController? = null
    private var connecting = false
    private var sleepJob: Job? = null
    private var preMixRepeatMode: Int? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let { publish(it) }
        }
    }

    init {
        scope.launch {
            while (isActive) {
                delay(250)
                val c = controller ?: continue
                val duration = if (c.duration == C.TIME_UNSET) 0L else c.duration
                val now = SystemClock.elapsedRealtime()
                _state.update {
                    it.copy(
                        positionMs = c.currentPosition.coerceAtLeast(0L),
                        positionUpdatedAtMs = now,
                        durationMs = duration,
                        volume = c.volume.coerceIn(0f, 1f)
                    )
                }
            }
        }
    }

    fun connect() {
        if (controller != null || connecting) return
        connecting = true

        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            connecting = false
            runCatching { future.get() }.onSuccess { c ->
                controller = c
                c.addListener(listener)
                publish(c)
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun publish(player: Player) {
        val count = player.mediaItemCount
        val queue = ArrayList<String>(count)
        for (i in 0 until count) {
            queue += player.getMediaItemAt(i).mediaId
        }
        val duration = if (player.duration == C.TIME_UNSET) 0L else player.duration
        val buffered = if (duration > 0L) {
            player.bufferedPosition.coerceAtMost(duration).toFloat() / duration.toFloat()
        } else {
            0f
        }
        val now = SystemClock.elapsedRealtime()
        _state.update {
            it.copy(
                connected = true,
                isPlaying = player.isPlaying,
                mediaId = player.currentMediaItem?.mediaId,
                queueIds = queue,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                durationMs = duration,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                positionUpdatedAtMs = now,
                bufferedFraction = buffered.coerceIn(0f, 1f),
                shuffle = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                speed = player.playbackParameters.speed,
                volume = player.volume.coerceIn(0f, 1f)
            )
        }
    }

    // ---- transport ----

    fun playQueue(items: List<MediaItem>, startIndex: Int, expectedMediaIds: List<String>) {
        val c = controller ?: run {
            connect()
            return
        }
        if (items.isEmpty()) return
        val index = startIndex.coerceIn(0, items.lastIndex)
        c.setMediaItems(items, index, 0L)
        c.prepare()
        c.play()
        // Give the UI the queue right away instead of waiting for the binder round trip.
        _state.update {
            it.copy(
                queueIds = expectedMediaIds,
                currentIndex = index,
                mediaId = expectedMediaIds.getOrNull(index),
                positionMs = 0L,
                positionUpdatedAtMs = SystemClock.elapsedRealtime()
            )
        }
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_IDLE || c.mediaItemCount == 0) c.prepare()
            c.play()
        }
    }

    fun play() {
        val c = controller ?: return
        if (c.playbackState == Player.STATE_IDLE || c.mediaItemCount == 0) c.prepare()
        c.play()
    }

    fun playNext(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val c = controller ?: run {
            connect()
            return
        }
        if (c.mediaItemCount == 0) {
            c.setMediaItems(items)
            c.prepare()
            c.play()
        } else {
            val insertAt = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
            c.addMediaItems(insertAt, items)
        }
    }

    fun addToQueue(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val c = controller ?: run {
            connect()
            return
        }
        if (c.mediaItemCount == 0) {
            c.setMediaItems(items)
            c.prepare()
            c.play()
        } else {
            c.addMediaItems(items)
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun next() {
        sendTransport(PlaybackKeys.ACTION_NEXT)
    }

    fun previous() {
        sendTransport(PlaybackKeys.ACTION_PREVIOUS)
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun seekToQueueIndex(index: Int) {
        sendTransport(PlaybackKeys.ACTION_QUEUE, index)
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
        _state.update { it.copy(speed = speed) }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        val c = controller
        if (c != null) {
            val args = Bundle().apply { putFloat(PlaybackKeys.KEY_VOLUME, v) }
            runCatching {
                c.sendCustomCommand(
                    SessionCommand(PlaybackKeys.COMMAND_VOLUME, Bundle.EMPTY),
                    args
                )
            }
        } else {
            controller?.volume = v
        }
        _state.update { it.copy(volume = v) }
    }

    /** Keeps the current track looping while a second song is mixed on top. */
    fun holdForMix(active: Boolean) {
        val c = controller ?: return
        if (active) {
            if (preMixRepeatMode == null) preMixRepeatMode = c.repeatMode
            c.repeatMode = Player.REPEAT_MODE_ONE
        } else {
            preMixRepeatMode?.let { c.repeatMode = it }
            preMixRepeatMode = null
        }
    }

    private fun sendTransport(action: String, index: Int = 0) {
        val c = controller ?: run {
            connect()
            return
        }
        val args = Bundle().apply {
            putString(PlaybackKeys.KEY_ACTION, action)
            putInt(PlaybackKeys.KEY_INDEX, index)
        }
        runCatching {
            c.sendCustomCommand(
                SessionCommand(PlaybackKeys.COMMAND_TRANSPORT, Bundle.EMPTY),
                args
            )
        }
    }

    fun sendEqualizer(
        enabled: Boolean,
        bands: FloatArray,
        preamp: Float,
        bass: Float,
        treble: Float,
        space: Int
    ) {
        val c = controller ?: return
        val args = Bundle().apply {
            putBoolean(PlaybackKeys.KEY_ENABLED, enabled)
            putFloatArray(PlaybackKeys.KEY_BANDS, bands)
            putFloat(PlaybackKeys.KEY_PREAMP, preamp)
            putFloat(PlaybackKeys.KEY_BASS, bass)
            putFloat(PlaybackKeys.KEY_TREBLE, treble)
            putInt(PlaybackKeys.KEY_SPACE, space)
        }
        runCatching {
            c.sendCustomCommand(SessionCommand(PlaybackKeys.COMMAND_EQUALIZER, Bundle.EMPTY), args)
        }
    }

    // ---- sleep timer ----

    fun startSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        sleepJob?.cancel()
        val endsAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        _state.update { it.copy(sleepEndsAtMs = endsAt) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            _state.update { it.copy(sleepEndsAtMs = null) }
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        _state.update { it.copy(sleepEndsAtMs = null) }
    }
}
