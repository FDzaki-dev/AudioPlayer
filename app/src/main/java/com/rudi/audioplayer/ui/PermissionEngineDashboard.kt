package com.rudi.audioplayer.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rudi.audioplayer.BuildConfig
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Batch 828 — Dashboard Perizinan (status izin nyata) -> hub -> Instrumentasi Engine (angka dari APK terpasang + runtime).

@Immutable
internal data class PermissionStatus(val name: String, val granted: Boolean)

internal fun permissionLabel(name: String): String =
    name.substringAfterLast('.').lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

internal fun permissionSummary(items: List<PermissionStatus>): String =
    "${items.count { it.granted }} dari ${items.size} izin aktif"

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1_048_576L) return "${bytes / 1024L} KB"
    val tenths = bytes * 10L / 1_048_576L
    return "${tenths / 10L}.${tenths % 10L} MB"
}

internal fun verdictLabel(passed: Boolean?): String = when (passed) {
    true -> "LULUS"
    false -> "GAGAL"
    null -> "INFO"
}

internal fun verdictSummary(verdicts: List<Boolean?>): String =
    "${verdicts.count { it == true }} LULUS, ${verdicts.count { it == false }} GAGAL"

// Ambang anggaran SONIX; ditampilkan di panel agar dasar vonisnya terlihat.
private const val APK_LIMIT = 10L * 1_048_576L
private const val DEX_LIMIT = 10L * 1_048_576L
private const val ARSC_LIMIT = 512L * 1024L

@Suppress("DEPRECATION")
private fun readPermissions(context: Context): List<PermissionStatus> {
    val info: PackageInfo = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
    val names = info.requestedPermissions ?: return emptyList()
    val flags = info.requestedPermissionsFlags
    return names.mapIndexed { i, name ->
        val declared = flags != null && flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
        // Izin khusus: flag paket tidak mencerminkan saklar di Pengaturan sistem.
        val granted = when (name) {
            Manifest.permission.SYSTEM_ALERT_WINDOW -> Settings.canDrawOverlays(context)
            Manifest.permission.REQUEST_INSTALL_PACKAGES -> context.packageManager.canRequestPackageInstalls()
            Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS ->
                context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
            Manifest.permission.PACKAGE_USAGE_STATS -> {
                val mode = context.getSystemService(AppOpsManager::class.java)
                    .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                mode == AppOpsManager.MODE_ALLOWED || (mode == AppOpsManager.MODE_DEFAULT && declared)
            }
            else -> declared
        }
        PermissionStatus(name, granted)
    }.sortedBy { it.granted }
}

private fun openPermissionSettings(context: Context, name: String) {
    val own = Uri.parse("package:${context.packageName}")
    val intent = when (name) {
        Manifest.permission.SYSTEM_ALERT_WINDOW -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, own)
        Manifest.permission.REQUEST_INSTALL_PACKAGES -> Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, own)
        Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS ->
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        Manifest.permission.PACKAGE_USAGE_STATS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own)
    }
    // Sebagian OEM tidak menyediakan layar khusus: jatuh ke halaman info aplikasi.
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own)) }
    }
}

@Composable
internal fun PermissionDashboardPage(onOpenEngine: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(emptyList<PermissionStatus>()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { items = readPermissions(context) }
    SettingsPageScaffold(eyebrow = "PENGATURAN", title = SettingsPage.PERMISSIONS.title, onBack = onBack) {
        item(key = "hub") {
            SettingsGroup(title = "Hub Engine") {
                SettingsNavRow(
                    icon = Icons.Default.Memory,
                    title = SettingsPage.ENGINE.title,
                    subtitle = "Isi APK hasil R8 dan kondisi runtime",
                    onClick = onOpenEngine,
                    emphasis = true
                )
            }
        }
        item(key = "permissions") {
            SettingsGroup(title = permissionSummary(items), footer = "Ketuk izin untuk membuka pengaturan sistemnya. " +
                "Izin Dump hanya bisa diberikan lewat adb atau Shizuku.") {
                items.forEachIndexed { index, item ->
                    if (index > 0) SettingsDivider()
                    SettingsNavRow(
                        icon = if (item.granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        title = permissionLabel(item.name),
                        subtitle = if (item.granted) "Aktif" else "Belum diberikan",
                        onClick = { openPermissionSettings(context, item.name) }
                    )
                }
            }
        }
    }
}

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
        ZipFile(apk).use { zip ->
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
        VerdictBadge(metric.passed, tint)
    }
}

private val badgeShape = RoundedCornerShape(50)
private val passTint = Color(0xFF2E9E5B)
private val failTint = Color(0xFFD64545)

@Composable
private fun VerdictBadge(passed: Boolean?, tint: Color) {
    Row(
        Modifier
            .background(tint.copy(alpha = 0.18f), badgeShape)
            .border(1.5.dp, tint, badgeShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (passed != null) {
            Icon(
                if (passed) Icons.Filled.Done else Icons.Filled.Close,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(verdictLabel(passed), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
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
                        style = MaterialTheme.typography.titleLarge,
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
