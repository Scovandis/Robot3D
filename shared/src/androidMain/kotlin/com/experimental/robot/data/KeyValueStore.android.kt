package com.experimental.robot.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private class SharedPreferencesKeyValueStore(private val prefs: SharedPreferences) : KeyValueStore {

    override fun getFloat(key: String): Float? =
        if (prefs.contains(key)) prefs.getFloat(key, 0f) else null

    override fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

@Composable
actual fun rememberPlatformKeyValueStore(): KeyValueStore {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        SharedPreferencesKeyValueStore(appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }
}

private const val PREFS_NAME = "robot_settings"
