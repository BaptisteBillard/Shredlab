package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StableWeightRuleTest {
    private val rule = DefaultStableWeightRule(DEFAULT_PARAMETERS)

    /** Weigh-ins from the oldest to today. */
    private fun days(vararg kg: Double) =
        kg.mapIndexed { index, value -> DayData(daysAgo(kg.lastIndex - index), weightKg = value) }

    private fun slope(days: List<DayData>, with: StableWeightRule = rule) =
        (with.slope(days, TODAY) as Estimate.Available).value

    private fun line(kgPerWeek: Double) =
        days(*DoubleArray(5) { 70.0 + it * kgPerWeek / 7 })

    @Test
    fun `stable below a quarter of a kilo per week, in both directions`() {
        assertTrue(slope(line(-0.24)).stable)
        assertTrue(slope(line(0.24)).stable)
        assertFalse(slope(line(-0.26)).stable)
        assertFalse(slope(line(0.26)).stable)
        assertEquals(-0.26, slope(line(-0.26)).kgPerWeek, 1e-9)
    }

    @Test
    fun `the threshold is a parameter`() {
        val wider = DefaultStableWeightRule(DEFAULT_PARAMETERS.copy(stableWeightMaxKgPerWeek = 0.5))
        assertTrue(slope(line(-0.4), wider).stable)
    }

    @Test
    fun `an unusual weigh-in is left out`() {
        val result = slope(days(70.0, 70.0, 70.0, 70.0, 72.0))
        assertTrue(result.stable)
        assertEquals(0.0, result.kgPerWeek, 1e-9)
    }

    @Test
    fun `three weigh-ins are enough, two are not, and older ones do not count`() {
        val three = days(70.0, 70.0, 70.0)
        assertTrue(slope(three).stable)
        val old = DayData(daysAgo(5), weightKg = 70.0)
        assertEquals(
            Estimate.Missing(listOf(MissingData.WeighIns(daysAgo(4), TODAY, found = 2, required = 3))),
            rule.slope(three.drop(1) + old, TODAY),
        )
    }
}
