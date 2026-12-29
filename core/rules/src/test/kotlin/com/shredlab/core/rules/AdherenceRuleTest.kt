package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class AdherenceRuleTest {
    private val rule = DefaultAdherenceRule(DEFAULT_PARAMETERS)

    /** Calories of the days before today, the closest first. */
    private fun check(vararg calories: Double?) = rule.check(
        calories.mapIndexed { index, kcal -> DayData(daysAgo(index + 1), caloriesKcal = kcal) },
        targetKcal = 3000,
        today = TODAY,
    )

    private fun followed(found: Int) =
        listOf(MissingData.FollowedDays(daysAgo(5), daysAgo(1), found, required = 4))

    @Test
    fun `four days out of five within 5 percent are enough`() {
        assertEquals(emptyList<MissingData>(), check(2850.0, 3150.0, 3000.0, 3000.0, null))
    }

    @Test
    fun `just outside 5 percent, or without calories, a day does not count`() {
        assertEquals(followed(3), check(2849.9, 3000.0, 3000.0, 3000.0, null))
        assertEquals(followed(3), check(3150.1, 3000.0, 3000.0, 3000.0, null))
    }

    @Test
    fun `today and older days do not count`() {
        val days = listOf(0, 1, 2, 3, 6).map { DayData(daysAgo(it), caloriesKcal = 3000.0) }
        assertEquals(followed(3), rule.check(days, 3000, TODAY))
    }
}
