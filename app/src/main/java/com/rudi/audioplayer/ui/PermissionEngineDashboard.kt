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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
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
import androidx.lifecycle.compose.LifecycleResumeEffect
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

internal fun formatBytes(bytes: Long): String =
    if (bytes >= 1_048_576L) "${bytes * 10 / 1_048_576L / 10.0} MB" else "${bytes / 1024L} KB"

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
    LifecycleResumeEffect(context) {
        items = readPermissions(context)
        onPauseOrDispose { }
    }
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
private data class EngineMetric(val label: String, val value: String)

@Immutable
private data class EngineSection(val title: String, val metrics: List<EngineMetric>)

// Nama dirakit dari daftar saat runtime agar R8 tidak menambahkan keep otomatis dari Class.forName berliteral.
private val engineClasses = listOf(
    "Layanan pemutaran" to "com.rudi.audioplayer.playback.PlaybackService",
    "Crossfade" to "com.rudi.audioplayer.playback.CrossfadeEngine",
    "Equalizer" to "com.rudi.audioplayer.playback.EqualizerController",
    "ExoPlayer" to "androidx.media3.exoplayer.ExoPlayerImpl",
    "Media session" to "androidx.media3.session.MediaSession"
)

private fun readApk(context: Context): EngineSection {
    val apk = context.applicationInfo.sourceDir
    val metrics = runCatching {
        ZipFile(apk).use { zip ->
            val entries = zip.entries().toList()
            val dex = entries.filter { it.name.endsWith(".dex") }
            listOf(
                EngineMetric("Ukuran APK", formatBytes(java.io.File(apk).length())),
                EngineMetric("DEX (${dex.size} berkas)", formatBytes(dex.sumOf { it.size })),
                EngineMetric("Tabel resource", formatBytes(entries.filter { it.name == "resources.arsc" }.sumOf { it.size })),
                EngineMetric("Berkas res/", "${entries.count { it.name.startsWith("res/") }}"),
                EngineMetric("Pustaka native", "${entries.count { it.name.endsWith(".so") }}")
            )
        }
    }.getOrElse { listOf(EngineMetric("APK", "Gagal dibaca: ${it.javaClass.simpleName}")) }
    val build = EngineMetric("Varian", if (BuildConfig.DEBUG) "debug (tanpa R8)" else "release (R8 + shrink)")
    return EngineSection("Isi APK", listOf(build) + metrics)
}

private fun readRuntime(context: Context): EngineSection {
    val runtime = Runtime.getRuntime()
    val audio = context.getSystemService(AudioManager::class.java)
    val uptimeMin = (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 60_000L
    return EngineSection(
        "Runtime",
        listOf(
            EngineMetric("Heap Java", "${formatBytes(runtime.totalMemory() - runtime.freeMemory())} / ${formatBytes(runtime.maxMemory())}"),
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
    engineClasses.map { (label, name) ->
        val found = runCatching { Class.forName(name, false, context.classLoader) }.isSuccess
        EngineMetric(label, if (found) "Nama kelas ada" else "Digabung atau dibuang R8")
    }
)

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
        sections.forEach { section ->
            item(key = section.title) {
                SettingsGroup(title = section.title) {
                    section.metrics.forEachIndexed { index, metric ->
                        if (index > 0) SettingsDivider(inset = 16.dp)
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(metric.label, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary)
                            Text(metric.value, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}
