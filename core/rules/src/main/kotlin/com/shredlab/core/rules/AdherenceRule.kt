package com.shredlab.core.rules

import java.time.LocalDate
import kotlin.math.abs

/** Tells whether the target was followed closely enough for the weight to say something about it. */
interface AdherenceRule {
    /** Empty when it was, otherwise what is lacking. The window ends yesterday. */
    fun check(days: List<DayData>, targetKcal: Int, today: LocalDate): List<MissingData>
}

class DefaultAdherenceRule(private val parameters: RuleParameters) : AdherenceRule {
    override fun check(days: List<DayData>, targetKcal: Int, today: LocalDate): List<MissingData> {
        val from = today.minusDays(parameters.stabilityWindowDays.toLong())
        val to = today.minusDays(1)
        val tolerance = targetKcal * parameters.adherenceTolerancePercent / 100
        val followed = days.count { day ->
            val calories = day.caloriesKcal
            day.date in from..to && calories != null && abs(calories - targetKcal) <= tolerance
        }
        val required = parameters.adherenceMinDays
        if (followed >= required) return emptyList()
        return listOf(MissingData.FollowedDays(from, to, followed, required))
    }
}
