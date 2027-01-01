package com.shredlab.app.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shredlab.core.data.sync.HealthSynchronizer
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.usecase.TargetPlanner
import com.shredlab.core.domain.usecase.TodayOverview
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayUiState(
    val overview: TodayOverview,
    val neverSynced: Boolean,
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val planner: TargetPlanner,
    phases: PhaseRepository,
    targets: CalorieTargetRepository,
    metrics: DailyMetricsRepository,
    synchronizer: HealthSynchronizer,
) : ViewModel() {
    private val refreshes = MutableStateFlow(0)

    /** Null until read. Read again at each change of the stored data. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TodayUiState?> =
        refreshes
            .flatMapLatest {
                val today = LocalDate.now()
                combine(
                    phases.observeCurrent(),
                    targets.observeLatest(),
                    metrics.observe(today.minusYears(1), today),
                ) { _, _, _ -> }
            }
            .conflate()
            .map { planner.overview() }
            .let { overviews ->
                combine(overviews, synchronizer.lastSync) { overview, lastSync ->
                    TodayUiState(overview, neverSynced = lastSync == null)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** The day may have changed while the app was away. */
    fun refresh() {
        refreshes.value++
    }

    fun accept(id: Long) {
        viewModelScope.launch { planner.accept(id) }
    }

    fun refuse(id: Long) {
        viewModelScope.launch { planner.refuse(id) }
    }
}
