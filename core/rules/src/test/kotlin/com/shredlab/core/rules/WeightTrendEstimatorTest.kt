package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightTrendEstimatorTest {
    private val estimator = DefaultWeightTrendEstimator(DEFAULT_PARAMETERS)

    private fun weights(vararg byDaysAgo: Pair<Int, Double>) =
        byDaysAgo.map { (ago, kg) -> DayData(daysAgo(ago), weightKg = kg) }

    @Test
    fun `three weigh-ins in five days are enough`() {
        val days = weights(0 to 80.0, 2 to 81.0, 4 to 82.0)
        assertEquals(Estimate.Available(81.0), estimator.trend(days, TODAY))
    }

    @Test
    fun `two weigh-ins are not, whatever lies outside the window`() {
        val days = weights(-1 to 80.0, 0 to 80.0, 4 to 82.0, 5 to 82.0) + DayData(daysAgo(1))
        assertEquals(
            Estimate.Missing(listOf(MissingData.WeighIns(daysAgo(4), TODAY, found = 2, required = 3))),
            estimator.trend(days, TODAY),
        )
    }

    @Test
    fun `the rate is relative to the start of the window, per week`() {
        val days = weights(0 to 79.0, 1 to 79.0, 2 to 79.0, 14 to 80.0, 15 to 80.0, 16 to 80.0)
        val change = (estimator.change(days, TODAY) as Estimate.Available).value
        assertEquals(WeightChange(80.0, 79.0, 14), change)
        assertEquals(-1.0, change.kg, 1e-9)
        assertEquals(-0.625, change.percentPerWeek, 1e-9)
    }

    @Test
    fun `a short history only lacks the older weigh-ins`() {
        val days = weights(0 to 79.0, 1 to 79.0, 2 to 79.0)
        val missing = MissingData.WeighIns(daysAgo(18), daysAgo(14), found = 0, required = 3)
        assertEquals(Estimate.Missing(listOf(missing)), estimator.change(days, TODAY))
    }

    @Test
    fun `without any data both windows are reported`() {
        assertEquals(2, estimator.change(emptyList(), TODAY).missingData().size)
    }
}
