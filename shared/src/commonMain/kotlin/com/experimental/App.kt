package com.experimental

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.experimental.navigation.AppNavigation
import com.experimental.robot.presentation.ui.RobotColors

@Composable
@Preview(device = "spec:width=1280dp,height=800dp,dpi=240,orientation=landscape")
fun App() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = RobotColors.accent,
            background = RobotColors.background,
            surface = RobotColors.surfaceSolid,
        ),
    ) {
        AppNavigation(modifier = Modifier.fillMaxSize())
    }
}
