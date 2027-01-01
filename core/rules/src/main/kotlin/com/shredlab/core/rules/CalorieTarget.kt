package com.shredlab.core.rules

/** A target with everything needed to explain it later, even after the rules or settings change. */
data class CalorieTarget(
    val caloriesKcal: Int,
    val reason: TargetReason,
    val rulesVersion: Int,
    val parameters: RuleParameters,
)

data class TargetReason(
    val situation: TargetSituation,
    /** Adjustments made after the situation was decided, each with its own message in the app. */
    val notes: Set<TargetNote> = emptySet(),
)

/** Why the target was computed. Each mode adds its own situations. */
enum class TargetSituation {
    PHASE_START,

    /** The weight is stable or rising: the target goes down. */
    CUTTING_TOO_SLOW,

    /** The weight goes down at a suitable rate: the target is kept. */
    CUTTING_ON_TRACK,

    /** The weight goes down too fast: the target goes up. */
    CUTTING_TOO_FAST,
}

enum class TargetNote {
    /** The change was cut down to the maximum allowed between two reviews. */
    REVIEW_STEP_LIMITED,

    /** The target sits on the safety floor: a break at maintenance should be suggested. */
    AT_SAFETY_FLOOR,
}
