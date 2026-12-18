package com.solarcleaner.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.solarcleaner.app.domain.AppSettings
import com.solarcleaner.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val HOST = stringPreferencesKey("host")
        val AUTO = booleanPreferencesKey("auto_monitor")
        val INTERVAL = longPreferencesKey("refresh_interval_ms")
        val THEME = stringPreferencesKey("theme")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val defaults = AppSettings()
            AppSettings(
                host = p[Keys.HOST] ?: defaults.host,
                autoMonitor = p[Keys.AUTO] ?: defaults.autoMonitor,
                refreshIntervalMs = p[Keys.INTERVAL] ?: defaults.refreshIntervalMs,
                themeMode = p[Keys.THEME]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: defaults.themeMode,
            )
        }

    suspend fun setHost(host: String) = context.dataStore.edit { it[Keys.HOST] = host }
    suspend fun setAutoMonitor(on: Boolean) = context.dataStore.edit { it[Keys.AUTO] = on }
    suspend fun setRefreshInterval(ms: Long) = context.dataStore.edit { it[Keys.INTERVAL] = ms }
    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
}
