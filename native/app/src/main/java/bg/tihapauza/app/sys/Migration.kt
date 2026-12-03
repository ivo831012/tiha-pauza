package bg.tihapauza.app.sys

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import bg.tihapauza.app.BuildConfig
import bg.tihapauza.app.data.Store
import org.json.JSONObject

/**
 * Пренася дневника, статистиката и рекордите от старата (уеб) версия.
 * Старото приложение пазеше данните в localStorage на адрес https://localhost;
 * тук ги четем веднъж с невидим WebView на същия адрес. Работи само във финалната версия,
 * която се инсталира върху старата (същото име на пакета).
 */
object Migration {
    private val KEYS = listOf("tp.log", "tp.journal", "tp.best", "tp.moodlog", "tp.prog", "tp.bolt", "tp.cold", "tp.whbest", "tp.whlog", "tp.routines", "tp.set")

    @SuppressLint("SetJavaScriptEnabled")
    fun run(c: Context, done: () -> Unit) {
        if (BuildConfig.PREVIEW || Store.bool("migrated", false)) { done(); return }
        runCatching {
            val w = WebView(c)
            w.settings.javaScriptEnabled = true; w.settings.domStorageEnabled = true
            w.webViewClient = object : WebViewClient() {
                override fun onPageFinished(v: WebView, url: String?) {
                    val js = "(function(){var o={};${KEYS.joinToString("") { "o['$it']=localStorage.getItem('$it');" }}return JSON.stringify(o);})()"
                    v.evaluateJavascript(js) { res ->
                        runCatching {
                            val o = JSONObject(JSONObject("{\"v\":$res}").getString("v"))
                            KEYS.forEach { k -> val s = o.optString(k); if (s.isNotEmpty() && s != "null" && Store.str(k).isEmpty()) Store.putStr(k, s) }
                            o.optString("tp.set").takeIf { it.isNotEmpty() && it != "null" }?.let { set ->
                                val st = JSONObject(set)
                                fun cp(from: String, to: String) { if (st.has(from)) Store.putStr(to, st.get(from).toString()) }
                                fun cpb(from: String, to: String) { if (st.has(from)) Store.putBool(to, st.optBoolean(from)) }
                                cp("palette", "p.palette"); cp("anim", "p.anim"); cp("ttsVoice", "p.ttsVoice"); cp("voiceRate", "p.rate")
                                cpb("voice", "p.voice"); cpb("sound", "p.sound"); cpb("vib", "p.vib"); cpb("tap", "p.tap"); cpb("mood", "p.mood")
                                (st.optJSONArray("enKeep"))?.let { a -> Store.putStr("p.enKeep", (0 until a.length()).joinToString("|") { a.getString(it) }) }
                            }
                        }
                        Store.putBool("migrated", true); v.destroy(); done()
                    }
                }
            }
            w.loadDataWithBaseURL("https://localhost/", "<html><body></body></html>", "text/html", "utf-8", null)
        }.onFailure { Store.putBool("migrated", true); done() }
    }
}
