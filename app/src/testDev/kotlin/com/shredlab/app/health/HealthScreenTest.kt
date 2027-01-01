package com.shredlab.app.health

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.shredlab.app.MainActivity
import com.shredlab.app.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The whole chain, from the fake source to the screen through the database. */
@RunWith(RobolectricTestRunner::class)
class HealthScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun openingTheAppSynchronizesTheWeight() {
        composeRule.onNode(hasText(text(R.string.health_label)) and hasClickAction()).performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText(text(R.string.health_synced))).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(text(R.string.health_never_synced)).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.health_no_weigh_in)).assertDoesNotExist()
    }

    private fun text(id: Int) = composeRule.activity.getString(id)
}
