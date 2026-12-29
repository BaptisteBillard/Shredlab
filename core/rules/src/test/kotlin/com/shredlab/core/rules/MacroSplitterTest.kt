package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroSplitterTest {
    private val splitter = DefaultMacroSplitter(DEFAULT_PARAMETERS)

    @Test
    fun `carbs take what is left`() {
        // 160 g and 64 g use 1216 kcal of 2000.
        assertEquals(MacroSplit(Macros(160, 64, 196)), splitter.split(2000, 80.0))
    }

    @Test
    fun `protein and fat filling the target exactly need no reduction`() {
        assertEquals(MacroSplit(Macros(160, 64, 0)), splitter.split(1216, 80.0))
    }

    @Test
    fun `fat is reduced when protein and fat do not fit`() {
        assertEquals(MacroSplit(Macros(160, 40, 0), TargetNote.FAT_REDUCED), splitter.split(1000, 80.0))
    }

    @Test
    fun `protein is reduced last`() {
        assertEquals(MacroSplit(Macros(150, 0, 0), TargetNote.PROTEIN_REDUCED), splitter.split(600, 80.0))
    }

    @Test
    fun `the total matches the target within rounding and nothing is negative`() {
        for (weight in listOf(45.3, 62.7, 80.0, 118.9)) {
            for (calories in 300..4000) {
                val (protein, fat, carbs) = splitter.split(calories, weight).macros
                val total = protein * 4 + fat * 9 + carbs * 4
                assertTrue("$calories kcal, $weight kg", minOf(protein, fat, carbs) >= 0)
                // At most half a gram of the last macro adjusted.
                assertEquals("$weight kg", calories.toDouble(), total.toDouble(), 4.5)
            }
        }
    }
}
