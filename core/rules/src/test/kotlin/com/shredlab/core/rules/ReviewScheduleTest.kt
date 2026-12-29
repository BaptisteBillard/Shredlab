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
        lastChange: Int? = null,
        missingData: List<MissingData> = emptyList(),
    ) = assertEquals(
        expected,
        schedule.check(mode, start, lastChange?.let(::day), day(today), missingData),
    )

    @Test
    fun `cutting and bulking are reviewed 5 days after the phase start or the last change`() {
        for (mode in listOf(Mode.CUTTING, Mode.BULKING)) {
            check(ReviewStatus.TooEarly(day(5)), today = 4, mode = mode)
            check(ReviewStatus.Due, today = 5, mode = mode)
            check(ReviewStatus.TooEarly(day(13)), today = 12, mode = mode, lastChange = 8)
            check(ReviewStatus.Due, today = 13, mode = mode, lastChange = 8)
        }
    }

    @Test
    fun `maintenance is locked during the first 14 days`() {
        check(ReviewStatus.PhaseTooRecent(day(14)), today = 13, mode = Mode.MAINTENANCE)
        check(ReviewStatus.Due, today = 14, mode = Mode.MAINTENANCE)
    }

    @Test
    fun `reverse diet is reviewed every 7 days, from day 7`() {
        check(ReviewStatus.TooEarly(day(7)), today = 6, mode = Mode.REVERSE_DIET)
        check(ReviewStatus.Due, today = 7, mode = Mode.REVERSE_DIET)
        check(ReviewStatus.TooEarly(day(14)), today = 13, mode = Mode.REVERSE_DIET, lastChange = 7)
        check(ReviewStatus.Due, today = 14, mode = Mode.REVERSE_DIET, lastChange = 7)
    }

    @Test
    fun `a review from a previous phase does not count`() {
        check(ReviewStatus.TooEarly(day(7)), today = 6, mode = Mode.REVERSE_DIET, lastChange = -3)
    }

    @Test
    fun `missing data blocks a review that is due, with its own reason`() {
        check(ReviewStatus.NotEnoughData(missing), today = 5, missingData = missing)
        check(ReviewStatus.TooEarly(day(5)), today = 4, missingData = missing)
    }
}
