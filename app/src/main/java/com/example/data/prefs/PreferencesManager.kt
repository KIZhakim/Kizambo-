package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "solle_prefs")

data class IssuedCodeRecord(
    val id: String,
    val school: String,
    val iat: Long,
    val exp: Long,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LICENSE_CODE = stringPreferencesKey("kizambo_license")
        val LAST_EXPORT = stringPreferencesKey("solle_last_export")
        val ADMIN_HISTORY = stringPreferencesKey("kizambo_admin_history")
    }

    val licenseCodeFlow: Flow<String?> = context.dataStore.data.map { it[Keys.LICENSE_CODE] }
    val lastExportIsoFlow: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_EXPORT] }
    val adminHistoryFlow: Flow<List<IssuedCodeRecord>> = context.dataStore.data.map { prefs ->
        parseHistory(prefs[Keys.ADMIN_HISTORY])
    }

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

    suspend fun addIssuedCode(record: IssuedCodeRecord) {
        context.dataStore.edit { prefs ->
            val current = parseHistory(prefs[Keys.ADMIN_HISTORY])
            val updated = (listOf(record) + current).take(200)
            val arr = JSONArray()
            updated.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("school", item.school)
                        put("iat", item.iat)
                        put("exp", item.exp)
                    },
                )
            }
            prefs[Keys.ADMIN_HISTORY] = arr.toString()
        }
    }

    suspend fun clearAdminHistory() {
        context.dataStore.edit { it.remove(Keys.ADMIN_HISTORY) }
    }

    private fun parseHistory(raw: String?): List<IssuedCodeRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(arr.length(), 200)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        IssuedCodeRecord(
                            id = obj.optString("id"),
                            school = obj.optString("school"),
                            iat = obj.optLong("iat"),
                            exp = obj.optLong("exp"),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
