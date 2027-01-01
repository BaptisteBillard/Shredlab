package com.shredlab.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.shredlab.core.domain.model.TargetStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE user_id = :userId")
    fun observe(userId: String): Flow<UserProfileEntity?>

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface DailyMetricsDao {
    @Query(
        "SELECT * FROM daily_metrics WHERE user_id = :userId AND date BETWEEN :from AND :to " +
            "ORDER BY date",
    )
    fun observe(userId: String, from: LocalDate, to: LocalDate): Flow<List<DailyMetricsEntity>>

    @Query(
        "SELECT * FROM daily_metrics WHERE user_id = :userId AND weight_kg IS NOT NULL " +
            "ORDER BY date DESC LIMIT 1",
    )
    fun observeLatestMeasured(userId: String): Flow<DailyMetricsEntity?>

    @Upsert(entity = DailyMetricsEntity::class)
    suspend fun upsertMeasured(weights: List<MeasuredWeight>)

    @Upsert(entity = DailyMetricsEntity::class)
    suspend fun upsertManual(weight: ManualWeight)
}

@Dao
interface WorkoutSessionDao {
    @Transaction
    @Query(
        "SELECT * FROM workout_session WHERE user_id = :userId AND date BETWEEN :from AND :to " +
            "ORDER BY date, id",
    )
    fun observe(userId: String, from: LocalDate, to: LocalDate): Flow<List<SessionWithVolumes>>

    @Transaction
    @Query("SELECT * FROM workout_session WHERE user_id = :userId AND id = :id")
    suspend fun get(userId: String, id: Long): SessionWithVolumes?

    /** Deletes the volumes of the session too. */
    @Query("DELETE FROM workout_session WHERE user_id = :userId AND id = :id")
    suspend fun delete(userId: String, id: Long)

    /** Creates the session when its id is 0, replaces it otherwise. Returns its id. */
    @Transaction
    suspend fun save(session: WorkoutSessionEntity, volumes: List<SessionVolumeEntity>): Long {
        val insertedId = upsertSession(session)
        val id = if (session.id == 0L) insertedId else session.id
        deleteVolumes(id)
        insertVolumes(volumes.map { it.copy(sessionId = id) })
        return id
    }

    @Upsert
    suspend fun upsertSession(session: WorkoutSessionEntity): Long

    @Query("DELETE FROM session_volume WHERE session_id = :sessionId")
    suspend fun deleteVolumes(sessionId: Long)

    @Insert
    suspend fun insertVolumes(volumes: List<SessionVolumeEntity>)
}

@Dao
interface PhaseDao {
    @Query(
        "SELECT * FROM phase WHERE user_id = :userId ORDER BY start_date DESC, id DESC LIMIT 1",
    )
    fun observeCurrent(userId: String): Flow<PhaseEntity?>

    @Query("SELECT * FROM phase WHERE user_id = :userId ORDER BY start_date, id")
    fun observeAll(userId: String): Flow<List<PhaseEntity>>

    @Insert
    suspend fun insert(phase: PhaseEntity): Long

    @Insert
    suspend fun insertTarget(target: CalorieTargetEntity)

    @Transaction
    suspend fun start(phase: PhaseEntity, firstTarget: CalorieTargetEntity?): Long {
        val id = insert(phase)
        firstTarget?.let { insertTarget(it) }
        return id
    }
}

@Dao
interface CalorieTargetDao {
    @Query(
        "SELECT * FROM calorie_target WHERE user_id = :userId ORDER BY date DESC, id DESC LIMIT 1",
    )
    fun observeLatest(userId: String): Flow<CalorieTargetEntity?>

    @Query(
        "SELECT * FROM calorie_target WHERE user_id = :userId AND status = 'ACCEPTED' " +
            "ORDER BY decided_on DESC, id DESC LIMIT 1",
    )
    fun observeLatestAccepted(userId: String): Flow<CalorieTargetEntity?>

    @Query(
        "SELECT * FROM calorie_target WHERE user_id = :userId AND status = 'ACCEPTED' " +
            "ORDER BY decided_on, id",
    )
    fun observeAccepted(userId: String): Flow<List<CalorieTargetEntity>>

    @Query(
        "SELECT * FROM calorie_target WHERE user_id = :userId AND decided_on IS NOT NULL " +
            "ORDER BY decided_on DESC, id DESC LIMIT 1",
    )
    fun observeLatestDecided(userId: String): Flow<CalorieTargetEntity?>

    @Insert
    suspend fun insert(target: CalorieTargetEntity): Long

    @Query(
        "UPDATE calorie_target SET status = :status, decided_on = :on " +
            "WHERE user_id = :userId AND id = :id",
    )
    suspend fun decide(userId: String, id: Long, status: TargetStatus, on: LocalDate)
}
