package com.rudi.audioplayer.playback

import kotlin.random.Random

/**
 * Batch 743 — laporan user: lagu diputar dari luar playlist buatan (mis. seksi "Baru Diputar" di Beranda) lalu Shuffle/
 * Repeat hanya mengulang beberapa lagu yang sama tanpa meluaskan jangkauan.
 *
 * Akar: tiap seksi Beranda memutar `playQueue(isiSeksi, index)` — antrean = HANYA isi seksi (13-15 lagu; log debug user
 * menunjukkan "indeks=1/13" dan "1/15"). Shuffle (urutan acak `AntiRepeatShuffleOrder`) dan Repeat All hanya berputar di
 * antrean itu; "Radio" baru menambah lagu saat antrean HABIS dengan Repeat OFF, jadi di Shuffle/Repeat All tak pernah aktif.
 *
 * Perbaikan: antrean seksi diperluas di muka dengan [extraCount] lagu acak dari library yang BUKAN bagian seksi. Isi seksi
 * tetap di depan dan berurutan (lagu yang diketuk tetap di [ExpandedQueue.startIndex] = indeks aslinya di seksi), sisipan
 * mengikuti di belakang; saat Shuffle aktif, seluruh gabungan (seksi + sisipan) ikut diacak sehingga jangkauannya meluas.
 *
 * Murni (tanpa Android) dan generik atas tipe lagu supaya bisa dites di JVM biasa. [keyOf] = identitas unik lagu (id),
 * dipakai menyaring lagu seksi dari library dan membuang duplikat di library.
 */
const val SECTION_QUEUE_EXTRA = 40

data class ExpandedQueue<T>(val songs: List<T>, val startIndex: Int)

fun <T> expandQueueWithLibrary(
    section: List<T>,
    library: List<T>,
    startIndex: Int,
    extraCount: Int = SECTION_QUEUE_EXTRA,
    random: Random = Random.Default,
    keyOf: (T) -> Long
): ExpandedQueue<T> {
    if (section.isEmpty()) return ExpandedQueue(section, startIndex)
    val start = startIndex.coerceIn(0, section.lastIndex)
    if (extraCount <= 0 || library.isEmpty()) return ExpandedQueue(section, start)

    val seen = HashSet<Long>(section.size * 2 + 16)
    section.forEach { seen.add(keyOf(it)) }
    val candidates = ArrayList<T>(library.size)
    for (song in library) {
        if (seen.add(keyOf(song))) candidates.add(song)
    }
    if (candidates.isEmpty()) return ExpandedQueue(section, start)

    val extras = candidates.shuffled(random).take(extraCount)
    return ExpandedQueue(section + extras, start)
}
