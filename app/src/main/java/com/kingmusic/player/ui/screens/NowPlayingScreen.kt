package com.kingmusic.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.kingmusic.player.data.AudioEnvelope
import com.kingmusic.player.data.BackdropStyle
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.data.Song
import com.kingmusic.player.data.VisualizerStyle
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.DancingOverlay
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.KingSeekBar
import com.kingmusic.player.ui.components.MarqueeText
import com.kingmusic.player.ui.components.NowPlayingVisualizer
import com.kingmusic.player.ui.components.PlayPauseButton
import com.kingmusic.player.ui.components.SectionTitle
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.theme.KingBackground
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.cornerFor
import kotlinx.coroutines.delay
import kotlin.math.abs

internal enum class PlayerSheet { SPEED, QUEUE, TIMER }

@Composable
fun NowPlayingScreen(
    song: Song?,
    state: PlayerUiState,
    queue: List<Song>,
    theme: KingTheme,
    accent: Int,
    backdrop: BackdropStyle,
    customBackgroundPath: String?,
    visualizerStyle: VisualizerStyle,
    adaptiveFocus: Boolean,
    envelope: AudioEnvelope?,
    showGestureHint: Boolean,
    onHintShown: () -> Unit,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onQueueIndex: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onCycleVisualizer: () -> Unit,
    onRequestMix: () -> Unit,
    mixActive: Boolean,
    onOpenMix: () -> Unit,
    onTapArtwork: () -> Unit,
    showDancer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val density = LocalDensity.current
    val corner = cornerFor(theme, 20.dp)
    var sheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var interactionTick by remember { mutableIntStateOf(0) }
    val currentVolume by androidx.compose.runtime.rememberUpdatedState(state.volume)
    var stageTarget by remember { mutableStateOf(0f) }
    val stage by animateFloatAsState(
        targetValue = stageTarget,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "focus-stage"
    )

    LaunchedEffect(state.mediaId, state.isPlaying, adaptiveFocus, interactionTick) {
        stageTarget = 0f
        if (adaptiveFocus && state.isPlaying) {
            delay(5000)
            stageTarget = 1f
        }
    }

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

    var hintVisible by remember { mutableStateOf(false) }
    LaunchedEffect(showGestureHint) {
        if (showGestureHint) {
            hintVisible = true
            onHintShown()
        }
    }
    LaunchedEffect(hintVisible) {
        if (hintVisible) {
            delay(4200)
            hintVisible = false
        }
    }

    var volumeDrag by remember { mutableStateOf<Float?>(null) }
    var showVolume by remember { mutableStateOf(false) }
    var volumeHideTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(volumeHideTick) {
        if (showVolume) {
            delay(900)
            showVolume = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed && !it.previousPressed }) {
                            interactionTick++
                        }
                    }
                }
            }
    ) {
        KingBackground(
            theme = theme,
            accent = accent,
            modifier = Modifier.fillMaxSize(),
            backdrop = backdrop,
            customImagePath = customBackgroundPath
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (theme.isLight) p.text.copy(alpha = 0.24f * stage)
                    else Color.Black.copy(alpha = 0.62f * stage)
                )
        )
        NowPlayingVisualizer(
            style = visualizerStyle,
            envelope = envelope,
            positionMs = state.positionMs,
            updatedAtMs = state.positionUpdatedAtMs,
            isPlaying = state.isPlaying,
            durationMs = state.durationMs,
            stage = stage,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - 0.16f * stage }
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
                    contentDescription = t("Close player"),
                    onClick = onClose
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SectionTitle(t("Now playing"))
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
                    contentDescription = t("Queue"),
                    onClick = { sheet = PlayerSheet.QUEUE }
                )
            }

            val maxDragPx = with(density) { 120.dp.toPx() }
            val swipeThreshold = with(density) { 84.dp.toPx() }
            var dragX by remember { mutableStateOf(0f) }
            var dragY by remember { mutableStateOf(0f) }
            var gestureMode by remember { mutableIntStateOf(0) }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val side = minOf(maxWidth * 0.86f, maxHeight).coerceAtLeast(120.dp)
                val sidePx = with(density) { side.toPx() }
                Box(
                    modifier = Modifier
                        .size(side)
                        .graphicsLayer {
                            translationX = dragX
                            translationY = dragY * 0.18f
                            rotationZ = (dragX / sidePx) * 8f
                            scaleX = breathe
                            scaleY = breathe
                        }
                        .shadow(
                            elevation = 26.dp,
                            shape = RoundedCornerShape(corner),
                            ambientColor = p.glow,
                            spotColor = p.glow
                        )
                        .pointerInput(song?.id) {
                            detectDragGestures(
                                onDragStart = {
                                    dragX = 0f
                                    dragY = 0f
                                    gestureMode = 0
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragX += amount.x
                                    dragY += amount.y
                                    if (gestureMode == 0 &&
                                        (abs(dragX) > viewConfiguration.touchSlop || abs(dragY) > viewConfiguration.touchSlop)
                                    ) {
                                        gestureMode = if (abs(dragX) > abs(dragY)) 1 else 2
                                    }
                                    if (gestureMode == 1) {
                                        dragX = dragX.coerceIn(-maxDragPx, maxDragPx)
                                    } else if (gestureMode == 2) {
                                        val base = volumeDrag ?: currentVolume
                                        val next = (base - amount.y / (sidePx * 0.9f)).coerceIn(0f, 1f)
                                        volumeDrag = next
                                        onVolumeChange(next)
                                    }
                                },
                                onDragEnd = {
                                    if (gestureMode == 1) {
                                        if (dragX > swipeThreshold) {
                                            onPrevious()
                                            interactionTick++
                                        } else if (dragX < -swipeThreshold) {
                                            onNext()
                                            interactionTick++
                                        }
                                    }
                                    if (volumeDrag != null) {
                                        showVolume = true
                                        volumeHideTick++
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                    gestureMode = 0
                                    volumeDrag = null
                                },
                                onDragCancel = {
                                    dragX = 0f
                                    dragY = 0f
                                    gestureMode = 0
                                    volumeDrag = null
                                }
                            )
                        }
                        .pointerInput(song?.id) {
                            detectTapGestures(
                                onTap = { onTapArtwork() },
                                onDoubleTap = {
                                    onToggle()
                                    interactionTick++
                                }
                            )
                        }
                ) {
                    Crossfade(
                        targetState = song,
                        animationSpec = tween(480),
                        label = "artwork"
                    ) { s ->
                        SongArtwork(
                            song = s,
                            modifier = Modifier.fillMaxSize(),
                            corner = corner
                        )
                    }

                    if (showDancer) {
                        DancingOverlay(
                            isPlaying = state.isPlaying,
                            envelope = envelope,
                            positionMs = state.positionMs,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(side * 0.14f)
                        )
                    }
                }

                // Swipe hint, only the very first time Now Playing opens.
                androidx.compose.animation.AnimatedVisibility(
                    visible = hintVisible,
                    enter = fadeIn(tween(260)),
                    exit = fadeOut(tween(500)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                ) {
                    GlassPanel(
                        corner = 18.dp,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 10.dp
                        )
                    ) {
                        Text(
                            text = t("Swipe left or right for the next song · Drag up or down for volume · Double-tap to play or pause"),
                            style = TextStyle(fontSize = 11.5.sp, lineHeight = 16.sp),
                            color = p.text
                        )
                    }
                }

                // Volume indicator while dragging vertically.
                androidx.compose.animation.AnimatedVisibility(
                    visible = volumeDrag != null || showVolume,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(240)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    val shownVolume = volumeDrag ?: state.volume
                    GlassPanel(
                        corner = 22.dp,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = p.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(5.dp)
                                    .background(p.cardStrong, RoundedCornerShape(50))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(shownVolume)
                                        .height(5.dp)
                                        .background(
                                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                listOf(p.primary, p.secondary)
                                            ),
                                            RoundedCornerShape(50)
                                        )
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${(shownVolume * 100).toInt()}%",
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                color = p.text
                            )
                        }
                    }
                }
            }

            Crossfade(
                targetState = song,
                animationSpec = tween(420),
                label = "track-meta"
            ) { s ->
                Column {
                    MarqueeText(
                        text = s?.title ?: t("Nothing playing"),
                        style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        color = p.text
                    )
                    Spacer(Modifier.height(4.dp))
                    MarqueeText(
                        text = s?.artist ?: "",
                        style = TextStyle(fontSize = 14.sp),
                        color = p.muted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            val duration = state.durationMs.coerceAtLeast(1L)
            var drag by remember { mutableStateOf<Float?>(null) }
            LaunchedEffect(state.mediaId) { drag = null }
            val smoothFraction by animateFloatAsState(
                targetValue = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 400, easing = LinearEasing),
                label = "progress"
            )
            val fraction = (drag ?: smoothFraction).coerceIn(0f, 1f)

            KingSeekBar(
                fraction = fraction,
                onScrubChange = { drag = it },
                onSeek = { f ->
                    onSeek((f * duration).toLong())
                    drag = null
                },
                envelope = envelope,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatDuration((fraction * duration).toLong()),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDuration(duration),
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = t("Shuffle"),
                    onClick = onShuffle,
                    tint = if (state.shuffle) p.primary else p.text,
                    background = if (state.shuffle) p.primary.copy(alpha = 0.18f) else p.cardStrong
                )

                GlowIcon(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = t("Previous"),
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
                    contentDescription = t("Next"),
                    onClick = onNext,
                    size = 56.dp,
                    iconSize = 30.dp
                )

                val repeatOn = state.repeatMode != Player.REPEAT_MODE_OFF
                GlowIcon(
                    icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = t("Repeat"),
                    onClick = onCycleRepeat,
                    tint = if (repeatOn) p.primary else p.text,
                    background = if (repeatOn) p.primary.copy(alpha = 0.18f) else p.cardStrong
                )
            }

            Spacer(Modifier.height(10.dp))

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
                    text = t("Equalizer"),
                    selected = false,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = onOpenEqualizer
                )
                KingChip(
                    text = if (mixActive) t("Open mix") else t("Mix"),
                    selected = mixActive,
                    icon = Icons.Rounded.Layers,
                    onClick = if (mixActive) onOpenMix else onRequestMix
                )
                KingChip(
                    text = t(visualizerStyle.label),
                    selected = false,
                    icon = Icons.Rounded.BarChart,
                    onClick = onCycleVisualizer
                )
                KingChip(
                    text = t("Queue"),
                    selected = false,
                    icon = Icons.Rounded.QueueMusic,
                    onClick = { sheet = PlayerSheet.QUEUE }
                )
                KingChip(
                    text = if (state.sleepEndsAtMs != null) t("Sleep timer on") else t("Sleep timer"),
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
