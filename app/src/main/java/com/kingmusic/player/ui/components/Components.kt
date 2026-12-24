package com.kingmusic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kingmusic.player.data.AudioEnvelope
import com.kingmusic.player.data.Song
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.buttonShapeFor
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.isHardTheme
import com.kingmusic.player.ui.theme.panelShapeFor
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalKingPalette.current
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.card)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(p.border, p.border.copy(alpha = 0.06f))),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlowIcon(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color = LocalKingPalette.current.text,
    background: Color = LocalKingPalette.current.cardStrong,
    enabled: Boolean = true
) {
    val p = LocalKingPalette.current
    val shape = buttonShapeFor(LocalKingTheme.current)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .border(
                width = 1.dp,
                color = p.border.copy(alpha = if (isHardTheme(LocalKingTheme.current)) 0.7f else 0.35f),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PlayPauseButton(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = buttonShapeFor(theme)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "play-press"
    )

    Box(modifier.size(size * 1.4f), contentAlignment = Alignment.Center) {
        if (playing) {
            val transition = rememberInfiniteTransition(label = "pulse")
            val t by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulse-t"
            )
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    color = p.primary.copy(alpha = (1f - t) * 0.32f),
                    radius = this.size.minDimension / 2f * (0.52f + 0.46f * t),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 22.dp,
                    shape = shape,
                    ambientColor = p.glow,
                    spotColor = p.glow
                )
                .clip(shape)
                .background(
                    if (theme == com.kingmusic.player.data.KingTheme.WOOD) {
                        Brush.verticalGradient(listOf(p.primary, p.secondary))
                    } else {
                        Brush.linearGradient(listOf(p.primary, p.secondary))
                    }
                )
                .border(
                    width = if (isHardTheme(theme)) 1.5.dp else 0.dp,
                    color = if (isHardTheme(theme)) p.glow.copy(alpha = 0.65f) else Color.Transparent,
                    shape = shape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) t("Pause") else t("Play"),
                tint = p.onAccent,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = if (enabled) modifier.basicMarquee() else modifier
    )
}

