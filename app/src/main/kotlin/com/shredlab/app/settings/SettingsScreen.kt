package com.shredlab.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shredlab.app.R
import com.shredlab.core.rules.ACCEPTED_TARGET_KCAL
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Only the mode for now: the parameters and the export come later (docs/BACKLOG.md). */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.state.collectAsState()
    state?.let { SettingsContent(it, viewModel::startCutting) }
}

@Composable
internal fun SettingsContent(state: SettingsUiState, onStartCutting: (firstTargetKcal: Int?) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.mode_title), style = MaterialTheme.typography.titleLarge)
        val since = state.cuttingSince
        when {
            since != null -> {
                val date = since.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                Text(stringResource(R.string.mode_cutting_since, date))
                state.targetKcal?.let { Text(stringResource(R.string.mode_target, it)) }
                state.proposedKcal?.let { Text(stringResource(R.string.mode_proposed, it)) }
            }

            state.targetKcal != null -> {
                Text(stringResource(R.string.mode_target, state.targetKcal))
                Button(onClick = { onStartCutting(null) }) {
                    Text(stringResource(R.string.mode_start_cutting))
                }
            }

            else -> FirstLaunch(onStartCutting)
        }
    }
}

@Composable
private fun FirstLaunch(onStartCutting: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val kcal = parseTargetKcal(text)

    Text(stringResource(R.string.mode_first_target_explanation))
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text(stringResource(R.string.mode_first_target_field)) },
        singleLine = true,
        isError = text.isNotEmpty() && kcal == null,
        supportingText = {
            Text(
                stringResource(
                    R.string.mode_first_target_range,
                    ACCEPTED_TARGET_KCAL.first,
                    ACCEPTED_TARGET_KCAL.last,
                ),
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    Button(onClick = { kcal?.let(onStartCutting) }, enabled = kcal != null) {
        Text(stringResource(R.string.mode_start_cutting))
    }
}
