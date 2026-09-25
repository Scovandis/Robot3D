package com.experimental.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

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

/**
 * Registers every [Route] subtype against the open [NavKey] polymorphism so
 * [androidx.navigation3.runtime.rememberNavBackStack] can save/restore the back stack.
 */
val RouteSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(RobotControl::class)
            subclass(Settings::class)
        }
    }
}
