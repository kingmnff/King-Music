package com.kingmusic.player.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kingmusic.player.widget.KingWidgetPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

enum class ThemeGroup(val label: String) {
    CLASSIC("Themes"),
    GAME("Game themes")
}

enum class KingTheme(
    val key: String,
    val label: String,
    val blurb: String,
    val isLight: Boolean = false,
    val group: ThemeGroup = ThemeGroup.CLASSIC
) {
    OBSIDIAN("obsidian", "Obsidian", "Satin black with warm gold light"),
    GLASS("glass", "Liquid Glass", "Soft translucent glass"),
    NEON("neon", "Neon Pulse", "Deep black, glowing edges"),
    CYBER("cyber", "Cyberpunk", "Grid, glitch, magenta"),
    IVORY("ivory", "Ivory", "Pearl white, ink and bronze", isLight = true),
    WOOD("wood", "Walnut", "Traditional wood and brass"),
    MINECRAFT(
        "minecraft", "Minecraft", "Blocks, grass and pixel corners",
        group = ThemeGroup.GAME
    ),
    HACKER(
        "hacker", "Hacker", "Green code rain on black",
        group = ThemeGroup.GAME
    ),
    ANIME(
        "anime", "Anime", "Sakura pink, soft light, petals",
        group = ThemeGroup.GAME
    );

    companion object {
        fun fromKey(key: String?): KingTheme = entries.firstOrNull { it.key == key } ?: OBSIDIAN
    }
}

enum class AppLanguage(val key: String, val label: String, val nativeLabel: String) {
    EN("en", "English", "English"),
    FA("fa", "Persian", "فارسی");

    companion object {
        fun fromKey(key: String?): AppLanguage = entries.firstOrNull { it.key == key } ?: EN
    }
}

enum class BackdropStyle(val key: String, val label: String) {
    AUTO("auto", "Theme"),
    AURORA("aurora", "Aurora"),
    INK("ink", "Deep ink"),
    GRID("grid", "Grid"),
    GALAXY("galaxy", "Galaxy"),
    PHOTO("photo", "Photo");

    companion object {
        fun fromKey(key: String?): BackdropStyle = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class VisualizerStyle(val key: String, val label: String) {
    BARS("bars", "Mirror bars"),
    WAVE("wave", "Ribbon wave"),
    RINGS("rings", "Pulse rings"),
    AURORA("aurora", "Aurora field");

    companion object {
        fun fromKey(key: String?): VisualizerStyle = entries.firstOrNull { it.key == key } ?: BARS
    }
}

data class EqualizerSettings(
    val enabled: Boolean = true,
    val bands: List<Float> = List(10) { 0f },
    val preamp: Float = 0f,
    val bass: Float = 0f,
    val treble: Float = 0f,
    val space: Float = 0f,
    val preset: String = "Flat"
) {
    fun normalized(): EqualizerSettings = copy(
        bands = List(10) { i -> bands.getOrElse(i) { 0f }.coerceIn(-12f, 12f) },
        preamp = preamp.coerceIn(-12f, 0f),
        bass = bass.coerceIn(-12f, 12f),
        treble = treble.coerceIn(-12f, 12f),
        space = space.coerceIn(0f, 1000f)
    )
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "king_settings")

class SettingsRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme")
    private val accentKey = intPreferencesKey("accent")
    private val languageKey = stringPreferencesKey("language")
    private val backdropKey = stringPreferencesKey("backdrop")
    private val backgroundPathKey = stringPreferencesKey("backgroundPath")
    private val visualizerKey = stringPreferencesKey("visualizer")
    private val adaptiveFocusKey = booleanPreferencesKey("adaptiveFocus")
    private val dancerKey = booleanPreferencesKey("dancerMascot")
    private val gestureHintKey = booleanPreferencesKey("gestureHintSeen")
    private val defaultsVersionKey = intPreferencesKey("defaultsVersion")
    private val eqEnabledKey = booleanPreferencesKey("eqEnabled")
    private val eqBandsKey = stringPreferencesKey("eqBands")
    private val eqPreampKey = floatPreferencesKey("eqPreamp")
    private val eqBassKey = floatPreferencesKey("eqBass")
    private val eqTrebleKey = floatPreferencesKey("eqTreble")
    private val eqSpaceKey = floatPreferencesKey("eqSpace")
    private val eqPresetKey = stringPreferencesKey("eqPreset")

    val theme: Flow<KingTheme> = context.dataStore.data.map {
        KingTheme.fromKey(it[themeKey])
    }
    val accent: Flow<Int> = context.dataStore.data.map { (it[accentKey] ?: 0).coerceIn(0, 2) }
    val language: Flow<AppLanguage> = context.dataStore.data.map { AppLanguage.fromKey(it[languageKey]) }
    val backdrop: Flow<BackdropStyle> = context.dataStore.data.map {
        BackdropStyle.fromKey(it[backdropKey])
    }
    val backgroundPath: Flow<String?> = context.dataStore.data.map { it[backgroundPathKey] }
    val visualizer: Flow<VisualizerStyle> = context.dataStore.data.map {
        VisualizerStyle.fromKey(it[visualizerKey])
    }
    val adaptiveFocus: Flow<Boolean> = context.dataStore.data.map { it[adaptiveFocusKey] ?: true }
    val dancerMascot: Flow<Boolean> = context.dataStore.data.map { it[dancerKey] ?: true }
    val gestureHintSeen: Flow<Boolean> = context.dataStore.data.map { it[gestureHintKey] ?: false }

    val equalizer: Flow<EqualizerSettings> = context.dataStore.data.map { prefs ->
        EqualizerSettings(
            enabled = prefs[eqEnabledKey] ?: true,
            bands = parseBands(prefs[eqBandsKey]),
            preamp = prefs[eqPreampKey] ?: 0f,
            bass = prefs[eqBassKey] ?: 0f,
            treble = prefs[eqTrebleKey] ?: 0f,
            space = prefs[eqSpaceKey] ?: 0f,
            preset = prefs[eqPresetKey] ?: "Flat"
        ).normalized()
    }

    /**
     * Moves existing installs onto the new satin black default exactly once, so a
     * deliberate theme choice made afterwards is never overwritten again.
     */
    suspend fun applyDefaultsIfNeeded() {
        val current = context.dataStore.data.first()
        if ((current[defaultsVersionKey] ?: 0) >= 2) return
        context.dataStore.edit { prefs ->
            if ((prefs[defaultsVersionKey] ?: 0) < 2) {
                prefs[themeKey] = KingTheme.OBSIDIAN.key
                prefs[defaultsVersionKey] = 2
            }
        }
        KingWidgetPrefs.updateTheme(context, KingTheme.OBSIDIAN)
        KingWidgetPrefs.updateAccent(context, (current[accentKey] ?: 0).coerceIn(0, 2))
    }

    suspend fun setTheme(theme: KingTheme) {
        context.dataStore.edit { it[themeKey] = theme.key }
        KingWidgetPrefs.updateTheme(context, theme)
    }

    suspend fun setAccent(index: Int) {
        val value = index.coerceIn(0, 2)
        context.dataStore.edit { it[accentKey] = value }
        KingWidgetPrefs.updateAccent(context, value)
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[languageKey] = language.key }
    }

