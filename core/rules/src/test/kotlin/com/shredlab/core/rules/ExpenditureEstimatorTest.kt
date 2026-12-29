package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenditureEstimatorTest {
    private val estimator = RuleSet().expenditure

    /** Weighed every day, with calories on the [loggedDays] days before today. */
    private fun history(loggedDays: Int = 14, startKg: Double = 80.0, endKg: Double = 80.0) =
        (0..18).map { ago ->
            DayData(
                date = daysAgo(ago),
                caloriesKcal = if (ago in 1..loggedDays) 2200.0 else null,
                weightKg = if (ago < 5) endKg else startKg,
            )
        }

    private fun estimate(days: List<DayData>) = estimator.estimate(days, MAN, TODAY)

    private fun kcal(days: List<DayData>) = (estimate(days) as Estimate.Available).value.kcalPerDay

    private fun missingDays(found: Int) =
        MissingData.CompleteDays(daysAgo(14), daysAgo(1), found, required = 10)

    @Test
    fun `a stable weight means expenditure equals intake`() {
        assertEquals(2200.0, kcal(history()), 1e-9)
    }

    @Test
    fun `losing weight means spending more than eaten, gaining means less`() {
        assertEquals(2750.0, kcal(history(startKg = 81.0, endKg = 80.0)), 1e-9)
        assertEquals(1650.0, kcal(history(startKg = 79.0, endKg = 80.0)), 1e-9)
    }

    @Test
    fun `ten complete days are enough, nine are not`() {
        assertEquals(2200.0, kcal(history(loggedDays = 10)), 1e-9)
        assertEquals(Estimate.Missing(listOf(missingDays(9))), estimate(history(loggedDays = 9)))
    }

    @Test
    fun `the current day and days before the window never count`() {
        val days = history(loggedDays = 9).map {
            if (it.date == TODAY || it.date == daysAgo(15)) {
                it.copy(caloriesKcal = 2200.0, completeOverride = true)
            } else {
                it
            }
        }
        assertEquals(Estimate.Missing(listOf(missingDays(9))), estimate(days))
    }

    @Test
    fun `incomplete days are left out of the average`() {
        val days = history().map { if (it.date == daysAgo(3)) it.copy(caloriesKcal = 200.0) else it }
        val expenditure = (estimate(days) as Estimate.Available).value
        assertEquals(13, expenditure.completeDays)
        assertEquals(2200.0, expenditure.averageIntakeKcal, 1e-9)
    }

    @Test
    fun `a day marked complete without calories does not count`() {
        val days = history(loggedDays = 9)
            .map { if (it.date == daysAgo(10)) it.copy(completeOverride = true) else it }
        assertEquals(Estimate.Missing(listOf(missingDays(9))), estimate(days))
    }

    @Test
    fun `missing weigh-ins and missing days are reported together`() {
        val days = history(loggedDays = 9)
            .map { if (it.date <= daysAgo(14)) it.copy(weightKg = null) else it }
        val weighIns = MissingData.WeighIns(daysAgo(18), daysAgo(14), found = 0, required = 3)
        assertEquals(Estimate.Missing(listOf(weighIns, missingDays(9))), estimate(days))
    }

    @Test
    fun `without a current trend, missing weigh-ins are reported once`() {
        val days = history().map { if (it.date >= daysAgo(4)) it.copy(weightKg = null) else it }
        val weighIns = MissingData.WeighIns(daysAgo(4), TODAY, found = 0, required = 3)
        assertEquals(Estimate.Missing(listOf(weighIns)), estimate(days))
    }
}
