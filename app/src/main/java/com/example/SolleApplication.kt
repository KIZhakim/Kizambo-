package com.example

import android.app.Application
import com.example.data.db.SolleDatabase
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.SolleRepository

class SolleApplication : Application() {
    val database: SolleDatabase by lazy { SolleDatabase.getInstance(this) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val repository: SolleRepository by lazy { SolleRepository(database, preferencesManager) }
}
