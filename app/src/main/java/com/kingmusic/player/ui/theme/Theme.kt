package com.kingmusic.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kingmusic.player.data.KingTheme

data class KingPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val card: Color,
    val cardStrong: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val text: Color,
    val muted: Color,
    val glow: Color
)

fun paletteFor(theme: KingTheme, accent: Int): KingPalette {
    val a = accent.coerceIn(0, 2)
    return when (theme) {
        KingTheme.GLASS -> when (a) {
            0 -> KingPalette(
                bgTop = Color(0xFF08111F), bgMid = Color(0xFF10263C), bgBottom = Color(0xFF060A12),
                card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
                primary = Color(0xFF6FE9FF), secondary = Color(0xFF9B7BFF), tertiary = Color(0xFF46F0C0),
                text = Color(0xFFF2F7FF), muted = Color(0xFFA8BBD4), glow = Color(0xFF6FE9FF)
            )
            1 -> KingPalette(
                bgTop = Color(0xFF0B0E1F), bgMid = Color(0xFF1B1433), bgBottom = Color(0xFF08080F),
                card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
                primary = Color(0xFFFF86B8), secondary = Color(0xFF86A8FF), tertiary = Color(0xFFFFD98A),
                text = Color(0xFFF7F4FF), muted = Color(0xFFB4B0CC), glow = Color(0xFFFF86B8)
            )
            else -> KingPalette(
                bgTop = Color(0xFF06131A), bgMid = Color(0xFF0D2B33), bgBottom = Color(0xFF040C11),
                card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
                primary = Color(0xFF4FF0B4), secondary = Color(0xFF5CC8FF), tertiary = Color(0xFFC3B4FF),
                text = Color(0xFFF1FFFB), muted = Color(0xFF9DC0BB), glow = Color(0xFF4FF0B4)
            )
        }

        KingTheme.NEON -> when (a) {
            0 -> KingPalette(
                bgTop = Color(0xFF03030A), bgMid = Color(0xFF0B0620), bgBottom = Color(0xFF050110),
                card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x33C05CFF),
                primary = Color(0xFFC05CFF), secondary = Color(0xFF31F0FF), tertiary = Color(0xFFFF54B0),
                text = Color(0xFFF6F2FF), muted = Color(0xFF9C94B8), glow = Color(0xFFC05CFF)
            )
            1 -> KingPalette(
                bgTop = Color(0xFF02080A), bgMid = Color(0xFF04171A), bgBottom = Color(0xFF010506),
                card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x333CFFC8),
                primary = Color(0xFF3CFFC8), secondary = Color(0xFFB07CFF), tertiary = Color(0xFFFFE866),
                text = Color(0xFFF0FFFA), muted = Color(0xFF93B8B0), glow = Color(0xFF3CFFC8)
            )
            else -> KingPalette(
                bgTop = Color(0xFF07030A), bgMid = Color(0xFF150A1C), bgBottom = Color(0xFF050208),
                card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x33FF5AA8),
                primary = Color(0xFFFF5AA8), secondary = Color(0xFF4FC3FF), tertiary = Color(0xFFB4FF7A),
                text = Color(0xFFFFF4F9), muted = Color(0xFFB29FB4), glow = Color(0xFFFF5AA8)
            )
        }

        KingTheme.CYBER -> when (a) {
            0 -> KingPalette(
                bgTop = Color(0xFF0A0612), bgMid = Color(0xFF1A0A22), bgBottom = Color(0xFF06040C),
                card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4DFF2BD9),
                primary = Color(0xFFFF2BD9), secondary = Color(0xFF00E5FF), tertiary = Color(0xFFFFE600),
                text = Color(0xFFFFF2FB), muted = Color(0xFFB39AB5), glow = Color(0xFFFF2BD9)
            )
            1 -> KingPalette(
                bgTop = Color(0xFF031014), bgMid = Color(0xFF06202A), bgBottom = Color(0xFF01070A),
                card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4D00E5FF),
                primary = Color(0xFF00E5FF), secondary = Color(0xFFB6FF00), tertiary = Color(0xFFFF2BD9),
                text = Color(0xFFF0FEFF), muted = Color(0xFF94B2B9), glow = Color(0xFF00E5FF)
            )
            else -> KingPalette(
                bgTop = Color(0xFF0C0608), bgMid = Color(0xFF200E10), bgBottom = Color(0xFF070304),
                card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4DFF8A00),
                primary = Color(0xFFFF8A00), secondary = Color(0xFF9A6BFF), tertiary = Color(0xFF00E5FF),
                text = Color(0xFFFFF6EE), muted = Color(0xFFBDA49A), glow = Color(0xFFFF8A00)
            )
        }
    }
}

val LocalKingPalette = staticCompositionLocalOf { paletteFor(KingTheme.GLASS, 0) }
val LocalKingFont = staticCompositionLocalOf { FontFamily.SansSerif }

fun accentPreviewColors(theme: KingTheme): List<Color> = (0..2).map { paletteFor(theme, it).primary }

@Composable
fun KingThemeHost(
    theme: KingTheme,
    accent: Int,
    content: @Composable () -> Unit
) {
    val p = paletteFor(theme, accent)
    val scheme = darkColorScheme(
        primary = p.primary,
        onPrimary = Color(0xFF05060A),
        secondary = p.secondary,
        onSecondary = Color(0xFF05060A),
        tertiary = p.tertiary,
        background = p.bgTop,
        onBackground = p.text,
        surface = p.bgMid,
        onSurface = p.text,
        surfaceVariant = p.bgMid,
        onSurfaceVariant = p.muted,
        outline = p.border
    )

    val family = if (theme == KingTheme.CYBER) FontFamily.Monospace else FontFamily.SansSerif
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontFamily = family, letterSpacing = 0.6.sp),
        labelSmall = base.labelSmall.copy(fontFamily = family, letterSpacing = 0.8.sp)
    )

    CompositionLocalProvider(
        LocalKingPalette provides p,
        LocalKingFont provides family
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}

/** Extra style hints that follow the chosen theme. */
fun cornerFor(theme: KingTheme, base: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    when (theme) {
        KingTheme.GLASS -> base * 1.6f
        KingTheme.NEON -> base
        KingTheme.CYBER -> base * 0.45f
    }
