package com.kingmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.BeatBars
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.theme.LocalKingPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private val eqBandLabels = listOf("60", "230", "910", "3.6k", "14k")

private val eqPresets = listOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
    "Bass" to listOf(7f, 5f, 1f, 0f, 0f),
    "Vocal" to listOf(-2f, 0f, 3f, 4f, 2f),
    "Rock" to listOf(4f, 2f, -1f, 3f, 5f),
    "Pop" to listOf(-1f, 2f, 4f, 3f, -1f),
    "Jazz" to listOf(3f, 1f, 0f, 2f, 3f)
)

@Composable
internal fun SpeedSheet(
    current: Float,
    onPick: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(title = "Playback speed", onDismiss = onDismiss) {
        val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            speeds.forEach { s ->
                KingChip(
                    text = if (s == 1f) "1x" else "${s}x",
                    selected = abs(current - s) < 0.01f,
                    onClick = {
                        onPick(s)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
internal fun EqualizerSheet(
    onApply: (Boolean, FloatArray, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current

    var enabled by remember { mutableStateOf(true) }
    var bands by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) }
    var bass by remember { mutableStateOf(0f) }
    var virtual by remember { mutableStateOf(0f) }

    LaunchedEffect(enabled, bands, bass, virtual) {
        delay(120)
        onApply(enabled, bands.toFloatArray(), bass.toInt(), virtual.toInt())
    }

    SheetScaffold(title = "Equalizer", onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            eqPresets.forEach { (name, curve) ->
                KingChip(
                    text = name,
                    selected = bands == curve,
                    onClick = { bands = curve }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        KingChip(
            text = if (enabled) "Effects on" else "Effects off",
            selected = enabled,
            onClick = { enabled = !enabled }
        )

        Spacer(Modifier.height(10.dp))

        for (i in 0 until 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eqBandLabels[i],
                    style = TextStyle(fontSize = 11.sp),
                    color = p.muted,
                    modifier = Modifier.width(38.dp)
                )
                Slider(
                    value = bands[i],
                    onValueChange = { v ->
                        bands = bands.toMutableList().also { it[i] = v }
                    },
                    valueRange = -12f..12f,
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = p.primary,
                        activeTrackColor = p.primary,
                        inactiveTrackColor = p.cardStrong
                    )
                )
                Text(
                    text = "${if (bands[i] > 0) "+" else ""}${bands[i].roundToInt()}",
                    style = TextStyle(fontSize = 11.sp),
                    color = p.muted,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(28.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Bass",
                style = TextStyle(fontSize = 11.sp),
                color = p.muted,
                modifier = Modifier.width(52.dp)
            )
            Slider(
                value = bass,
                onValueChange = { bass = it },
                valueRange = 0f..1000f,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = p.secondary,
                    activeTrackColor = p.secondary,
                    inactiveTrackColor = p.cardStrong
                )
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Space",
                style = TextStyle(fontSize = 11.sp),
                color = p.muted,
                modifier = Modifier.width(52.dp)
            )
            Slider(
                value = virtual,
                onValueChange = { virtual = it },
                valueRange = 0f..1000f,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = p.tertiary,
                    activeTrackColor = p.tertiary,
                    inactiveTrackColor = p.cardStrong
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Brush.linearGradient(listOf(p.primary, p.secondary)))
                .clickable(onClick = onDismiss)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Done",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = Color(0xFF07070C)
            )
        }
    }
}

@Composable
internal fun QueueSheet(
    queue: List<Song>,
    state: PlayerUiState,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current

    SheetScaffold(title = "Up next", onDismiss = onDismiss) {
        if (queue.isEmpty()) {
            Text(
                text = "The queue is empty.",
                style = TextStyle(fontSize = 13.sp),
                color = p.muted
            )
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                itemsIndexed(queue, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    val current = state.mediaId == song.id.toString() && index == state.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (current) p.primary.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable {
                                onPick(index)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SongArtwork(
                            song = song,
                            modifier = Modifier.size(42.dp),
                            corner = 12.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (current) p.primary else p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = TextStyle(fontSize = 11.5.sp),
                                color = p.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (current) {
                            BeatBars(
                                playing = state.isPlaying,
                                color = p.primary,
                                barCount = 5,
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = formatDuration(song.durationMs),
                            style = TextStyle(fontSize = 11.5.sp),
                            color = p.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SleepTimerSheet(
    active: Boolean,
    onStart: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(title = "Sleep timer", onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(10, 20, 30, 45, 60).forEach { minutes ->
                KingChip(
                    text = "$minutes min",
                    selected = false,
                    onClick = {
                        onStart(minutes)
                        onDismiss()
                    }
                )
            }
        }
        if (active) {
            Spacer(Modifier.height(12.dp))
            KingChip(
                text = "Turn timer off",
                selected = true,
                onClick = {
                    onCancelTimer()
                    onDismiss()
                }
            )
        }
    }
}
