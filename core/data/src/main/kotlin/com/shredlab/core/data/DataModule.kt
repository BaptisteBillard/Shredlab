package com.shredlab.core.data

import android.content.Context
import androidx.room.Room
import com.shredlab.core.data.db.ShredlabDatabase
import com.shredlab.core.domain.model.UserId
import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.repository.UserProfileRepository
import com.shredlab.core.domain.repository.WorkoutSessionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The only user in V1. This value is stored in every row: never change it. */
private const val LOCAL_USER_ID = "local"

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    fun userId() = UserId(LOCAL_USER_ID)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ShredlabDatabase =
        Room.databaseBuilder(context, ShredlabDatabase::class.java, ShredlabDatabase.FILE_NAME)
            .build()

    @Provides
    fun userProfileDao(database: ShredlabDatabase) = database.userProfileDao()

    @Provides
    fun dailyMetricsDao(database: ShredlabDatabase) = database.dailyMetricsDao()

    @Provides
    fun workoutSessionDao(database: ShredlabDatabase) = database.workoutSessionDao()

    @Provides
    fun phaseDao(database: ShredlabDatabase) = database.phaseDao()

    @Provides
    fun calorieTargetDao(database: ShredlabDatabase) = database.calorieTargetDao()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {
    @Binds
    fun userProfile(repository: RoomUserProfileRepository): UserProfileRepository

    @Binds
    fun dailyMetrics(repository: RoomDailyMetricsRepository): DailyMetricsRepository

    @Binds
    fun workoutSession(repository: RoomWorkoutSessionRepository): WorkoutSessionRepository

    @Binds
    fun phase(repository: RoomPhaseRepository): PhaseRepository

    @Binds
    fun calorieTarget(repository: RoomCalorieTargetRepository): CalorieTargetRepository
}
