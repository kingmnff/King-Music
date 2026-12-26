package com.kingmusic.player.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.kingmusic.player.data.AppLanguage
import com.kingmusic.player.data.KingTheme
import com.kingmusic.player.ui.i18n.LocalAppLanguage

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
    val glow: Color,
    val onAccent: Color
)

private fun obsidian(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF050507), bgMid = Color(0xFF0C0D12), bgBottom = Color(0xFF020203),
        card = Color(0x12FFFFFF), cardStrong = Color(0x20FFFFFF), border = Color(0x33E8C27A),
        primary = Color(0xFFE8C27A), secondary = Color(0xFF8FB6E8), tertiary = Color(0xFFB8A1FF),
        text = Color(0xFFF6F2E9), muted = Color(0xFFA8A295), glow = Color(0xFFE8C27A),
        onAccent = Color(0xFF0B0906)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF030609), bgMid = Color(0xFF0A1218), bgBottom = Color(0xFF010304),
        card = Color(0x12FFFFFF), cardStrong = Color(0x20FFFFFF), border = Color(0x339EDCFF),
        primary = Color(0xFF9EDCFF), secondary = Color(0xFFB8A1FF), tertiary = Color(0xFF7FE8C3),
        text = Color(0xFFF2F8FF), muted = Color(0xFF93A5B5), glow = Color(0xFF9EDCFF),
        onAccent = Color(0xFF041018)
    )
    else -> KingPalette(
        bgTop = Color(0xFF080406), bgMid = Color(0xFF140A10), bgBottom = Color(0xFF030102),
        card = Color(0x12FFFFFF), cardStrong = Color(0x20FFFFFF), border = Color(0x33FF8FA8),
        primary = Color(0xFFFF8FA8), secondary = Color(0xFFD8B4FE), tertiary = Color(0xFFFFD6A0),
        text = Color(0xFFFFF4F6), muted = Color(0xFFB79AA3), glow = Color(0xFFFF8FA8),
        onAccent = Color(0xFF1A0710)
    )
}

private fun glass(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF08111F), bgMid = Color(0xFF10263C), bgBottom = Color(0xFF060A12),
        card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
        primary = Color(0xFF6FE9FF), secondary = Color(0xFF9B7BFF), tertiary = Color(0xFF46F0C0),
        text = Color(0xFFF2F7FF), muted = Color(0xFFA8BBD4), glow = Color(0xFF6FE9FF),
        onAccent = Color(0xFF06111A)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF0B0E1F), bgMid = Color(0xFF1B1433), bgBottom = Color(0xFF08080F),
        card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
        primary = Color(0xFFFF86B8), secondary = Color(0xFF86A8FF), tertiary = Color(0xFFFFD98A),
        text = Color(0xFFF7F4FF), muted = Color(0xFFB4B0CC), glow = Color(0xFFFF86B8),
        onAccent = Color(0xFF160A12)
    )
    else -> KingPalette(
        bgTop = Color(0xFF06131A), bgMid = Color(0xFF0D2B33), bgBottom = Color(0xFF040C11),
        card = Color(0x1FFFFFFF), cardStrong = Color(0x33FFFFFF), border = Color(0x40FFFFFF),
        primary = Color(0xFF4FF0B4), secondary = Color(0xFF5CC8FF), tertiary = Color(0xFFC3B4FF),
        text = Color(0xFFF1FFFB), muted = Color(0xFF9DC0BB), glow = Color(0xFF4FF0B4),
        onAccent = Color(0xFF04130F)
    )
}

private fun neon(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF03030A), bgMid = Color(0xFF0B0620), bgBottom = Color(0xFF050110),
        card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x33C05CFF),
        primary = Color(0xFFC05CFF), secondary = Color(0xFF31F0FF), tertiary = Color(0xFFFF54B0),
        text = Color(0xFFF6F2FF), muted = Color(0xFF9C94B8), glow = Color(0xFFC05CFF),
        onAccent = Color(0xFF08030F)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF02080A), bgMid = Color(0xFF04171A), bgBottom = Color(0xFF010506),
        card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x333CFFC8),
        primary = Color(0xFF3CFFC8), secondary = Color(0xFFB07CFF), tertiary = Color(0xFFFFE866),
        text = Color(0xFFF0FFFA), muted = Color(0xFF93B8B0), glow = Color(0xFF3CFFC8),
        onAccent = Color(0xFF03130F)
    )
    else -> KingPalette(
        bgTop = Color(0xFF07030A), bgMid = Color(0xFF150A1C), bgBottom = Color(0xFF050208),
        card = Color(0x14FFFFFF), cardStrong = Color(0x22FFFFFF), border = Color(0x33FF5AA8),
        primary = Color(0xFFFF5AA8), secondary = Color(0xFF4FC3FF), tertiary = Color(0xFFB4FF7A),
        text = Color(0xFFFFF4F9), muted = Color(0xFFB29FB4), glow = Color(0xFFFF5AA8),
        onAccent = Color(0xFF160610)
    )
}

