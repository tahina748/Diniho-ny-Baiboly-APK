package com.example.diniho_ny_baiboly

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ActivationManager(private val context: Context) {

    companion object {
        val EXPIRY_TIMESTAMP_KEY = longPreferencesKey("expiry_timestamp")
        val ACTIVATION_COUNT_KEY = intPreferencesKey("activation_count")
        val THEME_MODE_KEY = intPreferencesKey("theme_mode")
        val FAVORITES_KEY = stringSetPreferencesKey("favorites_set")
        val NOTES_JSON_KEY = stringPreferencesKey("notes_json")
    }

    // --- Activation ---
    val expiryTimestampFlow: Flow<Long?> = context.dataStore.data.map { it[EXPIRY_TIMESTAMP_KEY] }
    val activationCountFlow: Flow<Int> = context.dataStore.data.map { it[ACTIVATION_COUNT_KEY] ?: 0 }

    suspend fun saveNewActivation(currentCount: Int) {
        // --- FANAVAOZANA: Atao tsy misy fetra ny fampiasana ---
        val expiryTime = Long.MAX_VALUE // Tsy lany daty mihitsy

        context.dataStore.edit { settings ->
            settings[EXPIRY_TIMESTAMP_KEY] = expiryTime
            settings[ACTIVATION_COUNT_KEY] = currentCount + 1
        }
    }

    suspend fun clearActivationTimestamp() {
        context.dataStore.edit { settings ->
            settings.remove(EXPIRY_TIMESTAMP_KEY)
        }
    }

    // --- Theme ---
    val themeModeFlow: Flow<Int> = context.dataStore.data.map { it[THEME_MODE_KEY] ?: 0 }
    suspend fun saveThemeMode(mode: Int) {
        context.dataStore.edit { settings ->
            settings[THEME_MODE_KEY] = mode
        }
    }

    // --- Favorites ---
    val favoritesFlow: Flow<Set<String>> = context.dataStore.data.map { it[FAVORITES_KEY] ?: emptySet() }
    suspend fun saveFavorites(favorites: Set<String>) {
        context.dataStore.edit { settings ->
            settings[FAVORITES_KEY] = favorites
        }
    }

    // --- Notes ---
    val notesJsonFlow: Flow<String?> = context.dataStore.data.map { it[NOTES_JSON_KEY] }
    suspend fun saveNotesJson(notesJson: String) {
        context.dataStore.edit { settings ->
            settings[NOTES_JSON_KEY] = notesJson
        }
    }

    fun isCurrentlyActive(expiryTimestamp: Long?): Boolean {
        if (expiryTimestamp == null) return false
        return System.currentTimeMillis() < expiryTimestamp
    }

    // Tsy ilaina intsony ity satria tsy misy fetra ny fampiasana, fa avela eto ihany
    // sao ilaina amin'ny ho avy
    fun getRemainingTimeParts(expiryTimestamp: Long?): Triple<Long, Long, Long> {
        if (expiryTimestamp == null || expiryTimestamp < System.currentTimeMillis()) {
            return Triple(0, 0, 0)
        }
        var remainingMillis = expiryTimestamp - System.currentTimeMillis()
        val days = TimeUnit.MILLISECONDS.toDays(remainingMillis)
        remainingMillis -= TimeUnit.DAYS.toMillis(days)
        val hours = TimeUnit.MILLISECONDS.toHours(remainingMillis)
        remainingMillis -= TimeUnit.HOURS.toMillis(hours)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis)
        return Triple(days, hours, minutes)
    }
}