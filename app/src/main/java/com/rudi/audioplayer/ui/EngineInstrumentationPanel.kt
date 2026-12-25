package com.rudi.audioplayer.ui

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rudi.audioplayer.BuildConfig
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Batch 834 — dipisah dari PermissionEngineDashboard.kt untuk mengisolasi NPE detektDebug.

// Ambang anggaran SONIX; ditampilkan di panel agar dasar vonisnya terlihat.
private const val APK_LIMIT = 10L * 1_048_576L
private const val DEX_LIMIT = 10L * 1_048_576L
private const val ARSC_LIMIT = 512L * 1024L

@Immutable
private data class EngineMetric(val label: String, val value: String, val passed: Boolean? = null)

@Immutable
private data class EngineSection(val title: String, val metrics: List<EngineMetric>)

// Nama dirakit dari daftar saat runtime agar R8 tidak menambahkan keep otomatis dari Class.forName berliteral.
// R8 boleh menggabungkan induk ke turunannya, jadi satu komponen bisa punya beberapa nama sah.
private val engineClasses = listOf(
    "Layanan pemutaran" to listOf("com.rudi.audioplayer.playback.PlaybackService"),
    "Crossfade" to listOf("com.rudi.audioplayer.playback.CrossfadeEngine"),
    "Equalizer" to listOf("com.rudi.audioplayer.playback.EqualizerController"),
    "ExoPlayer" to listOf("androidx.media3.exoplayer.ExoPlayerImpl"),
    "Media session" to listOf(
        "androidx.media3.session.MediaLibraryService\$MediaLibrarySession",
        "androidx.media3.session.MediaSession"
    )
)

private fun sizeMetric(label: String, bytes: Long, limit: Long) =
    EngineMetric(label, "${formatBytes(bytes)} (batas ${formatBytes(limit)})", bytes in 1L..limit)

private fun readApk(context: Context): EngineSection {
    val apk = context.applicationInfo.sourceDir
    val metrics = runCatching {
        val zip = ZipFile(apk)
        try {
            val entries = java.util.Collections.list(zip.entries())
            val dex = entries.filter { it.name.endsWith(".dex") }
            val arsc = entries.filter { it.name == "resources.arsc" }
            listOf(
                sizeMetric("Ukuran APK", java.io.File(apk).length(), APK_LIMIT),
                sizeMetric("DEX (${dex.size} berkas)", dex.map { it.size }.sum(), DEX_LIMIT),
                sizeMetric("Tabel resource", arsc.map { it.size }.sum(), ARSC_LIMIT),
                EngineMetric("Berkas res/", "${entries.count { it.name.startsWith("res/") }}"),
                EngineMetric("Pustaka native", "${entries.count { it.name.endsWith(".so") }}")
            )
        } finally {
            zip.close()
        }
    }.getOrElse { listOf(EngineMetric("APK", "Gagal dibaca: ${it.javaClass.simpleName}", false)) }
    val release = !BuildConfig.DEBUG
    val build = EngineMetric("Varian", if (release) "release (R8 + shrink)" else "debug (tanpa R8)", release)
    return EngineSection("Isi APK", listOf(build) + metrics)
}

private fun readRuntime(context: Context): EngineSection {
    val runtime = Runtime.getRuntime()
    val audio = context.getSystemService(AudioManager::class.java)
    val uptimeMin = (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 60_000L
    return EngineSection(
        "Runtime",
        listOf(
            EngineMetric(
                "Heap Java (batas 75%)",
                "${formatBytes(runtime.totalMemory() - runtime.freeMemory())} / ${formatBytes(runtime.maxMemory())}",
                runtime.totalMemory() - runtime.freeMemory() < runtime.maxMemory() / 4L * 3L
            ),
            EngineMetric("Heap native", formatBytes(Debug.getNativeHeapAllocatedSize())),
            EngineMetric("Thread aktif", "${Thread.activeCount()}"),
            EngineMetric("Jumlah GC", Debug.getRuntimeStat("art.gc.gc-count") ?: "-"),
            EngineMetric("Proses hidup", "$uptimeMin menit"),
            EngineMetric("Keluaran audio", "${audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE) ?: "-"} Hz, " +
                "buffer ${audio.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) ?: "-"}"),
            EngineMetric("Perangkat", "API ${Build.VERSION.SDK_INT}, ${Build.SUPPORTED_ABIS.firstOrNull() ?: "-"}")
        )
    )
}

private fun readClasses(context: Context): EngineSection = EngineSection(
    "Kelas engine setelah R8",
    engineClasses.map { (label, names) ->
        val found = names.any { runCatching { Class.forName(it, false, context.classLoader) }.isSuccess }
        EngineMetric(label, if (found) "Nama kelas ada" else "Nama kelas tidak ditemukan", found)
    }
)

@Composable
private fun MetricRow(metric: EngineMetric) {
    val tint = when (metric.passed) {
        true -> passTint
        false -> failTint
        null -> MaterialTheme.colorScheme.secondary
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(metric.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Text(metric.value, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(8.dp))
        val passed = metric.passed
        if (passed != null) VerdictBadge(passed, tint)
    }
}

private val badgeShape = RoundedCornerShape(6.dp)
private val passTint = Color(0xFF6FBF8F)
private val failTint = Color(0xFFE07A7A)

@Composable
private fun VerdictBadge(passed: Boolean, tint: Color) {
    Text(
        verdictLabel(passed),
        style = MaterialTheme.typography.labelSmall,
        color = tint,
        modifier = Modifier.background(tint.copy(alpha = 0.12f), badgeShape).padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
internal fun EnginePanelPage(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var refresh by remember { mutableIntStateOf(0) }
    val sections by produceState(emptyList<EngineSection>(), refresh) {
        value = withContext(Dispatchers.IO) { listOf(readApk(context), readRuntime(context), readClasses(context)) }
    }
    SettingsPageScaffold(eyebrow = "PENGATURAN", title = SettingsPage.ENGINE.title, onBack = onBack) {
        item(key = "refresh") {
            SettingsGroup {
                SettingsNavRow(
                    icon = Icons.Default.Refresh,
                    title = "Ukur ulang",
                    onClick = { refresh++ },
                    showChevron = false
                )
            }
        }
        if (sections.isNotEmpty()) {
            item(key = "summary") {
                SettingsGroup(title = "Hasil") {
                    val verdicts = sections.flatMap { section -> section.metrics.map { it.passed } }
                    Text(
                        verdictSummary(verdicts),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        sections.forEach { section ->
            item(key = section.title) {
                SettingsGroup(title = section.title) {
                    section.metrics.forEachIndexed { index, metric ->
                        if (index > 0) SettingsDivider(inset = 16.dp)
                        MetricRow(metric)
                    }
                }
            }
        }
    }
}
