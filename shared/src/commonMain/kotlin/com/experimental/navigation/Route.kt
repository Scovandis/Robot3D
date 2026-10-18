package com.experimental.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable
sealed interface Route : NavKey

@Serializable
data object RobotControl : Route

@Serializable
data object Settings : Route

/**
 * `rememberNavBackStack` refuses to run unless `serializersModule` actually registers `NavKey`
 * open polymorphism via `polymorphic(NavKey::class) { ... }` - an empty/default module (which is
 * all `polymorphicDefaultSerializer`/`polymorphicDefaultDeserializer` alone produced) throws:
 * "You must pass a `SavedStateConfiguration.serializersModule` configured to handle `NavKey`
 * open polymorphism."
 *
 * So every current `Route` subtype is registered explicitly below (required). The
 * `polymorphicDefault*` fallback is kept on top so a *future* `Route` subtype someone forgets to
 * add here still (de)serializes via `Route.serializer()` instead of crashing - see "fix force
 * close".
 */
@OptIn(ExperimentalSerializationApi::class)
val RouteSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(RobotControl::class, RobotControl.serializer())
            subclass(Settings::class, Settings.serializer())
        }
        polymorphicDefaultSerializer(NavKey::class) { value ->
            @Suppress("UNCHECKED_CAST")
            (value as? Route)?.let { Route.serializer() as SerializationStrategy<NavKey> }
        }
        polymorphicDefaultDeserializer(NavKey::class) { _ ->
            @Suppress("UNCHECKED_CAST")
            Route.serializer() as DeserializationStrategy<NavKey>
        }
    }
}
