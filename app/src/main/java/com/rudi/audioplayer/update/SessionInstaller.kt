package com.rudi.audioplayer.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import com.rudi.audioplayer.util.AppLogger
import java.io.File

private const val TAG = "UpdateManager"

/**
 * Pembaruan diri lewat [PackageInstaller] dengan `USER_ACTION_NOT_REQUIRED`: sistem boleh memasang tanpa dialog konfirmasi
 * (butuh `UPDATE_PACKAGES_WITHOUT_USER_ACTION` + izin "pasang aplikasi tak dikenal"). Bila sistem/OEM tetap meminta
 * konfirmasi, [UpdateInstallReceiver] membuka dialognya.
 */
internal object SessionInstaller {
    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                // MUTABLE wajib: sistem menambahkan status ke intent (intent eksplisit).
                val result = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, UpdateInstallReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }
}

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        AppLogger.w(TAG, "Status pemasangan: $status $detail")
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                UpdateManager.onInstallNotCompleted("Android meminta konfirmasi pemasangan")
                if (confirm != null) {
                    try {
                        context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) {
                        AppLogger.e(TAG, "Gagal membuka dialog konfirmasi", e)
                    }
                }
            }
            else -> UpdateManager.onInstallNotCompleted("Pembaruan tidak terpasang")
        }
    }
}
