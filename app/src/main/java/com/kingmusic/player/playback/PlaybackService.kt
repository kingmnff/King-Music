package com.kingmusic.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.kingmusic.player.widget.KingWidgetPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt

object PlaybackKeys {
    const val COMMAND_EQUALIZER = "com.kingmusic.player.EQUALIZER"
    const val COMMAND_TRANSPORT = "com.kingmusic.player.TRANSPORT"
    const val COMMAND_VOLUME = "com.kingmusic.player.VOLUME"
    const val KEY_ENABLED = "enabled"
    const val KEY_BANDS = "bands"
    const val KEY_PREAMP = "preamp"
    const val KEY_BASS = "bass"
    const val KEY_TREBLE = "treble"
    const val KEY_SPACE = "space"
    const val KEY_VOLUME = "volume"
    const val KEY_ACTION = "action"
    const val KEY_INDEX = "index"
    const val ACTION_NEXT = "next"
    const val ACTION_PREVIOUS = "previous"
    const val ACTION_QUEUE = "queue"
}

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var effectsSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var fadeJob: Job? = null
    private var suppressTransitionFade = false
    private var targetVolume = 1f
    private var suppressTargetVolumeUpdate = false

    private var hasEqState = false
    private var eqEnabled = true
    private var eqBands = FloatArray(10)
    private var eqPreamp = 0f
    private var eqBass = 0f
    private var eqTreble = 0f
    private var eqSpace = 0

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!suppressTransitionFade && mediaItem != null) {
                beginFadeIn(300)
            }
            publishWidgetSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publishWidgetSnapshot()
        }

        override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
            publishWidgetSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            publishWidgetSnapshot()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (hasEqState) {
                releaseEffects()
                applyEffects(eqEnabled, eqBands, eqPreamp, eqBass, eqTreble, eqSpace)
            }
        }

        override fun onVolumeChanged(volume: Float) {
            if (!suppressTargetVolumeUpdate) {
                targetVolume = volume.coerceIn(0f, 1f)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(playerListener)

        session = MediaSession.Builder(this, player)
            .setCallback(SessionCallback())
            .build()
        publishWidgetSnapshot()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        fadeJob?.cancel()
        releaseEffects()
        session?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private inner class SessionCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(SessionCommand(PlaybackKeys.COMMAND_EQUALIZER, Bundle.EMPTY))
                .add(SessionCommand(PlaybackKeys.COMMAND_TRANSPORT, Bundle.EMPTY))
                .add(SessionCommand(PlaybackKeys.COMMAND_VOLUME, Bundle.EMPTY))
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == PlaybackKeys.COMMAND_EQUALIZER) {
                applyEffects(
                    enabled = args.getBoolean(PlaybackKeys.KEY_ENABLED, true),
                    bands = args.getFloatArray(PlaybackKeys.KEY_BANDS) ?: FloatArray(10),
                    preamp = args.getFloat(PlaybackKeys.KEY_PREAMP, 0f),
                    bass = args.getFloat(PlaybackKeys.KEY_BASS, 0f),
                    treble = args.getFloat(PlaybackKeys.KEY_TREBLE, 0f),
                    space = args.getInt(PlaybackKeys.KEY_SPACE, 0)
                )
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            if (customCommand.customAction == PlaybackKeys.COMMAND_TRANSPORT) {
                val action = args.getString(PlaybackKeys.KEY_ACTION)
                val index = args.getInt(PlaybackKeys.KEY_INDEX, 0)
                val player = session.player
                when (action) {
                    PlaybackKeys.ACTION_NEXT -> fadeAndThen { player.seekToNext(); }
                    PlaybackKeys.ACTION_PREVIOUS -> fadeAndThen { player.seekToPrevious(); }
                    PlaybackKeys.ACTION_QUEUE -> fadeAndThen {
                        player.seekTo(index.coerceAtLeast(0), 0L)
                    }
                    else -> return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED)
                    )
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            if (customCommand.customAction == PlaybackKeys.COMMAND_VOLUME) {
                val v = args.getFloat(PlaybackKeys.KEY_VOLUME, 1f).coerceIn(0f, 1f)
                targetVolume = v
                if (fadeJob?.isActive != true) {
                    session.player.volume = v
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
    }

    private fun beginFadeIn(durationMs: Long) {
        val player = session?.player ?: return
        fadeJob?.cancel()
        suppressTargetVolumeUpdate = true
        var myJob: Job? = null
        myJob = scope.launch {
            try {
                player.volume = 0f
                val steps = 16
                val stepMs = (durationMs / steps).coerceAtLeast(8L)
                for (i in 1..steps) {
                    if (!isActive) break
                    delay(stepMs)
                    player.volume = targetVolume * (i.toFloat() / steps)
                }
                if (isActive) player.volume = targetVolume
            } finally {
                if (fadeJob === myJob) {
                    fadeJob = null
                    suppressTargetVolumeUpdate = false
                }
            }
        }
        fadeJob = myJob
    }

    private fun fadeAndThen(action: () -> Unit) {
        val player = session?.player ?: return
        fadeJob?.cancel()
        val startVolume = player.volume.coerceIn(0f, 1f)
        suppressTransitionFade = true
        suppressTargetVolumeUpdate = true
        var myJob: Job? = null
        myJob = scope.launch {
            try {
                val outSteps = 8
                for (i in 1..outSteps) {
                    if (!isActive) break
                    delay(14)
                    player.volume = startVolume * (1f - i.toFloat() / outSteps)
                }
                if (isActive) {
                    player.volume = 0f
                    action()
                }
                delay(45)
                val inSteps = 16
                for (i in 1..inSteps) {
                    if (!isActive) break
                    delay(18)
                    player.volume = targetVolume * (i.toFloat() / inSteps)
                }
                if (isActive) player.volume = targetVolume
            } finally {
                if (fadeJob === myJob) {
                    suppressTransitionFade = false
                    fadeJob = null
                    suppressTargetVolumeUpdate = false
                }
            }
        }
        fadeJob = myJob
    }

    private fun publishWidgetSnapshot() {
        val player = session?.player ?: return
        val metadata = player.mediaMetadata
        val hasTrack = player.currentMediaItem != null
        val artwork = metadata.artworkUri?.toString()
        KingWidgetPrefs.savePlayback(
            context = this,
            hasTrack = hasTrack,
            title = metadata.title?.toString() ?: "KING MUSIC",
            artist = metadata.artist?.toString() ?: "Nothing playing",
            artwork = artwork,
            isPlaying = player.isPlaying
        )
    }

    private fun applyEffects(
        enabled: Boolean,
        bands: FloatArray,
        preamp: Float,
        bass: Float,
        treble: Float,
        space: Int
    ) {
        hasEqState = true
        eqEnabled = enabled
        eqBands = FloatArray(10) { i -> bands.getOrElse(i) { 0f } }
        eqPreamp = preamp
        eqBass = bass
        eqTreble = treble
        eqSpace = space

        val player = session?.player as? ExoPlayer ?: return
        val sessionId = player.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return

        if (effectsSessionId != sessionId) {
            releaseEffects()
            runCatching {
                equalizer = Equalizer(0, sessionId)
                bassBoost = BassBoost(0, sessionId)
                virtualizer = Virtualizer(0, sessionId)
                effectsSessionId = sessionId
            }
        }

        runCatching {
            equalizer?.enabled = enabled
            if (enabled) {
                equalizer?.let { eq ->
                    val levels = FloatArray(10) { i ->
                        var gain = eqBands[i] + eqPreamp
                        if (i <= 2) gain += bass * (1f - i / 3f)
                        if (i >= 7) gain += treble * ((i - 6) / 3f)
                        gain.coerceIn(-15f, 15f)
                    }
                    val range = eq.bandLevelRange
                    val count = eq.numberOfBands.toInt()
                    val minLog = ln(MIN_HZ)
                    val maxLog = ln(MAX_HZ)
                    for (band in 0 until count) {
                        val freqHz = eq.getCenterFreq(band.toShort()) / 1000.0
                        if (freqHz <= 0.0) continue
                        val pos = ((ln(freqHz.coerceAtLeast(MIN_HZ)) - minLog) / (maxLog - minLog))
                            .coerceIn(0.0, 1.0) * 9.0
                        val low = floor(pos).toInt().coerceIn(0, 9)
                        val high = (low + 1).coerceIn(0, 9)
                        val mix = (pos - low).toFloat()
                        val gainDb = levels[low] * (1f - mix) + levels[high] * mix
                        val milliBels = (gainDb * 100f).roundToInt().toShort()
                        eq.setBandLevel(band.toShort(), milliBels.coerceIn(range[0], range[1]))
                    }
                }
                val boost = ((eqBass.coerceAtLeast(0f) / 12f) * 900f).roundToInt().coerceIn(0, 1000)
                bassBoost?.let {
                    it.enabled = boost > 0
                    if (boost > 0) it.setStrength(boost.toShort())
                }
                virtualizer?.let {
                    it.enabled = eqSpace > 0
                    if (eqSpace > 0) it.setStrength(eqSpace.coerceIn(0, 1000).toShort())
                }
            } else {
                bassBoost?.enabled = false
                virtualizer?.enabled = false
            }
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        effectsSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private companion object {
        const val MIN_HZ = 31.0
        const val MAX_HZ = 14000.0
    }
}
