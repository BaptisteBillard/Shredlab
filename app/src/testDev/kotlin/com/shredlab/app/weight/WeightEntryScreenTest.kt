package com.shredlab.app.weight

import androidx.activity.viewModels
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.shredlab.app.MainActivity
import com.shredlab.app.R
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** From the Today screen to the database and back, with the fake health source. */
@RunWith(RobolectricTestRunner::class)
class WeightEntryScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun aWeightIsAddedChangedAndDeleted() {
        open()
        assertNoButton(R.string.weight_entry_delete)
        enter("70,5")

        open()
        waitFor(R.string.weight_entry_delete)
        composeRule.onNode(hasSetTextAction() and hasText("70", substring = true)).assertExists()
        enter("69,5")

        open()
        waitFor(R.string.weight_entry_delete)
        composeRule.onNode(hasSetTextAction() and hasText("69", substring = true)).assertExists()
        button(R.string.weight_entry_delete).performScrollTo().performClick()

        open()
        waitUntil { composeRule.onAllNodes(hasText(text(R.string.weight_entry_delete))).fetchSemanticsNodes().isEmpty() }
        composeRule.onNode(hasSetTextAction() and hasText("69", substring = true)).assertDoesNotExist()
    }

    @Test
    fun anInvalidWeightCannotBeSaved() {
        open()
        button(R.string.weight_entry_save).assertIsNotEnabled()
        field().performTextReplacement("7")
        button(R.string.weight_entry_save).assertIsNotEnabled()
        field().performTextReplacement("70")
        button(R.string.weight_entry_save).assertIsEnabled()
    }

    @Test
    fun aFutureDateIsIgnoredAndOpeningStartsFromToday() {
        val today = LocalDate.now()
        val viewModel = composeRule.activity.viewModels<WeightEntryViewModel>().value
        fun date() = viewModel.state.value?.date
        open()

        composeRule.runOnUiThread { viewModel.selectDate(today.minusDays(3)) }
        waitUntil { date() == today.minusDays(3) }
        composeRule.runOnUiThread { viewModel.selectDate(today.plusDays(1)) }
        composeRule.waitForIdle()
        assertEquals(today.minusDays(3), date())

        composeRule.onNode(hasContentDescription(text(R.string.back))).performClick()
        open()
        waitUntil { date() == today }
    }

    @Test
    fun theTodayTabLeavesTheEntry() {
        open()
        button(R.string.today_label).performClick()
        waitFor(R.string.today_enter_weight)
        assertNoButton(R.string.weight_entry_save)
    }

    private fun open() {
        waitFor(R.string.today_enter_weight)
        button(R.string.today_enter_weight).performClick()
        waitFor(R.string.weight_entry_save)
    }

    private fun enter(weight: String) {
        field().performTextReplacement(weight)
        button(R.string.weight_entry_save).performScrollTo().performClick()
    }

    private fun field() = composeRule.onNode(hasSetTextAction())

    private fun button(id: Int) = composeRule.onNode(hasText(text(id)) and hasClickAction())

    private fun assertNoButton(id: Int) = button(id).assertDoesNotExist()

    private fun waitFor(id: Int) = waitUntil {
        composeRule.onAllNodes(hasText(text(id)) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitUntil(condition: () -> Boolean) = composeRule.waitUntil(TIMEOUT) {
        // Lets the results of the database reach the main thread.
        composeRule.waitForIdle()
        condition()
    }

    private fun text(id: Int) = composeRule.activity.getString(id)

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
