package com.experimental.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.experimental.robot.di.RobotGraph
import com.experimental.robot.presentation.ui.BottomNavigationDock
import com.experimental.robot.presentation.ui.RobotControlScreen
import com.experimental.robot.presentation.ui.SettingsScreen

/**
 * App-wide Navigation 3 host. The back stack lives in commonMain so it is
 * shared verbatim across Android, iOS and desktop.
 *
 * The ViewModel is created here, above [NavDisplay], instead of inside each screen —
 * that way every route shares the same controller/state instead of each screen owning
 * its own instance.
 */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val viewModel = viewModel { RobotGraph.createRobotControlViewModel() }
    val backStack = rememberNavBackStack(SavedStateConfiguration.DEFAULT, RobotControl)

    val currentTab = when (backStack.lastOrNull()) {
        Settings -> "Settings"
        else -> "Home"
    }

    Column(modifier = modifier.fillMaxSize()) {
        NavDisplay(
            modifier = Modifier.weight(1f).fillMaxSize(),
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
            entryProvider = entryProvider {
                entry<RobotControl> {
                    RobotControlScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = viewModel,
                        onNavigateToSettings = {
                            if (backStack.lastOrNull() != Settings) backStack.add(Settings)
                        },
                    )
                }
                entry<Settings> {
                    SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                    )
                }
            },
        )

        // Dock persisten lintas route — bukan lagi bagian dari RobotControlScreen saja.
        BottomNavigationDock(
            currentTab = currentTab,
            onTabSelect = { tab ->
                when (tab) {
                    "Home" -> {
                        if (backStack.lastOrNull() != RobotControl) {
                            backStack.clear()
                            backStack.add(RobotControl)
                        }
                    }
                    "Settings" -> {
                        if (backStack.lastOrNull() != Settings) backStack.add(Settings)
                    }
                    "Calibration" -> {
                        // Overlay wizard-nya dirender di dalam RobotControlScreen, jadi pastikan
                        // Home yang aktif dulu supaya hasil startCalibration() kelihatan.
                        if (backStack.lastOrNull() != RobotControl) {
                            backStack.clear()
                            backStack.add(RobotControl)
                        }
                        viewModel.startCalibration()
                    }
                    else -> Unit // Record/Replay: belum ada fitur (AUDIT_INCOMPLETE.md #7)
                }
            },
        )
    }
}
