package com.shredlab.core.rules

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewScheduleTest {
    private val schedule = DefaultReviewSchedule(DEFAULT_PARAMETERS)
    private val start = LocalDate.of(2026, 3, 1)
    private val missing = listOf(MissingData.WeighIns(start, start, found = 0, required = 3))

    private fun day(number: Int) = start.plusDays(number.toLong())

    private fun check(
        expected: ReviewStatus,
        today: Int,
        mode: Mode = Mode.CUTTING,
        lastReview: Int? = null,
        missingData: List<MissingData> = emptyList(),
    ) = assertEquals(
        expected,
        schedule.check(mode, start, lastReview?.let(::day), day(today), missingData),
    )

    @Test
    fun `no review during the first 14 days, except in reverse diet`() {
        for (mode in Mode.entries - Mode.REVERSE_DIET) {
            check(ReviewStatus.PhaseTooRecent(day(14)), today = 7, mode = mode)
            check(ReviewStatus.PhaseTooRecent(day(14)), today = 13, mode = mode)
            check(ReviewStatus.Due, today = 14, mode = mode)
        }
    }

    @Test
    fun `reverse diet is reviewed from day 7`() {
        check(ReviewStatus.TooEarly(day(7)), today = 6, mode = Mode.REVERSE_DIET)
        check(ReviewStatus.Due, today = 7, mode = Mode.REVERSE_DIET)
    }

    @Test
    fun `reviews are 7 days apart`() {
        check(ReviewStatus.TooEarly(day(21)), today = 20, lastReview = 14)
        check(ReviewStatus.Due, today = 21, lastReview = 14)
    }

    @Test
    fun `a review from a previous phase does not count`() {
        check(ReviewStatus.TooEarly(day(7)), today = 6, mode = Mode.REVERSE_DIET, lastReview = -3)
    }

    @Test
    fun `missing data blocks a review that is due, with its own reason`() {
        check(ReviewStatus.NotEnoughData(missing), today = 14, missingData = missing)
        check(ReviewStatus.PhaseTooRecent(day(14)), today = 13, missingData = missing)
    }
}
