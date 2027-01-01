package com.shredlab.core.rules

/**
 * The only place where components are put together. To change one, replace it here and increase
 * [RULES_VERSION]. Tests replace one by passing a fake: the components built on it use the fake.
 */
class RuleSet(
    val parameters: RuleParameters = DEFAULT_PARAMETERS,
    val basalMetabolicRate: BasalMetabolicRate = MifflinStJeorRate(parameters),
    val weightTrend: WeightTrendEstimator = DefaultWeightTrendEstimator(parameters),
    val expenditure: ExpenditureEstimator = DefaultExpenditureEstimator(parameters, weightTrend),
    targetLimiter: TargetLimiter = DefaultTargetLimiter(parameters),
    val stableWeight: StableWeightRule = DefaultStableWeightRule(parameters),
    val reviewSchedule: ReviewSchedule = DefaultReviewSchedule(parameters),
    val targetBuilder: TargetBuilder =
        TargetBuilder(parameters, basalMetabolicRate, targetLimiter),
    val cutting: CuttingRule =
        DefaultCuttingRule(parameters, weightTrend, stableWeight, reviewSchedule, targetBuilder),
)