private fun cyber(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF0A0612), bgMid = Color(0xFF1A0A22), bgBottom = Color(0xFF06040C),
        card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4DFF2BD9),
        primary = Color(0xFFFF2BD9), secondary = Color(0xFF00E5FF), tertiary = Color(0xFFFFE600),
        text = Color(0xFFFFF2FB), muted = Color(0xFFB39AB5), glow = Color(0xFFFF2BD9),
        onAccent = Color(0xFF07040A)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF031014), bgMid = Color(0xFF06202A), bgBottom = Color(0xFF01070A),
        card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4D00E5FF),
        primary = Color(0xFF00E5FF), secondary = Color(0xFFB6FF00), tertiary = Color(0xFFFF2BD9),
        text = Color(0xFFF0FEFF), muted = Color(0xFF94B2B9), glow = Color(0xFF00E5FF),
        onAccent = Color(0xFF021114)
    )
    else -> KingPalette(
        bgTop = Color(0xFF0C0608), bgMid = Color(0xFF200E10), bgBottom = Color(0xFF070304),
        card = Color(0x18FFFFFF), cardStrong = Color(0x26FFFFFF), border = Color(0x4DFF8A00),
        primary = Color(0xFFFF8A00), secondary = Color(0xFF9A6BFF), tertiary = Color(0xFF00E5FF),
        text = Color(0xFFFFF6EE), muted = Color(0xFFBDA49A), glow = Color(0xFFFF8A00),
        onAccent = Color(0xFF1A0C00)
    )
}

private fun ivory(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFFF7F3EA), bgMid = Color(0xFFFFFDF8), bgBottom = Color(0xFFEAE2D4),
        card = Color(0xB3FFFFFF), cardStrong = Color(0xE6FFFFFF), border = Color(0x33241A0E),
        primary = Color(0xFFA86527), secondary = Color(0xFF2E5E75), tertiary = Color(0xFF7A4E6A),
        text = Color(0xFF171411), muted = Color(0xFF6E655B), glow = Color(0xFFC98A45),
        onAccent = Color(0xFFFFFFFF)
    )
    1 -> KingPalette(
        bgTop = Color(0xFFF3F6F7), bgMid = Color(0xFFFFFFFF), bgBottom = Color(0xFFE3EBEE),
        card = Color(0xB3FFFFFF), cardStrong = Color(0xE6FFFFFF), border = Color(0x3332434A),
        primary = Color(0xFF1F6B78), secondary = Color(0xFF9A5B2E), tertiary = Color(0xFF6A5A9A),
        text = Color(0xFF111619), muted = Color(0xFF5E6B70), glow = Color(0xFF4A99A8),
        onAccent = Color(0xFFFFFFFF)
    )
    else -> KingPalette(
        bgTop = Color(0xFFFAF4F5), bgMid = Color(0xFFFFFFFF), bgBottom = Color(0xFFEFE1E4),
        card = Color(0xB3FFFFFF), cardStrong = Color(0xE6FFFFFF), border = Color(0x333D2228),
        primary = Color(0xFF9C3B57), secondary = Color(0xFF3C5CA8), tertiary = Color(0xFF8A6B2E),
        text = Color(0xFF1A1114), muted = Color(0xFF736066), glow = Color(0xFFC86B85),
        onAccent = Color(0xFFFFFFFF)
    )
}

