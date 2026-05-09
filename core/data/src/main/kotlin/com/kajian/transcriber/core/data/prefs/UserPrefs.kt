package com.kajian.transcriber.core.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "kajian_prefs")

@Singleton
class UserPrefs @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val fontSizeKey = floatPreferencesKey("font_size_sp")
    private val cloudModeKey = booleanPreferencesKey("cloud_mode")
    private val cloudApiKey = stringPreferencesKey("cloud_api_key")

    val fontSizeSp: Flow<Float> = context.dataStore.data.map { it[fontSizeKey] ?: 18f }
    val cloudMode: Flow<Boolean> = context.dataStore.data.map { it[cloudModeKey] ?: false }
    val cloudApiKey: Flow<String> = context.dataStore.data.map { it[cloudApiKey] ?: "" }

    suspend fun setFontSize(sp: Float) {
        val clamped = sp.coerceIn(14f, 28f)
        context.dataStore.edit { it[fontSizeKey] = clamped }
    }

    suspend fun setCloudMode(enabled: Boolean) {
        context.dataStore.edit { it[cloudModeKey] = enabled }
    }

    suspend fun setCloudApiKey(key: String) {
        context.dataStore.edit { it[cloudApiKey] = key }
    }
}
