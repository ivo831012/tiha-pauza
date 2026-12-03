package bg.tihapauza.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Phase(val kind: String, val sec: Double)
data class Pattern(val id: String, val name: String, val tag: String, val desc: String, val phases: List<Phase>, val special: Boolean)
data class Meditation(val id: String, val name: String, val desc: String, val intro: String, val prompts: List<String>, val seq: List<String>, val groups: List<List<String>>)
data class Cue(val at: Double, val dir: String, val say: String?)
data class EyeEx(val id: String, val name: String, val dur: Double, val say: String, val cues: List<Cue>)
data class Stretch(val name: String, val dur: Int, val how: String)
data class Info(val title: String, val what: String, val helps: List<String>, val tip: String?, val caution: String?)

/** Съдържанието идва от assets/content.json, изнесено от уеб версията (scripts/export-content.mjs). */
object Content {
    lateinit var patterns: List<Pattern>
        private set
    lateinit var phaseName: Map<String, String>
        private set
    lateinit var meditations: List<Meditation>
        private set
    lateinit var eyes: List<EyeEx>
        private set
    lateinit var stretch: List<Stretch>
        private set
    lateinit var tips: List<String>
        private set
    lateinit var say: Map<String, String>
        private set
    lateinit var wh: Map<String, String>
        private set
    lateinit var info: Map<String, Info>
        private set
    lateinit var en: Map<String, String>
        private set
    lateinit var mettaSay: List<String>
        private set
    var medOutro = ""
        private set
    lateinit var raw: JSONObject
        private set

    fun init(c: Context) {
        raw = JSONObject(c.assets.open("content.json").bufferedReader().use { it.readText() })
        patterns = raw.getJSONArray("PATTERNS").objs().map { o ->
            Pattern(o.getString("id"), o.getString("name"), o.getString("tag"), o.getString("desc"),
                o.getJSONArray("ph").arrs().map { Phase(it.getString(0), it.getDouble(1)) }, o.optBoolean("special"))
        }
        phaseName = raw.getJSONObject("PHASE").strMap()
        meditations = raw.getJSONObject("MEDIT").let { m -> m.keys().asSequence().map { k -> val o = m.getJSONObject(k)
            Meditation(k, o.getString("name"), o.getString("desc"), o.getString("intro"), o.optJSONArray("prompts").strs(), o.optJSONArray("seq").strs(),
                o.optJSONArray("groups")?.arrs()?.map { it.strs() } ?: emptyList())
        }.toList() }
        eyes = raw.getJSONArray("EYES").objs().map { o ->
            EyeEx(o.getString("id"), o.getString("n"), o.getDouble("d"), o.getString("say"),
                o.getJSONArray("cues").arrs().map { Cue(it.getDouble(0), it.getString(1), if (it.isNull(2)) null else it.getString(2)) })
        }
        stretch = raw.getJSONArray("STRETCH").objs().map { Stretch(it.getString("n"), it.getInt("d"), it.getString("how")) }
        tips = raw.getJSONArray("TIPS").strs()
        say = raw.getJSONObject("SAY").strMap()
        wh = raw.getJSONObject("WH").strMap()
        mettaSay = raw.getJSONArray("METTA_SAY").strs()
        medOutro = raw.getString("MEDIT_OUTRO")
        info = raw.getJSONObject("INFO").let { m -> m.keys().asSequence().associateWith { k -> val o = m.getJSONObject(k)
            Info(o.getString("t"), o.getString("what"), o.getJSONArray("helps").strs(), o.optString("tip").ifEmpty { null }, o.optString("caution").ifEmpty { null })
        } }
        en = raw.getJSONObject("EN").strMap()
    }
}

fun JSONArray?.strs(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }
fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
fun JSONArray.arrs(): List<JSONArray> = (0 until length()).map { getJSONArray(it) }
fun JSONObject.strMap(): Map<String, String> = keys().asSequence().associateWith { getString(it) }
