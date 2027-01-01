package com.shredlab.core.rules

/** The only place where rule values are written. See `docs/SPEC.md` for where they come from. */
val DEFAULT_PARAMETERS = RuleParameters(
    trendWindowDays = 5,
    trendMinWeighIns = 3,
    observationWindowDays = 14,
    observationMinTargetDays = 10,
    energyPerKgKcal = 7700.0,
    maxChangePerReviewKcal = 200,
    reviewIntervalDays = 7,
    phaseLockDays = 14,
    stabilityWindowDays = 5,
    stabilityMinWeighIns = 3,
    stableWeightMaxKgPerWeek = 0.25,
    weighInOutlierKg = 1.0,
    cuttingStepKcal = 200,
    cuttingMaxLossPercentPerWeek = 1.0,
)

/** Weights accepted when the user enters one, in kg. Only catches typing mistakes. */
val ACCEPTED_WEIGHT_KG = 30.0..300.0

/** Targets accepted when the user enters one, in kcal. Only catches typing mistakes: not a floor. */
val ACCEPTED_TARGET_KCAL = 500..10_000
