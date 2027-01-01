package com.maino.ai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maino.ai.domain.personality.PersonalityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.mainoSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maino_settings",
)

class PersonalityPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val selectedPersonality: Flow<PersonalityProfile> =
        dataStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }.map { preferences ->
                PersonalityProfile.fromId(preferences[SELECTED_PERSONALITY_KEY])
            }

    suspend fun selectPersonality(profile: PersonalityProfile) {
        dataStore.edit { preferences ->
            preferences[SELECTED_PERSONALITY_KEY] = profile.id
        }
    }

    private companion object {
        val SELECTED_PERSONALITY_KEY = stringPreferencesKey("selected_personality")
    }
}
