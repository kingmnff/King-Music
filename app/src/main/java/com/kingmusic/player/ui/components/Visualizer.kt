package com.kingmusic.player.ui.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.kingmusic.player.data.AudioEnvelope
import com.kingmusic.player.data.VisualizerStyle
import com.kingmusic.player.ui.theme.LocalKingPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A clock that keeps moving smoothly at the display refresh rate between the
 * 250 ms position updates coming from the player service.
 */
@Composable
fun rememberPositionClock(
    positionMs: Long,
    updatedAtMs: Long,
    isPlaying: Boolean,
    durationMs: Long
): () -> Long {
    val frame = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { frame.longValue = it }
        }
    }
    return remember(positionMs, updatedAtMs, isPlaying, durationMs) {
        val base = positionMs.coerceAtLeast(0L)
        val at = updatedAtMs
        val playing = isPlaying
        val dur = durationMs
        {
            val age = if (playing && at > 0L) {
                (frame.longValue - at).coerceIn(-80L, 900L)
            } else 0L
            val pos = base + age
            if (dur > 0L) pos.coerceIn(0L, dur) else pos
        }
    }
}

@Composable
fun NowPlayingVisualizer(
    style: VisualizerStyle,
    envelope: AudioEnvelope?,
    positionMs: Long,
    updatedAtMs: Long,
    isPlaying: Boolean,
    durationMs: Long,
    stage: Float,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val clock = rememberPositionClock(positionMs, updatedAtMs, isPlaying, durationMs)
    val stageClamped = stage.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val pos = clock()
        val energy = envelope?.valueAt(pos, false) ?: syntheticWave(pos)
        val bassEnergy = envelope?.valueAt(pos, true) ?: syntheticWave(pos + 90)
        val motion = if (isPlaying) 1f else 0.3f
        val alpha = 0.14f + 0.34f * stageClamped
        val amplitude = (0.55f + 0.45f * stageClamped) * motion

        when (style) {
            VisualizerStyle.BARS -> drawMirrorBars(p, pos, envelope, energy, bassEnergy, alpha, amplitude, stageClamped)
            VisualizerStyle.WAVE -> drawWaveRibbon(p, pos, envelope, alpha, amplitude, stageClamped)
            VisualizerStyle.RINGS -> drawRings(p, energy, bassEnergy, alpha, amplitude, stageClamped)
            VisualizerStyle.AURORA -> drawAuroraRibbons(p, pos, envelope, alpha, amplitude, stageClamped)
        }
    }
}

private fun syntheticWave(pos: Long): Float {
    val t = pos / 1000.0
    return (0.36 + 0.22 * sin(t * 2.3) + 0.14 * sin(t * 5.1 + 1.2) + 0.08 * sin(t * 9.7))
        .toFloat().coerceIn(0.05f, 0.95f)
}

private fun DrawScope.sample(
    envelope: AudioEnvelope?,
    pos: Long,
    offsetMs: Long = 0L,
    useBass: Boolean = false
): Float {
    val p = (pos + offsetMs).coerceAtLeast(0L)
    return envelope?.valueAt(p, useBass) ?: syntheticWave(p)
}

