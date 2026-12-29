package com.shredlab.core.rules

import java.time.LocalDate

/** Tells whether the target may be reviewed today and, if not, why. */
interface ReviewSchedule {
    /**
     * The day a phase starts is day 0. [lastReview] is null before the first review.
     * [missingData] is what the estimates needed by the review lack, empty when they are available.
     */
    fun check(
        mode: Mode,
        phaseStart: LocalDate,
        lastReview: LocalDate?,
        today: LocalDate,
        missingData: List<MissingData>,
    ): ReviewStatus
}

sealed interface ReviewStatus {
    data object Due : ReviewStatus

    sealed interface Blocked : ReviewStatus

    /** The mode started too recently for its target to change. */
    data class PhaseTooRecent(val nextReview: LocalDate) : Blocked

    /** The previous review is too recent. */
    data class TooEarly(val nextReview: LocalDate) : Blocked

    /** The review date has come, but data is missing. */
    data class NotEnoughData(val missing: List<MissingData>) : Blocked
}

class DefaultReviewSchedule(private val parameters: RuleParameters) : ReviewSchedule {
    override fun check(
        mode: Mode,
        phaseStart: LocalDate,
        lastReview: LocalDate?,
        today: LocalDate,
        missingData: List<MissingData>,
    ): ReviewStatus {
        // A review from a previous phase does not count.
        val reference = maxOf(lastReview ?: phaseStart, phaseStart)
        val intervalEnd = reference.plusDays(parameters.reviewIntervalDays.toLong())
        // Reverse diet raises the target every week from the start.
        val lockEnd = when (mode) {
            Mode.REVERSE_DIET -> phaseStart
            else -> phaseStart.plusDays(parameters.phaseLockDays.toLong())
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
