package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.workshopDataStore: DataStore<Preferences> by preferencesDataStore(name = "workshop_prefs")

data class WorkshopSettings(
    val workshopName: String = "H-SERVIAUTOZ",
    val geminiApiKey: String = "",
    val nextOrderNumber: Int = 101,
    val nextQuoteNumber: Int = 1,
    val nextRemissionNumber: Int = 1,
    val trialStartMillis: Long = 0L,
    val lastSeenMillis: Long = 0L,
    val licenseKey: String = "",
    val fallbackDeviceId: String = "",
    val loadedFromDisk: Boolean = false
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
        val TRIAL_START = longPreferencesKey("trial_start_millis")
        val LAST_SEEN = longPreferencesKey("last_seen_millis")
        val LICENSE_KEY = stringPreferencesKey("license_key")
        val FALLBACK_DEVICE_ID = stringPreferencesKey("fallback_device_id")
    }

    val settings: Flow<WorkshopSettings> = context.workshopDataStore.data.map { prefs ->
        WorkshopSettings(
            workshopName = prefs[Keys.WORKSHOP_NAME]?.takeIf { it.isNotBlank() } ?: "H-SERVIAUTOZ",
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            nextOrderNumber = prefs[Keys.NEXT_ORDER] ?: 101,
            nextQuoteNumber = prefs[Keys.NEXT_QUOTE] ?: 1,
            nextRemissionNumber = prefs[Keys.NEXT_REMISSION] ?: 1,
            trialStartMillis = prefs[Keys.TRIAL_START] ?: 0L,
            lastSeenMillis = prefs[Keys.LAST_SEEN] ?: 0L,
            licenseKey = prefs[Keys.LICENSE_KEY].orEmpty(),
            fallbackDeviceId = prefs[Keys.FALLBACK_DEVICE_ID].orEmpty(),
            loadedFromDisk = true
        )
    }

    suspend fun ensureTrialInitialized(nowMillis: Long) {
        context.workshopDataStore.edit { prefs ->
            if ((prefs[Keys.TRIAL_START] ?: 0L) <= 0L) {
                prefs[Keys.TRIAL_START] = nowMillis
            }
            val currentLastSeen = prefs[Keys.LAST_SEEN] ?: 0L
            if (nowMillis > currentLastSeen) {
                prefs[Keys.LAST_SEEN] = nowMillis
            }
            if (prefs[Keys.FALLBACK_DEVICE_ID].isNullOrBlank()) {
                prefs[Keys.FALLBACK_DEVICE_ID] = UUID.randomUUID().toString()
            }
        }
    }

    suspend fun setLicenseKey(formattedKey: String) {
        context.workshopDataStore.edit { prefs ->
            prefs[Keys.LICENSE_KEY] = formattedKey
        }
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
