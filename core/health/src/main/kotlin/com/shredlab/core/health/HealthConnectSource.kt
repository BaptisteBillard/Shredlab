package com.shredlab.core.health

import android.content.Context
import android.content.Intent
import android.os.RemoteException
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

/** Reads Health Connect. The status is checked at each call: the user can install or update it meanwhile. */
class HealthConnectSource internal constructor(
    private val sdkStatus: () -> Int,
    private val client: () -> HealthConnectClient,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : HealthSource {
    constructor(context: Context) : this(
        sdkStatus = { HealthConnectClient.getSdkStatus(context) },
        client = { HealthConnectClient.getOrCreate(context) },
    )

    override suspend fun availability(): HealthAvailability = when (sdkStatus()) {
        HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthAvailability.UPDATE_REQUIRED
        else -> HealthAvailability.UNAVAILABLE
    }

    override suspend fun grantedMetrics(): Set<HealthMetric> {
        if (availability() != HealthAvailability.AVAILABLE) return emptySet()
        return calling { client().permissionController.getGrantedPermissions() }.toMetrics()
    }

    override fun permissionRequest(): ActivityResultContract<Set<HealthMetric>, Set<HealthMetric>> =
        PermissionRequest()

    override suspend fun readDays(from: LocalDate, to: LocalDate): HealthReading {
        require(from <= to) { "from must not be after to" }
        val metrics = grantedMetrics()
        if (metrics.isEmpty()) return HealthReading(emptySet(), emptyList())
        return calling {
            val reader = HealthConnectReader(client(), zone(), from, to)
            val nutrition = if (HealthMetric.NUTRITION in metrics) reader.nutrition() else emptyMap()
            val steps = if (HealthMetric.STEPS in metrics) reader.steps() else emptyMap()
            val weights = if (HealthMetric.WEIGHT in metrics) reader.firstWeightsKg() else emptyMap()
            HealthReading(
                metrics = metrics,
                days = (nutrition.keys + steps.keys + weights.keys).sorted().map { date ->
                    HealthDay(date, nutrition[date], steps[date], weights[date])
                },
            )
        }
    }

    private inline fun <T> calling(block: () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: RemoteException) {
            throw HealthSourceException(e)
        } catch (e: IOException) {
            throw HealthSourceException(e)
        } catch (e: SecurityException) {
            // Permission removed between the check and the read.
            throw HealthSourceException(e)
        } catch (e: IllegalStateException) {
            throw HealthSourceException(e)
        }
}

private val HealthMetric.permission: String
    get() = HealthPermission.getReadPermission(
        when (this) {
            HealthMetric.NUTRITION -> NutritionRecord::class
            HealthMetric.STEPS -> StepsRecord::class
            HealthMetric.WEIGHT -> WeightRecord::class
        },
    )

private fun Set<String>.toMetrics(): Set<HealthMetric> =
    HealthMetric.entries.filter { it.permission in this }.toSet()

/** The Health Connect request, with metrics instead of permission names. */
private class PermissionRequest : ActivityResultContract<Set<HealthMetric>, Set<HealthMetric>>() {
    private val delegate = PermissionController.createRequestPermissionResultContract()

    override fun createIntent(context: Context, input: Set<HealthMetric>): Intent =
        delegate.createIntent(context, input.toPermissions())

    override fun getSynchronousResult(
        context: Context,
        input: Set<HealthMetric>,
    ): SynchronousResult<Set<HealthMetric>>? =
        delegate.getSynchronousResult(context, input.toPermissions())
            ?.let { SynchronousResult(it.value.toMetrics()) }

    override fun parseResult(resultCode: Int, intent: Intent?): Set<HealthMetric> =
        delegate.parseResult(resultCode, intent).toMetrics()

    private fun Set<HealthMetric>.toPermissions() = map { it.permission }.toSet()
}
