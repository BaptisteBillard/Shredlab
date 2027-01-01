package com.shredlab.core.health

import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.health.connect.client.HealthConnectClient
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HealthConnectAccessTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    @Config(sdk = [28, 33])
    fun healthConnectMissing() = runTest {
        val source = HealthConnectSource(context)

        assertEquals(HealthAvailability.UPDATE_REQUIRED, source.availability())
        assertEquals(emptySet<HealthMetric>(), source.grantedMetrics())
    }

    @Test
    @Config(sdk = [28, 33])
    fun healthConnectTooOld() = runTest {
        installHealthConnect(version = 1)

        assertEquals(HealthAvailability.UPDATE_REQUIRED, HealthConnectSource(context).availability())
    }

    @Test
    @Config(sdk = [28, 33])
    fun healthConnectInstalled() = runTest {
        installHealthConnect(version = Int.MAX_VALUE)

        assertEquals(HealthAvailability.AVAILABLE, HealthConnectSource(context).availability())
    }

    @Test
    fun healthConnectNotSupported() = runTest {
        val source = source(status = HealthConnectClient.SDK_UNAVAILABLE)

        assertEquals(HealthAvailability.UNAVAILABLE, source.availability())
        assertEquals(emptySet<HealthMetric>(), source.grantedMetrics())
    }

    @Test
    fun permissionRefusedOrGranted() = runTest {
        assertEquals(emptySet<HealthMetric>(), source().grantedMetrics())
        assertEquals(setOf(HealthMetric.WEIGHT), source("READ_WEIGHT", "READ_SLEEP").grantedMetrics())
        assertEquals(
            HealthMetric.entries.toSet(),
            source("READ_WEIGHT").grantedMetrics(),
        )
    }

    @Test
    fun healthConnectFailureIsReported() {
        val failure = IOException()
        val source = HealthConnectSource(
            sdkStatus = { HealthConnectClient.SDK_AVAILABLE },
            client = { FakeHealthConnectClient(permissions = { throw failure }) },
        )

        val thrown = assertThrows(HealthSourceException::class.java) { runTest { source.grantedMetrics() } }
        assertEquals(failure, generateSequence<Throwable>(thrown) { it.cause }.last())
    }

    @Test
    fun permissionRequestAsksForTheWeightOnly() {
        val intent = source().permissionRequest().createIntent(context, HealthMetric.entries.toSet())

        assertEquals(
            setOf("READ_WEIGHT").map(::permission).toSet(),
            intent.getStringArrayExtra("androidx.activity.result.contract.extra.PERMISSIONS")?.toSet(),
        )
    }

    @Test
    fun externalScreenDependsOnTheStatus() = runTest {
        assertEquals(
            HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS,
            source().externalScreen()?.action,
        )
        assertEquals(
            "com.google.android.apps.healthdata",
            source(status = HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED)
                .externalScreen()?.data?.getQueryParameter("id"),
        )
        assertNull(source(status = HealthConnectClient.SDK_UNAVAILABLE).externalScreen())
    }

    private fun source(vararg granted: String, status: Int = HealthConnectClient.SDK_AVAILABLE) =
        HealthConnectSource(
            sdkStatus = { status },
            client = { FakeHealthConnectClient(permissions = { granted.map(::permission).toSet() }) },
        )

    private fun permission(name: String) = "android.permission.health.$name"

    private fun installHealthConnect(version: Int) {
        val provider = "com.google.android.apps.healthdata"
        val packageManager = shadowOf(context.packageManager)
        packageManager.installPackage(
            PackageInfo().apply {
                packageName = provider
                longVersionCode = version.toLong()
                applicationInfo = ApplicationInfo().apply {
                    packageName = provider
                    enabled = true
                }
            },
        )
        val service = ComponentName(provider, "$provider.Service")
        packageManager.addServiceIfNotPresent(service)
        packageManager.addIntentFilterForService(
            service,
            IntentFilter("androidx.health.ACTION_BIND_HEALTH_DATA_SERVICE"),
        )
    }
}
