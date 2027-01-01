package com.shredlab.core.domain.model

import java.time.LocalDate

/** What the health source knows about one day. Null means "no data", which is not zero. */
data class DailyMetrics(
    val date: LocalDate,
    val steps: Long? = null,
    val weightKg: Double? = null,
)
