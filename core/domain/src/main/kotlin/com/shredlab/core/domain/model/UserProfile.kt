package com.shredlab.core.domain.model

import com.shredlab.core.rules.Sex
import java.time.LocalDate

/** Body fields are null until the user fills them in; rule parameters can be changed before. */
data class UserProfile(
    val heightCm: Double? = null,
    val birthDate: LocalDate? = null,
    val sex: Sex? = null,
    val parameterOverrides: RuleParameterOverrides = RuleParameterOverrides(),
)
