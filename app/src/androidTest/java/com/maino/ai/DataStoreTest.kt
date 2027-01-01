package com.maino.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maino.ai.data.local.PersonalityPreferencesRepository
import com.maino.ai.data.local.mainoSettingsDataStore
import com.maino.ai.domain.personality.PersonalityProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataStoreTest {
    @Test
    fun selectedPersonalityPersistsAcrossRepositoryRecreation() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val repository = PersonalityPreferencesRepository(context.mainoSettingsDataStore)
            val originalProfile = repository.selectedPersonality.first()

            try {
                repository.selectPersonality(PersonalityProfile.WITTY)
                val reopenedRepository =
                    PersonalityPreferencesRepository(context.mainoSettingsDataStore)

                assertEquals(
                    PersonalityProfile.WITTY,
                    reopenedRepository.selectedPersonality.first(),
                )
            } finally {
                repository.selectPersonality(originalProfile)
            }
        }
}
