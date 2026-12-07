package com.experimental.robot.presentation.ui

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScrollZoomTest {

    @Test
    fun gulir_ke_atas_memperbesar_dan_ke_bawah_memperkecil() {
        assertTrue(scrollZoomScale(-1f) > 1f, "wheel up zooms in")
        assertTrue(scrollZoomScale(1f) < 1f, "wheel down zooms out")
        assertEquals(1f, scrollZoomScale(0f))
    }

    @Test
    fun naik_lalu_turun_satu_takik_kembali_ke_zoom_semula() {
        assertTrue(abs(scrollZoomScale(-1f) * scrollZoomScale(1f) - 1f) < 1e-5f)
    }

    @Test
    fun gulir_sangat_cepat_dibatasi_agar_kamera_tidak_melompat() {
        assertEquals(scrollZoomScale(-5f), scrollZoomScale(-40f))
        assertEquals(scrollZoomScale(5f), scrollZoomScale(40f))
    }
}
