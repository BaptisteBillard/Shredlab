package com.shredlab.app.di

import android.content.Context
import com.shredlab.core.health.HealthAvailability
import com.shredlab.core.health.HealthMetric
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Robolectric devices have no Health Connect. */
@RunWith(RobolectricTestRunner::class)
class DevHealthSourceTest {
    private val source = HealthSourceModule.healthSource()

    @Test
    fun worksWithoutHealthConnect() = runTest {
        val today = LocalDate.now()

        assertEquals(HealthAvailability.AVAILABLE, source.availability())
        assertTrue(source.readDays(today.minusDays(7), today).days.isNotEmpty())
    }

    @Test
    fun permissionRequestAnswersWithoutAnyScreen() {
        val context: Context = RuntimeEnvironment.getApplication()
        val requested = setOf(HealthMetric.WEIGHT)

        assertEquals(requested, source.permissionRequest().getSynchronousResult(context, requested)?.value)
    }
}
