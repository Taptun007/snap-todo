package com.example.todofromimage.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class Settings(
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val themeId: String = "midnight"
) {
    companion object {
        const val DEFAULT_MODEL = "google/gemini-2.0-flash-exp:free"
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val apiKey = stringPreferencesKey("api_key")
        val model = stringPreferencesKey("model")
        val theme = stringPreferencesKey("theme")
    }

    val flow: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            apiKey = p[Keys.apiKey] ?: "",
            model = p[Keys.model] ?: Settings.DEFAULT_MODEL,
            themeId = p[Keys.theme] ?: "midnight"
        )
    }

    suspend fun setApiKey(value: String) {
        context.dataStore.edit { it[Keys.apiKey] = value.trim() }
    }

    suspend fun setModel(value: String) {
        context.dataStore.edit { it[Keys.model] = value }
    }

    suspend fun setTheme(value: String) {
        context.dataStore.edit { it[Keys.theme] = value }
    }

    suspend fun current(): Settings = flow.first()
}