package com.shredlab.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.shredlab.core.domain.model.Muscle
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.rules.Mode
import com.shredlab.core.rules.Sex
import java.time.LocalDate

// Enums are stored by name, those of core/rules included: renaming a value needs a migration.

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "height_cm") val heightCm: Double?,
    @ColumnInfo(name = "birth_date") val birthDate: LocalDate?,
    val sex: Sex?,
    /** JSON object: changed parameters only. */
    @ColumnInfo(name = "rule_parameters") val ruleParameters: Map<String, Double>,
)

@Entity(tableName = "daily_metrics", primaryKeys = ["user_id", "date"])
data class DailyMetricsEntity(
    @Embedded val health: DailyHealthColumns,
    @ColumnInfo(name = "complete_override") val completeOverride: Boolean?,
)

/** The columns of `daily_metrics` owned by the synchronization. */
data class DailyHealthColumns(
    @ColumnInfo(name = "user_id") val userId: String,
    val date: LocalDate,
    @ColumnInfo(name = "calories_kcal") val caloriesKcal: Double?,
    @ColumnInfo(name = "protein_g") val proteinG: Double?,
    @ColumnInfo(name = "fat_g") val fatG: Double?,
    @ColumnInfo(name = "carbs_g") val carbsG: Double?,
    val steps: Long?,
    @ColumnInfo(name = "weight_kg") val weightKg: Double?,
)

/** The column of `daily_metrics` owned by the user. */
data class CompleteOverrideColumns(
    @ColumnInfo(name = "user_id") val userId: String,
    val date: LocalDate,
    @ColumnInfo(name = "complete_override") val completeOverride: Boolean?,
)

@Entity(tableName = "workout_session", indices = [Index("user_id", "date")])
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "user_id") val userId: String,
    val date: LocalDate,
    val feeling: Int,
    val comment: String?,
)

@Entity(
    tableName = "session_volume",
    primaryKeys = ["session_id", "muscle"],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class SessionVolumeEntity(
    @ColumnInfo(name = "session_id") val sessionId: Long,
    val muscle: Muscle,
    @ColumnInfo(name = "user_id") val userId: String,
    val sets: Int,
)

data class SessionWithVolumes(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "session_id")
    val volumes: List<SessionVolumeEntity>,
)

@Entity(tableName = "phase", indices = [Index("user_id", "start_date")])
data class PhaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "user_id") val userId: String,
    val mode: Mode,
    @ColumnInfo(name = "start_date") val startDate: LocalDate,
    @ColumnInfo(name = "aimed_percent_per_week") val aimedPercentPerWeek: Double?,
    @ColumnInfo(name = "reference_weight_kg") val referenceWeightKg: Double?,
)

@Entity(tableName = "calorie_target", indices = [Index("user_id", "date")])
data class CalorieTargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "user_id") val userId: String,
    val date: LocalDate,
    @ColumnInfo(name = "calories_kcal") val caloriesKcal: Int,
    @ColumnInfo(name = "protein_g") val proteinG: Int,
    @ColumnInfo(name = "fat_g") val fatG: Int,
    @ColumnInfo(name = "carbs_g") val carbsG: Int,
    val status: TargetStatus,
    /** Null while proposed. */
    @ColumnInfo(name = "decided_on") val decidedOn: LocalDate?,
    /** JSON object. */
    val reason: ReasonJson,
    @ColumnInfo(name = "rules_version") val rulesVersion: Int,
    /** JSON object: every parameter used, default values included. */
    @ColumnInfo(name = "rule_parameters") val ruleParameters: Map<String, Double>,
)
