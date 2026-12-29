package com.shredlab.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleParameterOverridesTest {
    private val defaults = mapOf("a" to 1.0, "b" to 2.0)

    @Test
    fun `a missing parameter takes its default value`() {
        assertEquals(defaults, RuleParameterOverrides().resolve(defaults))
        assertEquals(
            mapOf("a" to 1.0, "b" to 5.0),
            RuleParameterOverrides(mapOf("b" to 5.0)).resolve(defaults),
        )
    }

    @Test
    fun `an unknown parameter is ignored`() {
        assertEquals(defaults, RuleParameterOverrides(mapOf("removed" to 9.0)).resolve(defaults))
    }
}
