package com.shredlab.core.rules

/** Result of a daily check, always with its explanation. */
sealed interface ReviewOutcome {
    /** No review today: the target stays as it is. */
    data class Unchanged(val status: ReviewStatus.Blocked) : ReviewOutcome

    /** The review took place. The target may be equal to the current one, with the reason to keep it. */
    data class Reviewed(val target: CalorieTarget) : ReviewOutcome
}
