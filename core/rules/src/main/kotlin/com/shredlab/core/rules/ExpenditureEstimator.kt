package com.shredlab.core.rules

import java.time.LocalDate

/** Estimates the daily energy expenditure from intake and weight change. */
interface ExpenditureEstimator {
    fun estimate(days: List<DayData>, profile: BodyProfile, today: LocalDate): Estimate<Expenditure>
}

data class Expenditure(
    val kcalPerDay: Double,
    val averageIntakeKcal: Double,
    val completeDays: Int,
    val weightChange: WeightChange,
)

class DefaultExpenditureEstimator(
    private val parameters: RuleParameters,
    private val weightTrend: WeightTrendEstimator,
    private val dayCompleteness: DayCompletenessRule,
    private val basalMetabolicRate: BasalMetabolicRate,
) : ExpenditureEstimator {
    override fun estimate(
        days: List<DayData>,
        profile: BodyProfile,
        today: LocalDate,
    ): Estimate<Expenditure> {
        // Without a current trend there is no metabolic rate, so complete days cannot be counted.
        val trendKg = when (val trend = weightTrend.trend(days, today)) {
            is Estimate.Available -> trend.value
            is Estimate.Missing -> return Estimate.Missing(
                (trend.data + weightTrend.change(days, today).missingData()).distinct(),
            )
        }
        val bmr = basalMetabolicRate.kcal(profile, trendKg, today)

        // The window ends yesterday: it holds the days eaten between the two compared trends.
        val window = parameters.observationWindowDays
        val from = today.minusDays(window.toLong())
        val to = today.minusDays(1)
        val intakes = days
            .filter { it.date in from..to && dayCompleteness.isComplete(it, today, bmr) }
            .mapNotNull { it.caloriesKcal }

        val required = parameters.observationMinCompleteDays
        val missingDays = if (intakes.size < required) {
            listOf(MissingData.CompleteDays(from, to, intakes.size, required))
        } else {
            emptyList()
        }
        return when (val change = weightTrend.change(days, today)) {
            is Estimate.Missing -> Estimate.Missing(change.data + missingDays)
            is Estimate.Available -> {
                if (missingDays.isNotEmpty()) return Estimate.Missing(missingDays)
                val averageIntake = intakes.average()
                Estimate.Available(
                    Expenditure(
                        kcalPerDay = averageIntake -
                            change.value.kg * parameters.energyPerKgKcal / window,
                        averageIntakeKcal = averageIntake,
                        completeDays = intakes.size,
                        weightChange = change.value,
                    ),
                )
            }
        }
    }
}
