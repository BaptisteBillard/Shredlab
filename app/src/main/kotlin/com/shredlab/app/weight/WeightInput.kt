package com.shredlab.app.weight

import com.shredlab.core.rules.ACCEPTED_WEIGHT_KG
import java.util.Locale

private val FORMAT = Regex("""\d{1,3}([.,]\d{1,2})?""")

/** Reads a weight typed with a comma or a dot. Null when it is not a plausible weight. */
internal fun parseWeightKg(text: String): Double? =
    text.trim()
        .takeIf(FORMAT::matches)
        ?.replace(',', '.')
        ?.toDouble()
        ?.takeIf { it in ACCEPTED_WEIGHT_KG }

/** The text to edit for a weight: no useless zeros, and the decimal separator of the user. */
internal fun weightText(kg: Double, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.2f", kg).trimEnd('0').trimEnd('.', ',')
