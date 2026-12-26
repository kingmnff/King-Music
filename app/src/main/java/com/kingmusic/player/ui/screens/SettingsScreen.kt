package com.kingmusic.player.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.AppLanguage
import com.kingmusic.player.data.BackdropStyle
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.data.ThemeGroup
import com.kingmusic.player.data.VisualizerStyle
import com.kingmusic.player.ui.components.GlassPanel
import com.kingmusic.player.ui.components.KingChip
import com.kingmusic.player.ui.components.KingToggle
import com.kingmusic.player.ui.components.SectionTitle
import com.kingmusic.player.ui.i18n.t
import com.kingmusic.player.ui.i18n.tf
import com.kingmusic.player.ui.theme.LocalKingPalette
import com.kingmusic.player.ui.theme.LocalKingTheme
import com.kingmusic.player.ui.theme.accentPreviewColors
import com.kingmusic.player.ui.theme.buttonShapeFor
import com.kingmusic.player.ui.theme.chipShapeFor
import com.kingmusic.player.ui.theme.cornerFor
import com.kingmusic.player.ui.theme.paletteFor

@Composable
fun SettingsScreen(
    theme: KingTheme,
    accent: Int,
    language: AppLanguage,
    backdrop: BackdropStyle,
    hasCustomBackground: Boolean,
    visualizer: VisualizerStyle,
    adaptiveFocus: Boolean,
    dancerMascot: Boolean,
    songCount: Int,
    scanning: Boolean,
    onSelectTheme: (KingTheme) -> Unit,
    onSelectAccent: (Int) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectBackdrop: (BackdropStyle) -> Unit,
    onPickBackground: (Uri) -> Unit,
    onClearBackground: () -> Unit,
    onSelectVisualizer: (VisualizerStyle) -> Unit,
    onSetAdaptiveFocus: (Boolean) -> Unit,
    onSetDancerMascot: (Boolean) -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    var showLanguage by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onPickBackground(uri)
    }
    val launchPicker = {
        picker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val langShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .clip(langShape)
                    .background(p.cardStrong)
                    .border(1.dp, p.border, langShape)
                    .clickable { showLanguage = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = t("Language"),
                    tint = p.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = language.nativeLabel,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    color = p.text
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = t("SETTINGS"),
                    style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                    color = p.text
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = t("Make KING MUSIC feel like yours"),
                    style = TextStyle(fontSize = 12.sp),
                    color = p.muted
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        ThemeGroup.entries.forEach { group ->
            SectionTitle(t(group.label))
            Spacer(Modifier.height(10.dp))
            KingTheme.entries.filter { it.group == group }.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { entry ->
                        ThemeCard(
                            theme = entry,
                            selected = entry == theme,
                            onClick = { onSelectTheme(entry) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle(t("Accent"))
        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            accentPreviewColors(theme).forEachIndexed { index, color ->
                val selected = index == accent
                Box(
                    modifier = Modifier
                        .size(if (selected) 44.dp else 36.dp)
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

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("Backdrop"))
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackdropStyle.entries.forEach { style ->
                KingChip(
                    text = t(style.label),
                    selected = backdrop == style,
                    onClick = {
                        if (style == BackdropStyle.PHOTO && !hasCustomBackground) {
                            launchPicker()
                        } else {
                            onSelectBackdrop(style)
                        }
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KingChip(
                text = if (hasCustomBackground) t("Change photo") else t("Choose photo"),
                selected = false,
                icon = Icons.Rounded.PhotoLibrary,
                onClick = launchPicker
            )
            if (hasCustomBackground) {
                KingChip(
                    text = t("Remove photo"),
                    selected = false,
                    icon = Icons.Rounded.Delete,
                    onClick = onClearBackground
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("Visualizer"))
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualizerStyle.entries.forEach { style ->
                KingChip(
                    text = t(style.label),
                    selected = visualizer == style,
                    icon = when (style) {
                        VisualizerStyle.BARS -> Icons.Rounded.BarChart
                        VisualizerStyle.WAVE -> Icons.Rounded.ShowChart
                        VisualizerStyle.RINGS -> Icons.Rounded.RadioButtonChecked
                        VisualizerStyle.AURORA -> Icons.Rounded.GraphicEq
                    },
                    onClick = { onSelectVisualizer(style) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = t("The visualizer is driven by samples decoded from the song itself — no microphone or recording permission is used."),
            style = TextStyle(fontSize = 11.5.sp, lineHeight = 17.sp),
            color = p.muted
        )

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("Focus mode"))
        Spacer(Modifier.height(10.dp))

        GlassPanel(modifier = Modifier.fillMaxWidth(), corner = cornerFor(LocalKingTheme.current, 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("Dancing mascot"),
                        style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                        color = p.text
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = t("A little dancer bounces over the album art while a song plays. Turn it off for a plain cover."),
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 17.sp),
                        color = p.muted
                    )
                }
                Spacer(Modifier.width(12.dp))
                KingToggle(
                    checked = dancerMascot,
                    onCheckedChange = onSetDancerMascot
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        GlassPanel(modifier = Modifier.fillMaxWidth(), corner = cornerFor(LocalKingTheme.current, 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = t("Auto-dim & bass glow"),
                        style = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                        color = p.text
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = t("After five seconds of playback, the screen gently dims while the bass drives brighter colour. Touching the screen or pausing wakes it up."),
                        style = TextStyle(fontSize = 11.5.sp, lineHeight = 17.sp),
                        color = p.muted
                    )
                }
                Spacer(Modifier.width(12.dp))
                KingToggle(
                    checked = adaptiveFocus,
                    onCheckedChange = onSetAdaptiveFocus
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("Library"))
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (songCount == 1) t("1 track found on this device")
                else tf("%d tracks found on this device", songCount),
                style = TextStyle(fontSize = 13.sp),
                color = p.muted,
                modifier = Modifier.weight(1f)
            )
            KingChip(
                text = if (scanning) t("Scanning…") else t("Rescan"),
                selected = false,
                icon = Icons.Rounded.Refresh,
                onClick = onRescan
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("Privacy & security"))
        Spacer(Modifier.height(10.dp))

        GlassPanel(modifier = Modifier.fillMaxWidth(), corner = cornerFor(LocalKingTheme.current, 20.dp)) {
            Text(
                text = t("KING MUSIC is local-first: no account, no ads and no microphone. Your audio library and the playback notification are requested, and the internet is used only over HTTPS to look up cover art when needed. Edits are stored inside the app, and the audio file itself is touched only when you explicitly choose to write its tags. Backups of app data are disabled."),
                style = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
                color = p.muted
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(t("About"))
        Spacer(Modifier.height(10.dp))

        Text(
            text = "KING MUSIC 1.3",
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = p.text
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = t("A local-first music player built for long evenings and loud bass."),
            style = TextStyle(fontSize = 12.sp),
            color = p.muted
        )
        Spacer(Modifier.height(30.dp))
    }

    if (showLanguage) {
        LanguageDialog(
            current = language,
            onSelect = {
                onSelectLanguage(it)
                showLanguage = false
            },
            onDismiss = { showLanguage = false }
        )
    }
}

@Composable
private fun ThemeCard(
    theme: KingTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalKingPalette.current
    val preview = paletteFor(theme, 0)
    val shape = RoundedCornerShape(cornerFor(theme, 18.dp))
    val buttonShape = buttonShapeFor(theme)
    val chipShape = chipShapeFor(theme)

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) p.primary.copy(alpha = 0.12f) else p.card)
            .border(1.dp, if (selected) p.primary else p.border, shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(cornerFor(theme, 12.dp)))
                .background(
                    Brush.linearGradient(
                        listOf(preview.primary.copy(alpha = 0.75f), preview.secondary.copy(alpha = 0.55f), preview.bgMid)
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(width = 34.dp, height = 18.dp)
                    .clip(chipShape)
                    .background(preview.cardStrong)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(26.dp)
                    .clip(buttonShape)
                    .background(preview.primary)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = preview.onAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = t(theme.label),
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = p.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = t(theme.blurb),
            style = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp),
            color = p.muted,
            maxLines = 2
        )
    }
}
