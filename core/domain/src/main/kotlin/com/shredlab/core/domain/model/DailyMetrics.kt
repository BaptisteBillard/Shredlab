package com.shredlab.core.domain.model

import java.time.LocalDate

/** What is known about one day. Null means "no data", which is not zero. */
data class DailyMetrics(
    val date: LocalDate,
    /** Read from the health source. */
    val measuredWeightKg: Double? = null,
    /** Entered by the user. */
    val manualWeightKg: Double? = null,
) {
    /** The weight of the day, for every calculation: the one entered by the user comes first. */
    val weightKg: Double? get() = manualWeightKg ?: measuredWeightKg
}
