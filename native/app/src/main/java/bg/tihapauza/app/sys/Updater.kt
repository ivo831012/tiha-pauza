package bg.tihapauza.app.sys

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.FileProvider
import bg.tihapauza.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Проверява последното издание в GitHub и при нова версия сваля APK-то
 * и отваря инсталатора на Android (едно натискане „Обнови“).
 */
object Updater {
    private const val REL = "https://github.com/ivo831012/tiha-pauza/releases"
    sealed class St { object Idle : St(); object Checking : St(); object Latest : St(); data class Available(val name: String) : St()
        data class Downloading(val pct: Int) : St(); data class Error(val msg: String) : St() }
    val state = mutableStateOf<St>(St.Idle)
    private var remote: JSONObject? = null

    private fun base() = if (BuildConfig.RELEASE_TAG == "latest") "$REL/latest/download" else "$REL/download/${BuildConfig.RELEASE_TAG}"

    private fun open(url: String): HttpURLConnection {
        var u = URL(url); var c: HttpURLConnection
        var hops = 0
        while (true) {
            c = (u.openConnection() as HttpURLConnection).apply { instanceFollowRedirects = false; connectTimeout = 15000; readTimeout = 30000; setRequestProperty("User-Agent", "TihaPauza") }
            val code = c.responseCode
            if (code in 300..399 && hops++ < 5) { u = URL(u, c.getHeaderField("Location")); c.disconnect(); continue }
            return c
        }
    }

    suspend fun check(c: Context) {
        state.value = St.Checking
        state.value = withContext(Dispatchers.IO) {
            runCatching {
                val con = open("${base()}/version.json?t=${System.currentTimeMillis()}")
                if (con.responseCode >= 400) return@runCatching St.Error("Няма публикувано издание")
                val m = JSONObject(con.inputStream.bufferedReader().readText()); remote = m
                val code = m.optInt("code", m.optInt("native"))
                if (code > BuildConfig.VERSION_CODE) St.Available(m.optString("name", m.optString("tag"))) else St.Latest
            }.getOrElse { St.Error("Няма връзка") }
        }
    }

    suspend fun downloadAndInstall(c: Context) {
        if (Build.VERSION.SDK_INT >= 26 && !c.packageManager.canRequestPackageInstalls()) {
            c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            state.value = St.Error("Разреши инсталирането и натисни отново")
            return
        }
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(c.cacheDir, "updates").apply { mkdirs() }; val f = File(dir, "tiha-pauza.apk")
                val con = open("${base()}/tiha-pauza.apk"); val total = con.contentLength.coerceAtLeast(1)
                con.inputStream.use { inp -> f.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024); var done = 0L; var r: Int
                    while (inp.read(buf).also { r = it } > 0) { out.write(buf, 0, r); done += r; state.value = St.Downloading((done * 100 / total).toInt()) }
                } }
                f
            }.getOrNull()
        }
        if (file == null) { state.value = St.Error("Свалянето не успя"); return }
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.files", file)
        c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        state.value = St.Idle
    }
}
