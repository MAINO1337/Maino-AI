package com.maino.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
            composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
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
            composeRule.onNodeWithText(state).performScrollTo().assertIsDisplayed()
        }
    }
}
