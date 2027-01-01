package com.shredlab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.shredlab.app.health.HealthViewModel
import com.shredlab.app.settings.SettingsViewModel
import com.shredlab.app.today.TodayViewModel
import com.shredlab.app.ui.ShredlabApp
import com.shredlab.app.ui.ShredlabTheme
import com.shredlab.app.weight.WeightEntryViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val today: TodayViewModel by viewModels()
    private val health: HealthViewModel by viewModels()
    private val weightEntry: WeightEntryViewModel by viewModels()
    private val settings: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShredlabTheme {
                ShredlabApp(today, health, weightEntry, settings)
            }
        }
    }

    /** Each time the app comes to the front, never in the background. */
    override fun onStart() {
        super.onStart()
        today.refresh()
        health.sync()
    }
}
