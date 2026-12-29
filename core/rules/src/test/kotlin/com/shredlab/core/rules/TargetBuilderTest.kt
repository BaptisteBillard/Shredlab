package com.shredlab.core.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetBuilderTest {
    private fun build(raw: Double, previous: Int?, rules: RuleSet = RuleSet()) =
        rules.targetBuilder.build(raw, previous, 80.0, MAN, TODAY, TargetSituation.PHASE_START)

    @Test
    fun `a target records its reason, rules version and parameters`() {
        val parameters = DEFAULT_PARAMETERS.copy(proteinPerKgG = 2.2)
        assertEquals(
            CalorieTarget(
                caloriesKcal = 2000,
                macros = Macros(176, 80, 144),
                reason = TargetReason(TargetSituation.PHASE_START),
                rulesVersion = RULES_VERSION,
                parameters = parameters,
            ),
            build(2000.0, null, RuleSet(parameters)),
        )
    }

    @Test
    fun `the floor comes from the metabolic rate`() {
        val target = build(1500.0, null)
        assertEquals(1780, target.caloriesKcal)
        assertEquals(setOf(TargetNote.AT_SAFETY_FLOOR), target.reason.notes)
    }

    @Test
    fun `the step limit is noted`() {
        val target = build(2000.0, 2500)
        assertEquals(2300, target.caloriesKcal)
        assertEquals(setOf(TargetNote.REVIEW_STEP_LIMITED), target.reason.notes)
    }

    @Test
    fun `reduced macros are noted`() {
        val target = build(2000.0, null, RuleSet(DEFAULT_PARAMETERS.copy(fatPerKgG = 2.0)))
        assertEquals(setOf(TargetNote.FAT_REDUCED), target.reason.notes)
    }
}
