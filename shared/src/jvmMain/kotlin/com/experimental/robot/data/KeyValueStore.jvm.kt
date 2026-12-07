package com.experimental.robot.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

private class PreferencesKeyValueStore(private val prefs: Preferences) : KeyValueStore {

    override fun getFloat(key: String): Float? =
        if (prefs.get(key, null) != null) prefs.getFloat(key, 0f) else null

    override fun putFloat(key: String, value: Float) {
        prefs.putFloat(key, value)
        prefs.flush()
    }

    override fun remove(key: String) {
        prefs.remove(key)
        prefs.flush()
    }
}

@Composable
actual fun rememberPlatformKeyValueStore(): KeyValueStore =
    remember { PreferencesKeyValueStore(Preferences.userRoot().node("com/experimental/robot")) }
