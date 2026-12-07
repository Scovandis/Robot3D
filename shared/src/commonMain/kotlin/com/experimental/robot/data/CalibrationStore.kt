package com.experimental.robot.data

import com.experimental.robot.domain.calibration.CalibrationProfile

/** Saves the last calibration so it survives app restarts. */
class CalibrationStore(private val store: KeyValueStore) {

    fun load(): CalibrationProfile? {
        val neutralX = store.getFloat(NEUTRAL_X) ?: return null
        val neutralY = store.getFloat(NEUTRAL_Y) ?: return null
        val handSpan = store.getFloat(HAND_SPAN) ?: return null
        if (!neutralX.isFinite() || !neutralY.isFinite() || !handSpan.isFinite()) return null
        return CalibrationProfile(
            handSpan = handSpan,
            neutralX = neutralX,
            neutralY = neutralY,
            reach = store.getFloat(REACH)?.takeIf { it.isFinite() && it > 0f },
        )
    }

    fun save(profile: CalibrationProfile) {
        store.putFloat(NEUTRAL_X, profile.neutralX)
        store.putFloat(NEUTRAL_Y, profile.neutralY)
        store.putFloat(HAND_SPAN, profile.handSpan)
        val reach = profile.reach
        if (reach != null) store.putFloat(REACH, reach) else store.remove(REACH)
    }

    private companion object {
        // Versioned so a future change to the profile's meaning can ignore old values instead of misreading them.
        const val PREFIX = "calibration.v1."
        const val NEUTRAL_X = PREFIX + "neutralX"
        const val NEUTRAL_Y = PREFIX + "neutralY"
        const val HAND_SPAN = PREFIX + "handSpan"
        const val REACH = PREFIX + "reach"
    }
}
