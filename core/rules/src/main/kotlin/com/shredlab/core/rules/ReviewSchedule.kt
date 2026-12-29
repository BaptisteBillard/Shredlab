package com.shredlab.core.rules

import java.time.LocalDate

/** Tells whether the target may be reviewed today and, if not, why. */
interface ReviewSchedule {
    /**
     * The day a phase starts is day 0. [lastChange] is the last proposal the user accepted or
     * refused in cutting and bulking, the last review otherwise, and null when there is none yet.
     * [missingData] is what the estimates needed by the review lack, empty when they are available.
     */
    fun check(
        mode: Mode,
        phaseStart: LocalDate,
        lastChange: LocalDate?,
        today: LocalDate,
        missingData: List<MissingData>,
    ): ReviewStatus
}

sealed interface ReviewStatus {
    data object Due : ReviewStatus

    sealed interface Blocked : ReviewStatus

    /** The mode started too recently for its target to change. */
    data class PhaseTooRecent(val nextReview: LocalDate) : Blocked

    /** The previous review or change is too recent. */
    data class TooEarly(val nextReview: LocalDate) : Blocked

    /** The review date has come, but data is missing. */
    data class NotEnoughData(val missing: List<MissingData>) : Blocked
}

class DefaultReviewSchedule(private val parameters: RuleParameters) : ReviewSchedule {
    override fun check(
        mode: Mode,
        phaseStart: LocalDate,
        lastChange: LocalDate?,
        today: LocalDate,
        missingData: List<MissingData>,
    ): ReviewStatus {
        // A change made in a previous phase does not count.
        val reference = maxOf(lastChange ?: phaseStart, phaseStart)
        // Cutting and bulking wait for the weight to settle; the other modes follow a calendar.
        val interval = when (mode) {
            Mode.CUTTING, Mode.BULKING -> parameters.stabilityWindowDays
            Mode.REVERSE_DIET, Mode.MAINTENANCE -> parameters.reviewIntervalDays
        }
        val intervalEnd = reference.plusDays(interval.toLong())
        // Only maintenance is locked at the start of a phase.
        val lockEnd = when (mode) {
            Mode.MAINTENANCE -> phaseStart.plusDays(parameters.phaseLockDays.toLong())
            else -> phaseStart
        }
        val nextReview = maxOf(intervalEnd, lockEnd)
        return when {
            today < lockEnd -> ReviewStatus.PhaseTooRecent(nextReview)
            today < nextReview -> ReviewStatus.TooEarly(nextReview)
            missingData.isNotEmpty() -> ReviewStatus.NotEnoughData(missingData)
            else -> ReviewStatus.Due
        }
    }
}
