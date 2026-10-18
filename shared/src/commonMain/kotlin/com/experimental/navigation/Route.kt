package com.experimental.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule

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
 * Lets [androidx.navigation3.runtime.rememberNavBackStack] save/restore the back stack even
 * though [NavKey] (from the navigation3 library) isn't itself a `@Serializable sealed` type
 * kotlinx.serialization can enumerate ahead of time.
 *
 * Delegates every [NavKey] that is actually a [Route] to [Route.serializer] - the sealed
 * serializer the compiler plugin already generates for every current *and future* `: Route`
 * subtype - instead of listing concrete classes one by one.
 *
 * A manual `subclass(RobotControl::class)` / `subclass(Settings::class)` list used to live here
 * and caused a force close (see commit "fix force close"): a new `Route` subtype can be added
 * without remembering to also register it here, and the process-restore path would then fail to
 * (de)serialize the back stack the first time Android recreated the Activity. Routing through
 * [Route.serializer] removes that footgun entirely - there is nothing left to forget to update.
 */
@OptIn(ExperimentalSerializationApi::class)
val RouteSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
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
