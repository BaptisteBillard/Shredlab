package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetFormulaTest {
    private val formula = DefaultTargetFormula(DEFAULT_PARAMETERS)

    @Test
    fun `losing, maintaining and gaining`() {
        // 0.7 % of 80 kg is 0.56 kg per week, or 616 kcal per day.
        assertEquals(1884.0, formula.rawTargetKcal(2500.0, 80.0, -0.7), 1e-9)
        assertEquals(2500.0, formula.rawTargetKcal(2500.0, 80.0, 0.0), 1e-9)
        assertEquals(2720.0, formula.rawTargetKcal(2500.0, 80.0, 0.25), 1e-9)
    }
}
