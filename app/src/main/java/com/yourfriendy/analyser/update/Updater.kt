package com.yourfriendy.analyser.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class UpdateInfo(val versionCode: Int, val versionName: String, val apkUrl: String, val sizeBytes: Long)

sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    object UpToDate : UpdateState
    class Available(val info: UpdateInfo) : UpdateState
    class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    class Ready(val info: UpdateInfo, val file: File) : UpdateState
    class Failed(val message: String) : UpdateState
}

/** Checks the rolling "latest" GitHub release, downloads its APK and hands it to the system installer. */
object Updater {
    private const val API = "https://api.github.com/repos/yourfriendy/Analyser/releases/tags/latest"

    @Suppress("DEPRECATION")
    fun installedVersion(context: Context): Pair<Int, String> {
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        return pi.versionCode to (pi.versionName ?: "?")
    }

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        val c = URL(API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            if (c.responseCode == 404) return@withContext null
            if (c.responseCode != 200) throw IOException("HTTP " + c.responseCode)
            val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val body = json.optString("body")
            val code = Regex("versionCode=(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull()
                ?: return@withContext null
            val name = Regex("versionName=([\\w.\\-]+)").find(body)?.groupValues?.get(1) ?: "1.0.$code"
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) {
                    return@withContext UpdateInfo(code, name, a.getString("browser_download_url"), a.optLong("size"))
                }
            }
            null
        } finally {
            c.disconnect()
        }
    }

    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates")
            dir.mkdirs()
            dir.listFiles()?.forEach { it.delete() }
            val out = File(dir, "update.apk")
            val c = URL(info.apkUrl).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10000
                c.readTimeout = 15000
                if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
                val total = if (c.contentLengthLong > 0) c.contentLengthLong else info.sizeBytes
                c.inputStream.use { input ->
                    out.outputStream().use { os ->
                        val buf = ByteArray(32 * 1024)
                        var done = 0L
                        var last = -1
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            os.write(buf, 0, n)
                            done += n
                            if (total > 0) {
                                val p = (done * 100 / total).toInt()
                                if (p != last) { last = p; onProgress(p / 100f) }
                            }
                        }
                    }
                }
            } finally {
                c.disconnect()
            }
            out
        }

    /** Returns false if the user first has to allow installs from this app (opens that settings page). */
    fun install(context: Context, file: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return false
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return true
    }
}
