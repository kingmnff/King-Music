package com.kingmusic.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.SectionTitle
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.accentPreviewColors
import com.kingmusic.player.ui.theme.paletteFor

@Composable
fun SettingsScreen(
    theme: KingTheme,
    accent: Int,
    songCount: Int,
    scanning: Boolean,
    onSelectTheme: (KingTheme) -> Unit,
    onSelectAccent: (Int) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = "APPEARANCE",
            style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
            color = p.text
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Pick the mood of your player",
            style = TextStyle(fontSize = 12.sp),
            color = p.muted
        )

        Spacer(Modifier.height(16.dp))

        SectionTitle("Theme")
        Spacer(Modifier.height(10.dp))

        KingTheme.entries.forEach { entry ->
            ThemeCard(
                theme = entry,
                selected = entry == theme,
                onClick = { onSelectTheme(entry) }
            )
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(12.dp))

        SectionTitle("Accent")
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            accentPreviewColors(theme).forEachIndexed { index, color ->
                val selected = index == accent
                Box(
                    modifier = Modifier
                        .size(if (selected) 46.dp else 38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) p.text else p.border,
                            shape = CircleShape
                        )
                        .clickable { onSelectAccent(index) }
                )
            }
        }

        Spacer(Modifier.height(26.dp))

        SectionTitle("Library")
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (songCount == 1) "1 track found on this device" else "$songCount tracks found on this device",
                style = TextStyle(fontSize = 13.sp),
                color = p.muted,
                modifier = Modifier.weight(1f)
            )
            KingChip(
                text = if (scanning) "Scanning..." else "Rescan",
                selected = false,
                icon = Icons.Rounded.Refresh,
                onClick = onRescan
            )
        }

        Spacer(Modifier.height(26.dp))

        SectionTitle("About")
        Spacer(Modifier.height(10.dp))

        Column {
            Text(
                text = "KING MUSIC 1.0",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = p.text
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "A local-first music player. Your songs never leave the device — the app has no internet permission and asks only for audio access and the playback notification.",
                style = TextStyle(fontSize = 12.5.sp, lineHeight = 19.sp),
                color = p.muted
            )
        }

        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun ThemeCard(
    theme: KingTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = LocalKingPalette.current
    val preview = paletteFor(theme, 0)
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) p.primary.copy(alpha = 0.12f) else p.card)
            .border(1.dp, if (selected) p.primary else p.border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(preview.primary, preview.secondary, preview.bgMid)
                    )
                )
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = theme.label,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = p.text
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = theme.blurb,
                style = TextStyle(fontSize = 12.sp),
                color = p.muted
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = p.primary
            )
        }
    }
}
