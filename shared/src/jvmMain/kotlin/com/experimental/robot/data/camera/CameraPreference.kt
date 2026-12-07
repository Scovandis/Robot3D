package com.experimental.robot.data.camera

import java.util.prefs.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which camera the desktop app uses for hand tracking, as the OS's camera number (0 = first).
 * Kept in the same java.util.prefs node as the rest of the app's desktop settings.
 */
class CameraPreference(private val prefs: Preferences) {

    private val _selectedIndex = MutableStateFlow(prefs.getInt(KEY, DEFAULT_INDEX).coerceAtLeast(0))

    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    fun select(index: Int) {
        require(index >= 0) { "camera index must not be negative: $index" }
        prefs.putInt(KEY, index)
        prefs.flush()
        _selectedIndex.value = index
    }

    companion object {
        private const val KEY = "camera.index"
        private const val DEFAULT_INDEX = 0

        val shared: CameraPreference by lazy {
            CameraPreference(Preferences.userRoot().node("com/experimental/robot"))
        }

        /** Cameras to try, in order: the chosen one, then the first camera if the chosen one is gone. */
        fun camerasToTry(selected: Int): List<Int> = listOf(selected, DEFAULT_INDEX).distinct()
    }
}