    suspend fun setBackdrop(style: BackdropStyle) {
        context.dataStore.edit { it[backdropKey] = style.key }
    }

    suspend fun setVisualizer(style: VisualizerStyle) {
        context.dataStore.edit { it[visualizerKey] = style.key }
    }

    suspend fun setAdaptiveFocus(enabled: Boolean) {
        context.dataStore.edit { it[adaptiveFocusKey] = enabled }
    }

    suspend fun setDancerMascot(enabled: Boolean) {
        context.dataStore.edit { it[dancerKey] = enabled }
    }

    suspend fun consumeGestureHint(): Boolean {
        var show = false
        context.dataStore.edit { prefs ->
            val seen = prefs[gestureHintKey] ?: false
            show = !seen
            if (!seen) prefs[gestureHintKey] = true
        }
        return show
    }

    suspend fun saveBackgroundImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "backgrounds").also { it.mkdirs() }
            val target = File(dir, "custom_background.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    var total = 0L
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BACKGROUND_BYTES) return@runCatching null
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@runCatching null
            context.dataStore.edit {
                it[backgroundPathKey] = target.absolutePath
                it[backdropKey] = BackdropStyle.PHOTO.key
            }
            target.absolutePath
        }.getOrNull()
    }

    suspend fun clearBackgroundImage() {
        withContext(Dispatchers.IO) {
            runCatching { File(context.filesDir, "backgrounds/custom_background.img").delete() }
        }
        context.dataStore.edit {
            it.remove(backgroundPathKey)
            it[backdropKey] = BackdropStyle.AUTO.key
        }
    }

    suspend fun setEqualizer(eq: EqualizerSettings) {
        val clean = eq.normalized()
        context.dataStore.edit { prefs ->
            prefs[eqEnabledKey] = clean.enabled
            prefs[eqBandsKey] = clean.bands.joinToString(",")
            prefs[eqPreampKey] = clean.preamp
            prefs[eqBassKey] = clean.bass
            prefs[eqTrebleKey] = clean.treble
            prefs[eqSpaceKey] = clean.space
            prefs[eqPresetKey] = clean.preset
        }
    }

    private fun parseBands(raw: String?): List<Float> {
        if (raw.isNullOrBlank()) return List(10) { 0f }
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
        return List(10) { i -> parsed.getOrElse(i) { 0f } }.map { it.coerceIn(-12f, 12f) }
    }

    private companion object {
        const val MAX_BACKGROUND_BYTES = 16L * 1024L * 1024L
    }
}
