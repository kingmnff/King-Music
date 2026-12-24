package com.kingmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.BeatBars
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.i18n.tf
import com.kingmusic.player.ui.theme.LocalKingPalette
import kotlin.math.abs

@Composable
internal fun KingBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalKingPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.bgMid,
        contentColor = p.text,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                ),
                color = p.muted
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
internal fun SpeedSheet(
    current: Float,
    onPick: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    KingBottomSheet(title = t("Playback speed"), onDismiss = onDismiss) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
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
internal fun QueueSheet(
    queue: List<Song>,
    state: PlayerUiState,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current

    KingBottomSheet(title = t("Up next"), onDismiss = onDismiss) {
        if (queue.isEmpty()) {
            Text(
                text = t("The queue is empty."),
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
    KingBottomSheet(title = t("Sleep timer"), onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(10, 20, 30, 45, 60).forEach { minutes ->
                KingChip(
                    text = tf("%d min", minutes),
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
                text = t("Turn timer off"),
                selected = true,
                onClick = {
                    onCancelTimer()
                    onDismiss()
                }
            )
        }
    }
}
