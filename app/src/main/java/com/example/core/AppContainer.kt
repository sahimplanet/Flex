package com.example.core

import android.content.Context
import com.example.data.local.ThemePreferences
import com.example.data.local.VoraDatabase
import com.example.data.remote.SupabaseClient
import com.example.data.repository.VoraRepository

class AppContainer(context: Context) {
  private val database = VoraDatabase.get(context)
  private val preferences = ThemePreferences(context)
  private val supabaseClient = SupabaseClient()

  val repository = VoraRepository(
    dao = database.dao(),
    prefs = preferences,
    supabase = supabaseClient,
  )
}
