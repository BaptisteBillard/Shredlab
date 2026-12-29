package com.shredlab.core.domain.model

import com.shredlab.core.rules.Mode
import java.time.LocalDate

/** A phase has no end date: it ends when the next one starts. */
data class Phase(
    /** 0 until the phase is saved. */
    val id: Long = 0,
    val mode: Mode,
    val startDate: LocalDate,
    /** Negative to lose weight, positive to gain. Null for a mode without an aimed rate. */
    val aimedPercentPerWeek: Double? = null,
    /** Trend weight when the phase started, null when there were too few weigh-ins. */
    val referenceWeightKg: Double? = null,
)
