package com.shredlab.core.rules

import java.time.LocalDate

/** A computed value, or everything that is missing to compute it. */
sealed interface Estimate<out T> {
    data class Available<T>(val value: T) : Estimate<T>

    data class Missing(val data: List<MissingData>) : Estimate<Nothing>
}

/** Describes a data gap precisely enough for the app to explain it. Both dates are inclusive. */
sealed interface MissingData {
    val from: LocalDate
    val to: LocalDate
    val found: Int
    val required: Int

    data class WeighIns(
        override val from: LocalDate,
        override val to: LocalDate,
        override val found: Int,
        override val required: Int,
    ) : MissingData

    data class CompleteDays(
        override val from: LocalDate,
        override val to: LocalDate,
        override val found: Int,
        override val required: Int,
    ) : MissingData

    /** Days on which the target was followed. */
    data class FollowedDays(
        override val from: LocalDate,
        override val to: LocalDate,
        override val found: Int,
        override val required: Int,
    ) : MissingData
}

/** What is missing, empty when the value is available. */
fun Estimate<*>.missingData(): List<MissingData> = when (this) {
    is Estimate.Available -> emptyList()
    is Estimate.Missing -> data
}