private fun wood(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF1F120B), bgMid = Color(0xFF2E1C11), bgBottom = Color(0xFF130A06),
        card = Color(0x24FFD7A3), cardStrong = Color(0x38FFD7A3), border = Color(0x66C99354),
        primary = Color(0xFFD9A05B), secondary = Color(0xFFA56A3B), tertiary = Color(0xFF86A86C),
        text = Color(0xFFF6E8D2), muted = Color(0xFFC2A98B), glow = Color(0xFFE3A861),
        onAccent = Color(0xFF1B0F08)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF1C130C), bgMid = Color(0xFF2C2115), bgBottom = Color(0xFF100B07),
        card = Color(0x22FFE0A8), cardStrong = Color(0x36FFE0A8), border = Color(0x66D8B168),
        primary = Color(0xFFD8B168), secondary = Color(0xFF8F7A52), tertiary = Color(0xFFB0745C),
        text = Color(0xFFF6ECDA), muted = Color(0xFFC4B08D), glow = Color(0xFFD8B168),
        onAccent = Color(0xFF1A1208)
    )
    else -> KingPalette(
        bgTop = Color(0xFF1E120E), bgMid = Color(0xFF2D1C15), bgBottom = Color(0xFF120A07),
        card = Color(0x22FFD0B3), cardStrong = Color(0x36FFD0B3), border = Color(0x66C97E5A),
        primary = Color(0xFFC97E5A), secondary = Color(0xFFB08B57), tertiary = Color(0xFF7F9E7A),
        text = Color(0xFFF8E9DD), muted = Color(0xFFC5A896), glow = Color(0xFFD48A64),
        onAccent = Color(0xFF1F0E08)
    )
}

/** Minecraft: grass green, dirt brown, sky blue, pixel-stiff shapes. */
private fun minecraft(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF0B1A0E), bgMid = Color(0xFF16341C), bgBottom = Color(0xFF071009),
        card = Color(0x2E5FBF6A), cardStrong = Color(0x446FCE74), border = Color(0x664C8F3F),
        primary = Color(0xFF7FD65A), secondary = Color(0xFF8B5A2B), tertiary = Color(0xFF5AA9E6),
        text = Color(0xFFEFFBEA), muted = Color(0xFFA9C9A2), glow = Color(0xFF7FD65A),
        onAccent = Color(0xFF0C2009)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF0A1420), bgMid = Color(0xFF14304A), bgBottom = Color(0xFF060D14),
        card = Color(0x2E5AA9E6), cardStrong = Color(0x446BBBF0), border = Color(0x663F7FBE),
        primary = Color(0xFF5AA9E6), secondary = Color(0xFF7FD65A), tertiary = Color(0xFFE8C874),
        text = Color(0xFFEAF6FF), muted = Color(0xFFA0C0D8), glow = Color(0xFF5AA9E6),
        onAccent = Color(0xFF08161F)
    )
    else -> KingPalette(
        bgTop = Color(0xFF180E08), bgMid = Color(0xFF32200F), bgBottom = Color(0xFF0E0704),
        card = Color(0x2EA9713B), cardStrong = Color(0x44C08145), border = Color(0x668B5A2B),
        primary = Color(0xFFC08145), secondary = Color(0xFF7FD65A), tertiary = Color(0xFF8B5A2B),
        text = Color(0xFFFBEFE2), muted = Color(0xFFC9AE8C), glow = Color(0xFFC08145),
        onAccent = Color(0xFF1C1006)
    )
}

/** Hacker: phosphor green on black with scanning code lines. */
private fun hacker(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF000000), bgMid = Color(0xFF021204), bgBottom = Color(0xFF000000),
        card = Color(0x1622FF44), cardStrong = Color(0x2622FF55), border = Color(0x5533FF66),
        primary = Color(0xFF39FF6E), secondary = Color(0xFF14CC45), tertiary = Color(0xFFB4FFCB),
        text = Color(0xFFD2FFDC), muted = Color(0xFF6FA97B), glow = Color(0xFF39FF6E),
        onAccent = Color(0xFF001405)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF000000), bgMid = Color(0xFF041212), bgBottom = Color(0xFF000000),
        card = Color(0x1622DDCC), cardStrong = Color(0x2622EEDD), border = Color(0x5533EECC),
        primary = Color(0xFF2CF6D5), secondary = Color(0xFF12B99F), tertiary = Color(0xFFB0FFF2),
        text = Color(0xFFD6FFF8), muted = Color(0xFF6FA79D), glow = Color(0xFF2CF6D5),
        onAccent = Color(0xFF00150F)
    )
    else -> KingPalette(
        bgTop = Color(0xFF000000), bgMid = Color(0xFF101402), bgBottom = Color(0xFF000000),
        card = Color(0x16CCFF22), cardStrong = Color(0x26DDFF33), border = Color(0x55BBEE33),
        primary = Color(0xFFC6FF4A), secondary = Color(0xFF8FCC1E), tertiary = Color(0xFFEEFFB0),
        text = Color(0xFFEFFFD2), muted = Color(0xFF9AA76F), glow = Color(0xFFC6FF4A),
        onAccent = Color(0xFF141F00)
    )
}

