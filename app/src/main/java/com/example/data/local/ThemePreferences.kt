package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voraDataStore: DataStore<Preferences> by preferencesDataStore(name = "vora_prefs")

class ThemePreferences(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_mode")
  private val sessionUserIdKey = stringPreferencesKey("session_user_id")
  private val sessionTokenKey = stringPreferencesKey("session_access_token")

  val themeMode: Flow<ThemeMode> = context.voraDataStore.data.map { prefs ->
    when (prefs[themeKey]) {
      ThemeMode.LIGHT.name -> ThemeMode.LIGHT
      ThemeMode.DARK.name -> ThemeMode.DARK
      else -> ThemeMode.SYSTEM
    }
  }

  val sessionUserId: Flow<String?> = context.voraDataStore.data.map { prefs ->
    prefs[sessionUserIdKey]
  }

  val sessionAccessToken: Flow<String?> = context.voraDataStore.data.map { prefs ->
    prefs[sessionTokenKey]
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.voraDataStore.edit { prefs -> prefs[themeKey] = mode.name }
  }

  suspend fun saveSession(userId: String, accessToken: String?) {
    context.voraDataStore.edit { prefs ->
      prefs[sessionUserIdKey] = userId
      if (!accessToken.isNullOrBlank()) {
        prefs[sessionTokenKey] = accessToken
      } else {
        prefs.remove(sessionTokenKey)
      }
    }
  }

  suspend fun clearSession() {
    context.voraDataStore.edit { prefs ->
      prefs.remove(sessionUserIdKey)
      prefs.remove(sessionTokenKey)
    }
  }
}
