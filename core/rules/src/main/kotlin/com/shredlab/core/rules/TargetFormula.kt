package com.shredlab.core.rules

/** Turns an aimed rate of weight change into calories, before any limit. */
interface TargetFormula {
    /** [aimedPercentPerWeek] is negative to lose weight, positive to gain, 0 to maintain. */
    fun rawTargetKcal(
        expenditureKcal: Double,
        trendWeightKg: Double,
        aimedPercentPerWeek: Double,
    ): Double
}

class DefaultTargetFormula(private val parameters: RuleParameters) : TargetFormula {
    override fun rawTargetKcal(
        expenditureKcal: Double,
        trendWeightKg: Double,
        aimedPercentPerWeek: Double,
    ): Double {
        val aimedKgPerWeek = trendWeightKg * aimedPercentPerWeek / 100
        return expenditureKcal + aimedKgPerWeek * parameters.energyPerKgKcal / DAYS_PER_WEEK
    }
}
