package com.shredlab.core.rules

import java.time.LocalDate

/** Tells whether the nutrition of a day was fully logged. */
interface DayCompletenessRule {
    fun isComplete(day: DayData, today: LocalDate, basalMetabolicRateKcal: Double): Boolean
}

class DefaultDayCompletenessRule(private val parameters: RuleParameters) : DayCompletenessRule {
    override fun isComplete(day: DayData, today: LocalDate, basalMetabolicRateKcal: Double): Boolean {
        day.completeOverride?.let { return it }
        val calories = day.caloriesKcal ?: return false
        val minimum = basalMetabolicRateKcal * parameters.completeDayMinBmrPercent / 100
        return day.date < today && calories >= minimum
    }
}
