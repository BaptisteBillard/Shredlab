package com.shredlab.core.domain.usecase

import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.RuleParameterOverrides
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.model.toValues
import com.shredlab.core.rules.DEFAULT_PARAMETERS
import com.shredlab.core.rules.Estimate
import com.shredlab.core.rules.Mode
import com.shredlab.core.rules.RULES_VERSION
import com.shredlab.core.rules.ReviewStatus
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetPlannerTest {
    private val start = LocalDate.of(2026, 3, 1)
    private var today = start
    private val targets = FakeTargets()
    private val phases = FakePhases(targets)
    private val metrics = FakeMetrics()
    private val profile = FakeProfile()
    private val planner = TargetPlanner(phases, targets, metrics, profile) {
        Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    }

    @Test
    fun theFirstTargetAppliesAsTyped() = runTest {
        assertEquals(StartResult.STARTED, planner.startCutting(2400))

        val target = targets.all.single()
        assertEquals(2400, target.caloriesKcal)
        assertEquals(TargetStatus.ACCEPTED, target.status)
        assertEquals(today, target.decidedOn)
        assertEquals(TargetReason(FIRST_TARGET_SITUATION), target.reason)
        assertEquals(RULES_VERSION, target.rulesVersion)
        assertEquals(DEFAULT_PARAMETERS.toValues(), target.parameters)
        assertEquals(Mode.CUTTING, phases.all.single().mode)
        assertEquals(today, phases.all.single().startDate)
    }

    @Test
    fun anImplausibleOrMissingFirstTargetIsRefused() = runTest {
        listOf(null, 0, 499, 10_001).forEach {
            assertEquals(StartResult.INVALID_TARGET, planner.startCutting(it))
        }
        assertTrue(phases.all.isEmpty())
        assertTrue(targets.all.isEmpty())
    }

    @Test
    fun theReferenceWeightIsTheTrendWhenThereAreEnoughWeighIns() = runTest {
        weigh(-2 to 81.0, -1 to 80.0, 0 to 79.0)

        planner.startCutting(2400)

        assertEquals(80.0, phases.all.single().referenceWeightKg!!, 1e-9)
    }

    @Test
    fun theReferenceWeightIsUnknownWithTooFewWeighIns() = runTest {
        weigh(0 to 80.0)

        planner.startCutting(2400)

        assertNull(phases.all.single().referenceWeightKg)
    }

    @Test
    fun startingTwiceChangesNothing() = runTest {
        planner.startCutting(2400)

        assertEquals(StartResult.ALREADY_CUTTING, planner.startCutting(2000))
        assertEquals(1, phases.all.size)
        assertEquals(1, targets.all.size)
    }

    @Test
    fun withATargetToFollowALowerOneIsOnlyProposed() = runTest {
        targets.add(accepted(2600, start.minusDays(30)))

        assertEquals(StartResult.STARTED, planner.startCutting(1000))

        val proposed = targets.all.last()
        assertEquals(2400, proposed.caloriesKcal)
        assertEquals(TargetStatus.PROPOSED, proposed.status)
        assertEquals("PHASE_START", proposed.reason.situation)
        assertEquals(ReviewResult.Pending(proposed), planner.review())
    }

    @Test
    fun nothingIsReviewedWithoutAPhase() = runTest {
        assertEquals(ReviewResult.NoPhase, planner.review())
    }

    @Test
    fun aStableWeightLowersTheTargetOnceOnly() = runTest {
        planner.startCutting(2400)
        day(5)
        weigh(-4 to 80.0, -2 to 80.0, 0 to 80.0)

        val both = listOf(async { planner.review() }, async { planner.review() }).awaitAll()
        day(6)
        val nextDay = planner.review()

        val proposed = targets.all.last()
        assertEquals(2, targets.all.size)
        assertEquals(2200, proposed.caloriesKcal)
        assertEquals(TargetStatus.PROPOSED, proposed.status)
        assertEquals(start.plusDays(5), proposed.date)
        assertEquals("CUTTING_TOO_SLOW", proposed.reason.situation)
        assertEquals(RULES_VERSION, proposed.rulesVersion)
        assertEquals(DEFAULT_PARAMETERS.toValues(), proposed.parameters)
        assertTrue(ReviewResult.Proposed(proposed) in both)
        assertTrue(ReviewResult.Pending(proposed) in both)
        assertEquals(ReviewResult.Pending(proposed), nextDay)
    }

    @Test
    fun aKeptTargetIsExplainedAndNotSaved() = runTest {
        planner.startCutting(2400)
        day(5)
        weigh(-4 to 80.4, -2 to 80.2, 0 to 80.0)

        assertEquals(
            ReviewResult.Kept(2400, TargetReason("CUTTING_ON_TRACK")),
            planner.review(),
        )
        assertEquals(1, targets.all.size)
    }

    @Test
    fun missingDataIsExplained() = runTest {
        planner.startCutting(2400)
        day(5)

        val result = planner.review() as ReviewResult.NotDue

        assertTrue(result.status is ReviewStatus.NotEnoughData)
        assertEquals(1, targets.all.size)
    }

    @Test
    fun theDelayStartsAgainFromARefusal() = runTest {
        planner.startCutting(2400)
        day(5)
        weigh(-4 to 80.0, -2 to 80.0, 0 to 80.0)
        planner.review()
        day(7)
        targets.refuse(targets.all.last().id, today)

        assertEquals(
            ReviewResult.NotDue(ReviewStatus.TooEarly(start.plusDays(12))),
            planner.review(),
        )
    }

    @Test
    fun theParametersChangedByTheUserAreUsedAndStored() = runTest {
        val overrides = RuleParameterOverrides(mapOf("cuttingStepKcal" to 100.0))
        profile.profile = UserProfile(parameterOverrides = overrides)
        planner.startCutting(2400)
        day(5)
        weigh(-4 to 80.0, -2 to 80.0, 0 to 80.0)

        planner.review()

        assertEquals(2300, targets.all.last().caloriesKcal)
        assertEquals(100.0, targets.all.last().parameters.getValue("cuttingStepKcal"), 0.0)
    }

    @Test
    fun acceptingAProposalMakesItTheTargetToFollow() = runTest {
        val proposed = propose()

        planner.accept(proposed.id)

        val overview = planner.overview()
        assertEquals(TargetStatus.ACCEPTED, targets.all.last().status)
        assertEquals(today, targets.all.last().decidedOn)
        assertEquals(2200, overview.target?.caloriesKcal)
        assertEquals(
            ReviewResult.NotDue(ReviewStatus.TooEarly(today.plusDays(5))),
            overview.review,
        )
    }

    @Test
    fun refusingAProposalKeepsTheOldTargetAndCannotBeUndone() = runTest {
        val proposed = propose()

        planner.refuse(proposed.id)
        planner.accept(proposed.id)

        assertEquals(TargetStatus.REJECTED, targets.all.last().status)
        assertEquals(2400, planner.overview().target?.caloriesKcal)
    }

    @Test
    fun theOverviewGivesTheTrendAndTheLatestWeighIn() = runTest {
        weigh(-3 to 81.0, -2 to 80.0, -1 to 79.0)

        val overview = planner.overview()

        assertEquals(ReviewResult.NoPhase, overview.review)
        assertNull(overview.cuttingSince)
        assertNull(overview.target)
        assertEquals(Estimate.Available(80.0), overview.trendKg)
        assertEquals(today.minusDays(1), overview.latestWeighIn?.date)
    }

    private suspend fun propose(): CalorieTarget {
        planner.startCutting(2400)
        day(5)
        weigh(-4 to 80.0, -2 to 80.0, 0 to 80.0)
        return (planner.review() as ReviewResult.Proposed).target
    }

    private fun day(number: Long) {
        today = start.plusDays(number)
    }

    /** Days are relative to today. */
    private fun weigh(vararg weighIns: Pair<Int, Double>) {
        weighIns.forEach { (offset, kg) -> metrics.weights[today.plusDays(offset.toLong())] = kg }
    }

    private fun accepted(kcal: Int, on: LocalDate) = CalorieTarget(
        date = on,
        caloriesKcal = kcal,
        status = TargetStatus.ACCEPTED,
        decidedOn = on,
        reason = TargetReason(FIRST_TARGET_SITUATION),
        rulesVersion = RULES_VERSION,
        parameters = DEFAULT_PARAMETERS.toValues(),
    )
}
