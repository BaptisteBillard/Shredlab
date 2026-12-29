package com.shredlab.core.rules

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleSetTest {
    @Test
    fun `a component can be replaced by a fake, used by the others`() {
        val fakeTrend = object : WeightTrendEstimator {
            override fun trend(days: List<DayData>, on: LocalDate) = Estimate.Available(80.0)

            override fun change(days: List<DayData>, on: LocalDate) =
                Estimate.Available(WeightChange(81.0, 80.0, 14))
        }
        val days = (1..14).map { DayData(daysAgo(it), caloriesKcal = 2200.0) }

        val estimate = RuleSet(weightTrend = fakeTrend).expenditure.estimate(days, MAN, TODAY)

        assertEquals(2750.0, (estimate as Estimate.Available).value.kcalPerDay, 1e-9)
    }
}
