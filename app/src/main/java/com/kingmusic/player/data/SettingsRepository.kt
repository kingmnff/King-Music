package com.kingmusic.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class KingTheme(val key: String, val label: String, val blurb: String) {
    GLASS("glass", "Liquid Glass", "Soft translucent glass"),
    NEON("neon", "Neon Pulse", "Deep black, glowing edges"),
    CYBER("cyber", "Cyberpunk", "Grid, glitch, magenta");

    companion object {
        fun fromKey(key: String?): KingTheme = entries.firstOrNull { it.key == key } ?: GLASS
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "king_settings")

class SettingsRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme")
    private val accentKey = intPreferencesKey("accent")

    val theme: Flow<KingTheme> = context.dataStore.data.map { KingTheme.fromKey(it[themeKey]) }
    val accent: Flow<Int> = context.dataStore.data.map { it[accentKey] ?: 0 }

    suspend fun setTheme(theme: KingTheme) {
        context.dataStore.edit { it[themeKey] = theme.key }
    }

    suspend fun setAccent(index: Int) {
        context.dataStore.edit { it[accentKey] = index }
    }
}
