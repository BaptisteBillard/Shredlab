package com.shredlab.core.rules

import kotlin.math.roundToInt

/** Splits a calorie target into grams of protein, fat and carbs. */
interface MacroSplitter {
    fun split(caloriesKcal: Int, trendWeightKg: Double): MacroSplit
}

data class MacroSplit(
    val macros: Macros,
    /** [TargetNote.FAT_REDUCED], [TargetNote.PROTEIN_REDUCED], or null when everything fits. */
    val note: TargetNote? = null,
)

class DefaultMacroSplitter(private val parameters: RuleParameters) : MacroSplitter {
    override fun split(caloriesKcal: Int, trendWeightKg: Double): MacroSplit {
        val protein = (parameters.proteinPerKgG * trendWeightKg).roundToInt()
        val fat = (parameters.fatPerKgG * trendWeightKg).roundToInt()

        val afterProtein = caloriesKcal - protein * parameters.proteinKcalPerG
        if (afterProtein < 0) {
            val reduced = (caloriesKcal / parameters.proteinKcalPerG).roundToInt()
            return MacroSplit(Macros(reduced, fatG = 0, carbsG = 0), TargetNote.PROTEIN_REDUCED)
        }
        val afterFat = afterProtein - fat * parameters.fatKcalPerG
        if (afterFat < 0) {
            val reduced = (afterProtein / parameters.fatKcalPerG).roundToInt()
            return MacroSplit(Macros(protein, reduced, carbsG = 0), TargetNote.FAT_REDUCED)
        }
        val carbs = (afterFat / parameters.carbsKcalPerG).roundToInt()
        return MacroSplit(Macros(protein, fat, carbs))
    }
}
