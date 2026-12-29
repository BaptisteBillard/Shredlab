package com.shredlab.core.domain.model

import java.time.LocalDate

/** Enum names are stored in the database: renaming one needs a migration. */
enum class Muscle { CHEST, BACK, BICEPS, TRICEPS, SHOULDERS, ABS, LEGS }

data class WorkoutSession(
    /** 0 until the session is saved. */
    val id: Long = 0,
    val date: LocalDate,
    /** From 1 to 10. */
    val feeling: Int,
    val comment: String? = null,
    val setsByMuscle: Map<Muscle, Int> = emptyMap(),
)
