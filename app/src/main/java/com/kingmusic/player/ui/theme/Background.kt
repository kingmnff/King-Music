package com.kingmusic.player.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kingmusic.player.data.BackdropStyle
import com.kingmusic.player.data.KingTheme
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun KingBackground(
    theme: KingTheme,
    accent: Int,
    modifier: Modifier = Modifier,
    backdrop: BackdropStyle = BackdropStyle.AUTO,
    customImagePath: String? = null
) {
    val p = paletteFor(theme, accent)
    val photoPath = customImagePath?.takeIf {
        backdrop == BackdropStyle.PHOTO && File(it).exists()
    }

    if (photoPath != null) {
        Box(modifier = modifier) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to p.bgTop.copy(alpha = 0.72f),
                        0.55f to p.bgMid.copy(alpha = 0.55f),
                        1f to p.bgBottom.copy(alpha = 0.86f)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                        center = Offset(w / 2f, h * 0.42f),
                        radius = h * 0.95f
                    )
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "king-bg")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "t"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angle = t * 2.0 * PI

        drawRect(
            brush = Brush.verticalGradient(
                0f to p.bgTop,
                0.55f to p.bgMid,
                1f to p.bgBottom
            )
        )

        val explicit = if (backdrop == BackdropStyle.AUTO) null else backdrop
        when (explicit) {
            BackdropStyle.AURORA -> drawBlobs(p, w, h, angle)
            BackdropStyle.INK -> drawInk(p, w, h, angle)
            BackdropStyle.GRID -> drawGrid(p, w, h, angle)
            BackdropStyle.GALAXY -> drawGalaxy(p, w, h, angle)
            null -> when (theme) {
                KingTheme.GLASS -> {
                    drawBlobs(p, w, h, angle)
                    val sweep = (sin(angle * 0.5) + 1.0).toFloat() / 2f
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.07f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(w * (sweep - 0.4f), 0f),
                        end = Offset(w * (sweep + 0.4f), h * 0.55f),
                        strokeWidth = w * 0.35f
                    )
                }

                KingTheme.NEON -> {
                    drawBlobs(p, w, h, angle, strength = 0.8f)
                    val bars = 7
                    for (i in 0 until bars) {
                        val y = h * (0.12f + i * 0.13f)
                        val pulse = (sin(angle + i * 0.9) + 1.0).toFloat() / 2f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    p.secondary.copy(alpha = 0.05f + 0.14f * pulse),
                                    p.primary.copy(alpha = 0.05f + 0.16f * pulse),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }

                KingTheme.CYBER -> drawGrid(p, w, h, angle)

                KingTheme.OBSIDIAN -> {
                    drawBlobs(p, w, h, angle, strength = 0.55f)
                    // Silk sheen drifting diagonally across the black.
                    val sweep = (sin(angle * 0.5) + 1.0).toFloat() / 2f
                    val cx = -w * 0.35f + sweep * w * 1.7f
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.042f),
                                p.glow.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(cx, -h * 0.1f),
                        end = Offset(cx + w * 0.55f, h * 1.1f),
                        strokeWidth = w * 0.22f
                    )
                    // Fine dust of stars.
                    for (i in 0 until 46) {
                        val x = (sin(i * 12.9898) * 43758.5453).let { it - kotlin.math.floor(it) }.toFloat() * w
                        val y = (sin(i * 78.233) * 12543.1337).let { it - kotlin.math.floor(it) }.toFloat() * h * 0.82f
                        val twinkle = 0.04f + 0.10f * ((sin(angle * 2 + i) + 1.0) / 2.0).toFloat()
                        drawCircle(
                            color = Color.White.copy(alpha = twinkle),
                            radius = (0.6f + (i % 3) * 0.4f).dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }

                KingTheme.IVORY -> {
                    drawBlobs(p, w, h, angle, strength = 0.9f, lightPaper = true)
                    // Very quiet ruled paper lines.
                    for (i in 0..14) {
                        val y = h * (i / 14f)
                        drawLine(
                            color = p.primary.copy(alpha = 0.035f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                KingTheme.WOOD -> {
                    drawWood(p, w, h, angle)
                }

                KingTheme.MINECRAFT -> {
                    drawMinecraft(p, w, h, angle)
                }

                KingTheme.HACKER -> {
                    drawHacker(p, w, h, angle)
                }

                KingTheme.ANIME -> {
                    drawAnime(p, w, h, angle)
                }
            }
            BackdropStyle.PHOTO -> Unit
            BackdropStyle.AUTO -> Unit
        }

        if (!theme.isLight) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                    center = Offset(w / 2f, h * 0.42f),
                    radius = h * 0.95f
                )
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, p.bgBottom.copy(alpha = 0.35f))
                )
            )
        }
    }
}

