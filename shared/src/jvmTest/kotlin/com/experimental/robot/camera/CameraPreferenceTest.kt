package com.experimental.robot.camera

import com.experimental.robot.data.camera.CameraPreference
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CameraPreferenceTest {

    // A throwaway node, so the test never touches the user's real desktop settings.
    private val node: Preferences = Preferences.userRoot().node("com/experimental/robot-test/camera-${System.nanoTime()}")

    @AfterTest
    fun cleanUp() = node.removeNode()

    @Test
    fun tanpa_pilihan_memakai_kamera_pertama() {
        assertEquals(0, CameraPreference(node).selectedIndex.value)
    }

    @Test
    fun pilihan_kamera_tetap_ada_setelah_aplikasi_dibuka_ulang() {
        CameraPreference(node).select(2)
        assertEquals(2, CameraPreference(node).selectedIndex.value)
    }

    @Test
    fun pilihan_baru_langsung_terlihat_oleh_pratinjau_kamera() {
        val preference = CameraPreference(node)
        preference.select(1)
        assertEquals(1, preference.selectedIndex.value)
    }

    @Test
    fun kamera_pilihan_dicoba_dulu_lalu_kamera_pertama_kalau_hilang() {
        assertEquals(listOf(2, 0), CameraPreference.camerasToTry(2))
        assertEquals(listOf(0), CameraPreference.camerasToTry(0))
    }

    @Test
    fun nomor_kamera_negatif_ditolak() {
        assertFailsWith<IllegalArgumentException> { CameraPreference(node).select(-1) }
    }
}
