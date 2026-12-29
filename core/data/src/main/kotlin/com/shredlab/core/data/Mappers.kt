package com.shredlab.core.data

import com.shredlab.core.data.db.CalorieTargetEntity
import com.shredlab.core.data.db.DailyHealthColumns
import com.shredlab.core.data.db.DailyMetricsEntity
import com.shredlab.core.data.db.PhaseEntity
import com.shredlab.core.data.db.ReasonJson
import com.shredlab.core.data.db.SessionVolumeEntity
import com.shredlab.core.data.db.SessionWithVolumes
import com.shredlab.core.data.db.UserProfileEntity
import com.shredlab.core.data.db.WorkoutSessionEntity
import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyHealthData
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.RuleParameterOverrides
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.model.UserId
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.model.WorkoutSession

internal fun UserProfileEntity.toDomain() =
    UserProfile(heightCm, birthDate, sex, RuleParameterOverrides(ruleParameters))

internal fun UserProfile.toEntity(userId: UserId) =
    UserProfileEntity(userId.value, heightCm, birthDate, sex, parameterOverrides.values)

internal fun DailyMetricsEntity.toDomain() = DailyMetrics(
    health = DailyHealthData(
        date = health.date,
        caloriesKcal = health.caloriesKcal,
        proteinG = health.proteinG,
        fatG = health.fatG,
        carbsG = health.carbsG,
        steps = health.steps,
        weightKg = health.weightKg,
    ),
    completeOverride = completeOverride,
)

internal fun DailyHealthData.toColumns(userId: UserId) = DailyHealthColumns(
    userId = userId.value,
    date = date,
    caloriesKcal = caloriesKcal,
    proteinG = proteinG,
    fatG = fatG,
    carbsG = carbsG,
    steps = steps,
    weightKg = weightKg,
)

internal fun SessionWithVolumes.toDomain() = WorkoutSession(
    id = session.id,
    date = session.date,
    feeling = session.feeling,
    comment = session.comment,
    setsByMuscle = volumes.associate { it.muscle to it.sets },
)

internal fun WorkoutSession.toEntity(userId: UserId) =
    WorkoutSessionEntity(id, userId.value, date, feeling, comment)

internal fun WorkoutSession.toVolumes(userId: UserId) =
    setsByMuscle.map { (muscle, sets) -> SessionVolumeEntity(id, muscle, userId.value, sets) }

internal fun PhaseEntity.toDomain() =
    Phase(id, mode, startDate, aimedPercentPerWeek, referenceWeightKg)

internal fun Phase.toEntity(userId: UserId) =
    PhaseEntity(id, userId.value, mode, startDate, aimedPercentPerWeek, referenceWeightKg)

internal fun CalorieTargetEntity.toDomain() = CalorieTarget(
    id = id,
    date = date,
    caloriesKcal = caloriesKcal,
    proteinG = proteinG,
    fatG = fatG,
    carbsG = carbsG,
    status = status,
    decidedOn = decidedOn,
    reason = TargetReason(reason.situation, reason.notes),
    rulesVersion = rulesVersion,
    parameters = ruleParameters,
)

internal fun CalorieTarget.toEntity(userId: UserId) = CalorieTargetEntity(
    id = id,
    userId = userId.value,
    date = date,
    caloriesKcal = caloriesKcal,
    proteinG = proteinG,
    fatG = fatG,
    carbsG = carbsG,
    status = status,
    decidedOn = decidedOn,
    reason = ReasonJson(reason.situation, reason.notes),
    rulesVersion = rulesVersion,
    ruleParameters = parameters,
)
