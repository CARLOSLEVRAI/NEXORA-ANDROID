package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_prefs")

class ThemePreferences(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyOnboardingSeen = booleanPreferencesKey("onboarding_seen")

    val darkThemeFlow: Flow<Boolean> = context.nexoraDataStore.data.map { prefs ->
        prefs[keyDarkTheme] ?: true
    }

    val onboardingSeenFlow: Flow<Boolean> = context.nexoraDataStore.data.map { prefs ->
        prefs[keyOnboardingSeen] ?: false
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.nexoraDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.nexoraDataStore.edit { it[keyOnboardingSeen] = seen }
    }
}