/** Anime: soft sakura pinks and lavender light. */
private fun anime(a: Int): KingPalette = when (a) {
    0 -> KingPalette(
        bgTop = Color(0xFF1C0F1A), bgMid = Color(0xFF3A1F36), bgBottom = Color(0xFF120810),
        card = Color(0x29FFB7D5), cardStrong = Color(0x3DFFC9DF), border = Color(0x59FF9CC7),
        primary = Color(0xFFFF9CC7), secondary = Color(0xFFC9A6FF), tertiary = Color(0xFFFFD3E8),
        text = Color(0xFFFFF3F8), muted = Color(0xFFD8AEC4), glow = Color(0xFFFF9CC7),
        onAccent = Color(0xFF2A0E1E)
    )
    1 -> KingPalette(
        bgTop = Color(0xFF0F1220), bgMid = Color(0xFF232A4A), bgBottom = Color(0xFF090B16),
        card = Color(0x29A6C8FF), cardStrong = Color(0x3DBBD8FF), border = Color(0x599CC8FF),
        primary = Color(0xFF9CC8FF), secondary = Color(0xFFFFA6C9), tertiary = Color(0xFFB7A6FF),
        text = Color(0xFFF2F6FF), muted = Color(0xFFAEB4D8), glow = Color(0xFF9CC8FF),
        onAccent = Color(0xFF0E1B2A)
    )
    else -> KingPalette(
        bgTop = Color(0xFF161408), bgMid = Color(0xFF33301A), bgBottom = Color(0xFF0F0E04),
        card = Color(0x29FFE49C), cardStrong = Color(0x3DFFEBAF), border = Color(0x59FFD98A),
        primary = Color(0xFFFFD98A), secondary = Color(0xFFFF9CC7), tertiary = Color(0xFFC3E88D),
        text = Color(0xFFFFF8EC), muted = Color(0xFFD8C9A6), glow = Color(0xFFFFD98A),
        onAccent = Color(0xFF2A1F08)
    )
}

fun paletteFor(theme: KingTheme, accent: Int): KingPalette {
    val a = accent.coerceIn(0, 2)
    return when (theme) {
        KingTheme.OBSIDIAN -> obsidian(a)
        KingTheme.GLASS -> glass(a)
        KingTheme.NEON -> neon(a)
        KingTheme.CYBER -> cyber(a)
        KingTheme.IVORY -> ivory(a)
        KingTheme.WOOD -> wood(a)
        KingTheme.MINECRAFT -> minecraft(a)
        KingTheme.HACKER -> hacker(a)
        KingTheme.ANIME -> anime(a)
    }
}

val LocalKingPalette = staticCompositionLocalOf { paletteFor(KingTheme.OBSIDIAN, 0) }
val LocalKingFont = staticCompositionLocalOf { FontFamily.SansSerif }
val LocalKingTheme = staticCompositionLocalOf { KingTheme.OBSIDIAN }

fun accentPreviewColors(theme: KingTheme): List<Color> = (0..2).map { paletteFor(theme, it).primary }

/** Rounded and soft for glass, neon, obsidian, ivory and anime; crisp for cyber, wood and minecraft. */
fun cornerFor(theme: KingTheme, base: Dp): Dp = when (theme) {
    KingTheme.GLASS -> base * 1.6f
    KingTheme.NEON -> base
    KingTheme.CYBER -> base * 0.45f
    KingTheme.OBSIDIAN -> base * 1.1f
    KingTheme.IVORY -> base * 1.5f
    KingTheme.WOOD -> base * 0.35f
    KingTheme.MINECRAFT -> base * 0.06f
    KingTheme.HACKER -> base * 0.28f
    KingTheme.ANIME -> base * 1.75f
}

