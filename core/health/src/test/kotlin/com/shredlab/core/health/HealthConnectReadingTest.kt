package com.shredlab.core.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Invented values only. */
class HealthConnectReadingTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val monday = LocalDate.of(2026, 3, 9)
    private val tuesday = monday.plusDays(1)

    @Test
    fun nutritionIsTheTotalOfTheDay() = runTest {
        val reading = read(
            meal("2026-03-09T08:00", kcal = 400.0, protein = 30.0, fat = 10.0, carbs = 40.0),
            meal("2026-03-09T13:00", kcal = 600.0, protein = 40.0, fat = 20.0, carbs = 60.0),
            meal("2026-03-10T08:00", kcal = 100.0, protein = 1.0, fat = 2.0, carbs = 3.0),
        )

        assertEquals(
            listOf(
                HealthDay(monday, nutrition = DayNutrition(1000.0, 70.0, 30.0, 100.0)),
                HealthDay(tuesday, nutrition = DayNutrition(100.0, 1.0, 2.0, 3.0)),
            ),
            reading.days,
        )
    }

    @Test
    fun missingValuesAreNotZero() = runTest {
        val reading = read(
            meal("2026-03-09T08:00", kcal = 400.0, protein = 30.0),
            meal("2026-03-09T13:00", kcal = 600.0),
            meal("2026-03-10T08:00"),
        )

        assertEquals(listOf(HealthDay(monday, DayNutrition(1000.0, 30.0, null, null))), reading.days)
    }

    @Test
    fun aMealAroundMidnightCountsOnTheDayItStarts() = runTest {
        val reading = read(
            meal("2026-03-08T23:59", kcal = 1.0),
            meal("2026-03-09T00:00", kcal = 10.0),
            meal("2026-03-09T23:59", kcal = 100.0),
            meal("2026-03-10T00:00", kcal = 1000.0),
            to = monday,
        )

        assertEquals(listOf(110.0), reading.days.map { it.nutrition?.caloriesKcal })
    }

    @Test
    fun anEntryKeepsTheDateOfThePlaceWhereItWasRecorded() = runTest {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val reading = read(
            // Still Monday in Paris.
            meal("2026-03-10T07:00", kcal = 300.0, zone = tokyo),
            weighIn("2026-03-10T07:00", kg = 80.0, zone = tokyo),
        )

        assertEquals(listOf(HealthDay(tuesday, DayNutrition(300.0, null, null, null), weightKg = 80.0)), reading.days)
    }

    @Test
    fun anEntryWithoutOffsetUsesTheCurrentTimeZone() = runTest {
        // 23:30 UTC on Monday is 00:30 on Tuesday in Paris.
        val time = LocalDateTime.parse("2026-03-09T23:30").toInstant(ZoneOffset.UTC)
        val reading = read(WeightRecord(time, null, Mass.kilograms(80.0), Metadata.manualEntry()))

        assertEquals(listOf(tuesday), reading.days.map { it.date })
    }

    @Test
    fun daysWithAClockChangeAreComplete() = runTest {
        // 23 hours on March 29, 25 hours on October 25.
        for (day in listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))) {
            val reading = read(
                meal("${day}T00:00", kcal = 1.0),
                meal("${day}T04:00", kcal = 10.0),
                meal("${day}T23:59", kcal = 100.0),
                meal("${day.plusDays(1)}T00:00", kcal = 1000.0),
                from = day,
                to = day,
            )

            assertEquals(listOf(HealthDay(day, DayNutrition(111.0, null, null, null))), reading.days)
        }
    }

    @Test
    fun weightIsTheFirstWeighInOfTheDay() = runTest {
        val reading = read(
            weighIn("2026-03-09T21:00", kg = 81.0),
            weighIn("2026-03-09T07:00", kg = 80.0),
            weighIn("2026-03-10T09:00", kg = 79.0),
        )

        assertEquals(listOf(80.0, 79.0), reading.days.map { it.weightKg })
    }

    @Test
    fun everyPageIsRead() = runTest {
        val meals = List(7) { meal("2026-03-09T0$it:00", kcal = 100.0) }
        val client = client(records = meals, pageSize = 3)

        assertEquals(700.0, source(client).readDays(monday, tuesday).days.single().nutrition?.caloriesKcal)
        assertEquals(
            listOf(null, "3", "6"),
            client.recordRequests.filter { it.recordType == NutritionRecord::class }.map { it.pageToken },
        )
    }

    @Test
    fun stepsComeFromTheDailyAggregate() = runTest {
        val client = client(
            stepBuckets = listOf(
                bucket(monday, mapOf("Steps_count_total" to 9000L)),
                bucket(tuesday, emptyMap()),
            ),
        )

        assertEquals(listOf(HealthDay(monday, steps = 9000L)), source(client).readDays(monday, tuesday).days)
        assertEquals(
            AggregateGroupByPeriodRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(
                    LocalDateTime.parse("2026-03-09T00:00"),
                    LocalDateTime.parse("2026-03-11T00:00"),
                ),
                timeRangeSlicer = Period.ofDays(1),
            ),
            client.stepRequests.single(),
        )
    }

    @Test
    fun onlyGrantedMetricsAreRead() = runTest {
        val client = client(
            records = listOf(meal("2026-03-09T08:00", kcal = 400.0), weighIn("2026-03-09T07:00", kg = 80.0)),
            granted = setOf("READ_WEIGHT"),
        )
        val reading = source(client).readDays(monday, tuesday)

        assertEquals(setOf(HealthMetric.WEIGHT), reading.metrics)
        assertNull(reading.days.single().nutrition)
        assertEquals(80.0, reading.days.single().weightKg)
        assertEquals(listOf(WeightRecord::class), client.recordRequests.map { it.recordType })
        assertTrue(client.stepRequests.isEmpty())
    }

    @Test
    fun nothingIsReadWithoutPermission() = runTest {
        val client = client(records = listOf(weighIn("2026-03-09T07:00", kg = 80.0)), granted = emptySet())

        assertEquals(HealthReading(emptySet(), emptyList()), source(client).readDays(monday, tuesday))
        assertTrue(client.recordRequests.isEmpty())
    }

    private suspend fun read(
        vararg records: Record,
        from: LocalDate = monday,
        to: LocalDate = tuesday,
    ) = source(client(records.toList())).readDays(from, to)

    private fun source(client: HealthConnectClient) =
        HealthConnectSource({ HealthConnectClient.SDK_AVAILABLE }, { client }, { paris })

    private fun client(
        records: List<Record> = emptyList(),
        stepBuckets: List<AggregationResultGroupedByPeriod> = emptyList(),
        granted: Set<String> = setOf("READ_NUTRITION", "READ_STEPS", "READ_WEIGHT"),
        pageSize: Int = 1000,
    ) = FakeHealthConnectClient(
        permissions = { granted.map { "android.permission.health.$it" }.toSet() },
        records = records,
        stepBuckets = stepBuckets,
        pageSize = pageSize,
    )

    private fun meal(
        localTime: String,
        kcal: Double? = null,
        protein: Double? = null,
        fat: Double? = null,
        carbs: Double? = null,
        zone: ZoneId = paris,
    ): NutritionRecord {
        val start = LocalDateTime.parse(localTime).atZone(zone)
        val end = start.plusMinutes(10)
        return NutritionRecord(
            startTime = start.toInstant(),
            startZoneOffset = start.offset,
            endTime = end.toInstant(),
            endZoneOffset = end.offset,
            metadata = Metadata.manualEntry(),
            energy = kcal?.let(Energy::kilocalories),
            protein = protein?.let(Mass::grams),
            totalFat = fat?.let(Mass::grams),
            totalCarbohydrate = carbs?.let(Mass::grams),
        )
    }

    private fun weighIn(localTime: String, kg: Double, zone: ZoneId = paris): WeightRecord {
        val time: ZonedDateTime = LocalDateTime.parse(localTime).atZone(zone)
        return WeightRecord(time.toInstant(), time.offset, Mass.kilograms(kg), Metadata.manualEntry())
    }

    private fun bucket(day: LocalDate, values: Map<String, Long>) = AggregationResultGroupedByPeriod(
        AggregationResult(values, emptyMap(), emptySet()),
        day.atStartOfDay(),
        day.plusDays(1).atStartOfDay(),
    )
}
