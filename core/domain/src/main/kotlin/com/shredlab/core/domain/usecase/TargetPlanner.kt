package com.shredlab.core.domain.usecase

import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.model.toParameters
import com.shredlab.core.domain.model.toValues
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.repository.UserProfileRepository
import com.shredlab.core.rules.ACCEPTED_TARGET_KCAL
import com.shredlab.core.rules.DayData
import com.shredlab.core.rules.Estimate
import com.shredlab.core.rules.Mode
import com.shredlab.core.rules.RULES_VERSION
import com.shredlab.core.rules.ReviewOutcome
import com.shredlab.core.rules.ReviewStatus
import com.shredlab.core.rules.RuleSet
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.shredlab.core.rules.CalorieTarget as ComputedTarget

/** Reason of the target typed by the user at the first launch: no rule computed it. */
const val FIRST_TARGET_SITUATION = "FIRST_TARGET"

enum class StartResult {
    STARTED,

    ALREADY_CUTTING,

    /** First launch: the target typed by the user is missing or not plausible. */
    INVALID_TARGET,
}

/** What a review found. Only [Proposed] saves something. */
sealed interface ReviewResult {
    /** No phase with a target to follow. */
    data object NoPhase : ReviewResult

    /** An earlier proposal still waits for the answer of the user. */
    data class Pending(val target: CalorieTarget) : ReviewResult

    data class Proposed(val target: CalorieTarget) : ReviewResult

    /** The rules keep the current target, for the reason given. Nothing to accept. */
    data class Kept(val caloriesKcal: Int, val reason: TargetReason) : ReviewResult

    /** No review today: too early, or data is missing. */
    data class NotDue(val status: ReviewStatus.Blocked) : ReviewResult
}

/** What the Today screen shows. */
data class TodayOverview(
    val review: ReviewResult,
    /** Null when cutting has not started. */
    val cuttingSince: LocalDate?,
    /** The target to follow, null before the first one. */
    val target: CalorieTarget?,
    val trendKg: Estimate<Double>,
    /** The most recent weigh-in among the days the rules look at. */
    val latestWeighIn: DailyMetrics?,
    val today: LocalDate,
)

/**
 * Gathers the data, calls the rules and saves what they propose. No target is computed here.
 * Use a single instance: it keeps two calls from saving the same thing twice.
 */
