package com.shredlab.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.shredlab.app.R

/** Opened from [Destination.TODAY], not from the navigation bar. */
const val WEIGHT_ENTRY_ROUTE = "weight_entry"

/** The five main screens, in navigation bar order. */
enum class Destination(
    val route: String,
    @param:StringRes val title: Int,
    @param:StringRes val shortLabel: Int,
    @param:DrawableRes val icon: Int,
) {
    TODAY("today", R.string.today_title, R.string.today_label, R.drawable.ic_today),
    ADD_WORKOUT("add_workout", R.string.add_workout_title, R.string.add_workout_label, R.drawable.ic_add),
    PROGRESS("progress", R.string.progress_title, R.string.progress_label, R.drawable.ic_progress),
    HEALTH("health", R.string.health_title, R.string.health_label, R.drawable.ic_health),
    SETTINGS("settings", R.string.settings_title, R.string.settings_label, R.drawable.ic_settings),
}
