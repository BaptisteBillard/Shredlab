package com.shredlab.core.rules

/** A target with everything needed to explain it later, even after the rules or settings change. */
data class CalorieTarget(
    val caloriesKcal: Int,
    val macros: Macros,
    val reason: TargetReason,
    val rulesVersion: Int,
    val parameters: RuleParameters,
)

data class Macros(
    val proteinG: Int,
    val fatG: Int,
    val carbsG: Int,
)

data class TargetReason(
    val situation: TargetSituation,
    /** Adjustments made after the situation was decided, each with its own message in the app. */
    val notes: Set<TargetNote> = emptySet(),
)

/** Why the target was computed. Each mode adds its own situations. */
enum class TargetSituation {
    PHASE_START,
}

enum class TargetNote {
    /** The change was cut down to the maximum allowed between two reviews. */
    REVIEW_STEP_LIMITED,

    /** The target sits on the safety floor: a break at maintenance should be suggested. */
    AT_SAFETY_FLOOR,

    /** Protein and fat did not fit: no carbs, and less fat than planned. */
    FAT_REDUCED,

    /** Protein alone did not fit: no carbs, no fat, and less protein than planned. */
    PROTEIN_REDUCED,
}
