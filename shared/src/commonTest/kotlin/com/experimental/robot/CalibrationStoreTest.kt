package com.experimental.robot

import com.experimental.robot.data.CalibrationStore
import com.experimental.robot.data.InMemoryKeyValueStore
import com.experimental.robot.domain.calibration.CalibrationProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalibrationStoreTest {

    @Test
    fun belum_pernah_kalibrasi_tidak_ada_profil_tersimpan() {
        assertNull(CalibrationStore(InMemoryKeyValueStore()).load())
    }

    @Test
    fun profil_yang_disimpan_terbaca_kembali_setelah_aplikasi_dibuka_ulang() {
        val disk = InMemoryKeyValueStore()
        val profile = CalibrationProfile(handSpan = 0.21f, neutralX = 0.42f, neutralY = 0.58f, reach = 0.31f)

        CalibrationStore(disk).save(profile)

        assertEquals(profile, CalibrationStore(disk).load())
    }

    @Test
    fun profil_tanpa_jangkauan_tidak_membawa_jangkauan_lama() {
        val disk = InMemoryKeyValueStore()
        val store = CalibrationStore(disk)
        store.save(CalibrationProfile(neutralX = 0.4f, neutralY = 0.6f, reach = 0.3f))

        store.save(CalibrationProfile(neutralX = 0.5f, neutralY = 0.5f, reach = null))

        assertNull(store.load()?.reach)
    }

    @Test
    fun nilai_rusak_diabaikan_dan_jatuh_ke_profil_bawaan() {
        val disk = InMemoryKeyValueStore()
        CalibrationStore(disk).save(CalibrationProfile(neutralX = Float.NaN))

        assertNull(CalibrationStore(disk).load())
    }
}
