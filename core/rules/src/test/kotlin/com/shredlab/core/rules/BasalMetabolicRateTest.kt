package com.shredlab.core.rules

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BasalMetabolicRateTest {
    private val rate = MifflinStJeorRate(DEFAULT_PARAMETERS)

    @Test
    fun `man`() {
        // 800 + 1125 - 150 + 5
        assertEquals(1780.0, rate.kcal(MAN, 80.0, TODAY), 1e-9)
    }

    @Test
    fun `woman`() {
        // 800 + 1125 - 150 - 161
        assertEquals(1614.0, rate.kcal(MAN.copy(sex = Sex.FEMALE), 80.0, TODAY), 1e-9)
    }

    @Test
    fun `age changes on the birthday`() {
        val profile = MAN.copy(birthDate = LocalDate.of(1996, 3, 30))
        assertEquals(1785.0, rate.kcal(profile, 80.0, daysAgo(1)), 1e-9)
        assertEquals(1780.0, rate.kcal(profile, 80.0, TODAY), 1e-9)
    }
}
