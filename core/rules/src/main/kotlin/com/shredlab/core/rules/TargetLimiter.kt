package com.shredlab.core.rules

import kotlin.math.roundToInt

/**
 * Rounds a raw target and keeps it within the allowed change. There is no safety floor: the user
 * decides when to stop cutting.
 */
interface TargetLimiter {
    /**
     * [previousTargetKcal] is null when the change is not limited: starting target of a mode, or
     * direct return to maintenance.
     */
    fun limit(rawTargetKcal: Double, previousTargetKcal: Int?): LimitedTarget
}

data class LimitedTarget(
    val caloriesKcal: Int,
    val limitedByReviewStep: Boolean,
)

class DefaultTargetLimiter(private val parameters: RuleParameters) : TargetLimiter {
    override fun limit(rawTargetKcal: Double, previousTargetKcal: Int?): LimitedTarget {
        val wanted = rawTargetKcal.roundToInt()
        val step = parameters.maxChangePerReviewKcal
        val stepped = previousTargetKcal?.let { wanted.coerceIn(it - step, it + step) } ?: wanted
        return LimitedTarget(
            caloriesKcal = maxOf(stepped, 0),
            limitedByReviewStep = stepped != wanted,
        )
    }
}
