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
    /** Target in force that day. Intake is not measured: it is assumed to equal this target. */
    val targetKcal: Int? = null,
    val weightKg: Double? = null,
)
