package com.maino.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStartDisplaysMainWorkspace() {
        composeRule.onNodeWithText("MAINO AI").assertIsDisplayed()
        composeRule.onNodeWithText("Personal AI workspace").assertIsDisplayed()
        composeRule.onNodeWithText("HONOR GFY-LX2 · Android 14").assertIsDisplayed()
    }
}
