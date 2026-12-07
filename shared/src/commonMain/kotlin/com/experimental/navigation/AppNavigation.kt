package com.experimental.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.experimental.robot.data.CalibrationStore
import com.experimental.robot.data.rememberPlatformKeyValueStore
import com.experimental.robot.di.RobotGraph
import com.experimental.robot.presentation.ui.BottomNavigationDock
import com.experimental.robot.presentation.ui.RobotControlScreen
import com.experimental.robot.presentation.ui.SettingsScreen

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val keyValueStore = rememberPlatformKeyValueStore()
    val viewModel = viewModel { RobotGraph.createRobotControlViewModel(CalibrationStore(keyValueStore)) }
    val backStack = rememberNavBackStack(RouteSavedStateConfiguration, RobotControl)

    val currentTab = when (backStack.lastOrNull()) {
        Settings -> "Settings"
        else -> "Home"
    }

    LaunchedEffect(currentTab) {
        viewModel.setLoopPaused(currentTab == "Settings")
    }

    Column(modifier = modifier.fillMaxSize()) {
        NavDisplay(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
            entryProvider = entryProvider {
                entry<RobotControl> {
                    RobotControlScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = viewModel,
                        onNavigateToSettings = {
                            viewModel.cancelCalibration()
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
                        viewModel.cancelCalibration()
                        if (backStack.lastOrNull() != Settings) backStack.add(Settings)
                    }
                    "Calibration" -> {
                        if (backStack.lastOrNull() != RobotControl) {
                            backStack.clear()
                            backStack.add(RobotControl)
                        }
                        viewModel.startCalibration()
                    }
                    else -> Unit
                }
            },
        )
    }
}
