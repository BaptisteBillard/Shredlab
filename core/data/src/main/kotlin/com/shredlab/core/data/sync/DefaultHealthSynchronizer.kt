package com.shredlab.core.data.sync

import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.health.HealthAvailability
import com.shredlab.core.health.HealthMetric
import com.shredlab.core.health.HealthSource
import com.shredlab.core.health.HealthSourceException
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class DefaultHealthSynchronizer(
    private val source: HealthSource,
    private val metrics: DailyMetricsRepository,
    private val store: LastSyncStore,
    /** Called at each synchronization: the time zone can change while the app runs. */
    private val clock: () -> Clock = Clock::systemDefaultZone,
) : HealthSynchronizer {
    private val mutex = Mutex()

    override val lastSync = store.lastSync

    override suspend fun sync(): SyncResult = mutex.withLock {
        when (source.availability()) {
            HealthAvailability.UPDATE_REQUIRED -> SyncResult.UPDATE_REQUIRED
            HealthAvailability.UNAVAILABLE -> SyncResult.UNAVAILABLE
            HealthAvailability.AVAILABLE -> try {
                copyWeights()
            } catch (_: HealthSourceException) {
                SyncResult.FAILED
            }
        }
    }

    private suspend fun copyWeights(): SyncResult {
        val now = clock()
        val today = LocalDate.now(now)
        val from = firstDay(today, now)
        val reading = source.readDays(from, today)
        if (HealthMetric.WEIGHT !in reading.metrics) return SyncResult.PERMISSION_MISSING

        // Every day is saved, empty ones included: a weigh-in deleted at the source disappears here.
        val weights = reading.days.associate { it.date to it.weightKg }
        metrics.save(
            generateSequence(from) { it.plusDays(1) }
                .takeWhile { it <= today }
                .map { DailyMetrics(it, weights[it]) }
                .toList(),
        )
        store.save(now.instant())
        return SyncResult.SYNCED
    }

    /** Goes back to the last synchronization when it is older than the usual history: no gap. */
    private suspend fun firstDay(today: LocalDate, clock: Clock): LocalDate {
        val usual = today.minusDays(HealthSource.HISTORY_DAYS.toLong())
        val lastSync = store.lastSync.first()?.atZone(clock.zone)?.toLocalDate() ?: return usual
        return minOf(usual, lastSync)
    }
}
