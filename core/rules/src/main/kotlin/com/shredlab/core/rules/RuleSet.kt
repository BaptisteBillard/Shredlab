package com.shredlab.core.rules

/**
 * The only place where components are put together. To change one, replace it here and increase
 * [RULES_VERSION]. Tests replace one by passing a fake: the components built on it use the fake.
 */
class RuleSet(
    val parameters: RuleParameters = DEFAULT_PARAMETERS,
    val basalMetabolicRate: BasalMetabolicRate = MifflinStJeorRate(parameters),
    val dayCompleteness: DayCompletenessRule = DefaultDayCompletenessRule(parameters),
    val weightTrend: WeightTrendEstimator = DefaultWeightTrendEstimator(parameters),
    val expenditure: ExpenditureEstimator =
        DefaultExpenditureEstimator(parameters, weightTrend, dayCompleteness, basalMetabolicRate),
    val targetFormula: TargetFormula = DefaultTargetFormula(parameters),
    targetLimiter: TargetLimiter = DefaultTargetLimiter(parameters),
    macroSplitter: MacroSplitter = DefaultMacroSplitter(parameters),
    val stableWeight: StableWeightRule = DefaultStableWeightRule(parameters),
    val adherence: AdherenceRule = DefaultAdherenceRule(parameters),
    val reviewSchedule: ReviewSchedule = DefaultReviewSchedule(parameters),
) {
    val targetBuilder =
        TargetBuilder(parameters, basalMetabolicRate, targetLimiter, macroSplitter)
}
