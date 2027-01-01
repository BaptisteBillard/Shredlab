package com.shredlab.core.domain.repository

import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.model.WorkoutSession
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

// Every repository reads and writes the data of the current user only. Date ranges are inclusive.

interface UserProfileRepository {
    /** An empty profile until the first save. */
    fun observe(): Flow<UserProfile>

    suspend fun save(profile: UserProfile)
}

interface DailyMetricsRepository {
    /** Days with a row only, oldest first. */
    fun observe(from: LocalDate, to: LocalDate): Flow<List<DailyMetrics>>

    /** The most recent day with a weight read from the health source. */
    fun observeLatestMeasured(): Flow<DailyMetrics?>

    /**
     * Replaces the weights read from the health source, in kg. Null removes one. Weights entered by
     * the user are kept.
     */
    suspend fun saveMeasured(weights: Map<LocalDate, Double?>)

    /** Replaces the weight entered by the user for a day, in kg. Null removes it. */
    suspend fun saveManual(date: LocalDate, weightKg: Double?)
}

interface WorkoutSessionRepository {
    /** Oldest first. */
    fun observe(from: LocalDate, to: LocalDate): Flow<List<WorkoutSession>>

    suspend fun get(id: Long): WorkoutSession?

    /** Creates the session when its id is 0, replaces it otherwise. Returns its id. */
    suspend fun save(session: WorkoutSession): Long

    suspend fun delete(id: Long)
}

interface PhaseRepository {
    /** The phase started last, null before the first one. */
    fun observeCurrent(): Flow<Phase?>

    /** Oldest first. */
    fun observeAll(): Flow<List<Phase>>

    /**
     * Saves the new phase and its first target together, or neither. Returns the id of the phase.
     */
    suspend fun start(phase: Phase, firstTarget: CalorieTarget? = null): Long
}

interface CalorieTargetRepository {
    /** The most recent target, whatever its status. */
    fun observeLatest(): Flow<CalorieTarget?>

    /** The target accepted last: the one to follow. */
    fun observeLatestAccepted(): Flow<CalorieTarget?>

    /** Every accepted target, in the order they came into force. */
    fun observeAccepted(): Flow<List<CalorieTarget>>

    /** The target accepted or refused last: the delay before the next proposal starts there. */
    fun observeLatestDecided(): Flow<CalorieTarget?>

    /** Returns the id of the new target. */
    suspend fun add(target: CalorieTarget): Long

    suspend fun accept(id: Long, on: LocalDate)

    suspend fun refuse(id: Long, on: LocalDate)
}
