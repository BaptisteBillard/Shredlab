package com.shredlab.core.rules

/** Every value the rules depend on. Default values live in `DefaultParameters.kt` only. */
data class RuleParameters(
    // Weight trend
    val trendWindowDays: Int,
    val trendMinWeighIns: Int,

    // Observed rate and expenditure
    /** Distance between the two compared trends, and length of the window of targets. */
    val observationWindowDays: Int,
    /** Minimum number of days with a target in that window. */
    val observationMinTargetDays: Int,
    val energyPerKgKcal: Double,

    // Target limits
    val maxChangePerReviewKcal: Int,

    // Basal metabolic rate (Mifflin-St Jeor), used as the safety floor
    val bmrPerKgKcal: Double,
    val bmrPerCmKcal: Double,
    val bmrPerYearKcal: Double,
    val bmrMaleOffsetKcal: Double,
    val bmrFemaleOffsetKcal: Double,

    // Review schedule
    val reviewIntervalDays: Int,
    val phaseLockDays: Int,

    // Weight stability, used to adjust cutting and bulking targets
    /** Days of weigh-ins looked at, and minimum delay between two target changes. */
    val stabilityWindowDays: Int,
    val stabilityMinWeighIns: Int,
    /** A weight changing by less than this is stable. */
    val stableWeightMaxKgPerWeek: Double,
    /** A weigh-in further than this from the fitted line is left out. */
    val weighInOutlierKg: Double,

    // Cutting
    /** Change proposed at the start of the phase, then at each review that is not on track. */
    val cuttingStepKcal: Int,
    /** Relative to the trend weight. A faster loss raises the target. */
    val cuttingMaxLossPercentPerWeek: Double,
)
