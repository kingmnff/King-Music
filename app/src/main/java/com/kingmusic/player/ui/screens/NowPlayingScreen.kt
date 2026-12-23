package com.kingmusic.player.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.MarqueeText
import com.kingmusic.player.ui.components.PlayPauseButton
import com.kingmusic.player.ui.components.SectionTitle
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.theme.KingBackground
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.cornerFor

internal enum class PlayerSheet { SPEED, EQUALIZER, QUEUE, TIMER }

@Composable
fun NowPlayingScreen(
    song: Song?,
    state: PlayerUiState,
    queue: List<Song>,
    theme: KingTheme,
    accent: Int,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onEqualizer: (Boolean, FloatArray, Int, Int) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val corner = cornerFor(theme, 20.dp)
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }

    val breatheTransition = rememberInfiniteTransition(label = "cover")
    val breathe by breatheTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cover-breathe"
    )

    Box(modifier = modifier.fillMaxSize()) {
        KingBackground(theme = theme, accent = accent, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.Rounded.ExpandMore,
                    contentDescription = "Close player",
                    onClick = onClose
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SectionTitle("Now playing")
                    Text(
                        text = song?.album ?: "",
                        style = TextStyle(fontSize = 11.sp),
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlowIcon(
                    icon = Icons.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    onClick = { sheet = PlayerSheet.QUEUE }
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val side = minOf(maxWidth * 0.90f, maxHeight)
                Box(
                    modifier = Modifier
                        .size(side)
                        .graphicsLayer {
                            scaleX = breathe
                            scaleY = breathe
                        }
                        .shadow(
                            elevation = 26.dp,
                            shape = RoundedCornerShape(corner),
                            ambientColor = p.glow,
                            spotColor = p.glow
                        )
                ) {
                    SongArtwork(
                        song = song,
                        modifier = Modifier.fillMaxSize(),
                        corner = corner
                    )
                }
            }

            MarqueeText(
                text = song?.title ?: "Nothing playing",
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                color = p.text
            )
            Spacer(Modifier.height(4.dp))
            MarqueeText(
                text = song?.artist ?: "",
                style = TextStyle(fontSize = 14.sp),
                color = p.muted
            )

            Spacer(Modifier.height(12.dp))

            val duration = state.durationMs.coerceAtLeast(1L)
            var drag by remember { mutableStateOf<Float?>(null) }
            LaunchedEffect(state.mediaId) { drag = null }
            val fraction = (drag ?: (state.positionMs.toFloat() / duration.toFloat())).coerceIn(0f, 1f)

            Slider(
                value = fraction,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { onSeek((it * duration).toLong()) }
                    drag = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = p.primary,
                    activeTrackColor = p.primary,
                    inactiveTrackColor = p.cardStrong,
                    activeTickColor = p.primary.copy(alpha = 0.4f),
                    inactiveTickColor = p.cardStrong
                )
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatDuration(((drag ?: (state.positionMs.toFloat() / duration.toFloat())).coerceIn(0f, 1f) * duration).toLong()),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "-" + formatDuration((duration - (fraction * duration)).toLong().coerceAtLeast(0L)),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = onShuffle,
                    tint = if (state.shuffle) p.primary else p.text,
                    background = if (state.shuffle) p.primary.copy(alpha = 0.18f) else p.cardStrong
                )

                GlowIcon(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    onClick = onPrevious,
                    size = 56.dp,
                    iconSize = 30.dp
                )

                PlayPauseButton(
                    playing = state.isPlaying,
                    onClick = onToggle,
                    size = 76.dp
                )

                GlowIcon(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = onNext,
                    size = 56.dp,
                    iconSize = 30.dp
                )

                val repeatOn = state.repeatMode != Player.REPEAT_MODE_OFF
                GlowIcon(
                    icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    onClick = onCycleRepeat,
                    tint = if (repeatOn) p.primary else p.text,
                    background = if (repeatOn) p.primary.copy(alpha = 0.18f) else p.cardStrong
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KingChip(
                    text = if (state.speed == 1f) "1.0x" else "${state.speed}x",
                    selected = state.speed != 1f,
                    onClick = { sheet = PlayerSheet.SPEED }
                )
                KingChip(
                    text = "Equalizer",
                    selected = false,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = { sheet = PlayerSheet.EQUALIZER }
                )
                KingChip(
                    text = "Queue",
                    selected = false,
                    icon = Icons.Rounded.QueueMusic,
                    onClick = { sheet = PlayerSheet.QUEUE }
                )
                KingChip(
                    text = if (state.sleepEndsAtMs != null) "Sleep timer on" else "Sleep timer",
                    selected = state.sleepEndsAtMs != null,
                    icon = Icons.Rounded.Timer,
                    onClick = { sheet = PlayerSheet.TIMER }
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    when (sheet) {
        PlayerSheet.SPEED -> SpeedSheet(
            current = state.speed,
            onPick = onSpeed,
            onDismiss = { sheet = null }
        )

        PlayerSheet.EQUALIZER -> EqualizerSheet(
            onApply = onEqualizer,
            onDismiss = { sheet = null }
        )

        PlayerSheet.QUEUE -> QueueSheet(
            queue = queue,
            state = state,
            onPick = onQueueIndex,
            onDismiss = { sheet = null }
        )

        PlayerSheet.TIMER -> SleepTimerSheet(
            active = state.sleepEndsAtMs != null,
            onStart = onSleepTimer,
            onCancelTimer = onCancelSleepTimer,
            onDismiss = { sheet = null }
        )

        null -> Unit
    }
}

@Composable
internal fun SheetScaffold(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val p = LocalKingPalette.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            corner = 26.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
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
