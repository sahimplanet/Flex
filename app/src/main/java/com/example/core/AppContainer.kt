package com.example.core

import android.content.Context
import com.example.R
import com.example.data.local.ThemePreferences
import com.example.data.local.VoraDatabase
import com.example.data.repository.VoraRepository
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
  private val appContext = context.applicationContext
  private val database = VoraDatabase.get(appContext)
  private val preferences = ThemePreferences(appContext)
  private val firestore = FirebaseFirestore.getInstance(
    appContext.getString(R.string.firestore_database_id)
  )

  val repository = VoraRepository(
    dao = database.dao(),
    prefs = preferences,
    db = firestore,
  )
}
