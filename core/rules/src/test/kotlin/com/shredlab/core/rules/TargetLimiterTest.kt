package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetLimiterTest {
    private val limiter = DefaultTargetLimiter(DEFAULT_PARAMETERS)

    private fun check(raw: Double, previous: Int?, expected: Int, stepLimited: Boolean = false) =
        assertEquals(LimitedTarget(expected, stepLimited), limiter.limit(raw, previous))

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
    fun `there is no floor, but a target is never negative`() {
        check(raw = 800.0, previous = 1000, expected = 800)
        check(raw = -100.0, previous = 100, expected = 0)
    }
}
