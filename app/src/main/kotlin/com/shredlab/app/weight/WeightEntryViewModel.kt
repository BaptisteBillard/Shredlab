package com.shredlab.app.weight

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shredlab.core.domain.repository.DailyMetricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeightEntryUiState(
    val date: LocalDate,
    /** Read from the health source. */
    val measuredKg: Double? = null,
    /** Entered earlier by the user. */
    val manualKg: Double? = null,
)

/** The weight of one day. Belongs to the activity, so [open] starts again from today. */
@HiltViewModel
class WeightEntryViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val metrics: DailyMetricsRepository,
) : ViewModel() {
    /** Null until the day is read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<WeightEntryUiState?> =
        savedState.getStateFlow<String?>(DATE, null)
            .map { it?.let(LocalDate::parse) ?: LocalDate.now() }
            .flatMapLatest { date ->
                metrics.observe(date, date).map { days ->
                    val day = days.firstOrNull()
                    WeightEntryUiState(date, day?.measuredWeightKg, day?.manualWeightKg)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun open() = selectDate(LocalDate.now())

    /** Ignores future dates, which the calendar does not offer. */
    fun selectDate(date: LocalDate) {
        if (date <= LocalDate.now()) savedState[DATE] = date.toString()
    }

    fun save(date: LocalDate, kg: Double) {
        viewModelScope.launch { metrics.saveManual(date, kg) }
    }

    fun delete(date: LocalDate) {
        viewModelScope.launch { metrics.saveManual(date, null) }
    }

    private companion object {
        const val DATE = "date"
    }
}
