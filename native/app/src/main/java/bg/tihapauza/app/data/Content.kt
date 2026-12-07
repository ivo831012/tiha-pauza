package bg.tihapauza.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Phase(val kind: String, val sec: Double)
data class Pattern(val id: String, val name: String, val tag: String, val desc: String, val phases: List<Phase>, val special: Boolean)
data class Meditation(val id: String, val name: String, val desc: String, val intro: String, val prompts: List<String>, val seq: List<String>, val groups: List<List<String>>)
data class Cue(val at: Double, val dir: String, val say: String?)
data class EyeEx(val id: String, val name: String, val dur: Double, val say: String, val cues: List<Cue>)
data class Stretch(val name: String, val dur: Int, val how: String, val poses: List<String> = emptyList())
data class Routine(val id: String, val name: String, val desc: String, val bg: Int, val items: List<Stretch>)
/** Поза на илюстрираната фигура: ъгли и точки в кутия 100×100 (виж ui/Figure.kt). */
class Pose(val v: FloatArray, val front: Boolean, val props: Set<String>)
data class ProgDay(val d: Int, val title: String, val sub: String, val kind: String, val tab: String, val sub2: String, val pat: String, val type: String, val dur: String)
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
    lateinit var eyesNb: List<EyeEx>
        private set
    lateinit var stretch: List<Stretch>
        private set
    lateinit var routines: List<Routine>
        private set
    lateinit var poses: Map<String, Pose>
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
    /* пренесени от старата версия */
    var pmr: List<Pair<String, String>> = emptyList()
        private set
    var pmrIntro = ""
        private set
    var pmrRelax = ""
        private set
    var pmrDone = ""
        private set
    var ground: List<Triple<Int, String, String>> = emptyList()
        private set
    var groundSay: List<String> = emptyList()
        private set
    var sleepScan: List<String> = emptyList()
        private set
    var sleepEnd = ""
        private set
    var walkIntro = ""
        private set
    var walkPrompts: List<String> = emptyList()
        private set
    var walkEnd = ""
        private set
    var cold: Map<String, String> = emptyMap()
        private set
    var focus: Map<String, String> = emptyMap()
        private set
    var boltLevels: List<Pair<Int, String>> = emptyList()
        private set
    var program: List<ProgDay> = emptyList()
        private set
    var reviewQ: List<String> = emptyList()
        private set
    var oldMoods: List<String> = emptyList()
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
        fun eyeList(k: String) = raw.getJSONArray(k).objs().map { o ->
            EyeEx(o.getString("id"), o.getString("n"), o.getDouble("d"), o.getString("say"),
                o.getJSONArray("cues").arrs().map { Cue(it.getDouble(0), it.getString(1), if (it.isNull(2)) null else it.getString(2)) })
        }
        eyes = eyeList("EYES"); eyesNb = eyeList("EYES_NB")
        fun stretchOf(o: JSONObject) = Stretch(o.getString("n"), o.getInt("d"), o.getString("how"), o.optJSONArray("p").strs())
        stretch = raw.getJSONArray("STRETCH").objs().map(::stretchOf)
        routines = raw.getJSONArray("ROUTINES").objs().map { o ->
            Routine(o.getString("id"), o.getString("n"), o.getString("d"), o.getInt("bg"), o.optJSONArray("items")?.objs()?.map(::stretchOf) ?: stretch)
        }
        poses = raw.getJSONObject("POSES").let { m -> m.keys().asSequence().associateWith { k -> poseOf(m.getJSONObject(k)) } }
        tips = raw.getJSONArray("TIPS").strs()
        say = raw.getJSONObject("SAY").strMap()
        wh = raw.getJSONObject("WH").strMap()
        mettaSay = raw.getJSONArray("METTA_SAY").strs()
        medOutro = raw.getString("MEDIT_OUTRO")
        info = raw.getJSONObject("INFO").let { m -> m.keys().asSequence().associateWith { k -> val o = m.getJSONObject(k)
            Info(o.getString("t"), o.getString("what"), o.getJSONArray("helps").strs(), o.optString("tip").ifEmpty { null }, o.optString("caution").ifEmpty { null })
        } }
        en = raw.getJSONObject("EN").strMap()
        pmr = raw.getJSONArray("PMR").arrs().map { it.getString(0) to it.getString(1) }
        pmrIntro = raw.getString("PMR_INTRO"); pmrRelax = raw.getString("PMR_RELAX"); pmrDone = raw.getString("PMR_DONE")
        ground = raw.getJSONArray("GROUND").arrs().map { Triple(it.getInt(0), it.getString(1), it.getString(2)) }
        groundSay = raw.getJSONArray("GROUND_SAY").strs()
        raw.getJSONObject("SLEEP").let { sleepScan = it.getJSONArray("scan").strs(); sleepEnd = it.getString("end") }
        raw.getJSONObject("WALK").let { walkIntro = it.getString("intro"); walkPrompts = it.getJSONArray("prompts").strs(); walkEnd = it.getString("end") }
        cold = raw.getJSONObject("COLD").strMap(); focus = raw.getJSONObject("FOCUS").strMap()
        boltLevels = raw.getJSONArray("BOLT_LEVELS").arrs().map { it.getInt(0) to it.getString(1) }
        program = raw.getJSONArray("PROGRAM").objs().map { o -> val g = o.getJSONObject("go")
            ProgDay(o.getInt("d"), o.getString("t"), o.getString("s"), o.getString("kind"), g.optString("tab"), g.optString("sub"), g.optString("pat"), g.optString("type"), g.opt("dur")?.toString() ?: "") }
        reviewQ = raw.getJSONArray("REVIEW_Q").strs()
        oldMoods = raw.getJSONArray("MOODS").arrs().map { it.getString(0) }
    }
}

fun JSONArray?.strs(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }
/** Ред на стойностите: x y t n a1 f1 a2 f2 l1 s1 l2 s2 ft1 ft2 c e sw tl1 tl2. */
val POSE_KEYS = listOf("x", "y", "t", "n", "a1", "f1", "a2", "f2", "l1", "s1", "l2", "s2", "ft1", "ft2", "c", "e", "sw", "tl1", "tl2")
private fun poseOf(o: JSONObject): Pose {
    val front = o.optString("v") == "f"
    val v = FloatArray(POSE_KEYS.size) { i -> o.optDouble(POSE_KEYS[i], Double.NaN).toFloat() }
    if (v[3].isNaN()) v[3] = v[2]
    if (v[12].isNaN()) v[12] = if (front) 10f else v[9] - 90f
    if (v[13].isNaN()) v[13] = if (front) 170f else v[11] - 90f
    for (i in 14..15) if (v[i].isNaN()) v[i] = 0f
    for (i in 16..18) if (v[i].isNaN()) v[i] = 1f
    return Pose(v, front, o.optJSONArray("props").strs().toSet())
}

fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
fun JSONArray.arrs(): List<JSONArray> = (0 until length()).map { getJSONArray(it) }
fun JSONObject.strMap(): Map<String, String> = keys().asSequence().associateWith { getString(it) }
