package com.shredlab.core.domain.model

import java.time.LocalDate

/** Enum names are stored in the database: renaming one needs a migration. */
enum class TargetStatus { PROPOSED, ACCEPTED, REJECTED }

/** A target with everything needed to explain it later, even after the rules or settings change. */
data class CalorieTarget(
    /** 0 until the target is saved. */
    val id: Long = 0,
    /** The day it was computed. */
    val date: LocalDate,
    val caloriesKcal: Int,
    val proteinG: Int,
    val fatG: Int,
    val carbsG: Int,
    val status: TargetStatus,
    /** The day the user accepted or refused, null while proposed. May be later than [date]. */
    val decidedOn: LocalDate? = null,
    val reason: TargetReason,
    val rulesVersion: Int,
    /** Every parameter used by the rules, default values included. */
    val parameters: Map<String, Double>,
)

/** Codes given by the rules; the app turns them into text. */
data class TargetReason(
    val situation: String,
    val notes: Set<String> = emptySet(),
)
