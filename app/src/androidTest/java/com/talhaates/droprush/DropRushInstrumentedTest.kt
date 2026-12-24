package com.talhaates.droprush

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Android instrumentation test verifying MainActivity launch, package identity,
 * lobby dock rendering, and settings navigation on an Android device/emulator.
 */
@RunWith(AndroidJUnit4::class)
class DropRushInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appPackageMatchesComTalhaatesDroprush() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.talhaates.droprush", appContext.packageName)
    }

    @Test
    fun launchesIntoLobbyAndNavigatesToSettingsAndRankings() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("home.settings").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("home.settings").performClick()
        composeRule.onNodeWithTag("home.rankings").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("home.play").assertIsDisplayed().performClick()
    }
}
