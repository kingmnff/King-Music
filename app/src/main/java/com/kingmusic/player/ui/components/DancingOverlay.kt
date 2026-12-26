package com.kingmusic.player.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import com.kingmusic.player.data.AudioEnvelope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The dancing emoji from the uploaded archive, shown over the artwork while a
 * song plays. CI converts the source clip into transparent PNG frames inside
 * assets/dancer, and this draws them in a loop at a natural frame rate with a
 * small bass-driven bounce.
 */
private object DancerFrames {
    private var loaded: List<ImageBitmap>? = null

    fun get(context: Context): List<ImageBitmap> {
        loaded?.let { return it }
        val frames = runCatching {
            context.assets.list("dancer")
                ?.filter { it.endsWith(".png") }
                ?.sorted()
                ?.mapNotNull { name ->
                    context.assets.open("dancer/$name").use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
                .orEmpty()
        }.getOrDefault(emptyList())
        loaded = frames
        return frames
    }
}

@Composable
fun DancingOverlay(
    isPlaying: Boolean,
    envelope: AudioEnvelope?,
    positionMs: Long,
    framesPerSecond: Int = 24,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val frames by produceState<List<ImageBitmap>?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { DancerFrames.get(context) }
    }
    val list = frames.orEmpty()
    if (list.isEmpty()) return

    val tick = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { value -> tick.longValue = value }
        }
    }

    val energy = if (isPlaying) {
        envelope?.valueAt(positionMs, true) ?: 0.4f
    } else 0f

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val frameMs = (1000L / framesPerSecond.coerceAtLeast(1))
        val index = if (isPlaying) {
            ((tick.longValue / frameMs) % list.size).toInt()
        } else 0
        val bmp = list[index]

        val scale = 1f + if (isPlaying) 0.055f * energy else 0f
        val w = size.width
        val h = size.height
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val fit = minOf(w / bw, h / bh)
        withTransform({
            scale(scale, scale, pivot = center)
        }) {
            drawImage(
                image = bmp,
                dstSize = androidx.compose.ui.unit.IntSize(
                    (bw * fit).toInt().coerceAtLeast(1),
                    (bh * fit).toInt().coerceAtLeast(1)
                ),
                dstOffset = androidx.compose.ui.unit.IntOffset(
                    ((w - bw * fit) / 2f).toInt(),
                    ((h - bh * fit) / 2f).toInt()
                )
            )
        }
    }
}
