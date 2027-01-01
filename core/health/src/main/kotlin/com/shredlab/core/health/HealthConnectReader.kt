package com.shredlab.core.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Reads Health Connect day by day, from [from] to [to] included.
 *
 * The filter uses local times, so each entry belongs to the date shown on the phone when it was
 * recorded: travelling or changing the clock never moves it to another day.
 */
internal class HealthConnectReader(
    private val client: HealthConnectClient,
    private val zone: ZoneId,
    private val from: LocalDate,
    private val to: LocalDate,
) {
    private val timeRange = TimeRangeFilter.between(from.atStartOfDay(), to.plusDays(1).atStartOfDay())

    suspend fun firstWeightsKg(): Map<LocalDate, Double> =
        readAll<WeightRecord>()
            .groupBy { dateOf(it.time, it.zoneOffset) }
            .mapValues { (_, weighIns) -> weighIns.minBy { it.time }.weight.inKilograms }
            .filterKeys { it in from..to }

    private suspend inline fun <reified T : Record> readAll(): List<T> = buildList {
        var pageToken: String? = null
        do {
            val page = client.readRecords(
                ReadRecordsRequest(T::class, timeRangeFilter = timeRange, pageToken = pageToken),
            )
            addAll(page.records)
            pageToken = page.pageToken
        } while (pageToken != null)
    }

    /** Entries without an offset use the current time zone, as Health Connect does. */
    private fun dateOf(time: Instant, offset: ZoneOffset?): LocalDate =
        time.atZone(offset ?: zone).toLocalDate()
}
