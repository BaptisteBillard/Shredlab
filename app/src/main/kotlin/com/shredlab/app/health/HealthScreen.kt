package com.shredlab.app.health

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shredlab.app.R
import com.shredlab.core.data.sync.SyncResult
import com.shredlab.core.health.HealthMetric
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HealthScreen(viewModel: HealthViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val contract = remember(viewModel) { viewModel.permissionRequest() }
    // Whatever the answer, a synchronization shows the new state.
    val permissionLauncher = rememberLauncherForActivityResult(contract) { viewModel.sync() }

    HealthContent(
        state = state,
        onSync = viewModel::sync,
        onRequestPermission = { permissionLauncher.launch(HealthMetric.entries.toSet()) },
        onOpenExternalScreen = {
            try {
                state.externalScreen?.let(context::startActivity)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.health_open_failed, Toast.LENGTH_LONG).show()
            }
        },
    )
}

@Composable
internal fun HealthContent(
    state: HealthUiState,
    onSync: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenExternalScreen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(state.result.title), style = MaterialTheme.typography.titleLarge)
        state.result?.let { Text(stringResource(it.explanation)) }
        Text(lastSyncText(state))
        Text(latestWeighInText(state))

        if (state.result == SyncResult.PERMISSION_MISSING) {
            Button(onClick = onRequestPermission) { Text(stringResource(R.string.health_allow)) }
        }
        if (state.result == SyncResult.SYNCED || state.result == SyncResult.FAILED) {
            Button(onClick = onSync, enabled = !state.syncing) {
                Text(stringResource(if (state.syncing) R.string.health_syncing else R.string.health_sync))
            }
        }
        if (state.externalScreen != null) {
            val label = when (state.result) {
                SyncResult.UPDATE_REQUIRED -> R.string.health_install
                else -> R.string.health_open
            }
            OutlinedButton(onClick = onOpenExternalScreen) { Text(stringResource(label)) }
        }
    }
}

@get:StringRes
private val SyncResult?.title: Int
    get() = when (this) {
        null -> R.string.health_checking
        SyncResult.SYNCED -> R.string.health_synced
        SyncResult.UPDATE_REQUIRED -> R.string.health_update_required
        SyncResult.UNAVAILABLE -> R.string.health_unavailable
        SyncResult.PERMISSION_MISSING -> R.string.health_permission_missing
        SyncResult.FAILED -> R.string.health_failed
    }

@get:StringRes
private val SyncResult.explanation: Int
    get() = when (this) {
        SyncResult.SYNCED -> R.string.health_synced_text
        SyncResult.UPDATE_REQUIRED -> R.string.health_update_required_text
        SyncResult.UNAVAILABLE -> R.string.health_unavailable_text
        SyncResult.PERMISSION_MISSING -> R.string.health_permission_missing_text
        SyncResult.FAILED -> R.string.health_failed_text
    }

@Composable
private fun lastSyncText(state: HealthUiState): String {
    val lastSync = state.lastSync ?: return stringResource(R.string.health_never_synced)
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    return stringResource(
        R.string.health_last_sync,
        lastSync.atZone(ZoneId.systemDefault()).format(format),
    )
}

@Composable
private fun latestWeighInText(state: HealthUiState): String {
    val weighIn = state.latestWeighIn
    val kg = weighIn?.measuredWeightKg ?: return stringResource(R.string.health_no_weigh_in)
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    return stringResource(R.string.health_latest_weigh_in, kg, weighIn.date.format(format))
}
