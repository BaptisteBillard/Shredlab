package com.shredlab.core.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ChangesResponse
import androidx.health.connect.client.response.InsertRecordsResponse
import androidx.health.connect.client.response.ReadRecordResponse
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.time.TimeRangeFilter
import kotlin.reflect.KClass

/** Answers what the test provides. Any call the app is not supposed to make fails. */
internal class FakeHealthConnectClient(
    private val permissions: () -> Set<String>,
    private val records: List<Record> = emptyList(),
    private val stepBuckets: List<AggregationResultGroupedByPeriod> = emptyList(),
    private val pageSize: Int = 1000,
) : HealthConnectClient, PermissionController {
    val recordRequests = mutableListOf<ReadRecordsRequest<*>>()
    val stepRequests = mutableListOf<AggregateGroupByPeriodRequest>()

    override val permissionController: PermissionController = this
    override val features: HealthConnectFeatures get() = notExpected()

    override suspend fun getGrantedPermissions(): Set<String> = permissions()

    override suspend fun <T : Record> readRecords(request: ReadRecordsRequest<T>): ReadRecordsResponse<T> {
        recordRequests += request
        val ofType = records.filterIsInstance(request.recordType.java)
        val start = request.pageToken?.toInt() ?: 0
        val end = start + pageSize
        return ReadRecordsResponse(
            ofType.drop(start).take(pageSize),
            pageToken = end.toString().takeIf { end < ofType.size },
        )
    }

    override suspend fun aggregateGroupByPeriod(
        request: AggregateGroupByPeriodRequest,
    ): List<AggregationResultGroupedByPeriod> {
        stepRequests += request
        return stepBuckets
    }

    override suspend fun revokeAllPermissions() = notExpected()
    override suspend fun insertRecords(records: List<Record>): InsertRecordsResponse = notExpected()
    override suspend fun updateRecords(records: List<Record>) = notExpected()
    override suspend fun deleteRecords(
        recordType: KClass<out Record>,
        recordIdsList: List<String>,
        clientRecordIdsList: List<String>,
    ) = notExpected()
    override suspend fun deleteRecords(recordType: KClass<out Record>, timeRangeFilter: TimeRangeFilter) =
        notExpected()
    override suspend fun <T : Record> readRecord(recordType: KClass<T>, recordId: String): ReadRecordResponse<T> =
        notExpected()
    override suspend fun aggregate(request: AggregateRequest): AggregationResult = notExpected()
    override suspend fun aggregateGroupByDuration(
        request: AggregateGroupByDurationRequest,
    ): List<AggregationResultGroupedByDuration> = notExpected()
    override suspend fun getChangesToken(request: ChangesTokenRequest): String = notExpected()
    override suspend fun getChanges(changesToken: String): ChangesResponse = notExpected()

    private fun notExpected(): Nothing = throw AssertionError("Unexpected Health Connect call")
}