private fun DrawScope.drawMirrorBars(
    p: com.kingmusic.player.ui.theme.KingPalette,
    pos: Long,
    envelope: AudioEnvelope?,
    energy: Float,
    bassEnergy: Float,
    alpha: Float,
    amplitude: Float,
    stage: Float
) {
    val w = size.width
    val h = size.height
    val barCount = (w / 14.dp.toPx()).toInt().coerceIn(18, 64)
    val slot = w / barCount
    val barWidth = slot * 0.46f
    val mid = barCount / 2
    for (i in 0 until barCount) {
        val distance = i - mid
        val offsetMs = (-distance * 16L)
        val sample = sample(envelope, pos, offsetMs, false)
        val bass = sample(envelope, pos, offsetMs, true)
        val v = (sample * 0.72f + bass * 0.28f).coerceIn(0f, 1f)
        val barH = h * (0.035f + v * 0.58f * amplitude + bassEnergy * 0.05f)
        val x = i * slot + (slot - barWidth) / 2f
        val t = i.toFloat() / (barCount - 1)
        val c1 = lerp(p.primary, p.secondary, t)
        val c2 = lerp(p.secondary, p.tertiary, t)
        val color = if (stage > 0.01f) lerp(c1, c2, stage * bassEnergy) else c1
        val a = (alpha * (0.55f + 0.65f * v)).coerceIn(0f, 0.85f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to color.copy(alpha = a),
                0.65f to color.copy(alpha = a * 0.6f),
                1f to color.copy(alpha = a * 0.12f),
                startY = h - barH,
                endY = h
            ),
            topLeft = Offset(x, h - barH),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
        if (v > 0.55f) {
            drawRoundRect(
                color = lerp(color, Color.White, 0.45f).copy(alpha = a * 0.8f),
                topLeft = Offset(x + barWidth * 0.2f, h - barH),
                size = Size(barWidth * 0.6f, 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
    // Soft glow floor under the bars.
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color.Transparent,
            1f to p.glow.copy(alpha = 0.06f + 0.12f * stage + 0.05f * energy)
        )
    )
}

private fun DrawScope.drawWaveRibbon(
    p: com.kingmusic.player.ui.theme.KingPalette,
    pos: Long,
    envelope: AudioEnvelope?,
    alpha: Float,
    amplitude: Float,
    stage: Float
) {
    val w = size.width
    val h = size.height
    val centerY = h * 0.44f
    val steps = 64
    val top = Path()
    val bottom = Path()
    for (s in 0..steps) {
        val x = w * s / steps
        val sample = sample(envelope, pos, ((s.toFloat() / steps) - 0.5f).toLong() * 700L, false)
        val bass = sample(envelope, pos, ((s.toFloat() / steps) - 0.5f).toLong() * 500L, true)
        val amp = h * (0.025f + sample * 0.13f * amplitude + bass * 0.05f * amplitude)
        val yTop = centerY - amp
        val yBottom = centerY + amp
        if (s == 0) {
            top.moveTo(x, yTop)
            bottom.moveTo(x, yBottom)
        } else {
            top.lineTo(x, yTop)
            bottom.lineTo(x, yBottom)
        }
    }
    val ribbon = Path().apply {
        addPath(top)
        for (s in steps downTo 0) {
            val x = w * s / steps
            // Re-trace the lower edge in reverse.
            val sample = sample(envelope, pos, ((s.toFloat() / steps) - 0.5f).toLong() * 700L, false)
            val bass = sample(envelope, pos, ((s.toFloat() / steps) - 0.5f).toLong() * 500L, true)
            val amp = h * (0.025f + sample * 0.13f * amplitude + bass * 0.05f * amplitude)
            lineTo(x, centerY + amp)
        }
        close()
    }
    drawPath(
        path = ribbon,
        brush = Brush.horizontalGradient(
            0f to p.primary.copy(alpha = 0.05f + 0.16f * stage),
            0.5f to p.secondary.copy(alpha = 0.07f + 0.20f * stage),
            1f to p.tertiary.copy(alpha = 0.04f + 0.14f * stage)
        )
    )
    drawPath(
        path = top,
        brush = Brush.horizontalGradient(
            listOf(
                p.primary.copy(alpha = alpha * 0.6f),
                p.secondary.copy(alpha = alpha),
                p.tertiary.copy(alpha = alpha * 0.7f)
            )
        ),
        style = Stroke(width = 2.dp.toPx())
    )
    drawPath(
        path = bottom,
        brush = Brush.horizontalGradient(
            listOf(
                p.tertiary.copy(alpha = alpha * 0.55f),
                p.secondary.copy(alpha = alpha * 0.8f),
                p.primary.copy(alpha = alpha * 0.55f)
            )
        ),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawRings(
    p: com.kingmusic.player.ui.theme.KingPalette,
    energy: Float,
    bass: Float,
    alpha: Float,
    amplitude: Float,
    stage: Float
) {
    val w = size.width
    val h = size.height
    val center = Offset(w / 2f, h * 0.38f)
    val base = w * 0.27f
    // Watermark glow behind the rings.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.primary.copy(alpha = 0.05f + 0.10f * stage), Color.Transparent),
            center = center,
            radius = base * 2.2f
        ),
        radius = base * 2.2f,
        center = center
    )
    for (i in 0 until 6) {
        val pulse = (bass * amplitude) * w * 0.15f * (1f + i * 0.22f)
        val radius = base * (1f + i * 0.13f) + pulse
        val a = (alpha * (1f - i / 8f) * (0.5f + energy * 0.8f)).coerceIn(0f, 0.8f)
        val color = when (i % 3) {
            0 -> p.primary
            1 -> p.secondary
            else -> p.tertiary
        }
        drawCircle(
            color = color.copy(alpha = a),
            radius = radius,
            center = center,
            style = Stroke(width = (1.2f + i * 0.35f).dp.toPx())
        )
        if (i == 0) {
            drawCircle(
                color = p.glow.copy(alpha = 0.05f + 0.12f * stage),
                radius = radius,
                center = center
            )
        }
    }
    // Small orbiting dots at the outer ring.
    val angle = energy * 2.2 * PI
    for (k in 0 until 3) {
        val a = angle + k * (2 * PI / 3)
        val r = base * 1.72f + bass * w * 0.10f
        val dot = Offset(center.x + (cos(a) * r).toFloat(), center.y + (sin(a) * r).toFloat())
        drawCircle(
            color = p.text.copy(alpha = 0.35f + 0.35f * alpha),
            radius = (1.8f + k * 0.5f).dp.toPx(),
            center = dot
        )
    }
}

private fun DrawScope.drawAuroraRibbons(
    p: com.kingmusic.player.ui.theme.KingPalette,
    pos: Long,
    envelope: AudioEnvelope?,
    alpha: Float,
    amplitude: Float,
    stage: Float
) {
    val w = size.width
    val h = size.height
    val steps = 48
    val layers = 3
    for (layer in 0 until layers) {
        val path = Path()
        val baseY = h * (0.30f + layer * 0.14f)
        for (s in 0..steps) {
            val x = w * s / steps
            val t = s.toFloat() / steps
            val sample = sample(envelope, pos, (t * 900L - 450L).toLong() + layer * 120L, false)
            val sway = (sin(t * 6.3 + layer * 1.7 + pos / 1700.0) * h * 0.035f).toFloat()
            val y = baseY + sway - sample * h * 0.12f * amplitude
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        val color = when (layer) {
            0 -> p.primary
            1 -> p.secondary
            else -> p.tertiary
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                0f to color.copy(alpha = 0.04f + 0.10f * stage + alpha * 0.15f),
                0.55f to color.copy(alpha = 0.02f + 0.05f * stage),
                1f to Color.Transparent,
                startY = h * 0.15f,
                endY = h
            )
        )
    }
}