@Composable
fun SongArtwork(
    song: Song?,
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp
) {
    val p = LocalKingPalette.current
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        p.primary.copy(alpha = 0.55f),
                        p.secondary.copy(alpha = 0.40f),
                        p.bgMid
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val model: Any? = song?.customArtwork?.let { File(it) } ?: song?.artworkUri
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = song?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = p.text.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxSize(0.42f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onMix: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    var menuOpen by remember { mutableStateOf(false) }
    val shape = panelShapeFor(theme, 18.dp)
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "select-check"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    selected || isCurrent -> p.primary.copy(alpha = if (selected) 0.20f else 0.14f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            SongArtwork(
                song = song,
                modifier = Modifier.fillMaxSize(),
                corner = 14.dp
            )
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) p.primary else p.cardStrong.copy(alpha = 0.85f))
                        .border(1.2.dp, if (selected) p.primary else p.text.copy(alpha = 0.75f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = p.onAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            MarqueeText(
                text = song.title,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = if (isCurrent) p.primary else p.text
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = TextStyle(fontSize = 12.5.sp),
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        if (isCurrent && !selectionMode) {
            BeatBars(
                playing = isPlaying,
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
            style = TextStyle(fontSize = 12.sp),
            color = p.muted
        )

        if (!selectionMode) {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = t("More"),
                        tint = p.muted
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    if (onMix != null) {
                        DropdownMenuItem(
                            text = { Text(t("Mix with this song")) },
                            leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onMix()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(t("Edit song")) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(t("Add to playlist")) },
                        leadingIcon = { Icon(Icons.Rounded.AddToQueue, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onAddToPlaylist()
                        }
                    )
                    if (onRemoveFromPlaylist != null) {
                        DropdownMenuItem(
                            text = { Text(t("Remove from playlist")) },
                            leadingIcon = { Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRemoveFromPlaylist()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BeatBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 32
) {
    val transition = rememberInfiniteTransition(label = "bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bars-phase"
    )
    val amplitude by animateFloatAsState(
        targetValue = if (playing) 1f else 0.16f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "bars-amp"
    )

    Canvas(modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val barW = size.width / (barCount * 1.7f)
        val gap = barW * 0.7f
        for (i in 0 until barCount) {
            val a = (sin(phase * 2.0 * PI + i * 0.45) * 0.5 + 0.5).toFloat()
            val b = (cos(phase * 2.0 * PI * 0.65 + i * 0.27) * 0.5 + 0.5).toFloat()
            val v = a * 0.6f + b * 0.4f
            val barH = (size.height * (0.14f + 0.86f * v * amplitude)).coerceAtLeast(2f)
            val x = i * (barW + gap)
            drawRoundRect(
                color = color.copy(alpha = 0.35f + 0.65f * v),
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun KingChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val p = LocalKingPalette.current
    val shape = chipShapeFor(LocalKingTheme.current)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.primary.copy(alpha = 0.22f) else p.card)
            .border(1.dp, if (selected) p.primary else p.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) p.primary else p.muted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = if (selected) p.primary else p.text.copy(alpha = 0.85f)
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val p = LocalKingPalette.current
    Text(
        text = text.uppercase(),
        style = TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp
        ),
        color = p.muted,
        modifier = modifier
    )
}

@Composable
fun NeonDivider(modifier: Modifier = Modifier) {
    val p = LocalKingPalette.current
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, p.primary.copy(alpha = 0.6f), Color.Transparent)
            ),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun KingToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val hard = isHardTheme(theme)
    val shape = if (hard) RoundedCornerShape(9.dp) else RoundedCornerShape(50)
    val thumbShape = if (hard) RoundedCornerShape(6.dp) else CircleShape
    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 24.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "toggle-thumb"
    )
    val background by animateColorAsState(
        targetValue = if (checked) p.primary else p.cardStrong,
        animationSpec = tween(240),
        label = "toggle-bg"
    )

    Box(
        modifier = modifier
            .size(trackWidth, trackHeight)
            .clip(shape)
            .background(background)
            .border(1.dp, if (checked) p.primary.copy(alpha = 0.7f) else p.border, shape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(thumbShape)
                .background(if (checked) p.onAccent else p.text.copy(alpha = 0.9f))
        )
    }
}

/**
 * Seek bar that doubles as a real waveform of the track. When [envelope] is
 * available the bars are painted behind the thumb (played part in the accent,
 * the rest dimmed) and dragging still scrubs smoothly.
 */
@Composable
fun KingSeekBar(
    fraction: Float,
    onScrubChange: (Float?) -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    envelope: AudioEnvelope? = null
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val hard = isHardTheme(theme)
    val currentOnScrub by rememberUpdatedState(onScrubChange)
    val currentOnSeek by rememberUpdatedState(onSeek)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shown = (dragFraction ?: fraction).coerceIn(0f, 1f)
    val height = if (envelope != null) 56.dp else 36.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    currentOnSeek(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        dragFraction = f
                        currentOnScrub(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        val f = (change.position.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        dragFraction = f
                        currentOnScrub(f)
                    },
                    onDragEnd = {
                        dragFraction?.let { currentOnSeek(it) }
                        dragFraction = null
                        currentOnScrub(null)
                    },
                    onDragCancel = {
                        dragFraction = null
                        currentOnScrub(null)
                    }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trackY = if (envelope != null) h - 10.dp.toPx() else h / 2f

            if (envelope != null && envelope.rms.isNotEmpty()) {
                val bars = 68
                val slot = w / bars
                val midY = trackY - 16.dp.toPx()
                val maxBar = 30.dp.toPx()
                for (i in 0 until bars) {
                    val tMs = (i.toFloat() / bars * envelope.durationMs).toLong()
                    val v = envelope.valueAt(tMs).coerceIn(0f, 1f)
                    val bh = 3.dp.toPx() + v * maxBar
                    val played = (i + 0.5f) / bars <= shown
                    drawRoundRect(
                        color = if (played) p.primary.copy(alpha = 0.9f) else p.text.copy(alpha = 0.16f),
                        topLeft = Offset(i * slot + slot * 0.22f, midY - bh / 2f),
                        size = Size(slot * 0.56f, bh),
                        cornerRadius = CornerRadius(slot * 0.28f, slot * 0.28f)
                    )
                }
            }

            val trackH = if (envelope != null) 3.dp.toPx() else 5.dp.toPx()
            drawRoundRect(
                color = p.cardStrong,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(p.primary, p.secondary)),
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(w * shown, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )

            val thumbR = if (hard) 6.dp.toPx() else 8.dp.toPx()
            val tx = (w * shown).coerceIn(thumbR, (w - thumbR).coerceAtLeast(thumbR))
            if (hard) {
                drawRoundRect(
                    color = p.primary,
                    topLeft = Offset(tx - thumbR, trackY - thumbR),
                    size = Size(thumbR * 2, thumbR * 2),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            } else {
                drawCircle(
                    color = p.primary.copy(alpha = 0.25f),
                    radius = thumbR * 1.9f,
                    center = Offset(tx, trackY)
                )
                drawCircle(color = p.primary, radius = thumbR, center = Offset(tx, trackY))
                drawCircle(
                    color = p.onAccent,
                    radius = thumbR * 0.38f,
                    center = Offset(tx, trackY)
                )
            }
        }
    }
}
