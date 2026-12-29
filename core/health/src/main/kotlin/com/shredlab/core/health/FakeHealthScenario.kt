package com.shredlab.core.health

import java.time.LocalDate

/** Invented data: these values describe nobody. They are examples, not rule parameters. */
enum class FakeHealthScenario(
    private val caloriesKcal: Double,
    private val weeklyLossKg: Double,
    private val hasGaps: Boolean = false,
) {
    /** About 0.7 % of body weight lost per week, every day filled in. */
    NORMAL_CUT(caloriesKcal = 2000.0, weeklyLossKg = 0.56),

    /** Same pace, but too few weigh-ins and nutrition days to estimate anything. */
    MISSING_DATA(caloriesKcal = 2000.0, weeklyLossKg = 0.56, hasGaps = true),

    /** More than 1 % of body weight lost per week. */
    FAST_LOSS(caloriesKcal = 1450.0, weeklyLossKg = 1.04),
    ;

    /** The trend ends at [CURRENT_WEIGHT_KG] today; the same date and offset always give the same day. */
    internal fun day(date: LocalDate, daysAgo: Int): HealthDay {
        // Changes over the week, with a zero average over any 7 days.
        val variation = VARIATIONS[date.dayOfWeek.ordinal]
        return HealthDay(
            date = date,
            nutrition = nutrition(caloriesKcal + variation * 100, withMacros = !hasGaps || daysAgo % 7 != 1)
                .takeUnless { hasGaps && daysAgo % 7 >= 4 },
            steps = (9000L + variation * 800).takeUnless { hasGaps && daysAgo % 5 == 2 },
            weightKg = (CURRENT_WEIGHT_KG + weeklyLossKg / 7 * daysAgo + variation * 0.1)
                .takeUnless { hasGaps && daysAgo % 3 != 0 },
        )
    }

    private fun nutrition(calories: Double, withMacros: Boolean) =
        if (withMacros) {
            DayNutrition(
                caloriesKcal = calories,
                proteinG = PROTEIN_G,
                fatG = FAT_G,
                carbsG = (calories - PROTEIN_G * 4 - FAT_G * 9) / 4,
            )
        } else {
            DayNutrition(caloriesKcal = calories, proteinG = null, fatG = null, carbsG = null)
        }

    private companion object {
        const val CURRENT_WEIGHT_KG = 80.0
        const val PROTEIN_G = 160.0
        const val FAT_G = 64.0
        val VARIATIONS = listOf(1, -1, 0, -2, 0, 3, -1)
    }
}
