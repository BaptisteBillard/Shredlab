package com.shredlab.core.rules

/** The only place where rule values are written. See `docs/SPEC.md` for where they come from. */
val DEFAULT_PARAMETERS = RuleParameters(
    completeDayMinBmrPercent = 50.0,
    trendWindowDays = 5,
    trendMinWeighIns = 3,
    observationWindowDays = 14,
    observationMinCompleteDays = 10,
    energyPerKgKcal = 7700.0,
    maxChangePerReviewKcal = 200,
    bmrPerKgKcal = 10.0,
    bmrPerCmKcal = 6.25,
    bmrPerYearKcal = 5.0,
    bmrMaleOffsetKcal = 5.0,
    bmrFemaleOffsetKcal = -161.0,
    proteinPerKgG = 2.0,
    fatPerKgG = 0.8,
    proteinKcalPerG = 4.0,
    fatKcalPerG = 9.0,
    carbsKcalPerG = 4.0,
    reviewIntervalDays = 7,
    phaseLockDays = 14,
)
