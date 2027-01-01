package com.shredlab.core.domain.model

import com.shredlab.core.rules.DEFAULT_PARAMETERS
import com.shredlab.core.rules.RuleParameters
import kotlin.math.roundToInt

// The names are stored in the database, in each target and in the changes of the user.

/** Every parameter by name, as stored with a target. */
fun RuleParameters.toValues(): Map<String, Double> = mapOf(
    "trendWindowDays" to trendWindowDays.toDouble(),
    "trendMinWeighIns" to trendMinWeighIns.toDouble(),
    "observationWindowDays" to observationWindowDays.toDouble(),
    "observationMinTargetDays" to observationMinTargetDays.toDouble(),
    "energyPerKgKcal" to energyPerKgKcal,
    "maxChangePerReviewKcal" to maxChangePerReviewKcal.toDouble(),
    "reviewIntervalDays" to reviewIntervalDays.toDouble(),
    "phaseLockDays" to phaseLockDays.toDouble(),
    "stabilityWindowDays" to stabilityWindowDays.toDouble(),
    "stabilityMinWeighIns" to stabilityMinWeighIns.toDouble(),
    "stableWeightMaxKgPerWeek" to stableWeightMaxKgPerWeek,
    "weighInOutlierKg" to weighInOutlierKg,
    "cuttingStepKcal" to cuttingStepKcal.toDouble(),
    "cuttingMaxLossPercentPerWeek" to cuttingMaxLossPercentPerWeek,
)

/** The default parameters with the changes of the user. */
fun RuleParameterOverrides.toParameters(): RuleParameters {
    val values = resolve(DEFAULT_PARAMETERS.toValues())
    fun int(name: String) = values.getValue(name).roundToInt()
    fun double(name: String) = values.getValue(name)
    return RuleParameters(
        trendWindowDays = int("trendWindowDays"),
        trendMinWeighIns = int("trendMinWeighIns"),
        observationWindowDays = int("observationWindowDays"),
        observationMinTargetDays = int("observationMinTargetDays"),
        energyPerKgKcal = double("energyPerKgKcal"),
        maxChangePerReviewKcal = int("maxChangePerReviewKcal"),
        reviewIntervalDays = int("reviewIntervalDays"),
        phaseLockDays = int("phaseLockDays"),
        stabilityWindowDays = int("stabilityWindowDays"),
        stabilityMinWeighIns = int("stabilityMinWeighIns"),
        stableWeightMaxKgPerWeek = double("stableWeightMaxKgPerWeek"),
        weighInOutlierKg = double("weighInOutlierKg"),
        cuttingStepKcal = int("cuttingStepKcal"),
        cuttingMaxLossPercentPerWeek = double("cuttingMaxLossPercentPerWeek"),
    )
}
