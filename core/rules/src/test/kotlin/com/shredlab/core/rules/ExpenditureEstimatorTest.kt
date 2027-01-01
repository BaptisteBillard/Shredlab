package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenditureEstimatorTest {
    private val estimator = RuleSet().expenditure

    /** Weighed every day, with a target on the [targetDays] days before today. */
    private fun history(targetDays: Int = 14, startKg: Double = 80.0, endKg: Double = 80.0) =
        (0..18).map { ago ->
            DayData(
                date = daysAgo(ago),
                targetKcal = if (ago in 1..targetDays) 2200 else null,
                weightKg = if (ago < 5) endKg else startKg,
            )
        }

    private fun estimate(days: List<DayData>) = estimator.estimate(days, TODAY)

    private fun kcal(days: List<DayData>) = (estimate(days) as Estimate.Available).value.kcalPerDay

    private fun missingDays(found: Int) =
        MissingData.TargetDays(daysAgo(14), daysAgo(1), found, required = 10)

    @Test
    fun `a stable weight means expenditure equals the target`() {
        assertEquals(2200.0, kcal(history()), 1e-9)
    }

    @Test
    fun `losing weight means spending more than the target, gaining means less`() {
        assertEquals(2750.0, kcal(history(startKg = 81.0, endKg = 80.0)), 1e-9)
        assertEquals(1650.0, kcal(history(startKg = 79.0, endKg = 80.0)), 1e-9)
    }

    @Test
    fun `ten days with a target are enough, nine are not`() {
        assertEquals(2200.0, kcal(history(targetDays = 10)), 1e-9)
        assertEquals(Estimate.Missing(listOf(missingDays(9))), estimate(history(targetDays = 9)))
    }

    @Test
    fun `the current day and days before the window never count`() {
        val days = history(targetDays = 9).map {
            if (it.date == TODAY || it.date == daysAgo(15)) {
                it.copy(targetKcal = 2200)
            } else {
                it
            }
        }
        assertEquals(Estimate.Missing(listOf(missingDays(9))), estimate(days))
    }

    @Test
    fun `a target changed during the window is averaged by day`() {
        val days = history().map { if (it.date >= daysAgo(7)) it.copy(targetKcal = 2000) else it }
        val expenditure = (estimate(days) as Estimate.Available).value
        assertEquals(14, expenditure.targetDays)
        assertEquals(2100.0, expenditure.averageTargetKcal, 1e-9)
    }

    @Test
    fun `days without a target are left out of the average`() {
        val days = history().map { if (it.date == daysAgo(3)) it.copy(targetKcal = null) else it }
        val expenditure = (estimate(days) as Estimate.Available).value
        assertEquals(13, expenditure.targetDays)
        assertEquals(2200.0, expenditure.averageTargetKcal, 1e-9)
    }

    @Test
    fun `missing weigh-ins and missing days are reported together`() {
        val days = history(targetDays = 9)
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
