package com.shredlab.core.rules

import java.time.LocalDate

/** Targets proposed while cutting. The user accepts or refuses each of them. */
interface CuttingRule {
    /**
     * First target of the phase, lower than the one in force before. Not meant for the very first
     * launch: that target is entered by the user.
     */
    fun start(
        days: List<DayData>,
        previousTargetKcal: Int,
        profile: BodyProfile,
        today: LocalDate,
    ): Estimate<CalorieTarget>

    /** See [ReviewSchedule.check] for [lastChange]. */
    fun review(
        days: List<DayData>,
        currentTargetKcal: Int,
        profile: BodyProfile,
        phaseStart: LocalDate,
        lastChange: LocalDate?,
        today: LocalDate,
    ): ReviewOutcome
}

/**
 * Lowers the target when the weight is stable or rising, raises it when the loss is too fast and
 * keeps it in between. The loss is measured by [StableWeightRule], on the days since the last
 * change only: a longer window would mix the effects of two targets.
 */
class DefaultCuttingRule(
    private val parameters: RuleParameters,
    private val weightTrend: WeightTrendEstimator,
    private val stableWeight: StableWeightRule,
    private val reviewSchedule: ReviewSchedule,
    private val targetBuilder: TargetBuilder,
) : CuttingRule {
    override fun start(
        days: List<DayData>,
        previousTargetKcal: Int,
        profile: BodyProfile,
        today: LocalDate,
    ): Estimate<CalorieTarget> = when (val trend = weightTrend.trend(days, today)) {
        is Estimate.Missing -> trend
        is Estimate.Available -> Estimate.Available(
            targetBuilder.build(
                rawTargetKcal = (previousTargetKcal - parameters.cuttingStepKcal).toDouble(),
                // The limit between two reviews does not apply to the start of a mode.
                previousTargetKcal = null,
                trendWeightKg = trend.value,
                profile = profile,
                on = today,
                situation = TargetSituation.PHASE_START,
            ),
        )
    }

    override fun review(
        days: List<DayData>,
        currentTargetKcal: Int,
        profile: BodyProfile,
        phaseStart: LocalDate,
        lastChange: LocalDate?,
        today: LocalDate,
    ): ReviewOutcome {
        val slope = stableWeight.slope(days, today)
        val trend = weightTrend.trend(days, today)
        // Both look at the same days by default: the same gap is reported once.
        val missing = (slope.missingData() + trend.missingData()).distinct()
        val status = reviewSchedule.check(Mode.CUTTING, phaseStart, lastChange, today, missing)
        if (status is ReviewStatus.Blocked) return ReviewOutcome.Unchanged(status)
        if (slope !is Estimate.Available || trend !is Estimate.Available) {
            return ReviewOutcome.Unchanged(ReviewStatus.NotEnoughData(missing))
        }

        val situation = situation(slope.value, trend.value)
        val change = when (situation) {
            TargetSituation.CUTTING_TOO_SLOW -> -parameters.cuttingStepKcal
            TargetSituation.CUTTING_TOO_FAST -> parameters.cuttingStepKcal
            else -> 0
        }
        return ReviewOutcome.Reviewed(
            targetBuilder.build(
                rawTargetKcal = (currentTargetKcal + change).toDouble(),
                previousTargetKcal = currentTargetKcal,
                trendWeightKg = trend.value,
                profile = profile,
                on = today,
                situation = situation,
            ),
        )
    }

    private fun situation(slope: WeightSlope, trendKg: Double): TargetSituation {
        val lossKgPerWeek = -slope.kgPerWeek
        val maxLossKgPerWeek = trendKg * parameters.cuttingMaxLossPercentPerWeek / 100
        return when {
            slope.stable || lossKgPerWeek <= 0 -> TargetSituation.CUTTING_TOO_SLOW
            lossKgPerWeek > maxLossKgPerWeek -> TargetSituation.CUTTING_TOO_FAST
            else -> TargetSituation.CUTTING_ON_TRACK
        }
    }
}
