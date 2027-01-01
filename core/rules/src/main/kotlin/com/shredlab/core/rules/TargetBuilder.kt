package com.shredlab.core.rules

/** Last step shared by all modes: limits, and the trace stored with the target. */
class TargetBuilder(
    private val parameters: RuleParameters,
    private val limiter: TargetLimiter,
) {
    /** See [TargetLimiter.limit] for a null [previousTargetKcal]. */
    fun build(
        rawTargetKcal: Double,
        previousTargetKcal: Int?,
        situation: TargetSituation,
    ): CalorieTarget {
        val limited = limiter.limit(rawTargetKcal, previousTargetKcal)
        val notes = buildSet {
            if (limited.limitedByReviewStep) add(TargetNote.REVIEW_STEP_LIMITED)
        }
        return CalorieTarget(
            caloriesKcal = limited.caloriesKcal,
            reason = TargetReason(situation, notes),
            rulesVersion = RULES_VERSION,
            parameters = parameters,
        )
    }
}
