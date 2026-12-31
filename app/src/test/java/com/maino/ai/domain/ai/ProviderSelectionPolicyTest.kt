package com.maino.ai.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderSelectionPolicyTest {
    @Test
    fun selectsChatGptWhenConnectedAndPlanPermissionGranted() {
        val result =
            ProviderSelectionPolicy.select(
                ProviderAvailability(
                    chatGptEnabled = true,
                    networkAvailable = true,
                    chatGptPlanUsageGranted = true,
                    localModelReady = true,
                ),
            )

        assertEquals(ProviderDecision.Use(AiProvider.CHATGPT), result)
    }

    @Test
    fun fallsBackToLocalWhenChatGptPlanPermissionIsMissing() {
        val result =
            ProviderSelectionPolicy.select(
                ProviderAvailability(
                    chatGptEnabled = true,
                    networkAvailable = true,
                    chatGptPlanUsageGranted = false,
                    localModelReady = true,
                ),
            )

        assertEquals(ProviderDecision.Use(AiProvider.LOCAL), result)
    }

    @Test
    fun localOnlyModeNeverSelectsChatGpt() {
        val result =
            ProviderSelectionPolicy.select(
                ProviderAvailability(
                    chatGptEnabled = true,
                    networkAvailable = true,
                    chatGptPlanUsageGranted = true,
                    localModelReady = true,
                    localOnlyMode = true,
                ),
            )

        assertEquals(ProviderDecision.Use(AiProvider.LOCAL), result)
    }

    @Test
    fun reportsUnavailableWhenNeitherProviderCanRun() {
        val result =
            ProviderSelectionPolicy.select(
                ProviderAvailability(
                    chatGptEnabled = true,
                    networkAvailable = false,
                    chatGptPlanUsageGranted = true,
                    localModelReady = false,
                ),
            )

        assertEquals(ProviderDecision.Unavailable, result)
    }
}
