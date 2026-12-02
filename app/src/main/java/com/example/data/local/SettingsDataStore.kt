package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.TaskSortOrder
import com.example.data.model.ThemePreference
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "taskflow_settings")

interface SettingsStorage {
    val userSettings: Flow<UserSettings>
    suspend fun updateUserName(name: String)
    suspend fun updateThemePreference(theme: ThemePreference)
    suspend fun updateDefaultSortOrder(sortOrder: TaskSortOrder)
}

class SettingsDataStore(private val context: Context) : SettingsStorage {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
    }

    override val userSettings: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val name = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Alex Morgan"
        val theme = prefs[Keys.THEME_PREFERENCE]?.let { raw ->
            ThemePreference.entries.find { it.name == raw }
        } ?: ThemePreference.SYSTEM
        val sort = prefs[Keys.DEFAULT_SORT]?.let { raw ->
            TaskSortOrder.entries.find { it.name == raw }
        } ?: TaskSortOrder.DUE_DATE_ASC
        UserSettings(
            userName = name,
            themePreference = theme,
            defaultSortOrder = sort
        )
    }

    override suspend fun updateUserName(name: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifBlank { "Alex Morgan" }
        }
    }

    override suspend fun updateThemePreference(theme: ThemePreference) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = theme.name
        }
    }

    override suspend fun updateDefaultSortOrder(sortOrder: TaskSortOrder) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_SORT] = sortOrder.name
        }
    }
}
