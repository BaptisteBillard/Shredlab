package com.shredlab.core.rules

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Rounds a raw target and keeps it within the allowed change and above the safety floor. */
interface TargetLimiter {
    /**
     * [previousTargetKcal] is null when the change is not limited: starting target of a mode, or
     * direct return to maintenance.
     */
    fun limit(rawTargetKcal: Double, previousTargetKcal: Int?, safetyFloorKcal: Double): LimitedTarget
}

data class LimitedTarget(
    val caloriesKcal: Int,
    val limitedByReviewStep: Boolean,
    val atSafetyFloor: Boolean,
)

class DefaultTargetLimiter(private val parameters: RuleParameters) : TargetLimiter {
    override fun limit(
        rawTargetKcal: Double,
        previousTargetKcal: Int?,
        safetyFloorKcal: Double,
    ): LimitedTarget {
        val wanted = rawTargetKcal.roundToInt()
        val step = parameters.maxChangePerReviewKcal
        val stepped = previousTargetKcal?.let { wanted.coerceIn(it - step, it + step) } ?: wanted
        // Rounded up, so that rounding never goes below the floor.
        val floor = ceil(safetyFloorKcal).toInt()
        val calories = maxOf(stepped, floor)
        return LimitedTarget(
            caloriesKcal = calories,
            limitedByReviewStep = stepped != wanted && calories == stepped,
            atSafetyFloor = calories == floor,
        )
    }
}
