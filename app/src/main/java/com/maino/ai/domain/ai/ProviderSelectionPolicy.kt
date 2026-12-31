package com.maino.ai.domain.ai

enum class AiProvider {
    CHATGPT,
    LOCAL,
}

data class ProviderAvailability(
    val chatGptEnabled: Boolean,
    val networkAvailable: Boolean,
    val chatGptPlanUsageGranted: Boolean,
    val localModelReady: Boolean,
    val localOnlyMode: Boolean = false,
)

sealed interface ProviderDecision {
    data class Use(
        val provider: AiProvider,
    ) : ProviderDecision

    data object Unavailable : ProviderDecision
}

/**
 * Pure routing policy. It never treats identity sign-in as permission to use
 * ChatGPT plan inference; the explicit plan-usage grant is required.
 */
object ProviderSelectionPolicy {
    fun select(state: ProviderAvailability): ProviderDecision {
        if (state.localOnlyMode) {
            return if (state.localModelReady) {
                ProviderDecision.Use(AiProvider.LOCAL)
            } else {
                ProviderDecision.Unavailable
            }
        }

        val canUseChatGpt =
            state.chatGptEnabled &&
                state.networkAvailable &&
                state.chatGptPlanUsageGranted

        return when {
            canUseChatGpt -> ProviderDecision.Use(AiProvider.CHATGPT)
            state.localModelReady -> ProviderDecision.Use(AiProvider.LOCAL)
            else -> ProviderDecision.Unavailable
        }
    }
}
