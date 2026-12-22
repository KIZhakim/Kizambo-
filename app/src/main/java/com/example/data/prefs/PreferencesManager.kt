package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "solle_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LICENSE_CODE = stringPreferencesKey("kizambo_license")
        val LAST_EXPORT = stringPreferencesKey("solle_last_export")
        val LAST_SEEN_EPOCH_MS = longPreferencesKey("solle_last_seen_ms")
    }

    val licenseCodeFlow: Flow<String?> = context.dataStore.data.map { it[Keys.LICENSE_CODE] }
    val lastExportIsoFlow: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_EXPORT] }

    suspend fun getLicenseCode(): String? = context.dataStore.data.first()[Keys.LICENSE_CODE]

    suspend fun saveLicenseCode(code: String) {
        context.dataStore.edit { it[Keys.LICENSE_CODE] = code }
    }

    suspend fun clearLicenseCode() {
        context.dataStore.edit { it.remove(Keys.LICENSE_CODE) }
    }

    suspend fun markExported(isoTimestamp: String) {
        context.dataStore.edit { it[Keys.LAST_EXPORT] = isoTimestamp }
    }

    suspend fun getLastSeenEpochMs(): Long =
        context.dataStore.data.first()[Keys.LAST_SEEN_EPOCH_MS] ?: 0L

    suspend fun updateMonotonicEpochMs(nowMs: Long): Long {
        var effective = nowMs
        context.dataStore.edit { prefs ->
            val prev = prefs[Keys.LAST_SEEN_EPOCH_MS] ?: 0L
            effective = maxOf(prev, nowMs)
            if (effective > prev) {
                prefs[Keys.LAST_SEEN_EPOCH_MS] = effective
            }
        }
        return effective
    }
}