fun isHardTheme(theme: KingTheme): Boolean =
    theme == KingTheme.WOOD || theme == KingTheme.CYBER ||
        theme == KingTheme.MINECRAFT || theme == KingTheme.HACKER

fun isBlockTheme(theme: KingTheme): Boolean = theme == KingTheme.MINECRAFT

fun buttonShapeFor(theme: KingTheme): Shape = when (theme) {
    KingTheme.CYBER -> RoundedCornerShape(12.dp)
    KingTheme.WOOD -> RoundedCornerShape(9.dp)
    KingTheme.MINECRAFT -> RoundedCornerShape(2.dp)
    KingTheme.HACKER -> RoundedCornerShape(5.dp)
    else -> CircleShape
}

fun chipShapeFor(theme: KingTheme): Shape = when (theme) {
    KingTheme.CYBER -> RoundedCornerShape(9.dp)
    KingTheme.WOOD -> RoundedCornerShape(7.dp)
    KingTheme.MINECRAFT -> RoundedCornerShape(1.dp)
    KingTheme.HACKER -> RoundedCornerShape(4.dp)
    else -> RoundedCornerShape(50)
}

fun panelShapeFor(theme: KingTheme, base: Dp = 20.dp): Shape =
    RoundedCornerShape(cornerFor(theme, base))

@Composable
private fun animatedPalette(target: KingPalette): KingPalette {
    val spec = tween<Color>(durationMillis = 520, easing = FastOutSlowInEasing)
    return KingPalette(
        bgTop = animateColorAsState(target.bgTop, spec, label = "bgTop").value,
        bgMid = animateColorAsState(target.bgMid, spec, label = "bgMid").value,
        bgBottom = animateColorAsState(target.bgBottom, spec, label = "bgBottom").value,
        card = animateColorAsState(target.card, spec, label = "card").value,
        cardStrong = animateColorAsState(target.cardStrong, spec, label = "cardStrong").value,
        border = animateColorAsState(target.border, spec, label = "border").value,
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        tertiary = animateColorAsState(target.tertiary, spec, label = "tertiary").value,
        text = animateColorAsState(target.text, spec, label = "text").value,
        muted = animateColorAsState(target.muted, spec, label = "muted").value,
        glow = animateColorAsState(target.glow, spec, label = "glow").value,
        onAccent = animateColorAsState(target.onAccent, spec, label = "onAccent").value
    )
}

@Composable
fun KingThemeHost(
    theme: KingTheme,
    accent: Int,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val p = animatedPalette(paletteFor(theme, accent))
    val scheme = if (theme.isLight) {
        lightColorScheme(
            primary = p.primary,
            onPrimary = p.onAccent,
            secondary = p.secondary,
            onSecondary = p.onAccent,
            tertiary = p.tertiary,
            background = p.bgTop,
            onBackground = p.text,
            surface = p.bgMid,
            onSurface = p.text,
            surfaceVariant = p.bgMid,
            onSurfaceVariant = p.muted,
            outline = p.border
        )
    } else {
        darkColorScheme(
            primary = p.primary,
            onPrimary = p.onAccent,
            secondary = p.secondary,
            onSecondary = p.onAccent,
            tertiary = p.tertiary,
            background = p.bgTop,
            onBackground = p.text,
            surface = p.bgMid,
            onSurface = p.text,
            surfaceVariant = p.bgMid,
            onSurfaceVariant = p.muted,
            outline = p.border
        )
    }

    val family = when (theme) {
        KingTheme.CYBER, KingTheme.HACKER -> FontFamily.Monospace
        KingTheme.MINECRAFT -> FontFamily.Monospace
        KingTheme.WOOD, KingTheme.ANIME -> FontFamily.Serif
        else -> FontFamily.SansSerif
    }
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

    val view = LocalView.current
    SideEffect {
        val activity = view.context.findActivity() ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = theme.isLight
        controller.isAppearanceLightNavigationBars = theme.isLight
    }

    CompositionLocalProvider(
        LocalKingPalette provides p,
        LocalKingFont provides family,
        LocalKingTheme provides theme,
        LocalAppLanguage provides language,
        LocalLayoutDirection provides if (language == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