private fun DrawScope.drawBlobs(
    p: KingPalette,
    w: Float,
    h: Float,
    angle: Double,
    strength: Float = 1f,
    lightPaper: Boolean = false
) {
    val scale = if (lightPaper) 0.55f else 1f
    softBlob(
        center = Offset(
            w * (0.24f + 0.12f * sin(angle).toFloat()),
            h * (0.20f + 0.07f * cos(angle * 0.8).toFloat())
        ),
        radius = w * 0.66f,
        color = p.primary.copy(alpha = 0.24f * strength * scale)
    )
    softBlob(
        center = Offset(
            w * (0.80f + 0.09f * cos(angle * 0.7).toFloat()),
            h * (0.32f + 0.09f * sin(angle * 1.1).toFloat())
        ),
        radius = w * 0.58f,
        color = p.secondary.copy(alpha = 0.20f * strength * scale)
    )
    softBlob(
        center = Offset(
            w * (0.52f + 0.18f * sin(angle * 0.5).toFloat()),
            h * (0.88f + 0.05f * cos(angle).toFloat())
        ),
        radius = w * 0.74f,
        color = p.tertiary.copy(alpha = 0.13f * strength * scale)
    )
}

private fun DrawScope.drawGalaxy(p: KingPalette, w: Float, h: Float, angle: Double) {
    // Very slow nebula drift under a fine field of dust.
    val driftA = (sin(angle * 0.5) + 1.0).toFloat() / 2f
    val driftB = (cos(angle * 0.35) + 1.0).toFloat() / 2f
    softBlob(
        center = Offset(w * (0.22f + 0.10f * driftA), h * (0.22f + 0.05f * driftB)),
        radius = w * 0.85f,
        color = p.primary.copy(alpha = if (p.text.luminance() > 0.5f) 0.12f else 0.06f)
    )
    softBlob(
        center = Offset(w * (0.82f - 0.10f * driftB), h * (0.72f - 0.04f * driftA)),
        radius = w * 0.80f,
        color = p.secondary.copy(alpha = if (p.text.luminance() > 0.5f) 0.10f else 0.05f)
    )

    val dustBase = if (p.text.luminance() > 0.5f) Color.White else p.text
    val drift = (angle * 0.045).toFloat()
    for (i in 0 until 72) {
        val seedX = (sin(i * 12.9898 + 4.1) * 43758.5453).let { it - floor(it) }.toFloat()
        val seedY = (sin(i * 78.233 + 1.7) * 12543.1337).let { it - floor(it) }.toFloat()
        val speed = 0.45f + (i % 4) * 0.18f
        var x = seedX + drift * speed
        x -= floor(x.toDouble()).toFloat()
        var y = seedY - drift * speed * 0.55f
        y -= floor(y.toDouble()).toFloat()
        val twinkle = (sin(angle * 2.2 + i * 1.37) + 1.0).toFloat() / 2f
        val alpha = ((0.08f + 0.34f * twinkle) * if (i % 6 == 0) 1f else 0.55f)
            .let { if (p.text.luminance() > 0.5f) it else it * 0.55f }
        val radius = (0.65f + (i % 4) * 0.32f).dp.toPx()
        val center = Offset(x * w, y * h)
        drawCircle(
            color = dustBase.copy(alpha = alpha.coerceIn(0f, 0.72f)),
            radius = radius,
            center = center
        )
        if (i % 9 == 0) {
            drawCircle(
                color = p.glow.copy(alpha = 0.05f * twinkle),
                radius = radius * 5f,
                center = center
            )
        }
    }
}

private fun DrawScope.drawInk(p: KingPalette, w: Float, h: Float, angle: Double) {
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, p.text.copy(alpha = 0.08f), Color.Transparent)
        ),
        start = Offset(0f, h * 0.06f),
        end = Offset(w, h * 0.06f),
        strokeWidth = 1.dp.toPx()
    )
    val pulse = (sin(angle) + 1.0).toFloat() / 2f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(p.glow.copy(alpha = 0.06f * pulse), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.18f),
            radius = w * 0.7f
        ),
        radius = w * 0.7f,
        center = Offset(w * 0.5f, h * 0.18f)
    )
}

