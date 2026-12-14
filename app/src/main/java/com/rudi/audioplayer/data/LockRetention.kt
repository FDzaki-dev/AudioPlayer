package com.rudi.audioplayer.data

/**
 * Batch 771 — retensi kunci aplikasi: berapa lama SONIX boleh ditinggalkan SEBELUM PIN/sidik jari diminta lagi.
 * [INSTANT] = perilaku lama (default, paling aman): kunci terpasang begitu app ditinggalkan. Disimpan lewat [key] (bukan urutan
 * enum) supaya aman diubah; nilai tak dikenal/rusak = [INSTANT] (paling ketat).
 */
enum class LockRetention(val key: String, val millis: Long, val label: String) {
    INSTANT("instant", 0L, "Langsung"),
    SECONDS_30("30s", 30_000L, "30 detik"),
    MINUTE_1("1m", 60_000L, "1 menit"),
    MINUTES_5("5m", 300_000L, "5 menit"),
    MINUTES_15("15m", 900_000L, "15 menit");

    companion object {
        fun fromKey(key: String?): LockRetention = entries.firstOrNull { it.key == key } ?: INSTANT
    }
}

/**
 * Keputusan murni "kunci lagi saat app kembali tampil?" (diuji JVM tanpa Context). Waktu = `SystemClock.elapsedRealtime()` (monotonik:
 * mengubah jam sistem tak bisa memperpanjang retensi). Tanpa catatan waktu, jam mundur (mis. reboot), atau durasi >= retensi = KUNCI.
 */
internal object LockRetentionPolicy {
    fun shouldRelock(retention: LockRetention, backgroundedAtMs: Long, nowMs: Long): Boolean {
        if (retention == LockRetention.INSTANT) return true
        if (backgroundedAtMs < 0L) return true
        val awayMs = nowMs - backgroundedAtMs
        if (awayMs < 0L) return true
        return awayMs >= retention.millis
    }
}
