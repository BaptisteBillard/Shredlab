package com.shredlab.core.domain.model

import com.shredlab.core.rules.DEFAULT_PARAMETERS
import com.shredlab.core.rules.RuleParameters
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Test

class RuleParameterValuesTest {
    @Test
    fun everyParameterHasAValueUnderItsName() {
        val fields = RuleParameters::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) }
            .map { it.name }

        assertEquals(fields.toSet(), DEFAULT_PARAMETERS.toValues().keys)
    }

    @Test
    fun valuesReadBackAsTheyWere() {
        assertEquals(DEFAULT_PARAMETERS, RuleParameterOverrides().toParameters())
        assertEquals(
            DEFAULT_PARAMETERS,
            RuleParameterOverrides(DEFAULT_PARAMETERS.toValues()).toParameters(),
        )
    }
}
