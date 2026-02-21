package com.example.wallhabitclone

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

object SettingsStore {
    private val KEY_REELS_GUARD_ENABLED = booleanPreferencesKey("reels_guard_enabled")
    private val KEY_DM_ONLY_REELS = booleanPreferencesKey("dm_only_reels_enabled")

    fun reelsGuardEnabledFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_REELS_GUARD_ENABLED] ?: true }

    fun dmOnlyReelsEnabledFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_DM_ONLY_REELS] ?: false } // default OFF

    suspend fun setReelsGuardEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { it[KEY_REELS_GUARD_ENABLED] = enabled }
        mirrorToSharedPrefs(context, "reels_guard_enabled", enabled)
    }

    suspend fun setDmOnlyReelsEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { it[KEY_DM_ONLY_REELS] = enabled }
        mirrorToSharedPrefs(context, "dm_only_reels_enabled", enabled)
    }

    private fun mirrorToSharedPrefs(context: Context, key: String, value: Boolean) {
        context.getSharedPreferences("settings_sp", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, value)
            .apply()
    }
}