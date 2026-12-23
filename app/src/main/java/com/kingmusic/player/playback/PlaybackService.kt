package com.kingmusic.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt

object PlaybackKeys {
    const val COMMAND_EQUALIZER = "com.kingmusic.player.EQUALIZER"
    const val KEY_ENABLED = "enabled"
    const val KEY_BANDS = "bands"
    const val KEY_BASS = "bass"
    const val KEY_VIRTUAL = "virtual"
}

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var effectsSessionId: Int = C.AUDIO_SESSION_ID_UNSET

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

        session = MediaSession.Builder(this, player)
            .setCallback(SessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        releaseEffects()
        session?.run {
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
                    enabled = args.getBoolean(PlaybackKeys.KEY_ENABLED, false),
                    bands = args.getFloatArray(PlaybackKeys.KEY_BANDS) ?: FloatArray(0),
                    bass = args.getInt(PlaybackKeys.KEY_BASS, 0),
                    virtual = args.getInt(PlaybackKeys.KEY_VIRTUAL, 0)
                )
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
    }

    private fun applyEffects(enabled: Boolean, bands: FloatArray, bass: Int, virtual: Int) {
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
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
            if (enabled) {
                equalizer?.let { eq ->
                    // The UI always sends five values (60 Hz ... 14 kHz). Map them onto
                    // whatever band layout this device's Equalizer actually has.
                    val levels = if (bands.size == 5) bands else FloatArray(5)
                    val range = eq.bandLevelRange
                    val count = eq.numberOfBands.toInt()
                    val minLog = ln(ANCHOR_LOW_HZ)
                    val maxLog = ln(ANCHOR_HIGH_HZ)
                    for (band in 0 until count) {
                        val freqHz = eq.getCenterFreq(band.toShort()) / 1000.0
                        val position = ((ln(freqHz.coerceAtLeast(1.0)) - minLog) / (maxLog - minLog))
                            .coerceIn(0.0, 1.0) * 4.0
                        val low = floor(position).toInt().coerceIn(0, 4)
                        val high = (low + 1).coerceIn(0, 4)
                        val mix = (position - low).toFloat()
                        val gainDb = levels[low] * (1f - mix) + levels[high] * mix
                        val milliBels = (gainDb * 100f).roundToInt().toShort()
                        eq.setBandLevel(band.toShort(), milliBels.coerceIn(range[0], range[1]))
                    }
                }
                bassBoost?.setStrength(bass.coerceIn(0, 1000).toShort())
                virtualizer?.setStrength(virtual.coerceIn(0, 1000).toShort())
            }
        }
    }

    private companion object {
        const val ANCHOR_LOW_HZ = 60.0
        const val ANCHOR_HIGH_HZ = 14000.0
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
}
