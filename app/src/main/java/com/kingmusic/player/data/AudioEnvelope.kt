package com.kingmusic.player.data

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sqrt

/**
 * A compact amplitude curve decoded once from the audio file itself. No
 * microphone or recording permission is involved: the visualizers read this
 * curve in sync with the playback position.
 */
class AudioEnvelope(
    val frameMs: Int,
    val rms: FloatArray,
    val bass: FloatArray
) {
    val lengthFrames: Int get() = rms.size
    val durationMs: Long get() = rms.size * frameMs.toLong()

    fun valueAt(positionMs: Long, useBass: Boolean = false): Float {
        if (rms.isEmpty()) return 0f
        val arr = if (useBass) bass else rms
        if (arr.isEmpty()) return 0f
        val exact = positionMs.coerceAtLeast(0L) / frameMs.toFloat()
        val f = exact.coerceIn(0f, (arr.size - 1).toFloat())
        val i = f.toInt()
        val next = (i + 1).coerceAtMost(arr.lastIndex)
        val frac = f - i
        return arr[i] * (1f - frac) + arr[next] * frac
    }
}

class EnvelopeRepository(
    private val context: android.content.Context,
    private val dao: MusicDao
) {
    private val cache = object : LruCache<Long, AudioEnvelope>(8) {}

    suspend fun load(song: Song): AudioEnvelope? {
        cache.get(song.id)?.let { return it }
        val cached = runCatching { dao.getWaveform(song.id) }.getOrNull()?.toEnvelope()
        if (cached != null) {
            cache.put(song.id, cached)
            return cached
        }
        val analyzed = withContext(Dispatchers.Default) {
            runCatching { analyze(song.uri) }.getOrNull()
        } ?: return null
        cache.put(song.id, analyzed)
        runCatching { dao.upsertWaveform(analyzed.toEntity(song.id)) }
        return analyzed
    }

    private fun analyze(uri: Uri): AudioEnvelope? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var sampleRate = format.intOr(MediaFormat.KEY_SAMPLE_RATE, 44100).coerceAtLeast(8000)
            var channels = format.intOr(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceIn(1, 8)
            var floatPcm = false
            val frameMs = 40
            var accumulator = PcmAccumulator(frameMs, sampleRate)
            val info = MediaCodec.BufferInfo()

            var inputDone = false
            var outputDone = false
            var guard = 0
            while (!outputDone && guard++ < 40_000_000) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val input = codec.getInputBuffer(inIndex)
                        val size = if (input != null) extractor.readSampleData(input, 0) else -1
                        if (size < 0) {
                            codec.queueInputBuffer(
                                inIndex, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(
                                inIndex, 0, size,
                                extractor.sampleTime.coerceAtLeast(0L), 0
                            )
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(info, 10_000)
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFormat = codec.outputFormat
                    val newRate = outFormat.intOr(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                    val newChannels = outFormat.intOr(MediaFormat.KEY_CHANNEL_COUNT, channels)
                    if (newRate > 0) sampleRate = newRate
                    if (newChannels > 0) channels = newChannels.coerceIn(1, 8)
                    accumulator = PcmAccumulator(frameMs, sampleRate).also {
                        accumulator.copyInto(it)
                    }
                    val encoding = outFormat.intOr(
                        MediaFormat.KEY_PCM_ENCODING,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
                    floatPcm = encoding == AudioFormat.ENCODING_PCM_FLOAT
                } else if (outIndex >= 0) {
                    if (info.size > 0) {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            if (floatPcm) {
                                val fb = outBuf.asFloatBuffer()
                                while (fb.hasRemaining()) {
                                    var sum = 0f
                                    var c = 0
                                    while (c < channels && fb.hasRemaining()) {
                                        sum += fb.get()
                                        c++
                                    }
                                    if (c > 0) accumulator.feed(sum / c)
                                }
                            } else {
                                val sb = outBuf.asShortBuffer()
                                while (sb.hasRemaining()) {
                                    var sum = 0f
                                    var c = 0
                                    while (c < channels && sb.hasRemaining()) {
                                        sum += sb.get() / 32768f
                                        c++
                                    }
                                    if (c > 0) accumulator.feed(sum / c)
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        outputDone = true
                    }
                }
            }
            return accumulator.finish()
        } catch (_: Throwable) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun MediaFormat.intOr(key: String, fallback: Int): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(fallback) else fallback

    private class PcmAccumulator(frameMs: Int, sampleRate: Int) {
        private val frameMs = frameMs
        private val framesPerWindow = (sampleRate.toLong() * frameMs / 1000L).toInt().coerceAtLeast(1)
        private val dt = 1.0 / sampleRate.coerceAtLeast(1)
        private val rc = 1.0 / (2.0 * PI * 160.0)
        private val alpha = (dt / (rc + dt)).toFloat()
        private val rms = ArrayList<Float>(2048)
        private val bass = ArrayList<Float>(2048)
        private var sumSq = 0.0
        private var bassSq = 0.0
        private var frames = 0
        private var lp = 0f

        fun feed(sample: Float) {
            val s = sample.coerceIn(-1.5f, 1.5f)
            lp += alpha * (s - lp)
            sumSq += s.toDouble() * s.toDouble()
            bassSq += lp.toDouble() * lp.toDouble()
            frames++
            if (frames >= framesPerWindow) {
                rms.add(sqrt(sumSq / frames).toFloat())
                bass.add(sqrt(bassSq / frames).toFloat())
                sumSq = 0.0
                bassSq = 0.0
                frames = 0
            }
        }

        fun copyInto(other: PcmAccumulator) {
            other.rms.addAll(rms)
            other.bass.addAll(bass)
            other.sumSq = sumSq
            other.bassSq = bassSq
            other.frames = frames
            other.lp = lp
        }

        fun finish(): AudioEnvelope? {
            if (frames >= framesPerWindow / 2) {
                rms.add(sqrt(sumSq / frames).toFloat())
                bass.add(sqrt(bassSq / frames).toFloat())
            }
            if (rms.size < 2) return null
            val r = normalize(rms.toFloatArray())
            val b = normalize(bass.toFloatArray())
            return AudioEnvelope(frameMs, r, b)
        }

        private fun normalize(values: FloatArray): FloatArray {
            if (values.isEmpty()) return values
            val sorted = values.copyOf()
            sorted.sort()
            val reference = sorted[(sorted.size * 0.98f).toInt().coerceIn(0, sorted.lastIndex)]
                .coerceAtLeast(1e-4f)
            for (i in values.indices) {
                values[i] = (values[i] / reference).coerceIn(0f, 1f)
            }
            return values
        }
    }

    private fun AudioEnvelope.toEntity(songId: Long) = WaveformEntity(
        songId = songId,
        frameMs = frameMs,
        rms = rms.toBytes(),
        bass = bass.toBytes()
    )

    private fun WaveformEntity.toEnvelope(): AudioEnvelope? {
        if (frameMs <= 0) return null
        val r = rms.toFloats()
        val b = bass.toFloats()
        if (r.isEmpty() || b.isEmpty()) return null
        return AudioEnvelope(frameMs, r, b)
    }

    private fun FloatArray.toBytes(): ByteArray {
        val buffer = ByteBuffer.allocate(size * 4).order(ByteOrder.LITTLE_ENDIAN)
        buffer.asFloatBuffer().put(this)
        return buffer.array()
    }

    private fun ByteArray.toFloats(): FloatArray {
        if (size < 4) return FloatArray(0)
        val buffer = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(size / 4)
        buffer.asFloatBuffer().get(out)
        return out
    }
}
