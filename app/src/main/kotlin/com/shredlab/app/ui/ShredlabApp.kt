package com.shredlab.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shredlab.app.R
import com.shredlab.app.health.HealthScreen
import com.shredlab.app.health.HealthViewModel
import com.shredlab.app.settings.SettingsScreen
import com.shredlab.app.settings.SettingsViewModel
import com.shredlab.app.today.TodayScreen
import com.shredlab.app.today.TodayViewModel
import com.shredlab.app.weight.WeightEntryScreen
import com.shredlab.app.weight.WeightEntryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShredlabApp(
    today: TodayViewModel,
    health: HealthViewModel,
    weightEntry: WeightEntryViewModel,
    settings: SettingsViewModel,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val current = Destination.entries.firstOrNull { it.route == currentRoute } ?: Destination.TODAY

    Scaffold(
        topBar = {
            if (currentRoute == WEIGHT_ENTRY_ROUTE) {
                TopAppBar(
                    title = { Text(stringResource(R.string.weight_entry_title)) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                        }
                    },
                )
            } else {
                TopAppBar(title = { Text(stringResource(current.title)) })
            }
        },
        bottomBar = {
            ShredlabNavigationBar(
                current = current,
                onSelect = select@{ destination ->
                    if (destination == Destination.TODAY) {
                        // Always at the bottom of the stack: also leaves the screens opened from it.
                        navController.popBackStack(destination.route, inclusive = false)
                        return@select
                    }
                    navController.openTab(destination)
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.TODAY.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            Destination.entries.forEach { destination ->
                composable(destination.route) {
                    when (destination) {
                        Destination.TODAY -> TodayScreen(
                            viewModel = today,
                            onOpenSettings = { navController.openTab(Destination.SETTINGS) },
                            onEnterWeight = {
                                weightEntry.open()
                                navController.navigate(WEIGHT_ENTRY_ROUTE) { launchSingleTop = true }
                            },
                        )
                        Destination.HEALTH -> HealthScreen(health)
                        Destination.SETTINGS -> SettingsScreen(settings)
                        // Empty for now: each screen gets its content in its own PR (docs/BACKLOG.md).
                        else -> Box(Modifier.fillMaxSize())
                    }
                }
            }
            composable(WEIGHT_ENTRY_ROUTE) {
                WeightEntryScreen(
                    viewModel = weightEntry,
                    onDone = { navController.popBackStack(Destination.TODAY.route, inclusive = false) },
                )
            }
        }
    }
}

private fun NavController.openTab(destination: Destination) {
    navigate(destination.route) {
        // Back from any screen returns to the start screen.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ShredlabNavigationBar(current: Destination, onSelect: (Destination) -> Unit) {
    NavigationBar {
        Destination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination == current,
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = {
                    Text(
                        text = stringResource(destination.shortLabel),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
