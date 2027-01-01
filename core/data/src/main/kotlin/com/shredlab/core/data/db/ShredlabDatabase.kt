package com.shredlab.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Any schema change needs a new version, its exported JSON file and a tested migration. */
@Database(
    version = 1,
    entities = [
        UserProfileEntity::class,
        DailyMetricsEntity::class,
        WorkoutSessionEntity::class,
        SessionVolumeEntity::class,
        PhaseEntity::class,
        CalorieTargetEntity::class,
    ],
)
@TypeConverters(Converters::class)
abstract class ShredlabDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun dailyMetricsDao(): DailyMetricsDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun phaseDao(): PhaseDao
    abstract fun calorieTargetDao(): CalorieTargetDao

    companion object {
        const val FILE_NAME = "shredlab.db"
    }
}
