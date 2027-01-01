package com.shredlab.app.settings

import com.shredlab.core.rules.ACCEPTED_TARGET_KCAL

/** Reads a target in whole calories. Null when it is not a plausible target. */
internal fun parseTargetKcal(text: String): Int? =
    text.trim().toIntOrNull()?.takeIf { it in ACCEPTED_TARGET_KCAL }
