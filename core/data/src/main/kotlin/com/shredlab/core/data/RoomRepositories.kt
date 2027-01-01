package com.shredlab.core.data

import com.shredlab.core.data.db.CalorieTargetDao
import com.shredlab.core.data.db.DailyMetricsDao
import com.shredlab.core.data.db.ManualWeight
import com.shredlab.core.data.db.MeasuredWeight
import com.shredlab.core.data.db.PhaseDao
import com.shredlab.core.data.db.UserProfileDao
import com.shredlab.core.data.db.WorkoutSessionDao
import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.model.UserId
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.model.WorkoutSession
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.repository.UserProfileRepository
import com.shredlab.core.domain.repository.WorkoutSessionRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomUserProfileRepository @Inject constructor(
    private val dao: UserProfileDao,
    private val userId: UserId,
) : UserProfileRepository {
    override fun observe(): Flow<UserProfile> =
        dao.observe(userId.value).map { it?.toDomain() ?: UserProfile() }

    override suspend fun save(profile: UserProfile) = dao.upsert(profile.toEntity(userId))
}

internal class RoomDailyMetricsRepository @Inject constructor(
    private val dao: DailyMetricsDao,
    private val userId: UserId,
) : DailyMetricsRepository {
    override fun observe(from: LocalDate, to: LocalDate): Flow<List<DailyMetrics>> =
        dao.observe(userId.value, from, to).map { days -> days.map { it.toDomain() } }

    override fun observeLatestMeasured(): Flow<DailyMetrics?> =
        dao.observeLatestMeasured(userId.value).map { it?.toDomain() }

    override suspend fun saveMeasured(weights: Map<LocalDate, Double?>) =
        dao.upsertMeasured(weights.map { (date, kg) -> MeasuredWeight(userId.value, date, kg) })

    override suspend fun saveManual(date: LocalDate, weightKg: Double?) =
        dao.upsertManual(ManualWeight(userId.value, date, weightKg))
}

internal class RoomWorkoutSessionRepository @Inject constructor(
    private val dao: WorkoutSessionDao,
    private val userId: UserId,
) : WorkoutSessionRepository {
    override fun observe(from: LocalDate, to: LocalDate): Flow<List<WorkoutSession>> =
        dao.observe(userId.value, from, to).map { sessions -> sessions.map { it.toDomain() } }

    override suspend fun get(id: Long): WorkoutSession? = dao.get(userId.value, id)?.toDomain()

    override suspend fun save(session: WorkoutSession): Long =
        dao.save(session.toEntity(userId), session.toVolumes(userId))

    override suspend fun delete(id: Long) = dao.delete(userId.value, id)
}

internal class RoomPhaseRepository @Inject constructor(
    private val dao: PhaseDao,
    private val userId: UserId,
) : PhaseRepository {
    override fun observeCurrent(): Flow<Phase?> =
        dao.observeCurrent(userId.value).map { it?.toDomain() }

    override fun observeAll(): Flow<List<Phase>> =
        dao.observeAll(userId.value).map { phases -> phases.map { it.toDomain() } }

    override suspend fun start(phase: Phase, firstTarget: CalorieTarget?): Long =
        dao.start(phase.toEntity(userId), firstTarget?.toEntity(userId))
}

internal class RoomCalorieTargetRepository @Inject constructor(
    private val dao: CalorieTargetDao,
    private val userId: UserId,
) : CalorieTargetRepository {
    override fun observeLatest(): Flow<CalorieTarget?> =
        dao.observeLatest(userId.value).map { it?.toDomain() }

    override fun observeLatestAccepted(): Flow<CalorieTarget?> =
        dao.observeLatestAccepted(userId.value).map { it?.toDomain() }

    override fun observeAccepted(): Flow<List<CalorieTarget>> =
        dao.observeAccepted(userId.value).map { targets -> targets.map { it.toDomain() } }

    override fun observeLatestDecided(): Flow<CalorieTarget?> =
        dao.observeLatestDecided(userId.value).map { it?.toDomain() }

    override suspend fun add(target: CalorieTarget): Long = dao.insert(target.toEntity(userId))

    override suspend fun accept(id: Long, on: LocalDate) =
        dao.decide(userId.value, id, TargetStatus.ACCEPTED, on)

    override suspend fun refuse(id: Long, on: LocalDate) =
        dao.decide(userId.value, id, TargetStatus.REJECTED, on)
}
