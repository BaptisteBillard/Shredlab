package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class DayCompletenessRuleTest {
    private val rule = DefaultDayCompletenessRule(DEFAULT_PARAMETERS)

    private fun check(expected: Boolean, calories: Double?, daysAgo: Int = 1, override: Boolean? = null) {
        val day = DayData(daysAgo(daysAgo), caloriesKcal = calories, completeOverride = override)
        assertEquals(expected, rule.isComplete(day, TODAY, basalMetabolicRateKcal = 1800.0))
    }

    @Test
    fun `half of the metabolic rate is enough`() {
        check(false, calories = 899.9)
        check(true, calories = 900.0)
    }

    @Test
    fun `a day without calories is incomplete`() = check(false, calories = null)

    @Test
    fun `the current day is incomplete`() = check(false, calories = 2500.0, daysAgo = 0)

    @Test
    fun `the manual correction wins in both directions`() {
        check(true, calories = 300.0, override = true)
        check(false, calories = 2500.0, override = false)
    }
}
