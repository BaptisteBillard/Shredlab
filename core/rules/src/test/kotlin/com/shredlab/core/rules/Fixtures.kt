package com.shredlab.core.rules

import java.time.LocalDate

/** Made-up values only. */
internal val TODAY: LocalDate = LocalDate.of(2026, 3, 30)

internal fun daysAgo(count: Int): LocalDate = TODAY.minusDays(count.toLong())
