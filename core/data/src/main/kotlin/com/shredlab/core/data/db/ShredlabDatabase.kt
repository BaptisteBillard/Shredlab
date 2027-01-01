package com.shredlab.core.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Any schema change needs a new version, its exported JSON file and a tested migration. */
@Database(
    version = 2,
    entities = [
        UserProfileEntity::class,
        DailyMetricsEntity::class,
        WorkoutSessionEntity::class,
        SessionVolumeEntity::class,
        PhaseEntity::class,
        CalorieTargetEntity::class,
    ],
    autoMigrations = [
        // Adds daily_metrics.manual_weight_kg.
        AutoMigration(from = 1, to = 2),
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
