package com.shredlab.core.rules

import java.time.LocalDate

/** Made-up values only. */
internal val TODAY: LocalDate = LocalDate.of(2026, 3, 30)

internal val MAN = BodyProfile(heightCm = 180.0, birthDate = LocalDate.of(1996, 1, 1), sex = Sex.MALE)

internal fun daysAgo(count: Int): LocalDate = TODAY.minusDays(count.toLong())
