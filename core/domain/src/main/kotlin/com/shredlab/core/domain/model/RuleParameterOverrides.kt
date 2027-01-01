package com.shredlab.core.domain.model

/**
 * Rule parameters changed by the user, by parameter name. Only changes are kept, so that every
 * other parameter follows the default values of `core/rules`, even after they are updated.
 */
data class RuleParameterOverrides(val values: Map<String, Double> = emptyMap()) {
    /** Every parameter of [defaults], changed or not. A name that the rules no longer know is ignored. */
    fun resolve(defaults: Map<String, Double>): Map<String, Double> =
        defaults.mapValues { (name, default) -> values[name] ?: default }
}
