package com.shredlab.core.domain.model

import java.time.LocalDate

/** What the health source knows about one day. Null means "no data", which is not zero. */
data class DailyHealthData(
    val date: LocalDate,
    val caloriesKcal: Double? = null,
    val proteinG: Double? = null,
    val fatG: Double? = null,
    val carbsG: Double? = null,
    val steps: Long? = null,
    val weightKg: Double? = null,
)

data class DailyMetrics(
    val health: DailyHealthData,
    /** Manual correction of "complete day", null when there is none. */
    val completeOverride: Boolean? = null,
)
