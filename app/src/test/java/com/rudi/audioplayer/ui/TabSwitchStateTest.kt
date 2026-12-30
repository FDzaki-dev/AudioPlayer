package com.rudi.audioplayer.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TabSwitchStateTest {
    @Test
    fun `isi baru berganti hanya setelah commit`() {
        val state = TabSwitchState(0, 3)
        state.select(2)
        assertEquals(2, state.target)
        assertEquals(0, state.shown)
        state.commit()
        assertEquals(2, state.shown)
    }

    @Test
    fun `indeks di luar rentang diabaikan`() {
        val state = TabSwitchState(9, 3)
        assertEquals(2, state.target)
        state.select(3)
        state.select(-1)
        assertEquals(2, state.target)
    }

    @Test
    fun `usapan pendek diabaikan dan arah mengikuti tata letak`() {
        assertEquals(0, swipeStep(-10f, 50f, rtl = false))
        assertEquals(1, swipeStep(-60f, 50f, rtl = false))
        assertEquals(-1, swipeStep(60f, 50f, rtl = false))
        assertEquals(-1, swipeStep(-60f, 50f, rtl = true))
    }
}
