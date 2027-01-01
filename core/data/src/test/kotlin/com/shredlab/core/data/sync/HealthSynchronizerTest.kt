package com.shredlab.core.data.sync

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.shredlab.core.data.RoomDailyMetricsRepository
import com.shredlab.core.data.db.InMemoryDatabase
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.UserId
import com.shredlab.core.health.HealthAvailability
import com.shredlab.core.health.HealthDay
import com.shredlab.core.health.HealthMetric
import com.shredlab.core.health.HealthReading
import com.shredlab.core.health.HealthSource
import com.shredlab.core.health.HealthSourceException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Made-up values only. */
@RunWith(RobolectricTestRunner::class)
class HealthSynchronizerTest {
    @get:Rule
    val room = InMemoryDatabase()

    @get:Rule
    val folder = TemporaryFolder()

    private val source = StubSource()
    private val repository by lazy {
        RoomDailyMetricsRepository(room.database.dailyMetricsDao(), UserId("me"))
    }
    private val zone = ZoneId.of("Europe/Paris")
    private var now = TODAY.atTime(8, 0).atZone(zone).toInstant()
    private val synchronizer by lazy {
        DefaultHealthSynchronizer(
            source,
            repository,
            LastSyncStore(
                PreferenceDataStoreFactory.create { folder.root.resolve("test.preferences_pb") },
            ),
            clock = { Clock.fixed(now, zone) },
        )
    }

    @Test
    fun `the weight and the date of the synchronization are saved`() = runTest {
        source.weights = mapOf(TODAY.minusDays(1) to 80.5, TODAY to 80.0)
        assertNull(synchronizer.lastSync.first())

        assertEquals(SyncResult.SYNCED, synchronizer.sync())

        assertEquals(source.weights, stored())
        assertEquals(now, synchronizer.lastSync.first())
        assertEquals(DailyMetrics(TODAY, 80.0), repository.observeLatestWeighIn().first())
    }

    @Test
    fun `a second synchronization takes corrections and deletions, without duplicates`() = runTest {
        source.weights = mapOf(TODAY.minusDays(2) to 81.0, TODAY.minusDays(1) to 80.5, TODAY to 80.0)
        synchronizer.sync()
        synchronizer.sync()
        assertEquals(source.weights, stored())

        source.weights = mapOf(TODAY.minusDays(2) to 81.0, TODAY.minusDays(1) to 79.5)
        synchronizer.sync()

        assertEquals(source.weights, stored())
        assertEquals(DailyMetrics(TODAY.minusDays(1), 79.5), repository.observeLatestWeighIn().first())
    }

    @Test
    fun `the last 30 days are read, more after a longer break`() = runTest {
        synchronizer.sync()
        assertEquals(TODAY.minusDays(30) to TODAY, source.lastRange)

        val later = TODAY.plusDays(45)
        now = later.atTime(8, 0).atZone(zone).toInstant()
        synchronizer.sync()
        assertEquals(TODAY to later, source.lastRange)
    }

    @Test
    fun `older days are kept`() = runTest {
        val old = TODAY.minusDays(31)
        repository.save(listOf(DailyMetrics(old, 82.0)))

        synchronizer.sync()

        assertEquals(mapOf(old to 82.0), stored())
    }

    @Test
    fun `nothing changes when the source cannot be read`() = runTest {
        source.weights = mapOf(TODAY to 80.0)
        synchronizer.sync()
        val firstSync = now
        now = now.plusSeconds(3600)

        suspend fun check(expected: SyncResult) {
            assertEquals(expected, synchronizer.sync())
            assertEquals(mapOf(TODAY to 80.0), stored())
            assertEquals(firstSync, synchronizer.lastSync.first())
        }
        source.granted = emptySet()
        check(SyncResult.PERMISSION_MISSING)
        source.failing = true
        check(SyncResult.FAILED)
        source.availability = HealthAvailability.UPDATE_REQUIRED
        check(SyncResult.UPDATE_REQUIRED)
        source.availability = HealthAvailability.UNAVAILABLE
        check(SyncResult.UNAVAILABLE)
    }

    private suspend fun stored(): Map<LocalDate, Double> =
        repository.observe(TODAY.minusYears(1), TODAY).first()
            .mapNotNull { day -> day.weightKg?.let { day.date to it } }
            .toMap()

    private class StubSource : HealthSource {
        var availability = HealthAvailability.AVAILABLE
        var granted = setOf(HealthMetric.WEIGHT)
        var weights = emptyMap<LocalDate, Double>()
        var failing = false
        var lastRange: Pair<LocalDate, LocalDate>? = null

        override suspend fun availability() = availability

        override suspend fun grantedMetrics() = granted

        override suspend fun readDays(from: LocalDate, to: LocalDate): HealthReading {
            if (failing) throw HealthSourceException(IOException())
            lastRange = from to to
            val days = weights.filterKeys { it in from..to }.map { (date, kg) -> HealthDay(date, kg) }
            return HealthReading(granted, if (granted.isEmpty()) emptyList() else days)
        }

        override suspend fun externalScreen(): Intent? = null

        override fun permissionRequest() =
            object : ActivityResultContract<Set<HealthMetric>, Set<HealthMetric>>() {
                override fun createIntent(context: Context, input: Set<HealthMetric>) = Intent()

                override fun parseResult(resultCode: Int, intent: Intent?) = granted
            }
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 3, 30)
    }
}
