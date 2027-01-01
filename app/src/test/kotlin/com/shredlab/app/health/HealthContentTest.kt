package com.shredlab.app.health

import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.shredlab.app.R
import com.shredlab.core.data.sync.SyncResult
import com.shredlab.core.domain.model.DailyMetrics
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HealthContentTest {
    /** The rationale activity is only a host here: its content is replaced. */
    @get:Rule
    val composeRule = createAndroidComposeRule<PermissionsRationaleActivity>()

    private var state by mutableStateOf(HealthUiState())
    private val clicks = mutableListOf<String>()

    @Before
    fun show() {
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                HealthContent(
                    state = state,
                    onSync = { clicks += "sync" },
                    onRequestPermission = { clicks += "permission" },
                    onOpenExternalScreen = { clicks += "external" },
                )
            }
        }
    }

    @Test
    fun nothingIsOfferedBeforeTheFirstResult() {
        assertShown(R.string.health_checking, R.string.health_never_synced, R.string.health_no_weigh_in)
        assertHidden(R.string.health_sync, R.string.health_allow, R.string.health_open)
    }

    @Test
    fun syncedShowsTheLastWeighInAndCanSyncAgain() {
        update(
            HealthUiState(
                result = SyncResult.SYNCED,
                lastSync = Instant.parse("2026-03-30T08:00:00Z"),
                latestWeighIn = DailyMetrics(LocalDate.of(2026, 3, 30), 80.0),
                externalScreen = Intent(),
            ),
        )
        assertShown(R.string.health_synced)
        assertHidden(R.string.health_never_synced, R.string.health_no_weigh_in, R.string.health_allow)
        click(R.string.health_sync)
        click(R.string.health_open)
        assertEquals(listOf("sync", "external"), clicks)
    }

    @Test
    fun syncButtonIsDisabledWhileSyncing() {
        update(HealthUiState(result = SyncResult.SYNCED, syncing = true))
        composeRule.onNodeWithText(text(R.string.health_syncing)).assertIsNotEnabled()
    }

    @Test
    fun missingPermissionCanBeRequested() {
        update(HealthUiState(result = SyncResult.PERMISSION_MISSING, externalScreen = Intent()))
        assertShown(R.string.health_permission_missing, R.string.health_open)
        assertHidden(R.string.health_sync)
        click(R.string.health_allow)
        assertEquals(listOf("permission"), clicks)
    }

    @Test
    fun missingProviderCanBeInstalled() {
        update(HealthUiState(result = SyncResult.UPDATE_REQUIRED, externalScreen = Intent()))
        assertShown(R.string.health_update_required)
        assertHidden(R.string.health_sync, R.string.health_allow, R.string.health_open)
        click(R.string.health_install)
        assertEquals(listOf("external"), clicks)
    }

    @Test
    fun unsupportedDeviceOffersNothing() {
        update(HealthUiState(result = SyncResult.UNAVAILABLE))
        assertShown(R.string.health_unavailable)
        assertHidden(
            R.string.health_sync,
            R.string.health_allow,
            R.string.health_open,
            R.string.health_install,
        )
    }

    @Test
    fun failureCanBeRetried() {
        update(HealthUiState(result = SyncResult.FAILED))
        assertShown(R.string.health_failed)
        click(R.string.health_sync)
        assertEquals(listOf("sync"), clicks)
    }

    private fun update(new: HealthUiState) {
        composeRule.runOnUiThread { state = new }
        composeRule.waitForIdle()
    }

    private fun assertShown(vararg ids: Int) =
        ids.forEach { composeRule.onNodeWithText(text(it)).assertExists() }

    private fun assertHidden(vararg ids: Int) =
        ids.forEach { composeRule.onNodeWithText(text(it)).assertDoesNotExist() }

    private fun click(id: Int) {
        composeRule.onNodeWithText(text(id)).performClick()
    }

    private fun text(id: Int) = composeRule.activity.getString(id)
}
