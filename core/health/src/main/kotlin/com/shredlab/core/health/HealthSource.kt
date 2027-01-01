package com.shredlab.core.health

import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import java.time.LocalDate

/** The only way to access health data in the app. */
interface HealthSource {
    suspend fun availability(): HealthAvailability

    /**
     * Metrics the user currently allows, none if the source is not available. Can change at any time,
     * outside the app.
     *
     * @throws HealthSourceException if the source fails while answering.
     */
    suspend fun grantedMetrics(): Set<HealthMetric>

    /**
     * Asks the user for read access. The result holds the granted metrics among the requested ones.
     * Only launch it when [availability] is [HealthAvailability.AVAILABLE].
     */
    fun permissionRequest(): ActivityResultContract<Set<HealthMetric>, Set<HealthMetric>>

    /**
     * Reads the days from [from] to [to], both included.
     *
     * Metrics that are not granted are skipped, not reported as errors: see [HealthReading.metrics].
     *
     * @throws HealthSourceException if the source fails while reading.
     */
    suspend fun readDays(from: LocalDate, to: LocalDate): HealthReading

    /**
     * Screen outside the app where the user can fix the current [availability]: install or update the
     * provider, or change its settings. Null when there is none.
     */
    suspend fun externalScreen(): Intent?

    companion object {
        /** Without an extra permission, a source gives access to this many days before the authorization. */
        const val HISTORY_DAYS = 30
    }
}

enum class HealthAvailability {
    AVAILABLE,

    /** The health provider must be installed or updated. */
    UPDATE_REQUIRED,

    /** This device or this user profile cannot provide health data. */
    UNAVAILABLE,
}

/** One metric = one read permission. */
enum class HealthMetric { WEIGHT }

/** The source failed. The message never contains health data. */
class HealthSourceException(cause: Throwable) : Exception("Health source call failed", cause)
