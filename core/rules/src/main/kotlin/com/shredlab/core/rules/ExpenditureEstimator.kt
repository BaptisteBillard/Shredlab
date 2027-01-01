package com.shredlab.core.rules

import java.time.LocalDate

/** Estimates the daily energy expenditure from the targets, assumed eaten, and weight change. */
interface ExpenditureEstimator {
    fun estimate(days: List<DayData>, today: LocalDate): Estimate<Expenditure>
}

data class Expenditure(
    val kcalPerDay: Double,
    val averageTargetKcal: Double,
    val targetDays: Int,
    val weightChange: WeightChange,
)

class DefaultExpenditureEstimator(
    private val parameters: RuleParameters,
    private val weightTrend: WeightTrendEstimator,
) : ExpenditureEstimator {
    override fun estimate(days: List<DayData>, today: LocalDate): Estimate<Expenditure> {
        // The window ends yesterday: it holds the days eaten between the two compared trends.
        val window = parameters.observationWindowDays
        val from = today.minusDays(window.toLong())
        val to = today.minusDays(1)
        val targets = days.filter { it.date in from..to }.mapNotNull { it.targetKcal }

        val required = parameters.observationMinTargetDays
        val missingDays = if (targets.size < required) {
            listOf(MissingData.TargetDays(from, to, targets.size, required))
        } else {
            emptyList()
        }
        return when (val change = weightTrend.change(days, today)) {
            is Estimate.Missing -> Estimate.Missing(change.data + missingDays)
            is Estimate.Available -> {
                if (missingDays.isNotEmpty()) return Estimate.Missing(missingDays)
                val averageTarget = targets.average()
                Estimate.Available(
                    Expenditure(
                        kcalPerDay = averageTarget -
                            change.value.kg * parameters.energyPerKgKcal / window,
                        averageTargetKcal = averageTarget,
                        targetDays = targets.size,
                        weightChange = change.value,
                    ),
                )
            }
        }
    }
}
