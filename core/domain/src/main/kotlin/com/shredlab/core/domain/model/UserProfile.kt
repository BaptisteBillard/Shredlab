package com.shredlab.core.domain.model

import java.time.LocalDate

/** Enum names are stored in the database: renaming one needs a migration. */
enum class Sex { MALE, FEMALE }

/** Body fields are null until the user fills them in; rule parameters can be changed before. */
data class UserProfile(
    val heightCm: Double? = null,
    val birthDate: LocalDate? = null,
    val sex: Sex? = null,
    val parameterOverrides: RuleParameterOverrides = RuleParameterOverrides(),
)
