package com.shredlab.core.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Invented values only. */
class HealthConnectReadingTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val monday = LocalDate.of(2026, 3, 9)
    private val tuesday = monday.plusDays(1)

    @Test
    fun daysGoFromMidnightToMidnightEvenWhenTheClockChanges() = runTest {
        // 24 hours, 23 hours on March 29, 25 hours on October 25.
        for (day in listOf(monday, LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))) {
            for (time in listOf("00:00", "23:59")) {
                val reading = read(
                    weighIn("${day.minusDays(1)}T23:59", kg = 81.0),
                    weighIn("${day}T$time", kg = 80.0),
                    weighIn("${day.plusDays(1)}T00:00", kg = 79.0),
                    from = day,
                    to = day,
                )

                assertEquals("$day $time", listOf(HealthDay(day, weightKg = 80.0)), reading.days)
            }
        }
    }

    @Test
    fun anEntryKeepsTheDateOfThePlaceWhereItWasRecorded() = runTest {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val reading = read(
            // Still Monday in Paris.
            weighIn("2026-03-10T07:00", kg = 80.0, zone = tokyo),
        )

        assertEquals(listOf(HealthDay(tuesday, weightKg = 80.0)), reading.days)
    }

    @Test
    fun anEntryWithoutOffsetUsesTheCurrentTimeZone() = runTest {
        // 23:30 UTC on Monday is 00:30 on Tuesday in Paris.
        val time = LocalDateTime.parse("2026-03-09T23:30").toInstant(ZoneOffset.UTC)
        val reading = read(WeightRecord(time, null, Mass.kilograms(80.0), Metadata.manualEntry()))

        assertEquals(listOf(tuesday), reading.days.map { it.date })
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
        // The first weigh-in of the day is on the last page.
        val weighIns = List(7) { weighIn("2026-03-09T0${6 - it}:00", kg = 86.0 - it) }
        val client = client(records = weighIns, pageSize = 3)

        assertEquals(80.0, source(client).readDays(monday, tuesday).days.single().weightKg)
        assertEquals(listOf(null, "3", "6"), client.recordRequests.map { it.pageToken })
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
        granted: Set<String> = setOf("READ_WEIGHT"),
        pageSize: Int = 1000,
    ) = FakeHealthConnectClient(
        permissions = { granted.map { "android.permission.health.$it" }.toSet() },
        records = records,
        pageSize = pageSize,
    )

    private fun weighIn(localTime: String, kg: Double, zone: ZoneId = paris): WeightRecord {
        val time: ZonedDateTime = LocalDateTime.parse(localTime).atZone(zone)
        return WeightRecord(time.toInstant(), time.offset, Mass.kilograms(kg), Metadata.manualEntry())
    }
}
