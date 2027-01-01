package com.maino.ai.domain.personality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalityPromptComposerTest {
    @Test
    fun providesDistinctProfilesWithStableIds() {
        val profiles = PersonalityProfile.entries

        assertTrue(profiles.size >= MINIMUM_PROFILE_COUNT)
        assertEquals(profiles.size, profiles.map { it.id }.distinct().size)
        assertEquals(profiles.size, profiles.map { it.displayName }.distinct().size)
        assertTrue(profiles.all { it.description.isNotBlank() && it.styleInstruction.isNotBlank() })
    }

    @Test
    fun composesNaturalAiIdentityAndSelectedStyle() {
        PersonalityProfile.entries.forEach { profile ->
            val instruction = PersonalityPromptComposer.systemInstruction(profile)

            assertTrue(instruction.contains("Maino AI"))
            assertTrue(instruction.contains("Selected communication personality: " + profile.displayName))
            assertTrue(instruction.contains(profile.styleInstruction))
            assertTrue(instruction.contains("Do not claim to be human"))
        }
    }

    @Test
    fun unknownStoredIdsFallBackToNaturalProfile() {
        assertEquals(PersonalityProfile.NATURAL, PersonalityProfile.fromId(null))
        assertEquals(PersonalityProfile.NATURAL, PersonalityProfile.fromId("removed-profile"))
        assertEquals(PersonalityProfile.WITTY, PersonalityProfile.fromId("witty"))
    }

    @Test
    fun everyProfileHasItsOwnStyleInstruction() {
        val instructions =
            PersonalityProfile.entries.map { profile ->
                PersonalityPromptComposer.systemInstruction(profile)
            }

        assertEquals(instructions.size, instructions.distinct().size)
        assertFalse(instructions.any { it.isBlank() })
    }

    private companion object {
        const val MINIMUM_PROFILE_COUNT = 8
    }
}
