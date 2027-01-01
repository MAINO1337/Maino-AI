package com.maino.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComposeUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyImplementedStatusCardIsAccessible() {
        listOf(
            "Cloud intelligence",
            "Offline intelligence",
            "Autonomous agent",
            "Build pipeline",
        ).forEach { label ->
            composeRule.onNodeWithTag("status-list").performScrollToNode(hasText(label))
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun statusCardsExposeHonestCapabilityStates() {
        listOf(
            "Not connected",
            "Runtime pending",
            "Not initialized",
            "CI verified",
        ).forEach { state ->
            composeRule.onNodeWithTag("status-list").performScrollToNode(hasText(state))
            composeRule.onNodeWithText(state).assertIsDisplayed()
        }
    }

    @Test
    fun userCanSelectAConversationPersonality() {
        composeRule
            .onNodeWithTag("personality-witty")
            .performClick()
            .assertIsSelected()

        composeRule
            .onNodeWithText("Quick-witted with restrained, situational humour.")
            .assertIsDisplayed()
    }

    @Test
    fun allEightPersonalityChoicesAreAvailable() {
        listOf(
            "natural",
            "friendly",
            "direct",
            "professional",
            "analytical",
            "witty",
            "creative",
            "technical",
        ).forEach { profileId ->
            composeRule
                .onNodeWithTag("personality-" + profileId)
                .assertIsDisplayed()
        }
    }
}
