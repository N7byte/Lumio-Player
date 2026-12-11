package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LumioSettings
import com.example.data.model.LumioThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.lumioDataStore by preferencesDataStore(name = "lumio_settings_prefs")

class LumioPreferences(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val settingsJsonKey = stringPreferencesKey("lumio_settings_json")
    private val lightDefaultAppliedKey = booleanPreferencesKey("light_default_applied_v1")

    val settingsFlow: Flow<LumioSettings> = context.lumioDataStore.data.map { prefs ->
        val raw = prefs[settingsJsonKey]
        val base = if (raw.isNullOrBlank()) {
            LumioSettings(themeMode = LumioThemeMode.FROSTED_LIGHT)
        } else {
            runCatching { json.decodeFromString<LumioSettings>(raw) }
                .getOrDefault(LumioSettings(themeMode = LumioThemeMode.FROSTED_LIGHT))
        }
        if (prefs[lightDefaultAppliedKey] != true) {
            base.copy(themeMode = LumioThemeMode.FROSTED_LIGHT)
        } else {
            base
        }
    }

    suspend fun ensureLightDefaultMigrated() {
        context.lumioDataStore.edit { prefs ->
            if (prefs[lightDefaultAppliedKey] != true) {
                val current = prefs[settingsJsonKey]?.let {
                    runCatching { json.decodeFromString<LumioSettings>(it) }.getOrNull()
                } ?: LumioSettings()
                prefs[settingsJsonKey] = json.encodeToString(
                    current.copy(themeMode = LumioThemeMode.FROSTED_LIGHT)
                )
                prefs[lightDefaultAppliedKey] = true
            }
        }
    }

    suspend fun updateSettings(transform: (LumioSettings) -> LumioSettings) {
        context.lumioDataStore.edit { prefs ->
            val current = prefs[settingsJsonKey]?.let {
                runCatching { json.decodeFromString<LumioSettings>(it) }.getOrNull()
            } ?: LumioSettings(themeMode = LumioThemeMode.FROSTED_LIGHT)
            prefs[settingsJsonKey] = json.encodeToString(transform(current))
            prefs[lightDefaultAppliedKey] = true
        }
    }

    suspend fun exportSettingsJson(current: LumioSettings): String {
        return json.encodeToString(current)
    }

    suspend fun importSettingsJson(rawJson: String): Result<Unit> = runCatching {
        val decoded = json.decodeFromString<LumioSettings>(rawJson)
        context.lumioDataStore.edit { prefs ->
            prefs[settingsJsonKey] = json.encodeToString(decoded)
            prefs[lightDefaultAppliedKey] = true
        }
    }
}
