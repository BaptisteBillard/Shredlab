package com.shredlab.app

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import com.shredlab.app.ui.Destination
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnToday() {
        assertCurrent(Destination.TODAY)
    }

    @Test
    fun everyScreenIsReachableAndBackReturnsToToday() {
        (Destination.entries - Destination.TODAY).forEach { destination ->
            tab(destination).performClick()
            assertCurrent(destination)

            pressBack()
            assertCurrent(Destination.TODAY)
        }
    }

    @Test
    fun backFromTodayLeavesTheApp() {
        pressBack()
        composeRule.waitForIdle()
        assertTrue(composeRule.activity.isFinishing)
    }

    private fun tab(destination: Destination) =
        composeRule.onNode(hasText(text(destination.shortLabel)) and hasClickAction())

    private fun assertCurrent(destination: Destination) {
        tab(destination).assertIsSelected()
        composeRule.onNode(hasText(text(destination.title)) and !hasClickAction()).assertExists()
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun text(id: Int) = composeRule.activity.getString(id)
}
