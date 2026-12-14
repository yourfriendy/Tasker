package com.yourfriendy.rhythm

import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    data class Upd(val tag: String, val url: String, val size: Long)
    var info by mutableStateOf<Upd?>(null)
    var pct by mutableIntStateOf(-1)
    var ready by mutableStateOf(false)
    var note by mutableStateOf("")
    var busy by mutableStateOf(false)
    private var awaitPerm = false

    private fun sha(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02X".format(it) }

    @Suppress("DEPRECATION")
    private fun certs(pi: PackageInfo?): Set<String> {
        if (pi == null) return emptySet()
        val sg = if (Build.VERSION.SDK_INT >= 28) pi.signingInfo?.apkContentsSigners else pi.signatures
        return sg?.map { sha(it.toByteArray()) }?.toSet() ?: emptySet()
    }

    @Suppress("DEPRECATION")
    private fun flags() = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    private fun mine(c: Context): Set<String> = runCatching { certs(c.packageManager.getPackageInfo(c.packageName, flags())) }.getOrDefault(emptySet())
    private fun theirs(c: Context, f: File): Set<String> = runCatching { certs(c.packageManager.getPackageArchiveInfo(f.path, flags())) }.getOrDefault(emptySet())
    private fun short(s: Set<String>) = s.firstOrNull()?.take(16)?.chunked(2)?.joinToString(":") ?: "unknown"
    fun keyId(c: Context) = short(mine(c))

    private fun dir(c: Context) = File(c.cacheDir, "updates").apply { mkdirs() }
    private fun file(c: Context, u: Upd) = File(dir(c), "rhythm-${u.tag}.apk")

    private fun newer(a: String, b: String): Boolean {
        val x = a.removePrefix("v").split("."); val y = b.split(".")
        for (i in 0..2) { val p = x.getOrNull(i)?.toIntOrNull() ?: 0; val q = y.getOrNull(i)?.toIntOrNull() ?: 0; if (p != q) return p > q }
        return false
    }

    fun check(c: Context) {
        Thread {
            runCatching {
                if (!busy) c.packageManager.packageInstaller.let { pi -> pi.mySessions.forEach { runCatching { pi.abandonSession(it.sessionId) } } }
                val cur = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
                val j = JSONObject(URL("https://api.github.com/repos/yourfriendy/Tasker/releases/latest").readText())
                val tag = j.getString("tag_name"); val a = j.getJSONArray("assets")
                val u = (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.getString("name").endsWith(".apk") }
                    ?.let { Upd(tag, it.getString("browser_download_url"), it.getLong("size")) }
                if (u != null && newer(tag, cur)) {
                    val f = file(c, u)
                    if (pct < 0) {
                        dir(c).listFiles()?.forEach { if (it != f) it.delete() }
                        ready = f.exists() && f.length() == u.size
                        if (!ready) f.delete()
                    }
                    info = u
                } else if (pct < 0) {
                    dir(c).listFiles()?.forEach { it.delete() }
                    info = null; ready = false
                }
            }
        }.start()
    }

    fun act(c: Context) {
        val u = info ?: return
        if (busy || pct >= 0) return
        if (ready) install(c, u) else download(c, u)
    }

    private fun download(c: Context, u: Upd) {
        if (pct >= 0) return
        pct = 0; note = ""
        Thread {
            try {
                val f = file(c, u); val part = File(f.path + ".part")
                val k = URL(u.url).openConnection() as HttpURLConnection
                k.connectTimeout = 15000; k.readTimeout = 30000
                var got = 0L
                k.inputStream.use { i -> part.outputStream().use { o ->
                    val b = ByteArray(16384)
                    while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); got += n; pct = (got * 100 / maxOf(1L, u.size)).toInt().coerceIn(0, 100) }
                } }
                if (part.length() != u.size) { part.delete(); note = "Download was incomplete. Tap to try again."; pct = -1; return@Thread }
                f.delete(); part.renameTo(f)
                ready = true; pct = -1
                Handler(Looper.getMainLooper()).post { install(c, u) }
            } catch (e: Exception) { note = "Download failed. Check your connection and tap to retry."; pct = -1 }
        }.start()
    }

    fun done(msg: String) { busy = false; note = msg }

    fun resume(c: Context) {
        val u = info ?: return
        if (awaitPerm && !busy && ready && c.packageManager.canRequestPackageInstalls()) install(c, u)
    }

    private fun install(c: Context, u: Upd) {
        if (busy) return
        val f = file(c, u)
        if (!f.exists()) { ready = false; note = "The update file is missing. Tap to download it again."; return }
        val have = mine(c); val want = theirs(c, f)
        if (have.isNotEmpty() && want.isNotEmpty() && have.intersect(want).isEmpty()) {
            note = "Different signing key. Installed: ${short(have)}. Update: ${short(want)}. Android refuses updates across keys. Back up in Stats, uninstall Rhythm, install this update, then Restore."
            return
        }
        if (!c.packageManager.canRequestPackageInstalls()) {
            awaitPerm = true
            note = "Allow installs from Rhythm in the settings that just opened, then come back and tap Install."
            c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        awaitPerm = false; busy = true
        note = "Preparing install..."
        Thread {
            try {
                val pi = c.packageManager.packageInstaller
                val prm = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setSize(f.length()) }
                val id = pi.createSession(prm)
                pi.openSession(id).use { ses ->
                    f.inputStream().use { i -> ses.openWrite("rhythm.apk", 0, f.length()).use { o -> i.copyTo(o); ses.fsync(o) } }
                    val pend = PendingIntent.getBroadcast(c, id, Intent(c, InstallReceiver::class.java).setPackage(c.packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                    ses.commit(pend.intentSender)
                }
                note = "Waiting for Android to confirm the install..."
                Handler(Looper.getMainLooper()).postDelayed({ if (busy) done("Android did not respond. Tap Install to retry, or open in browser.") }, 90000)
            } catch (e: Exception) { done("Could not start the install: ${e.message}") }
        }.start()
    }

    fun manual(c: Context) {
        val u = info ?: return
        c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
