package com.shredlab.core.domain.usecase

import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.repository.UserProfileRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class FakeTargets : CalorieTargetRepository {
    val all = mutableListOf<CalorieTarget>()

    private val accepted
        get() = all.filter { it.status == TargetStatus.ACCEPTED }
            .sortedWith(compareBy<CalorieTarget> { it.decidedOn }.thenBy { it.id })

    override fun observeLatest(): Flow<CalorieTarget?> =
        flow { emit(all.maxWithOrNull(compareBy<CalorieTarget> { it.date }.thenBy { it.id })) }

    override fun observeLatestAccepted(): Flow<CalorieTarget?> = flow { emit(accepted.lastOrNull()) }

    override fun observeAccepted(): Flow<List<CalorieTarget>> = flow { emit(accepted) }

    override fun observeLatestDecided(): Flow<CalorieTarget?> = flow {
        emit(
            all.filter { it.decidedOn != null }
                .maxWithOrNull(compareBy<CalorieTarget> { it.decidedOn }.thenBy { it.id }),
        )
    }

    override suspend fun add(target: CalorieTarget): Long {
        val id = all.size + 1L
        all += target.copy(id = id)
        return id
    }

    override suspend fun accept(id: Long, on: LocalDate) = decide(id, TargetStatus.ACCEPTED, on)

    override suspend fun refuse(id: Long, on: LocalDate) = decide(id, TargetStatus.REJECTED, on)

    private fun decide(id: Long, status: TargetStatus, on: LocalDate) {
        all.replaceAll { if (it.id == id) it.copy(status = status, decidedOn = on) else it }
    }
}

class FakePhases(private val targets: FakeTargets) : PhaseRepository {
    val all = mutableListOf<Phase>()

    override fun observeCurrent(): Flow<Phase?> = flow { emit(all.lastOrNull()) }

    override fun observeAll(): Flow<List<Phase>> = flow { emit(all.toList()) }

    override suspend fun start(phase: Phase, firstTarget: CalorieTarget?): Long {
        val id = all.size + 1L
        all += phase.copy(id = id)
        firstTarget?.let { targets.add(it) }
        return id
    }
}

class FakeMetrics : DailyMetricsRepository {
    val weights = mutableMapOf<LocalDate, Double>()

    override fun observe(from: LocalDate, to: LocalDate): Flow<List<DailyMetrics>> = flow {
        emit(
            weights.filterKeys { it in from..to }.toSortedMap()
                .map { (date, kg) -> DailyMetrics(date, measuredWeightKg = kg) },
        )
    }

    override fun observeLatestMeasured(): Flow<DailyMetrics?> = flowOf(null)

    override suspend fun saveMeasured(weights: Map<LocalDate, Double?>) = error("Not used")

    override suspend fun saveManual(date: LocalDate, weightKg: Double?) = error("Not used")
}

class FakeProfile(var profile: UserProfile = UserProfile()) : UserProfileRepository {
    override fun observe(): Flow<UserProfile> = flow { emit(profile) }

    override suspend fun save(profile: UserProfile) {
        this.profile = profile
    }
}
