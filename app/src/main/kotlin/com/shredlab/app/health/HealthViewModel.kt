package com.shredlab.app.health

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shredlab.core.data.sync.HealthSynchronizer
import com.shredlab.core.data.sync.SyncResult
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.usecase.TargetPlanner
import com.shredlab.core.health.HealthSource
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthUiState(
    /** Result of the last synchronization since the app was opened, null before the first one. */
    val result: SyncResult? = null,
    val syncing: Boolean = false,
    val lastSync: Instant? = null,
    val latestWeighIn: DailyMetrics? = null,
    /** Opens Health Connect, or its store page. Null when there is nothing to open. */
    val externalScreen: Intent? = null,
)

/** Belongs to the activity: the synchronization at opening and the health screen share its state. */
@HiltViewModel
class HealthViewModel @Inject constructor(
    private val synchronizer: HealthSynchronizer,
    private val source: HealthSource,
    private val planner: TargetPlanner,
    metrics: DailyMetricsRepository,
) : ViewModel() {
    private data class Progress(
        val running: Int = 0,
        val result: SyncResult? = null,
        val externalScreen: Intent? = null,
    )

    private val progress = MutableStateFlow(Progress())

    val state: StateFlow<HealthUiState> =
        combine(progress, synchronizer.lastSync, metrics.observeLatestMeasured()) { progress, last, weighIn ->
            HealthUiState(progress.result, progress.running > 0, last, weighIn, progress.externalScreen)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), HealthUiState())

    fun permissionRequest() = source.permissionRequest()

    fun sync() {
        progress.update { it.copy(running = it.running + 1) }
        viewModelScope.launch {
            val result = synchronizer.sync()
            val screen = source.externalScreen()
            progress.update { Progress(it.running - 1, result, screen) }
            // The daily check of the target, on the latest data, whatever the synchronization gave.
            planner.review()
        }
    }
}
