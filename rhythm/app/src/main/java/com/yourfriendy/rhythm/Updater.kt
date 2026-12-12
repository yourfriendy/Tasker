package com.yourfriendy.rhythm

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    var info by mutableStateOf<Pair<String, String>?>(null)
    var pct by mutableIntStateOf(-1)

    private fun newer(a: String, b: String): Boolean {
        val x = a.removePrefix("v").split("."); val y = b.split(".")
        for (i in 0..2) { val p = x.getOrNull(i)?.toIntOrNull() ?: 0; val q = y.getOrNull(i)?.toIntOrNull() ?: 0; if (p != q) return p > q }
        return false
    }

    fun check(c: Context) {
        Thread {
            runCatching {
                val cur = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
                val j = JSONObject(URL("https://api.github.com/repos/yourfriendy/Tasker/releases/latest").readText())
                val tag = j.getString("tag_name"); val a = j.getJSONArray("assets")
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    if (o.getString("name").endsWith(".apk") && newer(tag, cur)) info = tag to o.getString("browser_download_url")
                }
            }
        }.start()
    }

    fun install(c: Context) {
        val url = info?.second ?: return
        if (pct >= 0) return
        pct = 0
        Thread {
            runCatching {
                val f = File(File(c.cacheDir, "updates").apply { mkdirs() }, "update.apk")
                val k = URL(url).openConnection() as HttpURLConnection
                val total = k.contentLengthLong; var got = 0L
                k.inputStream.use { i -> f.outputStream().use { o ->
                    val b = ByteArray(16384)
                    while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); got += n; if (total > 0) pct = (got * 100 / total).toInt() }
                } }
                if (!c.packageManager.canRequestPackageInstalls()) {
                    c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } else {
                    val u = FileProvider.getUriForFile(c, "${c.packageName}.fileprovider", f)
                    c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            pct = -1
        }.start()
    }
}
