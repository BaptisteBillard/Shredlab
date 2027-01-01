package com.shredlab.app.weight

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightInputTest {
    @Test
    fun acceptsACommaOrADot() {
        assertEquals(71.1, parseWeightKg("71,1"))
        assertEquals(71.15, parseWeightKg(" 71.15 "))
        assertEquals(71.0, parseWeightKg("71"))
    }

    @Test
    fun acceptsTheLimitsOnly() {
        assertEquals(30.0, parseWeightKg("30"))
        assertEquals(300.0, parseWeightKg("300"))
        assertNull(parseWeightKg("29,99"))
        assertNull(parseWeightKg("300,01"))
    }

    @Test
    fun refusesAnythingElse() {
        listOf("", "abc", "-71", "71,", "7 1", "71,1,1", "71.123", "1e2", "NaN", "71f")
            .forEach { assertNull(it, parseWeightKg(it)) }
    }

    @Test
    fun theTextOfAWeightIsReadBack() {
        assertEquals("71,1", weightText(71.1, Locale.FRANCE))
        assertEquals("80", weightText(80.0, Locale.FRANCE))
        assertEquals("71.15", weightText(71.15, Locale.US))
    }

    @Test
    fun theCalendarStopsToday() {
        val today = LocalDate.now()
        assertTrue(UntilToday.isSelectableDate(today.toUtcMillis()))
        assertFalse(UntilToday.isSelectableDate(today.plusDays(1).toUtcMillis()))
    }
}
