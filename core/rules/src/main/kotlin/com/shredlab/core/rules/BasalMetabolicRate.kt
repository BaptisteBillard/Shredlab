package com.shredlab.core.rules

import java.time.LocalDate
import java.time.Period

/** Basal metabolic rate in kcal per day. It is also the safety floor of every target. */
interface BasalMetabolicRate {
    fun kcal(profile: BodyProfile, weightKg: Double, on: LocalDate): Double
}

class MifflinStJeorRate(private val parameters: RuleParameters) : BasalMetabolicRate {
    override fun kcal(profile: BodyProfile, weightKg: Double, on: LocalDate): Double {
        val age = Period.between(profile.birthDate, on).years
        val offset = when (profile.sex) {
            Sex.MALE -> parameters.bmrMaleOffsetKcal
            Sex.FEMALE -> parameters.bmrFemaleOffsetKcal
        }
        return parameters.bmrPerKgKcal * weightKg +
            parameters.bmrPerCmKcal * profile.heightCm -
            parameters.bmrPerYearKcal * age +
            offset
    }
}
