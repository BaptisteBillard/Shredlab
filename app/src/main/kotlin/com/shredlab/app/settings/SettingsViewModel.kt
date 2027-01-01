package com.shredlab.app.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.usecase.TargetPlanner
import com.shredlab.core.rules.Mode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Null when cutting has not started. */
    val cuttingSince: LocalDate? = null,
    /** The target to follow, null before the first one. */
    val targetKcal: Int? = null,
    /** Proposed, and not yet accepted or refused. */
    val proposedKcal: Int? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val planner: TargetPlanner,
    phases: PhaseRepository,
    targets: CalorieTargetRepository,
) : ViewModel() {
    /** Null until read. */
    val state: StateFlow<SettingsUiState?> =
        combine(
            phases.observeCurrent(),
            targets.observeLatestAccepted(),
            targets.observeLatest(),
        ) { phase, accepted, latest ->
            SettingsUiState(
                cuttingSince = phase?.takeIf { it.mode == Mode.CUTTING }?.startDate,
                targetKcal = accepted?.caloriesKcal,
                proposedKcal = latest?.takeIf { it.status == TargetStatus.PROPOSED }?.caloriesKcal,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** [firstTargetKcal] is needed at the first launch only. */
    fun startCutting(firstTargetKcal: Int?) {
        viewModelScope.launch { planner.startCutting(firstTargetKcal) }
    }
}
