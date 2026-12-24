package com.kingmusic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.AudioEnvelope
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.MixState
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.components.GlowIcon
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.KingSeekBar
import com.kingmusic.player.ui.components.PlayPauseButton
import com.kingmusic.player.ui.components.SongArtwork
import com.kingmusic.player.ui.components.formatDuration
import com.kingmusic.player.ui.components.rememberPositionClock
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.isHardTheme
import com.kingmusic.player.ui.theme.panelShapeFor
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MixPickerSheet(
    songs: List<Song>,
    excludeId: Long?,
    onPick: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalKingPalette.current
    var query by remember { mutableStateOf("") }
    val visible = remember(songs, query, excludeId) {
        val q = query.trim().lowercase()
        songs.filter { song ->
            song.id != excludeId && (
                q.isEmpty() ||
                    song.title.lowercase().contains(q) ||
                    song.artist.lowercase().contains(q) ||
                    song.album.lowercase().contains(q)
                )
        }
    }

    KingBottomSheet(title = t("Mix with…"), onDismiss = onDismiss) {
        val searchShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(searchShape)
                .background(p.card)
                .border(1.dp, p.border, searchShape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = p.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = p.text, fontSize = 14.sp),
                cursorBrush = SolidColor(p.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = t("Search the second song"),
                                style = TextStyle(fontSize = 14.sp),
                                color = p.muted
                            )
                        }
                        inner()
                    }
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        if (visible.isEmpty()) {
            Text(
                text = t("No other track matches."),
                style = TextStyle(fontSize = 13.sp),
                color = p.muted,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(visible, key = { it.id }) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(song) }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SongArtwork(
                            song = song,
                            modifier = Modifier.size(44.dp),
                            corner = 12.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                color = p.text,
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
fun MixScreen(
    mainSong: Song?,
    secondSong: Song?,
    mainState: PlayerUiState,
    mixState: MixState,
    mainEnvelope: AudioEnvelope?,
    secondEnvelope: AudioEnvelope?,
    balance: Float,
    onSeekMain: (Long) -> Unit,
    onSeekSecond: (Long) -> Unit,
    onToggleBoth: () -> Unit,
    onBalanceChange: (Float) -> Unit,
    onEndMix: () -> Unit,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    BackHandler(onBack = onMinimize)
    var balanceDrag by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.bgTop, p.bgMid, p.bgBottom)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(p.primary.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.18f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.15f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(p.secondary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.72f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.85f, size.height * 0.72f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = t("Minimize mix"),
                    onClick = onMinimize
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("MIX STUDIO"),
                        style = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = p.text
                    )
                    Text(
                        text = t("Two songs, one moment"),
                        style = TextStyle(fontSize = 12.sp),
                        color = p.muted
                    )
                }
                KingChip(
                    text = t("End mix"),
                    selected = true,
                    icon = Icons.Rounded.Close,
                    onClick = onEndMix
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(2.dp))
                MixTrackCard(
                    letter = "A",
                    song = mainSong,
                    positionMs = mainState.positionMs,
                    updatedAtMs = mainState.positionUpdatedAtMs,
                    isPlaying = mainState.isPlaying,
                    durationMs = mainState.durationMs,
                    envelope = mainEnvelope,
                    accent = p.primary,
                    onSeek = onSeekMain
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = p.muted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = t("PLAYING TOGETHER"),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.sp
                        ),
                        color = p.muted
                    )
                }

                MixTrackCard(
                    letter = "B",
                    song = secondSong,
                    positionMs = mixState.positionMs,
                    updatedAtMs = mixState.positionUpdatedAtMs,
                    isPlaying = mixState.isPlaying,
                    durationMs = mixState.durationMs,
                    envelope = secondEnvelope,
                    accent = p.secondary,
                    onSeek = onSeekSecond
                )

                val shape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(p.card)
                        .border(1.dp, p.border, shape)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "A",
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = p.primary
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = t("MIX BALANCE"),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.8.sp
                            ),
                            color = p.muted
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "B",
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = p.secondary
                        )
                    }
                    KingSeekBar(
                        fraction = balanceDrag ?: balance,
                        onScrubChange = { f ->
                            balanceDrag = f
                            if (f != null) onBalanceChange(f)
                        },
                        onSeek = { f ->
                            onBalanceChange(f)
                            balanceDrag = null
                        }
                    )
                    Text(
                        text = t("Drag toward a song to bring it forward. Centre keeps both at equal power."),
                        style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp),
                        color = p.muted
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayPauseButton(
                            playing = mainState.isPlaying,
                            onClick = onToggleBoth,
                            size = 76.dp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (mainState.isPlaying) t("PAUSE BOTH") else t("PLAY BOTH"),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.8.sp
                            ),
                            color = p.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MixTrackCard(
    letter: String,
    song: Song?,
    positionMs: Long,
    updatedAtMs: Long,
    isPlaying: Boolean,
    durationMs: Long,
    envelope: AudioEnvelope?,
    accent: Color,
    onSeek: (Long) -> Unit
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = panelShapeFor(theme, 24.dp)
    val badgeShape = if (isHardTheme(theme)) RoundedCornerShape(8.dp) else CircleShape
    val effectiveDuration = durationMs.takeIf { it > 0L } ?: song?.durationMs ?: 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.card)))
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(badgeShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = p.onAccent
                )
            }
            Spacer(Modifier.width(10.dp))
            SongArtwork(
                song = song,
                modifier = Modifier.size(56.dp),
                corner = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song?.title ?: t("No track"),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song?.artist ?: "",
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        WaveformSeekBar(
            envelope = envelope,
            positionMs = positionMs,
            updatedAtMs = updatedAtMs,
            isPlaying = isPlaying,
            durationMs = effectiveDuration,
            accent = accent,
            onSeek = onSeek,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            val now = if (durationMs > 0L) positionMs.coerceIn(0L, durationMs) else positionMs
            Text(
                text = formatDuration(now),
                style = TextStyle(fontSize = 11.5.sp),
                color = p.muted
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatDuration(effectiveDuration),
                style = TextStyle(fontSize = 11.5.sp),
                color = p.muted
            )
        }
    }
}

