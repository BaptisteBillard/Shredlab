package com.shredlab.core.rules

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CuttingRuleTest {
    private val phaseStart = daysAgo(20)

    /** One weigh-in per day for 5 days, averaging 80 kg, so 1 % is 0.8 kg per week. */
    private fun line(kgPerWeek: Double) =
        (0..4).map { DayData(daysAgo(it), weightKg = 80.0 + (2 - it) * kgPerWeek / 7) }

    /** Exact values, to test the thresholds themselves without rounding errors. */
    private fun rulesWithSlope(kgPerWeek: Double, stable: Boolean = false) = RuleSet(
        weightTrend = object : WeightTrendEstimator {
            override fun trend(days: List<DayData>, on: LocalDate) = Estimate.Available(80.0)

            override fun change(days: List<DayData>, on: LocalDate) = error("not used")
        },
        stableWeight = object : StableWeightRule {
            override fun slope(days: List<DayData>, on: LocalDate) =
                Estimate.Available(WeightSlope(kgPerWeek, stable))
        },
    )

    private fun review(
        days: List<DayData>,
        current: Int = 2400,
        rules: RuleSet = RuleSet(),
        lastChange: LocalDate? = null,
    ) = rules.cutting.review(days, current, phaseStart, lastChange, TODAY)

    private fun assertReviewed(
        calories: Int,
        situation: TargetSituation,
        outcome: ReviewOutcome,
        vararg notes: TargetNote,
    ) {
        val target = (outcome as ReviewOutcome.Reviewed).target
        assertEquals(calories, target.caloriesKcal)
        assertEquals(TargetReason(situation, notes.toSet()), target.reason)
    }

    @Test
    fun `a stable or rising weight lowers the target`() {
        for (rate in listOf(-0.24, 0.0, 0.24, 0.26, 2.0)) {
            assertReviewed(2200, TargetSituation.CUTTING_TOO_SLOW, review(line(rate)))
        }
    }

    @Test
    fun `a loss between a quarter of a kilo and 1 percent keeps the target`() {
        for (rate in listOf(-0.26, -0.5, -0.79)) {
            assertReviewed(2400, TargetSituation.CUTTING_ON_TRACK, review(line(rate)))
        }
    }

    @Test
    fun `a loss above 1 percent raises the target`() {
        for (rate in listOf(-0.81, -2.0)) {
            assertReviewed(2600, TargetSituation.CUTTING_TOO_FAST, review(line(rate)))
        }
    }

    @Test
    fun `exactly a quarter of a kilo and exactly 1 percent keep the target`() {
        for (rate in listOf(-0.25, -0.8)) {
            val outcome = review(emptyList(), rules = rulesWithSlope(rate))
            assertReviewed(2400, TargetSituation.CUTTING_ON_TRACK, outcome)
        }
    }

    @Test
    fun `the maximum loss follows the body weight`() {
        // 0.7 kg per week is too fast at 60 kg, not at 80 kg.
        val light = line(-0.7).map { it.copy(weightKg = it.weightKg!! - 20) }
        assertReviewed(2600, TargetSituation.CUTTING_TOO_FAST, review(light))
        assertReviewed(2400, TargetSituation.CUTTING_ON_TRACK, review(line(-0.7)))
    }

    @Test
    fun `the step and the maximum loss are parameters`() {
        val rules = RuleSet(
            DEFAULT_PARAMETERS.copy(cuttingStepKcal = 100, cuttingMaxLossPercentPerWeek = 0.5),
        )
        assertReviewed(2300, TargetSituation.CUTTING_TOO_SLOW, review(line(0.0), rules = rules))
        assertReviewed(2500, TargetSituation.CUTTING_TOO_FAST, review(line(-0.5), rules = rules))
    }

    @Test
    fun `a step above the allowed change is limited`() {
        val rules = RuleSet(DEFAULT_PARAMETERS.copy(cuttingStepKcal = 300))
        assertReviewed(
            2200,
            TargetSituation.CUTTING_TOO_SLOW,
            review(line(0.0), rules = rules),
            TargetNote.REVIEW_STEP_LIMITED,
        )
    }

    @Test
    fun `the target keeps going down, however low it is`() {
        assertReviewed(1000, TargetSituation.CUTTING_TOO_SLOW, review(line(0.0), current = 1200))
    }

    @Test
    fun `three weigh-ins are enough, two change nothing and say what is missing`() {
        val days = line(0.0)
        assertReviewed(2200, TargetSituation.CUTTING_TOO_SLOW, review(days.take(3)))
        assertEquals(
            ReviewOutcome.Unchanged(
                ReviewStatus.NotEnoughData(
                    listOf(MissingData.WeighIns(daysAgo(4), TODAY, found = 2, required = 3)),
                ),
            ),
            review(days.take(2)),
        )
    }

    @Test
    fun `nothing changes until 5 days after the last accepted or refused proposal`() {
        assertEquals(
            ReviewOutcome.Unchanged(ReviewStatus.TooEarly(TODAY.plusDays(1))),
            review(line(0.0), lastChange = daysAgo(4)),
        )
        assertReviewed(
            2200,
            TargetSituation.CUTTING_TOO_SLOW,
            review(line(0.0), lastChange = daysAgo(5)),
        )
    }

    private fun started(calories: Int, parameters: RuleParameters) = CalorieTarget(
        caloriesKcal = calories,
        reason = TargetReason(TargetSituation.PHASE_START),
        rulesVersion = RULES_VERSION,
        parameters = parameters,
    )

    @Test
    fun `the phase starts 200 kcal below the previous target, without any weigh-in`() {
        assertEquals(started(2300, DEFAULT_PARAMETERS), RuleSet().cutting.start(2500))
    }

    @Test
    fun `the starting target ignores the limit between two reviews`() {
        val parameters = DEFAULT_PARAMETERS.copy(cuttingStepKcal = 300)
        assertEquals(started(2200, parameters), RuleSet(parameters).cutting.start(2500))
    }
}
