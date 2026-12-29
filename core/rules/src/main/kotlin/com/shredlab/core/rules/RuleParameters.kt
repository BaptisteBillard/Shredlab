package com.shredlab.core.rules

/** Every value the rules depend on. Default values live in `DefaultParameters.kt` only. */
data class RuleParameters(
    // Day completeness
    /** Minimum intake of a complete day, in percent of the basal metabolic rate. */
    val completeDayMinBmrPercent: Double,

    // Weight trend
    val trendWindowDays: Int,
    val trendMinWeighIns: Int,

    // Observed rate and expenditure
    /** Distance between the two compared trends, and length of the nutrition window. */
    val observationWindowDays: Int,
    val observationMinCompleteDays: Int,
    val energyPerKgKcal: Double,

    // Target limits
    val maxChangePerReviewKcal: Int,

    // Basal metabolic rate (Mifflin-St Jeor), used as the safety floor
    val bmrPerKgKcal: Double,
    val bmrPerCmKcal: Double,
    val bmrPerYearKcal: Double,
    val bmrMaleOffsetKcal: Double,
    val bmrFemaleOffsetKcal: Double,

    // Macros
    val proteinPerKgG: Double,
    val fatPerKgG: Double,
    val proteinKcalPerG: Double,
    val fatKcalPerG: Double,
    val carbsKcalPerG: Double,

    // Review schedule
    val reviewIntervalDays: Int,
    val phaseLockDays: Int,

    // Weight stability and adherence, used to adjust cutting and bulking targets
    /** Days of weigh-ins and intake looked at, and minimum delay between two target changes. */
    val stabilityWindowDays: Int,
    val stabilityMinWeighIns: Int,
    /** A weight changing by less than this is stable. */
    val stableWeightMaxKgPerWeek: Double,
    /** A weigh-in further than this from the fitted line is left out. */
    val weighInOutlierKg: Double,
    /** A day follows the target when its calories are within this percentage of it. */
    val adherenceTolerancePercent: Double,
    val adherenceMinDays: Int,
)
