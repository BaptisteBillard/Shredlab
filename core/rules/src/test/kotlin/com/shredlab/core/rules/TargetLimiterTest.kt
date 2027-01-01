package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetLimiterTest {
    private val limiter = DefaultTargetLimiter(DEFAULT_PARAMETERS)

    private fun check(
        raw: Double,
        previous: Int?,
        expected: Int,
        floor: Double = 1500.0,
        stepLimited: Boolean = false,
        atFloor: Boolean = false,
    ) = assertEquals(
        LimitedTarget(expected, stepLimited, atFloor),
        limiter.limit(raw, previous, floor),
    )

    @Test
    fun `a change of 200 is allowed in both directions, 201 is not`() {
        check(raw = 1800.0, previous = 2000, expected = 1800)
        check(raw = 1799.0, previous = 2000, expected = 1800, stepLimited = true)
        check(raw = 2200.0, previous = 2000, expected = 2200)
        check(raw = 2201.0, previous = 2000, expected = 2200, stepLimited = true)
    }

    @Test
    fun `without a previous target the change is free`() {
        check(raw = 3000.4, previous = null, expected = 3000)
    }

    @Test
    fun `the floor applies with or without a previous target`() {
        check(raw = 1400.0, previous = null, expected = 1500, atFloor = true)
        check(raw = 1400.0, previous = 1600, expected = 1500, atFloor = true)
        check(raw = 1501.0, previous = null, expected = 1501)
    }

    @Test
    fun `the floor wins over the step limit`() {
        check(raw = 1400.0, previous = 1200, expected = 1500, atFloor = true)
    }

    @Test
    fun `rounding never goes below the floor`() {
        check(raw = 1400.0, previous = null, floor = 1500.2, expected = 1501, atFloor = true)
    }
}
