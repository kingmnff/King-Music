package com.kingmusic.player.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kingmusic.player.data.KingTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KingBackground(
    theme: KingTheme,
    accent: Int,
    modifier: Modifier = Modifier
) {
    val p = paletteFor(theme, accent)
    val transition = rememberInfiniteTransition(label = "king-bg")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "t"
    )

    Canvas(modifier = modifier) {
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

        softBlob(
            center = Offset(
                w * (0.24f + 0.12f * sin(angle).toFloat()),
                h * (0.20f + 0.07f * cos(angle * 0.8).toFloat())
            ),
            radius = w * 0.66f,
            color = p.primary.copy(alpha = 0.26f)
        )
        softBlob(
            center = Offset(
                w * (0.80f + 0.09f * cos(angle * 0.7).toFloat()),
                h * (0.32f + 0.09f * sin(angle * 1.1).toFloat())
            ),
            radius = w * 0.58f,
            color = p.secondary.copy(alpha = 0.22f)
        )
        softBlob(
            center = Offset(
                w * (0.52f + 0.18f * sin(angle * 0.5).toFloat()),
                h * (0.88f + 0.05f * cos(angle).toFloat())
            ),
            radius = w * 0.74f,
            color = p.tertiary.copy(alpha = 0.14f)
        )

        when (theme) {
            KingTheme.GLASS -> {
                // Slow diagonal sheen so the glass has something to sit on.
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
                // Pulsing horizontal light bars.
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

            KingTheme.CYBER -> {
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
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            p.primary.copy(alpha = 0.55f),
                            p.secondary.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, horizon),
                    end = Offset(w, horizon),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        // Vignette keeps text readable over the brightest parts.
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                center = Offset(w / 2f, h * 0.42f),
                radius = h * 0.95f
            )
        )
    }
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
