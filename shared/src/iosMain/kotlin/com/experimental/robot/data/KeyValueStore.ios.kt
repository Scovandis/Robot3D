package com.experimental.robot.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

private class UserDefaultsKeyValueStore(private val defaults: NSUserDefaults) : KeyValueStore {

    // floatForKey returns 0 for a missing key, so check presence first.
    override fun getFloat(key: String): Float? =
        if (defaults.objectForKey(key) != null) defaults.floatForKey(key) else null

    override fun putFloat(key: String, value: Float) {
        defaults.setFloat(value, forKey = key)
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey(key)
    }
}

@Composable
actual fun rememberPlatformKeyValueStore(): KeyValueStore =
    remember { UserDefaultsKeyValueStore(NSUserDefaults.standardUserDefaults) }
