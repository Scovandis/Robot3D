package com.experimental.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Root of the app's navigation graph. New screens are added as sibling
 * [Route] subtypes and registered in [AppNavigation]'s entryProvider.
 */
@Serializable
sealed interface Route : NavKey

@Serializable
data object RobotControl : Route

@Serializable
data object Settings : Route
