package bg.tihapauza.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Всичко се пази на телефона (SharedPreferences, JSON). Ключовете са същите като в старата версия. */
object Store {
    private lateinit var p: SharedPreferences
    fun init(c: Context) { p = c.getSharedPreferences("tiha", Context.MODE_PRIVATE) }

    fun str(k: String, d: String = "") = p.getString(k, d) ?: d
    fun putStr(k: String, v: String) = p.edit().putString(k, v).apply()
    fun obj(k: String): JSONObject = runCatching { JSONObject(str(k, "{}")) }.getOrDefault(JSONObject())
    fun arr(k: String): JSONArray = runCatching { JSONArray(str(k, "[]")) }.getOrDefault(JSONArray())
    fun putObj(k: String, o: JSONObject) = putStr(k, o.toString())
    fun putArr(k: String, a: JSONArray) = putStr(k, a.toString())
    fun bool(k: String, d: Boolean) = p.getBoolean(k, d)
    fun putBool(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()

    /* ---------- дневник на практиките ---------- */
    fun today(): String = LocalDate.now().toString()
    fun logSession(sec: Double) {
        if (sec < 20) return
        val log = obj("tp.log"); val k = today()
        val d = log.optJSONObject(k) ?: JSONObject().put("s", 0).put("n", 0)
        d.put("s", d.optInt("s") + sec.toInt()); d.put("n", d.optInt("n") + 1)
        log.put(k, d); putObj("tp.log", log)
        Stats.bump()
    }
    fun minutesOn(date: LocalDate): Double = (obj("tp.log").optJSONObject(date.toString())?.optInt("s") ?: 0) / 60.0
    fun streak(): Int {
        val log = obj("tp.log"); var d = LocalDate.now(); if (!log.has(d.toString())) d = d.minusDays(1)
        var n = 0; while (log.has(d.toString())) { n++; d = d.minusDays(1) }; return n
    }
    fun totalSessions(): Int { val log = obj("tp.log"); var n = 0; log.keys().forEach { n += log.optJSONObject(it)?.optInt("n") ?: 0 }; return n }

    /* ---------- рекорди ---------- */
    fun best(k: String): Double? = obj("tp.best").let { if (it.has(k)) it.optDouble(k) else null }
    /** Записва рекорд; връща true, ако е нов. */
    fun setBest(k: String, v: Double, lowerIsBetter: Boolean = false): Boolean {
        val b = obj("tp.best"); val old = if (b.has(k)) b.optDouble(k) else null
        val better = old == null || (if (lowerIsBetter) v < old else v > old)
        if (better) { b.put(k, v); putObj("tp.best", b) }
        return better
    }
}

/** Брояч, който кара „Днес“ да се прерисува след нова практика. */
object Stats { var version by mutableStateOf(0); fun bump() { version++ } }

/** Настройки с автоматично записване. */
object Prefs {
    var palette by Persist("p.palette3", "warm")
    /** Последно избраните светла и тъмна палитра – за бутона с луната. */
    var lastLight by Persist("p.lastLight", "warm")
    var lastDark by Persist("p.lastDark", "warmnight")
    var name by Persist("p.name", "Иво")
    var favs by Persist("p.favs", "")
    var anim by Persist("p.anim2", "sphere")
    var headFont by Persist("p.headfont2", "rubik")
    var voiceOn by PersistB("p.voice", true)
    var ttsVoice by Persist("p.ttsVoice", "")
    var voiceRate by Persist("p.rate", "1.0")
    var sound by PersistB("p.sound", true)
    var vib by PersistB("p.vib", true)
    var tap by PersistB("p.tap", true)
    var mood by PersistB("p.mood", true)
    var autoUpd by PersistB("p.autoupd", true)
    var breathPat by Persist("p.bpat", "box")
    var breathDur by Persist("p.bdur", "3")
    var sleepAfter by PersistB("p.bsleep", false)
    var whRounds by Persist("p.whr", "3")
    var whBreaths by Persist("p.whb", "30")
    var medType by Persist("p.mtype", "breaths")
    var medDur by Persist("p.mdur", "5")
    var medBg by Persist("p.mbg", "")
    var medInterval by PersistB("p.mint", true)
    var medText by PersistB("p.mtxt", true)
}

class Persist(private val key: String, private val def: String) {
    private val state = mutableStateOf<String?>(null)
    operator fun getValue(t: Any?, p: kotlin.reflect.KProperty<*>): String { if (state.value == null) state.value = Store.str(key, def); return state.value!! }
    operator fun setValue(t: Any?, p: kotlin.reflect.KProperty<*>, v: String) { state.value = v; Store.putStr(key, v) }
}
class PersistB(private val key: String, private val def: Boolean) {
    private val state = mutableStateOf<Boolean?>(null)
    operator fun getValue(t: Any?, p: kotlin.reflect.KProperty<*>): Boolean { if (state.value == null) state.value = Store.bool(key, def); return state.value!! }
    operator fun setValue(t: Any?, p: kotlin.reflect.KProperty<*>, v: Boolean) { state.value = v; Store.putBool(key, v) }
}
