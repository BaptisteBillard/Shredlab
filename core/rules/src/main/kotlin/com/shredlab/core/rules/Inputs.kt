package com.shredlab.core.rules

import java.time.LocalDate

enum class Sex { MALE, FEMALE }

enum class Mode { CUTTING, REVERSE_DIET, MAINTENANCE, BULKING }

data class BodyProfile(
    val heightCm: Double,
    val birthDate: LocalDate,
    val sex: Sex,
)

/**
 * What is known about one day; null means "no data". Lists of days given to the rules hold at most
 * one entry per date, in any order; a missing date is the same as a day without data.
 */
data class DayData(
    val date: LocalDate,
    val caloriesKcal: Double? = null,
    val weightKg: Double? = null,
    /** Manual correction by the user, null when there is none. */
    val completeOverride: Boolean? = null,
)
