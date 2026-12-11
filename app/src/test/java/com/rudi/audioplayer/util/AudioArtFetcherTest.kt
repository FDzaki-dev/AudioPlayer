package com.rudi.audioplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioArtFetcherTest {

    @Test
    fun `ukuran tak diketahui memakai batas atas 512`() {
        assertEquals(512, ArtThumbSize.edgeFor(0))
        assertEquals(512, ArtThumbSize.edgeFor(-1))
    }

    @Test
    fun `baris daftar dan mini player jatuh ke ember 128 yang sama`() {
        // Perangkat user (log v740): 440 dpi x 0,90 = kepadatan 2,475 -> 48dp = 119 px, 44dp = 109 px
        assertEquals(128, ArtThumbSize.edgeFor(119))
        assertEquals(128, ArtThumbSize.edgeFor(109))
        assertEquals(128, ArtThumbSize.edgeFor(1))
        assertEquals(128, ArtThumbSize.edgeFor(128))
    }

    @Test
    fun `ukuran dibulatkan ke atas ke kelipatan 64 dan dibatasi 512`() {
        assertEquals(192, ArtThumbSize.edgeFor(129))
        assertEquals(320, ArtThumbSize.edgeFor(300))
        assertEquals(512, ArtThumbSize.edgeFor(511))
        assertEquals(512, ArtThumbSize.edgeFor(512))
        assertEquals(512, ArtThumbSize.edgeFor(740))
        assertEquals(512, ArtThumbSize.edgeFor(Int.MAX_VALUE))
    }

    @Test
    fun `hasil tak pernah lebih kecil dari permintaan sampai batas atas`() {
        for (px in 1..600) {
            val edge = ArtThumbSize.edgeFor(px)
            assertTrue("px=$px edge=$edge", edge >= minOf(px, ArtThumbSize.MAX_EDGE_PX))
            assertTrue("px=$px edge=$edge", edge in ArtThumbSize.MIN_EDGE_PX..ArtThumbSize.MAX_EDGE_PX)
            assertEquals("px=$px edge=$edge", 0, edge % 64)
        }
    }

    @Test
    fun `lagu tanpa sampul diingat sampai ttl lalu dicoba lagi`() {
        var now = 1_000L
        val cache = MissingArtCache(ttlMs = 100L, maxEntries = 10, clock = { now })
        assertFalse(cache.isMissing("a"))
        cache.markMissing("a")
        assertTrue(cache.isMissing("a"))
        now += 99L
        assertTrue(cache.isMissing("a"))
        now += 1L
        assertFalse(cache.isMissing("a"))
    }

    @Test
    fun `menandai ulang memulai ttl dari awal dan kunci lain tak terpengaruh`() {
        var now = 0L
        val cache = MissingArtCache(ttlMs = 100L, maxEntries = 10, clock = { now })
        cache.markMissing("a")
        now = 60L
        cache.markMissing("a")
        now = 140L
        assertTrue(cache.isMissing("a"))
        assertFalse(cache.isMissing("b"))
    }

    @Test
    fun `melewati batas entri mengosongkan tabel`() {
        val cache = MissingArtCache(ttlMs = 1_000L, maxEntries = 3, clock = { 0L })
        cache.markMissing("a")
        cache.markMissing("b")
        cache.markMissing("c")
        cache.markMissing("d")
        assertFalse(cache.isMissing("a"))
        assertTrue(cache.isMissing("d"))
    }
}
