package com.rudi.audioplayer.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryDensityTest {

    @Test
    fun `mode padat lebih rapat dari bawaan`() {
        assertTrue(CompactRowMetrics.ART_SIZE_DP < LibraryRowMetrics.ART_SIZE_DP)
        assertTrue(CompactRowMetrics.PADDING_V_DP < LibraryRowMetrics.ROW_PADDING_V_DP)
        assertTrue(CompactRowMetrics.MARGIN_V_DP < LibraryRowMetrics.ROW_MARGIN_V_DP)
    }
}
