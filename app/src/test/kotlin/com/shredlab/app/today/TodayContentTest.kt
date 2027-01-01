package com.shredlab.app.today

import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.shredlab.app.R
import com.shredlab.app.health.PermissionsRationaleActivity
import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.usecase.ReviewResult
import com.shredlab.core.domain.usecase.TodayOverview
import com.shredlab.core.rules.Estimate
import com.shredlab.core.rules.MissingData
import com.shredlab.core.rules.ReviewStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** All values are made up. */
@RunWith(RobolectricTestRunner::class)
class TodayContentTest {
    /** The rationale activity is only a host here: its content is replaced. */
    @get:Rule
    val composeRule = createAndroidComposeRule<PermissionsRationaleActivity>()

    private val day = LocalDate.of(2026, 3, 10)
    private val accepted = CalorieTarget(
        id = 1,
        date = day,
        caloriesKcal = 2400,
        status = TargetStatus.ACCEPTED,
        decidedOn = day,
        reason = TargetReason("FIRST_TARGET"),
        rulesVersion = 4,
        parameters = emptyMap(),
    )
    private val complete = TodayOverview(
        review = ReviewResult.NotDue(ReviewStatus.TooEarly(day.plusDays(3))),
        cuttingSince = day,
        target = accepted,
        trendKg = Estimate.Available(70.0),
        latestWeighIn = DailyMetrics(day, measuredWeightKg = 70.5),
        today = day,
    )
    private val answers = mutableListOf<String>()

    @Test
    fun everythingIsShown() {
        show(complete)

        assertShown(text(R.string.today_target, 2400))
        assertShown(text(R.string.reason_first_target))
        assertShown(text(R.string.today_trend, 70.0))
        composeRule.onNode(hasText("Prochain bilan", substring = true)).assertExists()
        assertNotShown(text(R.string.today_never_synced))
        assertNotShown(text(R.string.today_accept))
        assertNotShown(text(R.string.today_no_phase))
    }

    @Test
    fun withoutAPhaseTheSettingsAreOffered() {
        show(complete.copy(review = ReviewResult.NoPhase, cuttingSince = null, target = null))

        assertShown(text(R.string.today_no_phase))
        assertShown(text(R.string.today_open_settings))
        composeRule.onNode(hasText("Prochain bilan", substring = true)).assertDoesNotExist()
    }

    @Test
    fun missingDataIsExplained() {
        val missing = MissingData.WeighIns(day.minusDays(4), day, found = 1, required = 3)
        show(
            complete.copy(
                review = ReviewResult.NotDue(ReviewStatus.NotEnoughData(listOf(missing))),
                trendKg = Estimate.Missing(listOf(missing)),
                latestWeighIn = null,
            ),
            neverSynced = true,
        )

        assertShown(text(R.string.today_no_weigh_in))
        assertShown(text(R.string.today_no_trend))
        assertShown(text(R.string.today_review_waits_for_data))
        assertShown(text(R.string.today_never_synced))
        composeRule.onAllNodes(hasText("1 sur 3", substring = true)).apply {
            assertEquals(2, fetchSemanticsNodes().size)
        }
    }

    @Test
    fun aKeptTargetGivesItsLatestReason() {
        show(complete.copy(review = ReviewResult.Kept(2400, TargetReason("CUTTING_ON_TRACK"))))

        assertShown(text(R.string.reason_cutting_on_track))
        assertNotShown(text(R.string.reason_first_target))
    }

    @Test
    fun aProposalIsAcceptedOrRefused() {
        val proposed = accepted.copy(
            id = 7,
            caloriesKcal = 2200,
            status = TargetStatus.PROPOSED,
            decidedOn = null,
            reason = TargetReason("CUTTING_TOO_SLOW"),
        )
        show(complete.copy(review = ReviewResult.Pending(proposed)))

        assertShown(text(R.string.today_proposal, 2200))
        assertShown(text(R.string.reason_cutting_too_slow))
        composeRule.onNodeWithText(text(R.string.today_accept)).performScrollTo().performClick()
        composeRule.onNodeWithText(text(R.string.today_refuse)).performScrollTo().performClick()
        assertEquals(listOf("accept 7", "refuse 7"), answers)
    }

    private fun show(overview: TodayOverview, neverSynced: Boolean = false) {
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                TodayContent(
                    state = TodayUiState(overview, neverSynced),
                    onEnterWeight = {},
                    onOpenSettings = {},
                    onAccept = { answers += "accept $it" },
                    onRefuse = { answers += "refuse $it" },
                )
            }
        }
    }

    private fun assertShown(text: String) {
        composeRule.onNodeWithText(text).assertExists()
    }

    private fun assertNotShown(text: String) {
        composeRule.onNodeWithText(text).assertDoesNotExist()
    }

    private fun text(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)
}
