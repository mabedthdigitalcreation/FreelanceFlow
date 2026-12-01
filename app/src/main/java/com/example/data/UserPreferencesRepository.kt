package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "freelanceflow_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideBalance: Boolean = false,
    val autoRemainderForReward: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_BALANCE = booleanPreferencesKey("hide_balance")
        val AUTO_REMAINDER = booleanPreferencesKey("auto_remainder_reward")
        val SEED_INITIALIZED = booleanPreferencesKey("seed_initialized")
    }

    val userPrefs: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        UserPrefs(
            themeMode = themeMode,
            hideBalance = prefs[Keys.HIDE_BALANCE] ?: false,
            autoRemainderForReward = prefs[Keys.AUTO_REMAINDER] ?: true
        )
    }

    suspend fun isSeedInitialized(): Boolean {
        return context.dataStore.data.first()[Keys.SEED_INITIALIZED] ?: false
    }

    suspend fun markSeedInitialized() {
        context.dataStore.edit { it[Keys.SEED_INITIALIZED] = true }
    }

    suspend fun resetBudgetPrefs() {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_REMAINDER] = true
            prefs[Keys.HIDE_BALANCE] = false
            prefs[Keys.SEED_INITIALIZED] = true
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleHideBalance() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDE_BALANCE] ?: false
            prefs[Keys.HIDE_BALANCE] = !current
        }
    }

    suspend fun setAutoRemainderForReward(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_REMAINDER] = enabled }
    }
}
