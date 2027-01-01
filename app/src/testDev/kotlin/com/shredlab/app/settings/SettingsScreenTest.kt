package com.shredlab.app.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.shredlab.app.MainActivity
import com.shredlab.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** From the settings screen to the database and back. */
@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theTodayScreenLeadsToTheSettings() {
        waitFor(text(R.string.today_open_settings))
        button(R.string.today_open_settings).performScrollTo().performClick()
        waitFor(text(R.string.mode_first_target_field))
    }

    @Test
    fun cuttingStartsWithTheTypedTargetAndIsStillThereAfterRecreation() {
        button(R.string.settings_label).performClick()
        waitFor(text(R.string.mode_first_target_field))
        button(R.string.mode_start_cutting).assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextReplacement("100")
        button(R.string.mode_start_cutting).assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("2400")
        button(R.string.mode_start_cutting).assertIsEnabled().performScrollTo().performClick()

        val target = composeRule.activity.getString(R.string.mode_target, 2400)
        waitFor(target)
        composeRule.activityRule.scenario.recreate()
        waitFor(target)
        button(R.string.mode_start_cutting).assertDoesNotExist()

        button(R.string.today_label).performClick()
        waitFor(composeRule.activity.getString(R.string.today_target, 2400))
        waitFor(text(R.string.reason_first_target))
    }

    private fun button(id: Int) = composeRule.onNode(hasText(text(id)) and hasClickAction())

    private fun waitFor(text: String) = composeRule.waitUntil(TIMEOUT) {
        // Lets the results of the database reach the main thread.
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun text(id: Int) = composeRule.activity.getString(id)

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
