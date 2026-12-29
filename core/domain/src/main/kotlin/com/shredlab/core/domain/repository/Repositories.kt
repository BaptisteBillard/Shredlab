package com.shredlab.core.domain.repository

import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyHealthData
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

    /** Replaces the health data of these days, removed values included. Keeps manual corrections. */
    suspend fun saveHealthData(days: List<DailyHealthData>)

    /** Null removes the correction. Works for a day without health data. */
    suspend fun setCompleteOverride(date: LocalDate, complete: Boolean?)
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

    /** Returns the id of the new phase. */
    suspend fun start(phase: Phase): Long
}

interface CalorieTargetRepository {
    /** The most recent target, whatever its status. */
    fun observeLatest(): Flow<CalorieTarget?>

    /** The target accepted last: the one to follow. */
    fun observeLatestAccepted(): Flow<CalorieTarget?>

    /** The target accepted or refused last: the delay before the next proposal starts there. */
    fun observeLatestDecided(): Flow<CalorieTarget?>

    /** Returns the id of the new target. */
    suspend fun add(target: CalorieTarget): Long

    suspend fun accept(id: Long, on: LocalDate)

    suspend fun refuse(id: Long, on: LocalDate)
}