private fun DrawScope.drawGrid(p: KingPalette, w: Float, h: Float, angle: Double) {
    val horizon = h * 0.58f
    val lines = 16
    for (i in 1..lines) {
        val f = i / lines.toFloat()
        val y = horizon + (h - horizon) * (f * f)
        drawLine(
            color = p.secondary.copy(alpha = 0.05f + 0.18f * f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx()
        )
    }
    val vanishing = Offset(w / 2f, horizon)
    for (k in -9..9) {
        drawLine(
            color = p.secondary.copy(alpha = 0.14f),
            start = vanishing,
            end = Offset(w / 2f + k * w / 7f, h),
            strokeWidth = 1.dp.toPx()
        )
    }
    val pulse = (sin(angle) + 1.0).toFloat() / 2f
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                p.primary.copy(alpha = 0.35f + 0.25f * pulse),
                p.secondary.copy(alpha = 0.35f + 0.25f * pulse),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizon),
        end = Offset(w, horizon),
        strokeWidth = 2.dp.toPx()
    )
    // A faint magenta/cyan sun behind the horizon.
    drawCircle(
        brush = Brush.radialGradient(
            listOf(p.primary.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(w / 2f, horizon * 0.72f),
            radius = w * 0.45f
        ),
        radius = w * 0.45f,
        center = Offset(w / 2f, horizon * 0.72f)
    )
}

private fun DrawScope.drawWood(p: KingPalette, w: Float, h: Float, angle: Double) {
    // Warm lamp light from the top-left.
    softBlob(
        center = Offset(w * 0.18f, h * 0.10f),
        radius = w * 0.9f,
        color = p.primary.copy(alpha = 0.12f)
    )
    // Planks.
    val planks = 6
    for (i in 0..planks) {
        val x = w * i / planks
        drawLine(
            color = Color.Black.copy(alpha = 0.22f),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 1.4.dp.toPx()
        )
        drawLine(
            color = p.primary.copy(alpha = 0.06f),
            start = Offset(x + 1.5.dp.toPx(), 0f),
            end = Offset(x + 1.5.dp.toPx(), h),
            strokeWidth = 1.dp.toPx()
        )
    }
    // Slow wavy grain.
    val lines = 28
    for (k in 0 until lines) {
        val baseY = h * (k + 0.5f) / lines
        val path = Path()
        val steps = 32
        for (s in 0..steps) {
            val x = w * s / steps
            val y = baseY +
                sin((s.toDouble() / steps) * 6.3 + k * 0.7 + angle * 0.12).toFloat() * h * 0.012f +
                sin((s.toDouble() / steps) * 2.1 + k * 0.3).toFloat() * h * 0.006f
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = p.primary.copy(alpha = 0.045f + (k % 3) * 0.012f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
    // Darken the edges like old varnish.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f)),
            center = Offset(w / 2f, h * 0.45f),
            radius = h * 0.85f
        )
    )
}

private fun DrawScope.softBlob(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = color.alpha * 0.35f), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

/** Minecraft: pixelated sky, blocky horizon of grass and dirt tiles plus floating cubes. */
private fun DrawScope.drawMinecraft(p: KingPalette, w: Float, h: Float, angle: Double) {
    val horizon = h * 0.62f
    val cell = 28.dp.toPx()

    // Sky bands, drawn square by square so it keeps the pixelated feel.
    val skyColors = listOf(
        Color(0xFF3B78C2), Color(0xFF4D8BD4), Color(0xFF66A3E0), Color(0xFF82B9E8)
    )
    val bands = 10
    for (b in 0 until bands) {
        val y0 = horizon * b / bands
        val c = skyColors[b.coerceAtMost(skyColors.lastIndex)]
        drawRect(color = c.copy(alpha = 0.42f), topLeft = Offset(0f, y0), size = Size(w, horizon / bands + 1f))
    }

    // Pixel sun with a square halo.
    val sunX = w * 0.76f
    val sunY = h * 0.16f
    val sunSize = cell * 2.4f
    drawRect(
        color = Color(0xFFFFF3A8).copy(alpha = 0.16f),
        topLeft = Offset(sunX - sunSize * 1.7f, sunY - sunSize * 1.7f),
        size = Size(sunSize * 3.4f, sunSize * 3.4f)
    )
    drawRect(
        color = Color(0xFFFFF09A).copy(alpha = 0.78f),
        topLeft = Offset(sunX, sunY),
        size = Size(sunSize, sunSize)
    )

    // Grass strip on top of the dirt below the horizon.
    val grassHeight = cell * 0.9f
    for (i in -1..(w / cell).toInt() + 1) {
        val x = i * cell
        val shade = if (i % 2 == 0) 0.95f else 0.82f
        drawRect(
            color = Color(0xFF4F9E3A).copy(alpha = shade),
            topLeft = Offset(x, horizon),
            size = Size(cell + 1f, grassHeight)
        )
        // The little notched grass tufts.
        if (i % 3 == 0) {
            drawRect(
                color = Color(0xFF6FC24E),
                topLeft = Offset(x + cell * 0.2f, horizon + grassHeight * 0.55f),
                size = Size(cell * 0.35f, grassHeight * 0.8f)
            )
        }
    }

    // Dirt tiles below the grass with a checker variation.
    var y = horizon + grassHeight
    var row = 0
    while (y < h + cell) {
        for (i in -1..(w / cell).toInt() + 1) {
            val x = i * cell
            val dark = (i + row) % 2 == 0
            drawRect(
                color = (if (dark) Color(0xFF7A4A24) else Color(0xFF8B5A2B)).copy(alpha = 0.95f),
                topLeft = Offset(x, y),
                size = Size(cell + 1f, cell + 1f)
            )
            // Speckles that break up the flat tile.
            if ((i * 7 + row * 3) % 5 == 0) {
                drawRect(
                    color = Color(0xFF5E3618),
                    topLeft = Offset(x + cell * 0.25f, y + cell * 0.3f),
                    size = Size(cell * 0.22f, cell * 0.22f)
                )
            }
        }
        y += cell
        row++
    }

    // Hovering blocks drifting slowly across the upper screen.
    val drift = (sin(angle * 0.4) + 1.0).toFloat() / 2f
    for (k in 0 until 7) {
        val seed = sin(k * 19.17 + 2.3).toFloat().let { it - floor(it.toDouble()).toFloat() }
        val bx = ((seed + drift * (0.15f + k * 0.02f)) % 1f) * w
        val by = h * (0.10f + (k % 4) * 0.11f) + sin(angle + k).toFloat() * h * 0.012f
        val size = cell * (0.9f + (k % 3) * 0.45f)
        val tone = when (k % 3) {
            0 -> Color(0xFF8B5A2B)
            1 -> Color(0xFF4F9E3A)
            else -> Color(0xFF9CA8B4)
        }
        drawRect(
            color = tone.copy(alpha = 0.70f),
            topLeft = Offset(bx, by),
            size = Size(size, size)
        )
        drawRect(
            color = Color.White.copy(alpha = 0.10f),
            topLeft = Offset(bx, by),
            size = Size(size, size * 0.22f)
        )
    }

    // Paper-like pixel vignette.
    drawRect(
        brush = Brush.radialGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
            center = Offset(w / 2f, h * 0.45f),
            radius = h * 0.95f
        )
    )
}

