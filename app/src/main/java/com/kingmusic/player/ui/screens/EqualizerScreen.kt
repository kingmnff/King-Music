package com.kingmusic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.EqualizerSettings
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.KingToggle
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.cornerFor
import com.kingmusic.player.ui.theme.isHardTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val eqBandLabels = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "14K")

private data class EqPreset(
    val name: String,
    val bands: List<Float>,
    val preamp: Float = 0f,
    val bass: Float = 0f,
    val treble: Float = 0f,
    val space: Float = 0f
)

private val eqPresets = listOf(
    EqPreset("Flat", List(10) { 0f }),
    EqPreset("Bass", listOf(7f, 6f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f), bass = 6f, space = 120f),
    EqPreset("Rock", listOf(4f, 3f, 1f, -1f, -2f, 0f, 2f, 3f, 4f, 4f), bass = 2f, treble = 2f, space = 160f),
    EqPreset("Pop", listOf(-1f, 2f, 4f, 3f, 1f, 0f, 1f, 2f, 3f, 2f), space = 140f),
    EqPreset("Jazz", listOf(3f, 2f, 0f, 1f, 2f, 2f, 1f, 1f, 2f, 3f), space = 220f),
    EqPreset("Vocal", listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f), preamp = -1f),
    EqPreset("Electronic", listOf(5f, 4f, 2f, 0f, -1f, 1f, 2f, 3f, 4f, 5f), bass = 4f, treble = 2f, space = 280f),
    EqPreset("Classical", listOf(3f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 3f, 4f), space = 320f)
)

