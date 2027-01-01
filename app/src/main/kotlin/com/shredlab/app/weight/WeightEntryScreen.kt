package com.shredlab.app.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.shredlab.core.rules.ACCEPTED_WEIGHT_KG
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun WeightEntryScreen(viewModel: WeightEntryViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsState()
    state?.let { day ->
        WeightEntryContent(
            state = day,
            onSelectDate = viewModel::selectDate,
            onSave = { kg ->
                viewModel.save(day.date, kg)
                onDone()
            },
            onDelete = {
                viewModel.delete(day.date)
                onDone()
            },
        )
    }
}

@Composable
internal fun WeightEntryContent(
    state: WeightEntryUiState,
    onSelectDate: (LocalDate) -> Unit,
    onSave: (Double) -> Unit,
    onDelete: () -> Unit,
) {
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    // Another day, or another stored weight, starts from what is stored.
    var text by rememberSaveable(state.date.toString(), state.manualKg) {
        mutableStateOf(state.manualKg?.let { weightText(it) }.orEmpty())
    }
    val kg = parseWeightKg(text)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedButton(onClick = { choosingDate = true }) {
            val date = state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            Text(stringResource(R.string.weight_entry_date, date))
        }
        Text(
            state.measuredKg?.let { stringResource(R.string.weight_entry_measured, it) }
                ?: stringResource(R.string.weight_entry_not_measured),
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.weight_entry_field)) },
            singleLine = true,
            isError = text.isNotEmpty() && kg == null,
            supportingText = {
                Text(
                    stringResource(
                        R.string.weight_entry_range,
                        ACCEPTED_WEIGHT_KG.start.toInt(),
                        ACCEPTED_WEIGHT_KG.endInclusive.toInt(),
                    ),
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Text(stringResource(R.string.weight_entry_explanation))
        Button(onClick = { kg?.let(onSave) }, enabled = kg != null) {
            Text(stringResource(R.string.weight_entry_save))
        }
        if (state.manualKg != null) {
            OutlinedButton(onClick = onDelete) { Text(stringResource(R.string.weight_entry_delete)) }
        }
    }

    if (choosingDate) {
        PastDatePicker(
            selected = state.date,
            onSelect = {
                choosingDate = false
                onSelectDate(it)
            },
            onDismiss = { choosingDate = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDatePicker(selected: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = selected.toUtcMillis(),
        selectableDates = UntilToday,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { picker.selectedDateMillis?.let { onSelect(utcDate(it)) } },
                enabled = picker.selectedDateMillis != null,
            ) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) { DatePicker(picker) }
}

@OptIn(ExperimentalMaterial3Api::class)
internal object UntilToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = utcDate(utcTimeMillis) <= LocalDate.now()

    override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
}

// The calendar gives each day as midnight UTC, whatever the time zone of the phone.
internal fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun utcDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