/** Hacker: falling columns of green glyphs over pure black with a faint scanline wash. */
private fun DrawScope.drawHacker(p: KingPalette, w: Float, h: Float, angle: Double) {
    val glyphs = "01$#%&@!<>/\\|=+*"
    val columnWidth = 13.dp.toPx()
    val columns = (w / columnWidth).toInt().coerceAtLeast(10)
    val rowHeight = 17.dp.toPx()
    val rows = (h / rowHeight).toInt().coerceAtLeast(10)
    val paint = android.graphics.Paint().apply {
        textSize = rowHeight * 0.9f
        isAntiAlias = false
        typeface = android.graphics.Typeface.MONOSPACE
    }
    val canvas = drawContext.canvas.nativeCanvas
    for (c in 0 until columns) {
        val seed = sin(c * 12.33 + 1.1).toFloat().let { it - floor(it.toDouble()).toFloat() }
        val speed = 5.0f + seed * 8.0f
        val basePhase = seed * 300f
        val head = ((angle * speed + basePhase).toFloat() % 1f + 1f) % 1f
        val headRow = (head * (rows + 14)).toInt() - 14
        val tail = 4 + (seed * 9).toInt()

        for (k in 0 until tail) {
            val row = headRow - k
            if (row < 0 || row >= rows) continue
            val fade = 1f - k.toFloat() / tail
            val alpha = (0.05f + 0.55f * fade * fade).coerceIn(0f, 0.85f)
            val color = if (k == 0) p.tertiary.copy(alpha = 0.95f) else p.primary.copy(alpha = alpha)
            val gi = ((c * 7 + row * 3 + angle.toInt()) % glyphs.length + glyphs.length) % glyphs.length
            val ch = glyphs[gi]
            paint.color = color.toArgbInt()
            paint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
            canvas.drawText(ch.toString(), c * columnWidth, row * rowHeight, paint)
        }
    }

    // Slow horizontal scanline that sweeps top to bottom.
    val sweep = ((angle * 0.6) % 1.0).toFloat()
    val scanY = sweep * h
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, p.primary.copy(alpha = 0.08f), Color.Transparent),
            startY = scanY - 30f,
            endY = scanY + 30f
        ),
        topLeft = Offset(0f, scanY - 30f),
        size = Size(w, 60f)
    )

    // Thin horizontal scan lines over everything.
    var y = 0f
    while (y < h) {
        drawLine(
            color = Color.Black.copy(alpha = 0.12f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1f
        )
        y += 3.dp.toPx()
    }
}

