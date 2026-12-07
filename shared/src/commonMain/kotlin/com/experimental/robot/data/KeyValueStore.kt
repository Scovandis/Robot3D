package com.experimental.robot.data

import androidx.compose.runtime.Composable

/** Minimal persistent key-value storage, backed by each platform's built-in preferences. */
interface KeyValueStore {
    fun getFloat(key: String): Float?
    fun putFloat(key: String, value: Float)
    fun remove(key: String)
}

/** Keeps values only for the life of the process: previews, tests and the default graph wiring. */
class InMemoryKeyValueStore : KeyValueStore {
    private val values = mutableMapOf<String, Float>()

    override fun getFloat(key: String): Float? = values[key]

    override fun putFloat(key: String, value: Float) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}

/** SharedPreferences on Android, NSUserDefaults on iOS, java.util.prefs on desktop. */
@Composable
expect fun rememberPlatformKeyValueStore(): KeyValueStore
