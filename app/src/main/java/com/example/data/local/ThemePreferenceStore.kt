package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode(val labelVi: String) {
  SYSTEM("Theo hệ thống"),
  LIGHT("Giao diện sáng"),
  DARK("Giao diện tối");

  companion object {
    fun fromRaw(raw: String?): AppThemeMode =
      entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

enum class AppLanguage(
  val code: String,
  val shortLabel: String,
  val nativeName: String
) {
  VIETNAMESE("vi", "VI", "Tiếng Việt"),
  ENGLISH("en", "EN", "English");

  companion object {
    fun fromRaw(raw: String?): AppLanguage =
      entries.firstOrNull { it.name == raw || it.code.equals(raw, ignoreCase = true) } ?: VIETNAMESE
  }
}

private val Context.settingsDataStore by preferencesDataStore(name = "draft_survey_settings")

class ThemePreferenceStore(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_mode")
  private val languageKey = stringPreferencesKey("app_language")
  private val directoryOrderKey = stringPreferencesKey("directory_module_order")

  val themeMode: Flow<AppThemeMode> = context.settingsDataStore.data.map { prefs ->
    AppThemeMode.fromRaw(prefs[themeKey])
  }

  val language: Flow<AppLanguage> = context.settingsDataStore.data.map { prefs ->
    AppLanguage.fromRaw(prefs[languageKey])
  }

  val directoryOrderNames: Flow<List<String>> = context.settingsDataStore.data.map { prefs ->
    prefs[directoryOrderKey]
      ?.split(',')
      ?.map { it.trim() }
      ?.filter { it.isNotEmpty() }
      ?: emptyList()
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.settingsDataStore.edit { prefs ->
      prefs[themeKey] = mode.name
    }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.settingsDataStore.edit { prefs ->
      prefs[languageKey] = language.name
    }
  }

  suspend fun setDirectoryOrderNames(names: List<String>) {
    context.settingsDataStore.edit { prefs ->
      prefs[directoryOrderKey] = names.joinToString(",")
    }
  }

  suspend fun resetDirectoryOrderNames() {
    context.settingsDataStore.edit { prefs ->
      prefs.remove(directoryOrderKey)
    }
  }
}
