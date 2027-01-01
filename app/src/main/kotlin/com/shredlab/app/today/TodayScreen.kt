package com.shredlab.app.today

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shredlab.app.R
import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.usecase.FIRST_TARGET_SITUATION
import com.shredlab.core.domain.usecase.ReviewResult
import com.shredlab.core.domain.usecase.TodayOverview
import com.shredlab.core.rules.Estimate
import com.shredlab.core.rules.MissingData
import com.shredlab.core.rules.ReviewStatus
import com.shredlab.core.rules.TargetNote
import com.shredlab.core.rules.TargetSituation
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun TodayScreen(viewModel: TodayViewModel, onEnterWeight: () -> Unit, onOpenSettings: () -> Unit) {
    val state by viewModel.state.collectAsState()
    TodayContent(
        state = state,
        onEnterWeight = onEnterWeight,
        onOpenSettings = onOpenSettings,
        onAccept = viewModel::accept,
        onRefuse = viewModel::refuse,
    )
}

/** The weight entry stays reachable while [state] is being read. */
@Composable
internal fun TodayContent(
    state: TodayUiState?,
    onEnterWeight: () -> Unit,
    onOpenSettings: () -> Unit,
    onAccept: (Long) -> Unit,
    onRefuse: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(onClick = onEnterWeight) { Text(stringResource(R.string.today_enter_weight)) }
        if (state == null) return@Column
        val overview = state.overview

        Target(overview, onOpenSettings)
        (overview.review as? ReviewResult.Pending)?.let { Proposal(it.target, onAccept, onRefuse) }
        (overview.review as? ReviewResult.Proposed)?.let { Proposal(it.target, onAccept, onRefuse) }
        Weight(overview)
        if (overview.cuttingSince != null) NextReview(overview)
        if (state.neverSynced) Text(stringResource(R.string.today_never_synced))
    }
}

@Composable
private fun Target(overview: TodayOverview, onOpenSettings: () -> Unit) {
    val target = overview.target
    if (target != null) {
        Text(
            stringResource(R.string.today_target, target.caloriesKcal),
            style = MaterialTheme.typography.headlineMedium,
        )
        // A check that keeps the target explains it better than the day it was set.
        Reason((overview.review as? ReviewResult.Kept)?.reason ?: target.reason)
    }
    if (overview.cuttingSince == null) {
        Text(stringResource(R.string.today_no_phase))
        OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.today_open_settings)) }
    }
}

@Composable
private fun Proposal(target: CalorieTarget, onAccept: (Long) -> Unit, onRefuse: (Long) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.today_proposal, target.caloriesKcal),
                style = MaterialTheme.typography.titleLarge,
            )
            Reason(target.reason)
            Button(onClick = { onAccept(target.id) }) { Text(stringResource(R.string.today_accept)) }
            OutlinedButton(onClick = { onRefuse(target.id) }) {
                Text(stringResource(R.string.today_refuse))
            }
        }
    }
}

@Composable
private fun Reason(reason: TargetReason) {
    Text(stringResource(situationText(reason.situation)))
    if (TargetNote.REVIEW_STEP_LIMITED.name in reason.notes) {
        Text(stringResource(R.string.reason_step_limited))
    }
}

/** A code written by an unknown version of the rules still gets a text. */
@StringRes
private fun situationText(situation: String): Int = when (situation) {
    FIRST_TARGET_SITUATION -> R.string.reason_first_target
    TargetSituation.PHASE_START.name -> R.string.reason_phase_start
    TargetSituation.CUTTING_TOO_SLOW.name -> R.string.reason_cutting_too_slow
    TargetSituation.CUTTING_ON_TRACK.name -> R.string.reason_cutting_on_track
    TargetSituation.CUTTING_TOO_FAST.name -> R.string.reason_cutting_too_fast
    else -> R.string.reason_unknown
}

@Composable
private fun Weight(overview: TodayOverview) {
    val weighIn = overview.latestWeighIn
    val kg = weighIn?.weightKg
    if (kg == null) {
        Text(stringResource(R.string.today_no_weigh_in))
    } else {
        Text(stringResource(R.string.today_latest_weigh_in, kg, dateText(weighIn.date)))
    }
    when (val trend = overview.trendKg) {
        is Estimate.Available -> Text(stringResource(R.string.today_trend, trend.value))
        is Estimate.Missing -> {
            Text(stringResource(R.string.today_no_trend))
            trend.data.forEach { MissingText(it) }
        }
    }
}

@Composable
private fun NextReview(overview: TodayOverview) {
    when (val review = overview.review) {
        ReviewResult.NoPhase -> Unit
        is ReviewResult.Pending, is ReviewResult.Proposed ->
            Text(stringResource(R.string.today_review_after_answer))
        // The weight is checked every day once the delay since the last change has passed.
        is ReviewResult.Kept -> NextReviewOn(overview.today.plusDays(1))
        is ReviewResult.NotDue -> when (val status = review.status) {
            is ReviewStatus.TooEarly -> NextReviewOn(status.nextReview)
            is ReviewStatus.PhaseTooRecent -> NextReviewOn(status.nextReview)
            is ReviewStatus.NotEnoughData -> {
                Text(stringResource(R.string.today_review_waits_for_data))
                status.missing.forEach { MissingText(it) }
            }
        }
    }
}

@Composable
private fun NextReviewOn(date: LocalDate) {
    Text(stringResource(R.string.today_next_review, dateText(date)))
}

@Composable
private fun MissingText(missing: MissingData) {
    val text = when (missing) {
        is MissingData.WeighIns -> R.string.today_missing_weigh_ins
        is MissingData.TargetDays -> R.string.today_missing_target_days
    }
    Text(
        stringResource(
            text,
            dateText(missing.from),
            dateText(missing.to),
            missing.found,
            missing.required,
        ),
    )
}

private fun dateText(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
