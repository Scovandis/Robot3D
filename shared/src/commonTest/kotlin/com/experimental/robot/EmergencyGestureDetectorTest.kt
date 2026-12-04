package com.experimental.robot

import com.experimental.robot.domain.gesture.EmergencyGestureDetector
import com.experimental.robot.domain.model.FingerState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmergencyGestureDetectorTest {

    private val thumbOnly = FingerState(thumb = true)
    private val openPalm = FingerState(thumb = true, index = true, middle = true, ring = true, pinky = true)

    @Test
    fun menahan_jempol_selama_durasi_memicu_emergency() {
        val detector = EmergencyGestureDetector(holdMs = 1_000L)

        assertFalse(detector.update(thumbOnly, handDetected = true, nowMs = 0L))
        assertEquals(0f, detector.progress)

        assertFalse(detector.update(thumbOnly, handDetected = true, nowMs = 500L))
        assertEquals(0.5f, detector.progress)

        assertTrue(detector.update(thumbOnly, handDetected = true, nowMs = 1_000L))
        assertEquals(1f, detector.progress)
    }

    @Test
    fun kehilangan_tangan_atau_ubah_gestur_mereset_progres() {
        val detector = EmergencyGestureDetector(holdMs = 1_000L)

        detector.update(thumbOnly, handDetected = true, nowMs = 0L)
        detector.update(thumbOnly, handDetected = true, nowMs = 600L)
        assertTrue(detector.progress > 0f)

        assertFalse(detector.update(openPalm, handDetected = true, nowMs = 700L))
        assertEquals(0f, detector.progress)

        detector.update(thumbOnly, handDetected = true, nowMs = 800L)
        assertFalse(detector.update(thumbOnly, handDetected = false, nowMs = 1_900L))
        assertEquals(0f, detector.progress)
    }
}