class TargetPlanner(
    private val phases: PhaseRepository,
    private val targets: CalorieTargetRepository,
    private val metrics: DailyMetricsRepository,
    private val profile: UserProfileRepository,
    /** Called at each use: the time zone can change while the app runs. */
    private val clock: () -> Clock = Clock::systemDefaultZone,
) {
    private val mutex = Mutex()

    /**
     * Starts cutting today. With a target to follow already, the rules propose a lower one, which
     * the user accepts or refuses, and [firstTargetKcal] is ignored. At the first launch,
     * [firstTargetKcal] applies as typed.
     */
    suspend fun startCutting(firstTargetKcal: Int? = null): StartResult = mutex.withLock {
        if (phases.observeCurrent().first()?.mode == Mode.CUTTING) {
            return StartResult.ALREADY_CUTTING
        }
        val today = LocalDate.now(clock())
        val rules = rules()
        val current = targets.observeLatestAccepted().first()
        val target = if (current != null) {
            proposal(rules.cutting.start(current.caloriesKcal), today)
        } else {
            if (firstTargetKcal == null || firstTargetKcal !in ACCEPTED_TARGET_KCAL) {
                return StartResult.INVALID_TARGET
            }
            CalorieTarget(
                date = today,
                caloriesKcal = firstTargetKcal,
                status = TargetStatus.ACCEPTED,
                decidedOn = today,
                reason = TargetReason(FIRST_TARGET_SITUATION),
                rulesVersion = RULES_VERSION,
                parameters = rules.parameters.toValues(),
            )
        }
        val reference = rules.weightTrend.trend(days(rules, today), today)
        phases.start(
            Phase(
                mode = Mode.CUTTING,
                startDate = today,
                referenceWeightKg = (reference as? Estimate.Available)?.value,
            ),
            target,
        )
        StartResult.STARTED
    }

    /** The daily check. Calling it again the same day does not save anything twice. */
    suspend fun review(): ReviewResult = mutex.withLock {
        val phase = phases.observeCurrent().first()
        if (phase?.mode != Mode.CUTTING) return ReviewResult.NoPhase

        val latest = targets.observeLatest().first()
        if (latest?.status == TargetStatus.PROPOSED && latest.date >= phase.startDate) {
            return ReviewResult.Pending(latest)
        }
        val current = targets.observeLatestAccepted().first() ?: return ReviewResult.NoPhase

        val today = LocalDate.now(clock())
        val rules = rules()
        val outcome = rules.cutting.review(
            days = days(rules, today),
            currentTargetKcal = current.caloriesKcal,
            phaseStart = phase.startDate,
            lastChange = targets.observeLatestDecided().first()?.decidedOn,
            today = today,
        )
        when (outcome) {
            is ReviewOutcome.Unchanged -> ReviewResult.NotDue(outcome.status)
            is ReviewOutcome.Reviewed -> {
                val target = proposal(outcome.target, today)
                if (target.caloriesKcal == current.caloriesKcal) {
                    ReviewResult.Kept(target.caloriesKcal, target.reason)
                } else {
                    ReviewResult.Proposed(target.copy(id = targets.add(target)))
                }
            }
        }
    }

    /** Runs the daily check, then gathers what it was based on. */
    suspend fun overview(): TodayOverview {
        val review = review()
        val today = LocalDate.now(clock())
        val rules = rules()
        val history = metrics.observe(firstDay(rules, today), today).first()
        return TodayOverview(
            review = review,
            cuttingSince = phases.observeCurrent().first()?.takeIf { it.mode == Mode.CUTTING }?.startDate,
            target = targets.observeLatestAccepted().first(),
            trendKg = rules.weightTrend.trend(days(rules, today), today),
            latestWeighIn = history.lastOrNull { it.weightKg != null },
            today = today,
        )
    }

    /** The user follows the proposed target from today on. Ignored once it is answered. */
    suspend fun accept(id: Long) = answer(id) { today -> targets.accept(id, today) }

    /** The user keeps the current target. Ignored once the proposal is answered. */
    suspend fun refuse(id: Long) = answer(id) { today -> targets.refuse(id, today) }

    private suspend fun answer(id: Long, save: suspend (LocalDate) -> Unit) = mutex.withLock {
        val latest = targets.observeLatest().first()
        if (latest?.id == id && latest.status == TargetStatus.PROPOSED) save(LocalDate.now(clock()))
    }

    private suspend fun rules() =
        RuleSet(profile.observe().first().parameterOverrides.toParameters())

    /**
     * The days the rules look at. The intake of each one is the target accepted last on or before
     * that day.
     */
    private suspend fun days(rules: RuleSet, today: LocalDate): List<DayData> {
        val from = firstDay(rules, today)
        val weights = metrics.observe(from, today).first().associate { it.date to it.weightKg }
        val accepted = targets.observeAccepted().first()
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { it <= today }
            .map { date ->
                val inForce = accepted.lastOrNull { target -> target.decidedOn?.let { it <= date } == true }
                DayData(date, inForce?.caloriesKcal, weights[date])
            }
            .toList()
    }

    /** First day of the history the rules need. */
    private fun firstDay(rules: RuleSet, today: LocalDate): LocalDate {
        val parameters = rules.parameters
        val history = maxOf(
            parameters.observationWindowDays + parameters.trendWindowDays,
            parameters.stabilityWindowDays,
        )
        return today.minusDays(history.toLong())
    }

    private fun proposal(computed: ComputedTarget, today: LocalDate) = CalorieTarget(
        date = today,
        caloriesKcal = computed.caloriesKcal,
        status = TargetStatus.PROPOSED,
        reason = TargetReason(
            computed.reason.situation.name,
            computed.reason.notes.map { it.name }.toSet(),
        ),
        rulesVersion = computed.rulesVersion,
        parameters = computed.parameters.toValues(),
    )
}
