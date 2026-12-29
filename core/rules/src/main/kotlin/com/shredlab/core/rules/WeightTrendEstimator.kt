package com.shredlab.core.rules

import java.time.LocalDate

interface WeightTrendEstimator {
    /** Trend weight in kg on a given day, that day's weigh-in included. */
    fun trend(days: List<DayData>, on: LocalDate): Estimate<Double>

    /** Change of the trend over the observation window that ends on a given day. */
    fun change(days: List<DayData>, on: LocalDate): Estimate<WeightChange>
}

data class WeightChange(
    val startKg: Double,
    val endKg: Double,
    val overDays: Int,
) {
    val kg: Double get() = endKg - startKg

    /** Observed rate, relative to the trend at the start of the window. Negative when losing. */
    val percentPerWeek: Double get() = kg / startKg * 100 * DAYS_PER_WEEK / overDays
}

class DefaultWeightTrendEstimator(private val parameters: RuleParameters) : WeightTrendEstimator {
    override fun trend(days: List<DayData>, on: LocalDate): Estimate<Double> {
        val from = on.minusDays(parameters.trendWindowDays - 1L)
        val weights = days.filter { it.date in from..on }.mapNotNull { it.weightKg }
        val required = parameters.trendMinWeighIns
        if (weights.size < required) {
            return Estimate.Missing(listOf(MissingData.WeighIns(from, on, weights.size, required)))
        }
        return Estimate.Available(weights.average())
    }

    override fun change(days: List<DayData>, on: LocalDate): Estimate<WeightChange> {
        val window = parameters.observationWindowDays
        val start = trend(days, on.minusDays(window.toLong()))
        val end = trend(days, on)
        if (start is Estimate.Available && end is Estimate.Available) {
            return Estimate.Available(WeightChange(start.value, end.value, window))
        }
        return Estimate.Missing(start.missingData() + end.missingData())
    }
}
