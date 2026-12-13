package com.yourfriendy.rhythm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val a = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (a != null) { a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(a); Updater.note = "Confirm the install in the Android prompt." }
            }
            PackageInstaller.STATUS_SUCCESS -> Updater.note = "Installed. Reopen Rhythm."
            else -> Updater.note = "Install failed: " + (i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "unknown reason") + ". Try Open in browser below."
        }
    }
}
