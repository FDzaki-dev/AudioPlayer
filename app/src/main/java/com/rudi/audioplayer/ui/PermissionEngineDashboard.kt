package com.rudi.audioplayer.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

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
