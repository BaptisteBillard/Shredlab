package com.shredlab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.shredlab.app.health.HealthViewModel
import com.shredlab.app.ui.ShredlabApp
import com.shredlab.app.ui.ShredlabTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val health: HealthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShredlabTheme {
                ShredlabApp(health)
            }
        }
    }

    /** Each time the app comes to the front, never in the background. */
    override fun onStart() {
        super.onStart()
        health.sync()
    }
}