@Composable
fun WaveformSeekBar(
    envelope: AudioEnvelope?,
    positionMs: Long,
    updatedAtMs: Long,
    isPlaying: Boolean,
    durationMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val clock = rememberPositionClock(positionMs, updatedAtMs, isPlaying, durationMs)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val totalDuration = durationMs.takeIf { it > 0L } ?: envelope?.durationMs ?: 1L
    val currentDuration by rememberUpdatedState(totalDuration)
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.card.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    currentOnSeek((f * currentDuration.toFloat()).toLong())
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragFraction?.let { f -> currentOnSeek((f * currentDuration.toFloat()).toLong()) }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bars = (w / 5.dp.toPx()).toInt().coerceIn(42, 120)
            val slot = w / bars
            val barW = slot * 0.56f
            val livePos = clock().coerceAtLeast(0L)
            val total = totalDuration.coerceAtLeast(1L).toFloat()
            val shownFraction = dragFraction
                ?: ((livePos.toFloat() / total).coerceIn(0f, 1f))
            val midY = h / 2f
            for (i in 0 until bars) {
                val t = i.toFloat() / bars
                val v = envelope?.let { e ->
                    if (e.rms.isEmpty()) 0.3f else e.valueAt((t * e.durationMs).toLong()).coerceIn(0f, 1f)
                } ?: (0.35f + 0.25f * sin(t * 18f) + 0.12f * sin(t * 43f + 1.3f))
                    .toFloat().coerceIn(0.12f, 0.9f)
                val bh = (h * (0.1f + 0.78f * v)).coerceAtLeast(3.dp.toPx())
                val played = t <= shownFraction
                val color = if (played) {
                    if (dragFraction != null) accent else accent.copy(alpha = 0.95f)
                } else {
                    p.text.copy(alpha = 0.16f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * slot + (slot - barW) / 2f, midY - bh / 2f),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
            // Playhead.
            val x = (w * shownFraction).coerceIn(1.dp.toPx(), (w - 1.dp.toPx()).coerceAtLeast(1.dp.toPx()))
            drawLine(
                color = p.text.copy(alpha = 0.7f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 2.dp.toPx()
            )
            drawCircle(
                color = accent,
                radius = 4.dp.toPx(),
                center = Offset(x, 5.dp.toPx())
            )
        }
    }
}

@Composable
fun MixActiveBar(
    mainTitle: String,
    secondTitle: String,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = panelShapeFor(theme, 20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.card)))
            .border(1.dp, p.primary.copy(alpha = 0.5f), shape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Layers,
            contentDescription = null,
            tint = p.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = t("MIX LIVE"),
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                ),
                color = p.primary
            )
            Text(
                text = "$mainTitle  +  $secondTitle",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        GlowIcon(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) t("Pause mix") else t("Play mix"),
            onClick = onToggle,
            size = 36.dp,
            iconSize = 18.dp,
            tint = p.primary
        )
        Spacer(Modifier.width(4.dp))
        GlowIcon(
            icon = Icons.Rounded.Close,
            contentDescription = t("End mix"),
            onClick = onEnd,
            size = 36.dp,
            iconSize = 18.dp
        )
    }
}
