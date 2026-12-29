package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.workshopDataStore: DataStore<Preferences> by preferencesDataStore(name = "workshop_prefs")

data class WorkshopSettings(
    val workshopName: String = "H-SERVIAUTOZ",
    val geminiApiKey: String = "",
    val nextOrderNumber: Int = 101,
    val nextQuoteNumber: Int = 1,
    val nextRemissionNumber: Int = 1
) {
    val currentOrderFolio: String get() = "ORD-$nextOrderNumber"
    val currentQuoteFolio: String get() = "COT-${nextQuoteNumber.toString().padStart(3, '0')}"
    val currentRemissionFolio: String get() = "REM-${nextRemissionNumber.toString().padStart(3, '0')}"
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val WORKSHOP_NAME = stringPreferencesKey("workshop_name")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val NEXT_ORDER = intPreferencesKey("next_order_number")
        val NEXT_QUOTE = intPreferencesKey("next_quote_number")
        val NEXT_REMISSION = intPreferencesKey("next_remission_number")
    }

    val settings: Flow<WorkshopSettings> = context.workshopDataStore.data.map { prefs ->
        WorkshopSettings(
            workshopName = prefs[Keys.WORKSHOP_NAME]?.takeIf { it.isNotBlank() } ?: "H-SERVIAUTOZ",
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            nextOrderNumber = prefs[Keys.NEXT_ORDER] ?: 101,
            nextQuoteNumber = prefs[Keys.NEXT_QUOTE] ?: 1,
            nextRemissionNumber = prefs[Keys.NEXT_REMISSION] ?: 1
        )
    }

    suspend fun setWorkshopName(name: String) {
        val trimmed = name.trim().ifBlank { "H-SERVIAUTOZ" }
        context.workshopDataStore.edit { it[Keys.WORKSHOP_NAME] = trimmed }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.workshopDataStore.edit { it[Keys.GEMINI_API_KEY] = key.trim() }
    }

    suspend fun incrementOrderNumber() {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.NEXT_ORDER] = (prefs[Keys.NEXT_ORDER] ?: 101) + 1
        }
    }

    suspend fun incrementQuoteNumber() {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.NEXT_QUOTE] = (prefs[Keys.NEXT_QUOTE] ?: 1) + 1
        }
    }

    suspend fun incrementRemissionNumber() {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.NEXT_REMISSION] = (prefs[Keys.NEXT_REMISSION] ?: 1) + 1
        }
    }

    suspend fun resetCountersKeepingIdentity() {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.NEXT_ORDER] = 101
            prefs[Keys.NEXT_QUOTE] = 1
            prefs[Keys.NEXT_REMISSION] = 1
        }
    }
}