/** Anime: pastel blobs, drifting sakura petals, soft sparkles. */
private fun DrawScope.drawAnime(p: KingPalette, w: Float, h: Float, angle: Double) {
    drawBlobs(p, w, h, angle, strength = 0.7f)

    // A very soft moon/glow behind the title area.
    softBlob(
        center = Offset(w * 0.5f, h * 0.16f),
        radius = w * 0.42f,
        color = p.tertiary.copy(alpha = 0.10f)
    )

    val petalCount = 46
    for (i in 0 until petalCount) {
        val seedX = sin(i * 17.31 + 0.7).toFloat().let { it - floor(it.toDouble()).toFloat() }
        val seedY = sin(i * 7.13 + 4.2).toFloat().let { it - floor(it.toDouble()).toFloat() }
        val speed = 0.7f + (i % 5) * 0.18f
        val fall = ((seedY + (angle * 0.06 * speed).toFloat()) % 1f + 1f) % 1f
        val sway = sin(angle * 1.6 + i).toFloat() * w * 0.03f
        val x = ((seedX + angle.toFloat() * 0.03f * speed) % 1f + 1f) % 1f * w + sway
        val y = fall * h
        val size = (2.6f + (i % 4) * 1.4f).dp.toPx()
        val rotation = (angle.toFloat() * 120f * speed + i * 33f)
        val c = if (i % 3 == 0) p.primary else if (i % 3 == 1) p.secondary else p.tertiary
        drawPetal(center = Offset(x, y), size = size, rotationDeg = rotation, color = c.copy(alpha = 0.72f))
    }

    // A handful of gentle sparkles.
    for (i in 0 until 18) {
        val sx = sin(i * 41.7 + 2.1).toFloat().let { it - floor(it.toDouble()).toFloat() } * w
        val sy = sin(i * 23.9 + 0.4).toFloat().let { it - floor(it.toDouble()).toFloat() } * h * 0.7f
        val twinkle = ((sin(angle * 3.0 + i * 1.7) + 1.0) / 2.0).toFloat()
        val r = (1.1f + (i % 3) * 0.7f).dp.toPx()
        drawCircle(
            color = p.tertiary.copy(alpha = 0.10f + 0.45f * twinkle),
            radius = r,
            center = Offset(sx, sy)
        )
    }

    // Light vertical wash so the kind of "soft light" anime look comes through.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, p.tertiary.copy(alpha = 0.06f), Color.Transparent)
        )
    )
}

private fun DrawScope.drawPetal(center: Offset, size: Float, rotationDeg: Float, color: Color) {
    // A petal is just a rounded oval rotated arbitrarily.
    val path = Path()
    val w = size
    val h = size * 1.55f
    path.moveTo(center.x, center.y - h)
    path.cubicTo(
        center.x + w * 1.25f, center.y - h * 0.35f,
        center.x + w * 1.05f, center.y + h * 0.65f,
        center.x, center.y + h * 0.85f
    )
    path.cubicTo(
        center.x - w * 1.05f, center.y + h * 0.65f,
        center.x - w * 1.25f, center.y - h * 0.35f,
        center.x, center.y - h
    )
    path.close()

    rotate(degrees = rotationDeg, pivot = center) {
        drawPath(path = path, color = color)
    }
}

private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255f + 0.5f).toInt(),
    (red * 255f + 0.5f).toInt(),
    (green * 255f + 0.5f).toInt(),
    (blue * 255f + 0.5f).toInt()
)
