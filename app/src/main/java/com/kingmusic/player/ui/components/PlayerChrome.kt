package com.kingmusic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.Song
import com.kingmusic.player.playback.PlayerUiState
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.panelShapeFor

enum class KingTab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    PLAYLISTS("Playlists", Icons.Rounded.PlaylistPlay),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun MiniPlayer(
    song: Song?,
    state: PlayerUiState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    if (song == null) return

    val shape = panelShapeFor(theme, 24.dp)
    val fraction = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.card)))
            .border(1.dp, p.border, shape)
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SongArtwork(
                song = song,
                modifier = Modifier.size(44.dp),
                corner = 13.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                MarqueeText(
                    text = song.title,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = p.text
                )
                Text(
                    text = song.artist,
                    style = TextStyle(fontSize = 11.5.sp),
                    color = p.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (state.isPlaying) {
                BeatBars(
                    playing = true,
                    color = p.primary,
                    barCount = 4,
                    modifier = Modifier
                        .width(16.dp)
                        .height(14.dp)
                )
                Spacer(Modifier.width(6.dp))
            }

            GlowIcon(
                icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Play",
                onClick = onToggle,
                size = 42.dp,
                iconSize = 22.dp,
                tint = p.primary
            )
            Spacer(Modifier.width(4.dp))
            GlowIcon(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                onClick = onNext,
                size = 42.dp,
                iconSize = 22.dp
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        ) {
            drawRect(color = p.cardStrong)
            drawRect(
                color = p.primary,
                topLeft = Offset(0f, 0f),
                size = Size(size.width * fraction, size.height)
            )
        }
    }
}

@Composable
fun KingBottomBar(
    selected: KingTab,
    onSelect: (KingTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val theme = LocalKingTheme.current
    val shape = panelShapeFor(theme, 26.dp)
    val tabShape = chipShapeFor(theme)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.cardStrong, p.card)))
            .border(1.dp, p.border, shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KingTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) p.primary.copy(alpha = 0.16f) else Color.Transparent,
                label = "tab-bg"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(tabShape)
                    .background(background)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (isSelected) p.primary else p.muted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                    color = if (isSelected) p.primary else p.muted
                )
            }
        }
    }
}
