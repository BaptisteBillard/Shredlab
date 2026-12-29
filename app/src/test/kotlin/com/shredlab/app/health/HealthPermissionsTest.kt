package com.shredlab.app.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.shredlab.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class HealthPermissionsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<PermissionsRationaleActivity>()

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun onlyTheThreeReadPermissionsAreDeclaredAndNoneInDev() {
        val declared = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
            .filter { it.startsWith("android.permission.health.") }
            .toSet()

        val expected = if (context.packageName.endsWith(".dev")) {
            emptySet()
        } else {
            setOf(
                "android.permission.health.READ_NUTRITION",
                "android.permission.health.READ_STEPS",
                "android.permission.health.READ_WEIGHT",
            )
        }
        assertEquals(expected, declared)
    }

    @Test
    fun healthConnectCanOpenTheRationaleOnEveryAndroidVersion() {
        val intents = listOf(
            Intent("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE"),
            Intent("android.intent.action.VIEW_PERMISSION_USAGE")
                .addCategory("android.intent.category.HEALTH_PERMISSIONS"),
        )

        intents.forEach {
            assertNotNull(context.packageManager.resolveActivity(it.setPackage(context.packageName), 0))
        }
    }

    @Test
    fun rationaleExplainsEachMetric() {
        listOf(
            R.string.health_rationale_nutrition,
            R.string.health_rationale_steps,
            R.string.health_rationale_weight,
        ).forEach { composeRule.onNodeWithText(context.getString(it)).assertExists() }
    }
}
