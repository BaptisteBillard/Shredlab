package com.shredlab.core.rules

import java.time.LocalDate

/** Last step shared by all modes: limits, macros, and the trace stored with the target. */
class TargetBuilder(
    private val parameters: RuleParameters,
    private val basalMetabolicRate: BasalMetabolicRate,
    private val limiter: TargetLimiter,
    private val macroSplitter: MacroSplitter,
) {
    /** See [TargetLimiter.limit] for a null [previousTargetKcal]. */
    fun build(
        rawTargetKcal: Double,
        previousTargetKcal: Int?,
        trendWeightKg: Double,
        profile: BodyProfile,
        on: LocalDate,
        situation: TargetSituation,
    ): CalorieTarget {
        val floor = basalMetabolicRate.kcal(profile, trendWeightKg, on)
        val limited = limiter.limit(rawTargetKcal, previousTargetKcal, floor)
        val split = macroSplitter.split(limited.caloriesKcal, trendWeightKg)
        val notes = buildSet {
            if (limited.limitedByReviewStep) add(TargetNote.REVIEW_STEP_LIMITED)
            if (limited.atSafetyFloor) add(TargetNote.AT_SAFETY_FLOOR)
            split.note?.let { add(it) }
        }
        return CalorieTarget(
            caloriesKcal = limited.caloriesKcal,
            macros = split.macros,
            reason = TargetReason(situation, notes),
            rulesVersion = RULES_VERSION,
            parameters = parameters,
        )
    }
}
