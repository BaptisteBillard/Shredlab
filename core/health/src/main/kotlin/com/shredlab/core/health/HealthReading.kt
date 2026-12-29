package com.shredlab.core.health

import java.time.LocalDate

/**
 * @property metrics the metrics actually read. For these, a missing value means that the source has no
 * data. For the others nothing is known, so values stored earlier must be kept.
 * @property days the days with at least one value, in date order.
 */
data class HealthReading(val metrics: Set<HealthMetric>, val days: List<HealthDay>)

/** Totals of one day. Null means no data, which is different from zero. */
data class HealthDay(
    val date: LocalDate,
    val nutrition: DayNutrition? = null,
    val steps: Long? = null,
    /** First weigh-in of the day. */
    val weightKg: Double? = null,
)

/** Each value is null when no entry of the day provides it. */
data class DayNutrition(
    val caloriesKcal: Double?,
    val proteinG: Double?,
    val fatG: Double?,
    val carbsG: Double?,
)