@Composable
fun EqualizerScreen(
    eq: EqualizerSettings,
    onEqChange: (EqualizerSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    BackHandler(onBack = onClose)

    fun update(transform: (EqualizerSettings) -> EqualizerSettings) {
        onEqChange(transform(eq).copy(preset = "Custom").normalized())
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(p.bgTop, p.bgMid, p.bgBottom))
            )
    ) {
        // Soft halo behind the controls.
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(p.primary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.12f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.82f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(p.secondary.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.82f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.12f, size.height * 0.82f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = t("Close equalizer"),
                    onClick = onClose
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("Equalizer"),
                        style = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = p.text
                    )
                    Text(
                        text = if (eq.preset == "Custom") t("Custom") else t(eq.preset),
                        style = TextStyle(fontSize = 12.sp),
                        color = p.muted
                    )
                }
                GlowIcon(
                    icon = Icons.Rounded.RestartAlt,
                    contentDescription = t("Reset"),
                    onClick = {
                        onEqChange(
                            EqualizerSettings(
                                enabled = eq.enabled,
                                preset = "Flat"
                            )
                        )
                    }
                )
                Spacer(Modifier.width(8.dp))
                KingToggle(
                    checked = eq.enabled,
                    onCheckedChange = { onEqChange(eq.copy(enabled = it)) }
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                eqPresets.forEach { preset ->
                    KingChip(
                        text = t(preset.name),
                        selected = eq.preset == preset.name,
                        onClick = {
                            onEqChange(
                                EqualizerSettings(
                                    enabled = eq.enabled,
                                    bands = preset.bands,
                                    preamp = preset.preamp,
                                    bass = preset.bass,
                                    treble = preset.treble,
                                    space = preset.space,
                                    preset = preset.name
                                )
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Curve preview — a compact response graph like the reference UI.
            val cardShape = RoundedCornerShape(cornerFor(theme, 22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(cardShape)
                    .background(p.card)
                    .border(1.dp, p.border, cardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = t("RESPONSE CURVE"),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.8.sp
                        ),
                        color = p.muted
                    )
                    Spacer(Modifier.height(6.dp))
                    EqCurve(
                        eq = eq,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Vertical faders, scrollable on narrow screens. Frequencies stay
            // left-to-right even when the interface is in Persian (RTL).
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    PreampFader(
                        value = eq.preamp,
                        enabled = eq.enabled,
                        onChange = { v -> update { it.copy(preamp = v) } }
                    )
                    Spacer(Modifier.width(4.dp))
                    for (i in 0 until 10) {
                        val v = eq.bands.getOrElse(i) { 0f }
                        VerticalFader(
                            value = v,
                            range = -12f..12f,
                            label = eqBandLabels[i],
                            valueLabel = formatDb(v),
                            enabled = eq.enabled,
                            modifier = Modifier.width(32.dp),
                            onChange = { nv ->
                                update { cur ->
                                    cur.copy(
                                        bands = cur.bands.toMutableList().also { it[i] = nv }
                                    )
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotaryKnob(
                    label = t("Bass"),
                    value = eq.bass,
                    range = -12f..12f,
                    valueLabel = formatDb(eq.bass),
                    accent = p.secondary,
                    enabled = eq.enabled,
                    onChange = { v -> update { it.copy(bass = v) } }
                )
                RotaryKnob(
                    label = t("Treble"),
                    value = eq.treble,
                    range = -12f..12f,
                    valueLabel = formatDb(eq.treble),
                    accent = p.tertiary,
                    enabled = eq.enabled,
                    onChange = { v -> update { it.copy(treble = v) } }
                )
                RotaryKnob(
                    label = t("Space"),
                    value = eq.space,
                    range = 0f..1000f,
                    valueLabel = "${(eq.space / 10f).roundToInt()}%",
                    accent = p.primary,
                    enabled = eq.enabled,
                    onChange = { v -> update { it.copy(space = v) } }
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = if (eq.enabled) {
                    t("Bass, treble and space follow the filters your device exposes. If a control has no audible effect, the phone's audio hardware does not provide that effect.")
                } else {
                    t("Effects are bypassed. Your curve is kept for next time.")
                },
                style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                color = p.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            )
        }
    }
}

private fun formatDb(v: Float): String {
    val n = v.roundToInt()
    return if (n > 0) "+$n" else "$n"
}

@Composable
private fun EqCurve(eq: EqualizerSettings, modifier: Modifier = Modifier) {
    val p = LocalKingPalette.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val centerY = h / 2f
        // Grid.
        for (i in 0..4) {
            val y = h * i / 4f
            drawLine(
                color = p.border.copy(alpha = 0.35f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        for (i in 0..9) {
            val x = w * i / 9f
            drawLine(
                color = p.border.copy(alpha = 0.18f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1.dp.toPx()
            )
        }

        val gains = FloatArray(10) { i ->
            val band = eq.bands.getOrElse(i) { 0f }
            var g = band + eq.preamp
            if (i <= 2) g += eq.bass * (1f - i / 3f)
            if (i >= 7) g += eq.treble * ((i - 6) / 3f)
            g
        }
        val path = Path()
        val fill = Path()
        val points = ArrayList<Offset>(10)
        for (i in 0..9) {
            val x = w * i / 9f
            val normalized = (gains[i] / 15f).coerceIn(-1f, 1f)
            val y = centerY - normalized * (h / 2f - 4.dp.toPx())
            points.add(Offset(x, y))
        }
        path.moveTo(points[0].x, points[0].y)
        fill.moveTo(points[0].x, h)
        fill.lineTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val cur = points[i]
            val midX = (prev.x + cur.x) / 2f
            val midY = (prev.y + cur.y) / 2f
            path.quadraticBezierTo(prev.x, prev.y, midX, midY)
            fill.quadraticBezierTo(prev.x, prev.y, midX, midY)
            if (i == points.lastIndex) {
                path.lineTo(cur.x, cur.y)
                fill.lineTo(cur.x, cur.y)
            }
        }
        fill.lineTo(points.last().x, h)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(p.primary.copy(alpha = 0.22f), p.primary.copy(alpha = 0.02f))
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(p.primary, p.secondary, p.tertiary)
            ),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
        // Zero line.
        drawLine(
            color = p.muted.copy(alpha = 0.4f),
            start = Offset(0f, centerY),
            end = Offset(w, centerY),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun VerticalFader(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    label: String,
    valueLabel: String,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalKingPalette.current.primary
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val hard = isHardTheme(theme)
    val currentOnChange by rememberUpdatedState(onChange)
    val currentRange by rememberUpdatedState(range)
    val span = (range.endInclusive - range.start).coerceAtLeast(0.001f)
    val zeroFraction = ((0f - range.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (valueLabel.isNotEmpty()) {
            Text(
                text = valueLabel,
                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = if (enabled) p.text else p.muted.copy(alpha = 0.6f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val h = size.height.coerceAtLeast(1).toFloat()
                        fun applyAt(y: Float) {
                            val f = (1f - y / h).coerceIn(0f, 1f)
                            val min = currentRange.start
                            val max = currentRange.endInclusive
                            currentOnChange((min + f * (max - min)).coerceIn(min, max))
                        }
                        applyAt(down.position.y)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            applyAt(change.position.y)
                            change.consume()
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val top = 10.dp.toPx()
                val bottom = h - 10.dp.toPx()
                val spanY = bottom - top
                val trackW = 5.dp.toPx()
                // Track.
                drawRoundRect(
                    color = p.cardStrong,
                    topLeft = Offset(cx - trackW / 2f, top),
                    size = Size(trackW, spanY),
                    cornerRadius = CornerRadius(trackW / 2f)
                )
                // Ticks.
                for (k in 0..4) {
                    val y = top + spanY * k / 4f
                    drawLine(
                        color = p.border.copy(alpha = 0.55f),
                        start = Offset(cx - 11.dp.toPx(), y),
                        end = Offset(cx + 11.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val frac = ((value - range.start) / span).coerceIn(0f, 1f)
                val yVal = bottom - spanY * frac
                val yZero = bottom - spanY * zeroFraction
                val lo = minOf(yVal, yZero)
                val hi = maxOf(yVal, yZero)
                if (hi - lo > 0.5f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.55f)),
                            startY = lo,
                            endY = hi
                        ),
                        topLeft = Offset(cx - trackW / 2f, lo),
                        size = Size(trackW, hi - lo),
                        cornerRadius = CornerRadius(trackW / 2f)
                    )
                }
                // Zero mark.
                drawLine(
                    color = p.muted.copy(alpha = 0.7f),
                    start = Offset(cx - 13.dp.toPx(), yZero),
                    end = Offset(cx + 13.dp.toPx(), yZero),
                    strokeWidth = 1.5.dp.toPx()
                )
                // Thumb.
                if (hard) {
                    val tw = w * 0.76f
                    val th = 20.dp.toPx()
                    drawRoundRect(
                        color = if (enabled) accent else p.muted,
                        topLeft = Offset(cx - tw / 2f, yVal - th / 2f),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(5.dp.toPx())
                    )
                    drawLine(
                        color = p.onAccent.copy(alpha = 0.75f),
                        start = Offset(cx - tw * 0.25f, yVal),
                        end = Offset(cx + tw * 0.25f, yVal),
                        strokeWidth = 2.dp.toPx()
                    )
                } else {
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = 14.dp.toPx(),
                        center = Offset(cx, yVal)
                    )
                    drawCircle(
                        color = if (enabled) accent else p.muted,
                        radius = 10.dp.toPx(),
                        center = Offset(cx, yVal)
                    )
                    drawCircle(
                        color = p.onAccent,
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx, yVal)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
            color = if (enabled) p.muted else p.muted.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun PreampFader(
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = RoundedCornerShape(cornerFor(theme, 18.dp))
    Column(
        modifier = Modifier
            .width(44.dp)
            .clip(shape)
            .background(p.card)
            .border(1.dp, p.border, shape)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatDb(value),
            style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
            color = p.muted
        )
        Spacer(Modifier.height(4.dp))
        VerticalFader(
            value = value,
            range = -12f..0f,
            label = t("PRE"),
            valueLabel = "",
            enabled = enabled,
            accent = p.muted,
            modifier = Modifier.width(32.dp),
            onChange = onChange
        )
    }
}

@Composable
private fun RotaryKnob(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    accent: Color,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val currentOnChange by rememberUpdatedState(onChange)
    val currentValue by rememberUpdatedState(value)
    val span = (range.endInclusive - range.start).coerceAtLeast(0.001f)
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startValue = currentValue
                        val min = range.start
                        val max = range.endInclusive
                        val perPixel = span / 190.dp.toPx()
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val next = (startValue - (change.position.y - down.position.y) * perPixel)
                                .coerceIn(min, max)
                            currentOnChange(next)
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val stroke = 7.dp.toPx()
                val inset = stroke / 2f + 2.dp.toPx()
                val arcSize = Size(w - inset * 2, h - inset * 2)
                // Dial body.
                drawCircle(
                    color = p.card,
                    radius = w / 2f - 2.dp.toPx(),
                    center = Offset(w / 2f, h / 2f)
                )
                drawCircle(
                    color = p.border.copy(alpha = 0.6f),
                    radius = w / 2f - 2.dp.toPx(),
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Track arc (270° from 135°).
                drawArc(
                    color = p.cardStrong,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Value arc.
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(accent.copy(alpha = 0.45f), accent, accent.copy(alpha = 0.9f))
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * frac,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Knob pointer dot.
                val angle = (135f + 270f * frac) * (PI / 180.0)
                val radius = (w / 2f - stroke - 5.dp.toPx())
                val dot = Offset(
                    (w / 2f + cos(angle) * radius).toFloat(),
                    (h / 2f + sin(angle) * radius).toFloat()
                )
                drawCircle(color = accent, radius = 4.dp.toPx(), center = dot)
                drawCircle(color = p.onAccent, radius = 1.6.dp.toPx(), center = dot)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueLabel,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = if (enabled) p.text else p.muted
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = p.muted
        )
    }
}
