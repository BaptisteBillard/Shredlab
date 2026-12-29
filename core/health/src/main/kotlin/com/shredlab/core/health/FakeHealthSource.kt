package com.shredlab.core.health

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import java.time.Clock
import java.time.LocalDate

/**
 * In-memory source with invented data, for the `dev` flavor and tests. Needs no Health Connect.
 *
 * The history covers [HealthSource.HISTORY_DAYS] days before today, and today.
 */
class FakeHealthSource(
    private val scenario: FakeHealthScenario,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val availability: HealthAvailability = HealthAvailability.AVAILABLE,
    granted: Set<HealthMetric> = HealthMetric.entries.toSet(),
) : HealthSource {
    @Volatile
    private var granted: Set<HealthMetric> = granted

    override suspend fun availability() = availability

    override suspend fun grantedMetrics(): Set<HealthMetric> =
        if (availability == HealthAvailability.AVAILABLE) granted else emptySet()

    /** Grants everything at once, without showing any screen. */
    override fun permissionRequest() =
        object : ActivityResultContract<Set<HealthMetric>, Set<HealthMetric>>() {
            override fun getSynchronousResult(
                context: Context,
                input: Set<HealthMetric>,
            ): SynchronousResult<Set<HealthMetric>> {
                granted = granted + input
                return SynchronousResult(input)
            }

            override fun createIntent(context: Context, input: Set<HealthMetric>) = Intent()

            override fun parseResult(resultCode: Int, intent: Intent?): Set<HealthMetric> = emptySet()
        }

    override suspend fun readDays(from: LocalDate, to: LocalDate): HealthReading {
        require(from <= to) { "from must not be after to" }
        val metrics = grantedMetrics()
        val today = LocalDate.now(clock)
        val days = (HealthSource.HISTORY_DAYS downTo 0)
            .map { daysAgo -> scenario.day(today.minusDays(daysAgo.toLong()), daysAgo) }
            .filter { it.date in from..to }
            .map { day ->
                day.copy(
                    nutrition = day.nutrition.takeIf { HealthMetric.NUTRITION in metrics },
                    steps = day.steps.takeIf { HealthMetric.STEPS in metrics },
                    weightKg = day.weightKg.takeIf { HealthMetric.WEIGHT in metrics },
                )
            }
            .filter { it.nutrition != null || it.steps != null || it.weightKg != null }
        return HealthReading(metrics, days)
    }
}
