package com.shredlab.core.health

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeHealthSourceTest {
    private val today = LocalDate.of(2026, 3, 10)
    private val clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)

    @Test
    fun normalCutFillsEveryDayAndLosesAtTheExpectedPace() = runTest {
        val days = source(FakeHealthScenario.NORMAL_CUT).all().days

        assertEquals((30L downTo 0L).map(today::minusDays), days.map { it.date })
        days.forEach {
            assertNotNull(it.nutrition)
            assertNotNull(it.steps)
            assertNotNull(it.weightKg)
        }
        assertEquals(0.7, weeklyLossPercent(days), 0.05)
    }

    @Test
    fun fastLossIsAboveOnePercentPerWeek() = runTest {
        assertTrue(weeklyLossPercent(source(FakeHealthScenario.FAST_LOSS).all().days) > 1.2)
    }

    @Test
    fun macrosMatchCalories() = runTest {
        source(FakeHealthScenario.NORMAL_CUT).all().days.mapNotNull { it.nutrition }.forEach {
            assertEquals(it.caloriesKcal!!, it.proteinG!! * 4 + it.carbsG!! * 4 + it.fatG!! * 9, 0.001)
        }
    }

    @Test
    fun missingDataNeverHasEnoughWeighInsNorNutritionDays() = runTest {
        val byDate = source(FakeHealthScenario.MISSING_DATA).all().days.associateBy { it.date }
        val history = (30L downTo 0L).map { byDate[today.minusDays(it)] }

        assertTrue(history.windowed(5).all { days -> days.count { it?.weightKg != null } < 3 })
        assertTrue(history.windowed(14).all { days -> days.count { it?.nutrition != null } < 10 })
        assertTrue(byDate.values.any { it.nutrition?.caloriesKcal != null && it.nutrition.proteinG == null })
    }

    @Test
    fun readsOnlyTheRequestedDays() = runTest {
        val source = source(FakeHealthScenario.NORMAL_CUT)

        assertEquals(
            listOf(today.minusDays(2), today.minusDays(1)),
            source.readDays(today.minusDays(2), today.minusDays(1)).days.map { it.date },
        )
        assertTrue(source.readDays(today.plusDays(1), today.plusDays(5)).days.isEmpty())
    }

    @Test
    fun metricsThatAreNotGrantedAreLeftOut() = runTest {
        val reading = source(FakeHealthScenario.NORMAL_CUT, granted = setOf(HealthMetric.STEPS)).all()

        assertEquals(setOf(HealthMetric.STEPS), reading.metrics)
        assertTrue(reading.days.all { it.steps != null && it.nutrition == null && it.weightKg == null })
    }

    @Test
    fun unavailableSourceReadsNothing() = runTest {
        val source = FakeHealthSource(
            FakeHealthScenario.NORMAL_CUT,
            clock,
            availability = HealthAvailability.UPDATE_REQUIRED,
        )

        assertEquals(HealthAvailability.UPDATE_REQUIRED, source.availability())
        assertEquals(HealthReading(emptySet(), emptyList()), source.all())
    }

    private fun source(
        scenario: FakeHealthScenario,
        granted: Set<HealthMetric> = HealthMetric.entries.toSet(),
    ) = FakeHealthSource(scenario, clock, granted = granted)

    private suspend fun HealthSource.all() = readDays(today.minusDays(60), today)

    /** Compares two 7-day averages, two weeks apart. */
    private fun weeklyLossPercent(days: List<HealthDay>): Double {
        val weights = days.map { it.weightKg!! }
        val end = weights.takeLast(7).average()
        val start = weights.dropLast(14).takeLast(7).average()
        return (start - end) / 2 / start * 100
    }
}
